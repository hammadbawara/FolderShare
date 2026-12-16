package com.hz_apps.foldershare.core.transfer

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.hz_apps.foldershare.core.explorer.model.LocalFileSource
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream

private class AndroidSharedUriFileSource(
    private val context: Context,
    private val uri: Uri,
    override val name: String,
    override val size: Long
) : LocalFileSource {
    override fun openStream(): InputStream {
        if (uri.scheme == "file" && uri.path != null) {
            return FileInputStream(File(uri.path!!))
        }
        return context.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open shared file URI: $uri")
    }
}

fun extractSharedFiles(context: Context, intent: Intent?): List<LocalFileSource> {
    if (intent == null) return emptyList()
    val action = intent.action ?: return emptyList()
    if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) {
        return emptyList()
    }

    val appContext = context.applicationContext
    val uris = mutableListOf<Uri>()

    when (action) {
        Intent.ACTION_SEND -> {
            val streamUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            if (streamUri != null) {
                uris.add(streamUri)
            } else {
                intent.clipData?.let { clipData ->
                    for (i in 0 until clipData.itemCount) {
                        clipData.getItemAt(i).uri?.let { uris.add(it) }
                    }
                }
            }
        }

        Intent.ACTION_SEND_MULTIPLE -> {
            val streamUris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
            }
            if (!streamUris.isNullOrEmpty()) {
                uris.addAll(streamUris)
            } else {
                intent.clipData?.let { clipData ->
                    for (i in 0 until clipData.itemCount) {
                        clipData.getItemAt(i).uri?.let { uris.add(it) }
                    }
                }
            }
        }
    }

    val distinctUris = uris.distinct()
    if (distinctUris.isEmpty()) return emptyList()

    return distinctUris.map { uri ->
        val (displayName, fileSize) = resolveUriMetadata(appContext, uri)
        AndroidSharedUriFileSource(
            context = appContext,
            uri = uri,
            name = displayName,
            size = fileSize
        )
    }
}

private fun resolveUriMetadata(context: Context, uri: Uri): Pair<String, Long> {
    if (uri.scheme == "file" && uri.path != null) {
        val file = File(uri.path!!)
        val name = file.name.takeIf { it.isNotBlank() } ?: "shared_file"
        val size = if (file.exists()) file.length() else 0L
        return name to size
    }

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
    } catch (_: Exception) {
    }

    val resolvedName = displayName?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        ?: "shared_file"
    return resolvedName to size
}
