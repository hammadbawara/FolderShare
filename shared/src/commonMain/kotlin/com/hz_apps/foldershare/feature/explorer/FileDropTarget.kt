package com.hz_apps.foldershare.feature.explorer

import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import com.hz_apps.foldershare.core.explorer.model.LocalFileSource

data class FileDropResult(
    val files: List<LocalFileSource> = emptyList(),
    val skippedDirectoriesCount: Int = 0
)

expect fun DragAndDropEvent.hasFilePayload(): Boolean

@Composable
expect fun rememberPlatformFileDropExtractor(): (DragAndDropEvent) -> FileDropResult

@Composable
fun Modifier.fileDropTarget(
    enabled: Boolean,
    onDragStateChanged: (isDraggingOver: Boolean) -> Unit,
    onFilesDropped: (FileDropResult) -> Unit
): Modifier {
    val currentEnabled by rememberUpdatedState(enabled)
    val currentOnDragStateChanged by rememberUpdatedState(onDragStateChanged)
    val currentOnFilesDropped by rememberUpdatedState(onFilesDropped)
    val extractFiles = rememberPlatformFileDropExtractor()
    val currentExtractFiles by rememberUpdatedState(extractFiles)

    val dropTarget = remember {
        object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) {
                if (currentEnabled) {
                    currentOnDragStateChanged(true)
                }
            }

            override fun onExited(event: DragAndDropEvent) {
                currentOnDragStateChanged(false)
            }

            override fun onEnded(event: DragAndDropEvent) {
                currentOnDragStateChanged(false)
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                currentOnDragStateChanged(false)
                if (!currentEnabled) return false
                val result = currentExtractFiles(event)
                if (result.files.isEmpty() && result.skippedDirectoriesCount == 0) {
                    return false
                }
                currentOnFilesDropped(result)
                return true
            }
        }
    }

    return this.dragAndDropTarget(
        shouldStartDragAndDrop = { event ->
            currentEnabled && event.hasFilePayload()
        },
        target = dropTarget
    )
}
