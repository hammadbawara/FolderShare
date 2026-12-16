package com.hz_apps.foldershare.feature.explorer.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.hz_apps.foldershare.core.explorer.model.FileSortOption
import com.hz_apps.foldershare.core.explorer.model.SortDirection
import com.hz_apps.foldershare.core.explorer.model.SortField
import com.hz_apps.foldershare.ui.components.AppFocusDefaults

@Composable
fun ExplorerColumnHeader(
    sortOption: FileSortOption,
    onToggleSort: (SortField) -> Unit,
    modifier: Modifier = Modifier,
    onRenderFolderMenu: (@Composable (expanded: Boolean, onDismiss: () -> Unit, offset: DpOffset) -> Unit)? = null
) {
    val density = LocalDensity.current
    var showContextMenu by remember { mutableStateOf(false) }
    var contextMenuOffset by remember { mutableStateOf(DpOffset.Zero) }

    Box(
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
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    SortableColumnHeader(
                        label = "NAME",
                        isActive = sortOption.field == SortField.NAME,
                        direction = sortOption.direction,
                        onClick = { onToggleSort(SortField.NAME) },
                        horizontalArrangement = Arrangement.Start
                    )
                }

                SortableColumnHeader(
                    label = "MODIFIED",
                    isActive = sortOption.field == SortField.DATE,
                    direction = sortOption.direction,
                    isMuted = true,
                    onClick = { onToggleSort(SortField.DATE) },
                    modifier = Modifier.width(132.dp),
                    horizontalArrangement = Arrangement.Start
                )

                SortableColumnHeader(
                    label = "SIZE",
                    isActive = sortOption.field == SortField.SIZE,
                    direction = sortOption.direction,
                    isMuted = true,
                    onClick = { onToggleSort(SortField.SIZE) },
                    modifier = Modifier.width(72.dp),
                    horizontalArrangement = Arrangement.End
                )

                Spacer(modifier = Modifier.width(40.dp))
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )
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

@Composable
private fun SortableColumnHeader(
    label: String,
    isActive: Boolean,
    direction: SortDirection,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isMuted: Boolean = false,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val contentColor = when {
        isActive -> MaterialTheme.colorScheme.primary
        isFocused || isHovered -> MaterialTheme.colorScheme.onSurface
        isMuted -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val containerColor = AppFocusDefaults.containerColor(
        isFocused = isFocused,
        isHovered = isHovered,
        restingColor = Color.Transparent
    )
    val focusBorder = AppFocusDefaults.border(
        isFocused = isFocused,
        isHovered = isHovered,
        restingBorder = null
    )

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = containerColor,
        border = focusBorder,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .hoverable(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = horizontalArrangement,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = contentColor
            )

            if (isActive) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (direction == SortDirection.ASCENDING) {
                        Icons.Default.ArrowUpward
                    } else {
                        Icons.Default.ArrowDownward
                    },
                    contentDescription = if (direction == SortDirection.ASCENDING) "Ascending" else "Descending",
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
