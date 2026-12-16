package com.hz_apps.foldershare.feature.explorer

import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropTransferAction
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.draganddrop.DragAndDropTransferable
import com.hz_apps.foldershare.core.explorer.model.RemoteFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okio.Path
import java.awt.EventQueue
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

internal val DRAG_OUT_URI_LIST_FLAVOR: DataFlavor? = runCatching {
    DataFlavor("text/uri-list;class=java.lang.String")
}.getOrNull()

internal val INTERNAL_DRAG_OUT_FLAVOR: DataFlavor? = runCatching {
    DataFlavor("application/x-foldershare-internal-drag;class=java.lang.String")
}.getOrNull()

internal object InternalDragOutTracker {
    private val activeDrags = AtomicInteger(0)

    val isDraggingOut: Boolean
        get() = activeDrags.get() > 0

    fun onDragStarted() {
        activeDrags.incrementAndGet()
    }

    fun onDragEnded() {
        activeDrags.updateAndGet { current -> (current - 1).coerceAtLeast(0) }
    }
}

private fun isLinuxDesktop(): Boolean =
    System.getProperty("os.name", "").lowercase().contains("linux")

internal class RemoteFileTransferable(
    private val file: RemoteFile,
    private val downloadForDragOut: suspend () -> Result<Path>,
    private val getDownloadUrl: suspend () -> String,
    private val useHttpUriListOnly: Boolean = isLinuxDesktop()
) : Transferable {

    private val downloadLock = Any()
    private var cachedFile: File? = null
    private var cachedDragUrl: String? = null

    private val supportedFlavors: Array<DataFlavor> = buildList {
        INTERNAL_DRAG_OUT_FLAVOR?.let { add(it) }
        if (!useHttpUriListOnly) {
            add(DataFlavor.javaFileListFlavor)
        }
        DRAG_OUT_URI_LIST_FLAVOR?.let { add(it) }
        add(DataFlavor.stringFlavor)
    }.toTypedArray()

    override fun getTransferDataFlavors(): Array<DataFlavor> = supportedFlavors.copyOf()

    override fun isDataFlavorSupported(flavor: DataFlavor?): Boolean {
        if (flavor == null) return false
        return supportedFlavors.any { it.equals(flavor) }
    }

    override fun getTransferData(flavor: DataFlavor?): Any {
        if (flavor == null) throw UnsupportedFlavorException(null)
        return when {
            INTERNAL_DRAG_OUT_FLAVOR != null && flavor.equals(INTERNAL_DRAG_OUT_FLAVOR) -> {
                file.path
            }
            flavor.equals(DataFlavor.javaFileListFlavor) -> {
                if (useHttpUriListOnly) throw UnsupportedFlavorException(flavor)
                listOf(getOrDownloadLocalFile())
            }
            DRAG_OUT_URI_LIST_FLAVOR != null && flavor.equals(DRAG_OUT_URI_LIST_FLAVOR) -> {
                if (useHttpUriListOnly) {
                    val url = getOrResolveDragUrl()
                    if (url.isBlank()) throw IOException("Unable to resolve drag URL for '${file.name}'")
                    "$url\r\n"
                } else {
                    "${getOrDownloadLocalFile().toURI()}\r\n"
                }
            }
            flavor.equals(DataFlavor.stringFlavor) -> {
                val existingPath = synchronized(downloadLock) {
                    cachedFile?.takeIf { it.exists() && it.isFile }?.absolutePath
                }
                existingPath ?: getOrResolveDragUrl().ifBlank { file.name }
            }
            else -> throw UnsupportedFlavorException(flavor)
        }
    }

    private fun getOrResolveDragUrl(): String {
        synchronized(downloadLock) {
            cachedDragUrl?.let { return it }
            val url = runBlocking(Dispatchers.IO) {
                runCatching { getDownloadUrl() }.getOrDefault("")
            }
            if (url.isNotBlank()) {
                cachedDragUrl = url
            }
            return url
        }
    }

    private fun getOrDownloadLocalFile(): File {
        synchronized(downloadLock) {
            cachedFile?.takeIf { it.exists() && it.isFile }?.let { return it }

            val downloadResult = awaitDownloadWithoutFreezingEdt()
            val downloadedPath = downloadResult.getOrElse { error ->
                throw IOException("Failed to download '${file.name}' for drag-and-drop", error)
            }

            val localFile = File(downloadedPath.toString())
            if (!localFile.exists() || !localFile.isFile) {
                throw IOException("Downloaded drag-out file does not exist: $localFile")
            }
            cachedFile = localFile
            return localFile
        }
    }

    private fun awaitDownloadWithoutFreezingEdt(): Result<Path> {
        if (!EventQueue.isDispatchThread()) {
            return runBlocking(Dispatchers.IO) { downloadForDragOut() }
        }

        // Pump a nested AWT SecondaryLoop while downloading on Dispatchers.IO so Compose
        // Desktop keeps rendering the FileTransferProgressDialog and handling Cancel/Retry.
        val secondaryLoop = Toolkit.getDefaultToolkit().systemEventQueue.createSecondaryLoop()
        val resultRef = AtomicReference<Result<Path>?>(null)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                resultRef.set(downloadForDragOut())
            } catch (t: Throwable) {
                resultRef.set(Result.failure(t))
            } finally {
                secondaryLoop.exit()
            }
        }

        secondaryLoop.enter()
        return resultRef.get() ?: Result.failure(IOException("Drag-out download did not produce a result"))
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun Modifier.fileDragSource(
    file: RemoteFile,
    enabled: Boolean,
    callbacks: FileDragOutCallbacks,
    onDragStart: () -> Unit
): Modifier {
    if (!enabled || file.isDirectory) return this

    val currentFile by rememberUpdatedState(file)
    val currentCallbacks by rememberUpdatedState(callbacks)
    val currentOnDragStart by rememberUpdatedState(onDragStart)

    return this.dragAndDropSource(
        transferData = { _ ->
            currentOnDragStart()
            val targetFile = currentFile
            val activeCallbacks = currentCallbacks
            InternalDragOutTracker.onDragStarted()
            DragAndDropTransferData(
                transferable = DragAndDropTransferable(
                    RemoteFileTransferable(
                        file = targetFile,
                        downloadForDragOut = { activeCallbacks.onDownloadForDragOut(targetFile) },
                        getDownloadUrl = { activeCallbacks.onGetDownloadUrl(targetFile) }
                    )
                ),
                supportedActions = listOf(DragAndDropTransferAction.Copy),
                onTransferCompleted = {
                    InternalDragOutTracker.onDragEnded()
                }
            )
        }
    )
}
