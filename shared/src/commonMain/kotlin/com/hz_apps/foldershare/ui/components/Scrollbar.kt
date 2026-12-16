package com.hz_apps.foldershare.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Multiplatform abstraction for scrollbar adapter.
 */
expect interface ScrollbarAdapter

@Composable
expect fun rememberScrollbarAdapter(scrollState: ScrollState): ScrollbarAdapter

@Composable
expect fun rememberScrollbarAdapter(scrollState: LazyListState): ScrollbarAdapter

@Composable
expect fun rememberScrollbarAdapter(scrollState: LazyGridState): ScrollbarAdapter

/**
 * Multiplatform abstraction for scrollbar visual styling.
 */
expect class ScrollbarStyle

expect fun defaultScrollbarStyle(
    minimalHeight: Dp = 16.dp,
    thickness: Dp = 8.dp,
    shape: Shape = RoundedCornerShape(4.dp),
    hoverDurationMillis: Int = 300,
    unhoverColor: Color = Color.Black.copy(alpha = 0.12f),
    hoverColor: Color = Color.Black.copy(alpha = 0.50f)
): ScrollbarStyle

/**
 * Default scrollbar style adhering to Material 3 dynamic color theme tokens.
 */
@Composable
fun defaultMaterialScrollbarStyle(
    thickness: Dp = 8.dp,
    shape: Shape = RoundedCornerShape(4.dp),
    minimalHeight: Dp = 16.dp,
    hoverDurationMillis: Int = 300,
    unhoverColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
    hoverColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
): ScrollbarStyle = defaultScrollbarStyle(
    minimalHeight = minimalHeight,
    thickness = thickness,
    shape = shape,
    hoverDurationMillis = hoverDurationMillis,
    unhoverColor = unhoverColor,
    hoverColor = hoverColor
)

/**
 * Multiplatform Vertical Scrollbar component.
 */
@Composable
expect fun VerticalScrollbar(
    adapter: ScrollbarAdapter,
    modifier: Modifier = Modifier,
    reverseLayout: Boolean = false,
    style: ScrollbarStyle = defaultMaterialScrollbarStyle(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
)

/**
 * Multiplatform Horizontal Scrollbar component.
 */
@Composable
expect fun HorizontalScrollbar(
    adapter: ScrollbarAdapter,
    modifier: Modifier = Modifier,
    reverseLayout: Boolean = false,
    style: ScrollbarStyle = defaultMaterialScrollbarStyle(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
)

/**
 * Reusable scrollable column with an integrated VerticalScrollbar for dialogs and bounded containers.
 */
@Composable
fun ScrollableColumn(
    modifier: Modifier = Modifier,
    state: ScrollState = rememberScrollState(),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    scrollbarPaddingEnd: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .verticalScroll(state)
                .padding(end = if (state.maxValue > 0) 8.dp else 0.dp),
            verticalArrangement = verticalArrangement,
            horizontalAlignment = horizontalAlignment,
            content = content
        )
        if (state.maxValue > 0) {
            VerticalScrollbar(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .matchParentSize()
                    .padding(end = scrollbarPaddingEnd),
                adapter = rememberScrollbarAdapter(state)
            )
        }
    }
}

/**
 * A focusable vertical scrollbar that renders on all platforms (including Android/TV and Desktop),
 * supporting D-Pad/keyboard scrolling when focused as well as pointer/touch drag and tap.
 */
