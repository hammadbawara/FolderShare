package com.hz_apps.foldershare.feature.explorer

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.platform.LocalContext
import com.hz_apps.foldershare.core.explorer.model.LocalFileSource
import java.io.IOException
import java.io.InputStream

private class AndroidDroppedUriFileSource(
    private val context: Context,
    private val uri: Uri,
    override val name: String,
    override val size: Long
) : LocalFileSource {
    override fun openStream(): InputStream {
        return context.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open dropped file URI: $uri")
    }
}

actual fun DragAndDropEvent.hasFilePayload(): Boolean {
    val androidEvent = toAndroidDragEvent()
    if (androidEvent.localState === INTERNAL_REMOTE_DRAG_MARKER) {
        return false
    }
    return androidEvent.clipDescription != null
}

@Composable
actual fun rememberPlatformFileDropExtractor(): (DragAndDropEvent) -> FileDropResult {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val appContext = remember(context) { context.applicationContext }

    return remember(activity, appContext) {
        { event ->
            val androidEvent = event.toAndroidDragEvent()
            val clipData = androidEvent.clipData
            if (clipData == null || clipData.itemCount == 0) {
                FileDropResult()
            } else {
                val internalAuthority = "${appContext.packageName}.dragprovider"
                val uris = buildList {
                    for (i in 0 until clipData.itemCount) {
                        val uri = clipData.getItemAt(i).uri
                        if (uri != null && uri.authority != internalAuthority) add(uri)
                    }
                }
                if (uris.isEmpty()) {
                    FileDropResult()
                } else {
                    // Request temporary read access to URIs dragged from other apps.
                    try {
                        activity?.requestDragAndDropPermissions(androidEvent)
                    } catch (_: Exception) {}

                    val sources = uris.map { uri ->
                        val (displayName, fileSize) = queryUriMetadata(appContext, uri)
                        AndroidDroppedUriFileSource(
                            context = appContext,
                            uri = uri,
                            name = displayName,
                            size = fileSize
                        )
                    }
                    FileDropResult(files = sources)
                }
            }
        }
    }
}

private fun queryUriMetadata(context: Context, uri: Uri): Pair<String, Long> {
    var displayName: String? = null
    var size = 0L
    try {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1 && !cursor.isNull(nameIndex)) {
                    displayName = cursor.getString(nameIndex)
                }
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex != -1 && !cursor.isNull(sizeIndex)) {
                    size = cursor.getLong(sizeIndex)
                }
            }
        }
    } catch (_: Exception) {}
    val resolvedName = displayName?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        ?: "dropped_file"
    return resolvedName to size
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
