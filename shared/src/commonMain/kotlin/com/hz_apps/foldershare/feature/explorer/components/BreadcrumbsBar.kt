package com.hz_apps.foldershare.feature.explorer.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.hz_apps.foldershare.feature.explorer.PathSegment
import com.hz_apps.foldershare.ui.components.AppFocusDefaults
import com.hz_apps.foldershare.ui.components.HorizontalScrollbar
import com.hz_apps.foldershare.ui.components.rememberScrollbarAdapter

@Composable
fun BreadcrumbsBar(
    pathSegments: List<PathSegment>,
    onSegmentClick: (PathSegment) -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp,
    onRenderFolderMenu: (@Composable (expanded: Boolean, onDismiss: () -> Unit, offset: DpOffset) -> Unit)? = null
) {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    var showBarContextMenu by remember { mutableStateOf(false) }
    var barContextMenuOffset by remember { mutableStateOf(DpOffset.Zero) }
    var showActiveSegmentMenu by remember { mutableStateOf(false) }

    LaunchedEffect(pathSegments.size) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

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
                                        barContextMenuOffset = DpOffset(xDp, yDp)
                                        showBarContextMenu = true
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = horizontalPadding, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            pathSegments.forEachIndexed { index, segment ->
                val isFirst = index == 0
                val isLast = index == pathSegments.lastIndex
                val segmentInteractionSource = remember(segment.fullPath) { MutableInteractionSource() }
                val isSegmentHovered by segmentInteractionSource.collectIsHoveredAsState()
                val isSegmentFocused by segmentInteractionSource.collectIsFocusedAsState()
                val contentColor = when {
                    isLast || isSegmentHovered || isSegmentFocused -> MaterialTheme.colorScheme.onSurface
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val containerColor = AppFocusDefaults.containerColor(
                    isFocused = isSegmentFocused,
                    isHovered = isSegmentHovered,
                    restingColor = Color.Transparent
                )
                val focusBorder = AppFocusDefaults.border(
                    isFocused = isSegmentFocused,
                    isHovered = isSegmentHovered,
                    restingBorder = null
                )

                Box {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = containerColor,
                        border = focusBorder,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .hoverable(segmentInteractionSource)
                            .then(
                                if (isLast && onRenderFolderMenu != null) {
                                    Modifier
                                        .clickable(
                                            interactionSource = segmentInteractionSource,
                                            indication = null
                                        ) { showActiveSegmentMenu = true }
                                        .pointerInput(Unit) {
                                            awaitPointerEventScope {
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                                        val change = event.changes.firstOrNull()
                                                        if (change != null && !change.isConsumed) {
                                                            change.consume()
                                                            showActiveSegmentMenu = true
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                } else {
                                    Modifier.clickable(
                                        enabled = !isLast,
                                        interactionSource = segmentInteractionSource,
                                        indication = null
                                    ) { onSegmentClick(segment) }
                                }
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            if (isFirst) {
                                Icon(
                                    imageVector = Icons.Default.Home,
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }

                            Text(
                                text = segment.name,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isLast) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = contentColor
                            )

                            if (isLast && onRenderFolderMenu != null) {
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Folder actions",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    if (isLast && onRenderFolderMenu != null) {
                        onRenderFolderMenu(
                            showActiveSegmentMenu,
                            { showActiveSegmentMenu = false },
                            DpOffset.Zero
                        )
                    }
                }

                if (!isLast) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (onRenderFolderMenu != null) {
            Box(
                modifier = Modifier
                    .offset(x = barContextMenuOffset.x, y = barContextMenuOffset.y)
                    .size(0.dp)
            ) {
                onRenderFolderMenu(
                    showBarContextMenu,
                    { showBarContextMenu = false },
                    DpOffset.Zero
                )
            }
        }

        HorizontalScrollbar(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(),
            adapter = rememberScrollbarAdapter(scrollState)
        )
    }
}