@Composable
fun FocusableVerticalScrollbar(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val maxScroll = scrollState.maxValue
    if (maxScroll <= 0) return

    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    var trackHeightPx by remember { mutableStateOf(0f) }

    val trackWidth by animateDpAsState(
        targetValue = if (isFocused || isHovered) 12.dp else 10.dp,
        animationSpec = tween(durationMillis = 150)
    )
    val trackColor by animateColorAsState(
        targetValue = when {
            isFocused -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            isHovered -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.20f)
            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f)
        },
        animationSpec = tween(durationMillis = 150)
    )
    val thumbColor by animateColorAsState(
        targetValue = when {
            isFocused -> MaterialTheme.colorScheme.primary
            isHovered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        },
        animationSpec = tween(durationMillis = 150)
    )

    val trackShape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .width(16.dp)
            .semantics {
                contentDescription = "Scrollbar"
                role = Role.Button
            }
            .hoverable(interactionSource = interactionSource)
            .focusable(interactionSource = interactionSource)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || scrollState.maxValue <= 0) {
                    return@onPreviewKeyEvent false
                }
                val step = (scrollState.viewportSize * 0.35f).roundToInt().coerceAtLeast(120)
                val pageStep = (scrollState.viewportSize * 0.85f).roundToInt().coerceAtLeast(240)
                when (event.key) {
                    Key.DirectionDown -> {
                        if (scrollState.canScrollForward) {
                            val target = (scrollState.value + step).coerceAtMost(scrollState.maxValue)
                            coroutineScope.launch {
                                scrollState.animateScrollTo(target, tween(durationMillis = 150))
                            }
                            true
                        } else {
                            false
                        }
                    }
                    Key.DirectionUp -> {
                        if (scrollState.canScrollBackward) {
                            val target = (scrollState.value - step).coerceAtLeast(0)
                            coroutineScope.launch {
                                scrollState.animateScrollTo(target, tween(durationMillis = 150))
                            }
                            true
                        } else {
                            false
                        }
                    }
                    Key.PageDown -> {
                        if (scrollState.canScrollForward) {
                            val target = (scrollState.value + pageStep).coerceAtMost(scrollState.maxValue)
                            coroutineScope.launch {
                                scrollState.animateScrollTo(target, tween(durationMillis = 180))
                            }
                            true
                        } else {
                            false
                        }
                    }
                    Key.PageUp -> {
                        if (scrollState.canScrollBackward) {
                            val target = (scrollState.value - pageStep).coerceAtLeast(0)
                            coroutineScope.launch {
                                scrollState.animateScrollTo(target, tween(durationMillis = 180))
                            }
                            true
                        } else {
                            false
                        }
                    }
                    else -> false
                }
            },
        contentAlignment = Alignment.CenterEnd
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(trackWidth)
                .clip(trackShape)
                .background(trackColor)
                .then(
                    if (isFocused) {
                        Modifier.border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = trackShape
                        )
                    } else {
                        Modifier
                    }
                )
                .onSizeChanged { size ->
                    trackHeightPx = size.height.toFloat()
                }
                .pointerInput(scrollState, trackHeightPx) {
                    detectTapGestures { offset ->
                        if (trackHeightPx > 0f && scrollState.maxValue > 0) {
                            val fraction = (offset.y / trackHeightPx).coerceIn(0f, 1f)
                            val target = (fraction * scrollState.maxValue).roundToInt()
                            coroutineScope.launch {
                                scrollState.animateScrollTo(target)
                            }
                        }
                    }
                }
                .pointerInput(scrollState, trackHeightPx) {
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        if (trackHeightPx > 0f && scrollState.maxValue > 0) {
                            val totalContentSize = (scrollState.viewportSize + scrollState.maxValue).toFloat()
                            val scrollDelta = (dragAmount / trackHeightPx) * totalContentSize
                            coroutineScope.launch {
                                scrollState.scrollBy(scrollDelta)
                            }
                        }
                    }
                }
        ) {
            if (trackHeightPx > 0f) {
                val viewportSize = scrollState.viewportSize
                val totalContentSize = (viewportSize + maxScroll).toFloat().coerceAtLeast(1f)
                val minThumbPx = with(density) { 28.dp.toPx() }.coerceAtMost(trackHeightPx * 0.5f)
                val rawThumbHeight = (viewportSize.toFloat() / totalContentSize) * trackHeightPx
                val thumbHeightPx = rawThumbHeight.coerceIn(minThumbPx, trackHeightPx)
                val scrollableTrackPx = (trackHeightPx - thumbHeightPx).coerceAtLeast(0f)
                val scrollFraction = (scrollState.value.toFloat() / maxScroll.toFloat()).coerceIn(0f, 1f)
                val thumbOffsetPx = scrollFraction * scrollableTrackPx
                val thumbHeightDp = with(density) { thumbHeightPx.toDp() }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(0, thumbOffsetPx.roundToInt()) }
                        .height(thumbHeightDp)
                        .padding(horizontal = if (isFocused) 2.dp else 1.dp)
                        .clip(trackShape)
                        .background(thumbColor)
                )
            }
        }
    }
}
