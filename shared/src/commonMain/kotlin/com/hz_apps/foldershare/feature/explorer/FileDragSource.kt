package com.hz_apps.foldershare.feature.explorer

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.hz_apps.foldershare.core.explorer.model.RemoteFile
import okio.Path

data class FileDragOutCallbacks(
    val onDownloadForDragOut: suspend (RemoteFile) -> Result<Path>,
    val onGetDownloadUrl: suspend (RemoteFile) -> String
)

@Composable
expect fun Modifier.fileDragSource(
    file: RemoteFile,
    enabled: Boolean,
    callbacks: FileDragOutCallbacks,
    onDragStart: () -> Unit = {}
): Modifier
