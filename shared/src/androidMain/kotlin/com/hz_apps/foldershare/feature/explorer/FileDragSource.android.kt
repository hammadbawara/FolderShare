package com.hz_apps.foldershare.feature.explorer

import android.content.ClipData
import android.content.ClipDescription
import android.net.Uri
import android.view.View
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.platform.LocalContext
import com.hz_apps.foldershare.core.explorer.model.RemoteFile
import com.hz_apps.foldershare.core.explorer.util.PathUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okio.Path
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue

internal object INTERNAL_REMOTE_DRAG_MARKER

internal class RemoteDragOutEntry(
    val file: RemoteFile,
    val mimeType: String,
    private val downloadForDragOut: suspend () -> Result<Path>
) {
    private val mutex = Mutex()
    private var cachedFile: File? = null

    fun getOrDownloadFileBlocking(): File = runBlocking(Dispatchers.IO) {
        mutex.withLock {
            cachedFile?.takeIf { it.exists() && it.isFile }?.let { return@withLock it }

            val downloadedPath = downloadForDragOut().getOrElse { error ->
                throw IOException("Failed to download '${file.name}' for drag-and-drop", error)
            }
            val localFile = File(downloadedPath.toString())
            if (!localFile.exists() || !localFile.isFile) {
                throw IOException("Downloaded drag-out file does not exist: $localFile")
            }
            cachedFile = localFile
            localFile
        }
    }
}

internal object RemoteDragFileRegistry {
    private const val MAX_ENTRIES = 20
    private val entries = ConcurrentHashMap<String, RemoteDragOutEntry>()
    private val insertionOrder = ConcurrentLinkedQueue<String>()

    fun register(entry: RemoteDragOutEntry): String {
        val token = UUID.randomUUID().toString()
        entries[token] = entry
        insertionOrder.add(token)
        while (entries.size > MAX_ENTRIES) {
            val oldest = insertionOrder.poll() ?: break
            entries.remove(oldest)
        }
        return token
    }

    fun get(token: String): RemoteDragOutEntry? = entries[token]
}

@Composable
actual fun Modifier.fileDragSource(
    file: RemoteFile,
    enabled: Boolean,
    callbacks: FileDragOutCallbacks,
    onDragStart: () -> Unit
): Modifier {
    if (!enabled || file.isDirectory) return this

    val context = LocalContext.current
    val currentFile by rememberUpdatedState(file)
    val currentCallbacks by rememberUpdatedState(callbacks)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val packageName = context.packageName

    return this.dragAndDropSource(
        transferData = { _ ->
            currentOnDragStart()
            val targetFile = currentFile
            val activeCallbacks = currentCallbacks
            val mimeType = PathUtils.getMimeType(targetFile.extension)
            val token = RemoteDragFileRegistry.register(
                RemoteDragOutEntry(
                    file = targetFile,
                    mimeType = mimeType,
                    downloadForDragOut = { activeCallbacks.onDownloadForDragOut(targetFile) }
                )
            )
            val contentUri = Uri.Builder()
                .scheme("content")
                .authority("$packageName.dragprovider")
                .appendPath("file")
                .appendPath(token)
                .appendPath(targetFile.name)
                .build()

            val clipData = ClipData(
                ClipDescription(targetFile.name, arrayOf(mimeType)),
                ClipData.Item(contentUri)
            )
            DragAndDropTransferData(
                clipData = clipData,
                localState = INTERNAL_REMOTE_DRAG_MARKER,
                flags = View.DRAG_FLAG_GLOBAL or View.DRAG_FLAG_GLOBAL_URI_READ
            )
        }
    )
}
