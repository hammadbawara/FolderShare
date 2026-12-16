package com.hz_apps.foldershare.core.transfer

import com.hz_apps.foldershare.core.explorer.model.LocalFileSource
import com.hz_apps.foldershare.core.util.generateUuid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class IncomingShareSession(
    val id: String = generateUuid(),
    val files: List<LocalFileSource>
) {
    val fileCount: Int get() = files.size
    val totalBytes: Long get() = files.sumOf { it.size.coerceAtLeast(0L) }
    val primaryFileName: String get() = files.firstOrNull()?.name.orEmpty()
    val summaryLabel: String
        get() = when (files.size) {
            0 -> ""
            1 -> primaryFileName
            else -> "${files.size} files"
        }
}

class IncomingShareManager {
    private val _pendingShare = MutableStateFlow<IncomingShareSession?>(null)
    val pendingShare: StateFlow<IncomingShareSession?> = _pendingShare.asStateFlow()

    fun setPendingShare(files: List<LocalFileSource>) {
        if (files.isEmpty()) return
        _pendingShare.value = IncomingShareSession(files = files)
    }

    fun clearPendingShare() {
        _pendingShare.value = null
    }
}
