package com.hz_apps.foldershare.feature.explorer.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.hz_apps.foldershare.core.explorer.model.FileSortOption
import com.hz_apps.foldershare.core.explorer.model.SortDirection
import com.hz_apps.foldershare.core.explorer.model.SortField
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

@Composable
fun ExplorerStatusBar(
    folderCount: Int,
    fileCount: Int,
    totalFileBytes: Long,
    isFiltered: Boolean,
    unfilteredCount: Int,
    sortOption: FileSortOption,
    modifier: Modifier = Modifier,
    onRenderFolderMenu: (@Composable (expanded: Boolean, onDismiss: () -> Unit, offset: DpOffset) -> Unit)? = null
) {
    val density = LocalDensity.current
    var showContextMenu by remember { mutableStateOf(false) }
    var contextMenuOffset by remember { mutableStateOf(DpOffset.Zero) }

    val summaryText = remember(folderCount, fileCount, totalFileBytes, isFiltered, unfilteredCount) {
        if (isFiltered) {
            "Showing ${folderCount + fileCount} of $unfilteredCount items"
        } else {
            buildItemSummary(folderCount, fileCount, totalFileBytes)
        }
    }

    val sortFieldLabel = when (sortOption.field) {
        SortField.NAME -> "Name"
        SortField.SIZE -> "Size"
        SortField.DATE -> "Modified"
        SortField.TYPE -> "Type"
    }
    val sortArrow = if (sortOption.direction == SortDirection.ASCENDING) "↑" else "↓"

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onRenderFolderMenu != null) {
                    Modifier.pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                    val change = event.changes.firstOrNull()
                                    if (change != null && !change.isConsumed) {
                                        change.consume()
                                        val xDp = with(density) { change.position.x.toDp() }
                                        val yDp = with(density) { change.position.y.toDp() }
                                        contextMenuOffset = DpOffset(xDp, yDp)
                                        showContextMenu = true
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 1200.dp)
                            .fillMaxWidth()
                            .align(Alignment.Center)
                            .padding(horizontal = 16.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = summaryText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sort: $sortFieldLabel $sortArrow",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (sortOption.showHiddenFiles) {
                                Text(
                                    text = "• Hidden: On",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (onRenderFolderMenu != null) {
                Box(
                    modifier = Modifier
                        .offset(x = contextMenuOffset.x, y = contextMenuOffset.y)
                        .size(0.dp)
                ) {
                    onRenderFolderMenu(
                        showContextMenu,
                        { showContextMenu = false },
                        DpOffset.Zero
                    )
                }
            }
        }
    }
}

private fun buildItemSummary(
    folderCount: Int,
    fileCount: Int,
    totalFileBytes: Long
): String {
    if (folderCount == 0 && fileCount == 0) return "Empty folder"

    val parts = mutableListOf<String>()
    if (folderCount > 0) {
        parts.add(if (folderCount == 1) "1 folder" else "$folderCount folders")
    }
    if (fileCount > 0) {
        val fileLabel = if (fileCount == 1) "1 file" else "$fileCount files"
        parts.add("$fileLabel (${formatByteCount(totalFileBytes)})")
    }
    return parts.joinToString(", ")
}

private fun formatByteCount(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt()
    val coercedGroup = digitGroups.coerceIn(0, units.lastIndex)
    val value = bytes / 1024.0.pow(coercedGroup.toDouble())
    return if (coercedGroup == 0) "$bytes B" else "${(value * 10).roundToInt() / 10.0} ${units[coercedGroup]}"
}
