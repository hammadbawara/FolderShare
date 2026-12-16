package com.hz_apps.foldershare.feature.explorer

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.FileNotFoundException

/**
 * Read-only ContentProvider that streams/downloads remote WebDAV files on-demand
 * when a user drags a file out of Folder Share into another Android app.
 */
class RemoteFileDragProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun getType(uri: Uri): String? {
        val entry = resolveEntry(uri) ?: return null
        return entry.mimeType
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        val entry = resolveEntry(uri) ?: return null
        val columns = projection?.takeIf { it.isNotEmpty() }
            ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)

        val cursor = MatrixCursor(columns, 1)
        val row = arrayOfNulls<Any>(columns.size)
        for (i in columns.indices) {
            row[i] = when (columns[i]) {
                OpenableColumns.DISPLAY_NAME -> entry.file.name
                OpenableColumns.SIZE -> entry.file.size
                else -> null
            }
        }
        cursor.addRow(row)
        return cursor
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode.contains('w', ignoreCase = true)) {
            throw SecurityException("RemoteFileDragProvider is read-only")
        }
        val entry = resolveEntry(uri)
            ?: throw FileNotFoundException("Unknown or expired drag file URI: $uri")

        val localFile = try {
            entry.getOrDownloadFileBlocking()
        } catch (e: Exception) {
            throw FileNotFoundException("Failed to prepare dragged file '${entry.file.name}': ${e.message}").apply {
                initCause(e)
            }
        }
        return ParcelFileDescriptor.open(localFile, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        throw UnsupportedOperationException("RemoteFileDragProvider is read-only")
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
        throw UnsupportedOperationException("RemoteFileDragProvider is read-only")
    }

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int {
        throw UnsupportedOperationException("RemoteFileDragProvider is read-only")
    }

    private fun resolveEntry(uri: Uri): RemoteDragOutEntry? {
        val segments = uri.pathSegments
        if (segments.size < 2 || segments[0] != "file") return null
        val token = segments[1]
        return RemoteDragFileRegistry.get(token)
    }
}
