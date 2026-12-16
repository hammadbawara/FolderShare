package com.hz_apps.foldershare.feature.explorer.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hz_apps.foldershare.core.explorer.model.FileItemSize
import com.hz_apps.foldershare.core.explorer.model.RemoteFile
import com.hz_apps.foldershare.feature.explorer.FileDragOutCallbacks
import com.hz_apps.foldershare.feature.explorer.fileDragSource
import com.hz_apps.foldershare.ui.components.AppFocusDefaults

@Composable
fun RemoteFileItemRow(
    file: RemoteFile,
    onOpen: () -> Unit,
    onSaveToDevice: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onProperties: () -> Unit,
    modifier: Modifier = Modifier,
    isFirstItem: Boolean = false,
    isLastItem: Boolean = false,
    isWriteAllowed: Boolean = true,
    isWideLayout: Boolean = false,
    itemSize: FileItemSize = FileItemSize.MEDIUM,
    focusRequester: FocusRequester = remember { FocusRequester() },
    onFocused: (() -> Unit)? = null,
    dragOutCallbacks: FileDragOutCallbacks? = null,
) {
    val icon = getFileIcon(file)
    val iconTint = getFileIconTint(file)
    var showRowContextMenu by remember { mutableStateOf(false) }
    var showButtonMenu by remember { mutableStateOf(false) }
    var contextMenuOffset by remember { mutableStateOf(DpOffset.Zero) }
    var isRowFocused by remember { mutableStateOf(false) }
    var isMenuFocused by remember { mutableStateOf(false) }

    val rowInteractionSource = remember { MutableInteractionSource() }
    val menuInteractionSource = remember { MutableInteractionSource() }
    val isRowHovered by rowInteractionSource.collectIsHoveredAsState()
    val isMenuHovered by menuInteractionSource.collectIsHoveredAsState()
    val menuButtonFocusRequester = remember { FocusRequester() }

    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val currentOnOpen by rememberUpdatedState(onOpen)
    val currentOnFocused by rememberUpdatedState(onFocused)
    val currentOnRowContextMenu by rememberUpdatedState { offset: DpOffset ->
        contextMenuOffset = offset
        showRowContextMenu = true
    }

    val containerColor by animateColorAsState(
        targetValue = AppFocusDefaults.containerColor(
            isFocused = isRowFocused,
            isHovered = isRowHovered,
            restingColor = Color.Transparent
        ),
        label = "RemoteFileRowBg"
    )
    val focusBorder = AppFocusDefaults.border(
        isFocused = isRowFocused,
        isHovered = isRowHovered,
        restingBorder = null
    )

    val menuContainerColor by animateColorAsState(
        targetValue = AppFocusDefaults.containerColor(
            isFocused = isMenuFocused,
            isHovered = isMenuHovered,
            restingColor = Color.Transparent
        ),
        label = "RemoteFileMenuBg"
    )
    val menuBorder = AppFocusDefaults.border(
        isFocused = isMenuFocused,
        isHovered = isMenuHovered,
        restingBorder = null
    )

    val dragModifier = if (!file.isDirectory && dragOutCallbacks != null) {
        Modifier.fileDragSource(
            file = file,
            enabled = true,
            callbacks = dragOutCallbacks,
            onDragStart = {
                try {
                    focusRequester.requestFocus()
                } catch (_: Exception) {
                }
            }
        )
    } else {
        Modifier
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            color = containerColor,
            shape = MaterialTheme.shapes.medium,
            border = focusBorder,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isWideLayout) 16.dp else 12.dp, vertical = 2.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Main focusable/clickable/draggable file area
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester)
                            .focusProperties {
                                right = menuButtonFocusRequester
                            }
                            .onFocusChanged { state ->
                                isRowFocused = state.isFocused
                                if (state.isFocused) {
                                    currentOnFocused?.invoke()
                                }
                            }
                            .focusable(interactionSource = rowInteractionSource)
                            .hoverable(rowInteractionSource)
                            .onKeyEvent { event ->
                                if (event.type == KeyEventType.KeyDown) {
                                    when (event.key) {
                                        Key.DirectionUp -> {
                                            if (isFirstItem) false else focusManager.moveFocus(FocusDirection.Up)
                                        }
                                        Key.DirectionDown -> {
                                            if (isLastItem) false else focusManager.moveFocus(FocusDirection.Down)
                                        }
                                        Key.DirectionRight -> {
                                            try {
                                                menuButtonFocusRequester.requestFocus()
                                                true
                                            } catch (_: Exception) {
                                                false
                                            }
                                        }
                                        Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                                            currentOnOpen()
                                            true
                                        }
                                        Key.Menu -> {
                                            showButtonMenu = true
                                            true
                                        }
                                        else -> false
                                    }
                                } else {
                                    false
                                }
                            }
                            .then(dragModifier)
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = {
                                        try { focusRequester.requestFocus() } catch (_: Exception) {}
                                        currentOnOpen()
                                    }
                                )
                            }
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                            val change = event.changes.firstOrNull()
                                            if (change != null && !change.isConsumed) {
                                                change.consume()
                                                try { focusRequester.requestFocus() } catch (_: Exception) {}
                                                val xDp = with(density) { change.position.x.toDp() }
                                                val yDp = with(density) { change.position.y.toDp() }
                                                currentOnRowContextMenu(DpOffset(xDp, yDp))
                                            }
                                        }
                                    }
                                }
                            }
                            .padding(
                                start = 8.dp,
                                top = when (itemSize) {
                                    FileItemSize.SMALL -> 6.dp
                                    FileItemSize.MEDIUM -> 10.dp
                                    FileItemSize.LARGE -> 14.dp
                                },
                                bottom = when (itemSize) {
                                    FileItemSize.SMALL -> 6.dp
                                    FileItemSize.MEDIUM -> 10.dp
                                    FileItemSize.LARGE -> 14.dp
                                },
                                end = 8.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val badgeSize = when (itemSize) {
                            FileItemSize.SMALL -> 34.dp
                            FileItemSize.MEDIUM -> 44.dp
                            FileItemSize.LARGE -> 54.dp
                        }
                        val iconSize = when (itemSize) {
                            FileItemSize.SMALL -> 18.dp
                            FileItemSize.MEDIUM -> 24.dp
                            FileItemSize.LARGE -> 28.dp
                        }
                        val badgeCorner = when (itemSize) {
                            FileItemSize.SMALL -> 8.dp
                            FileItemSize.MEDIUM -> 10.dp
                            FileItemSize.LARGE -> 12.dp
                        }
                        val iconGap = when (itemSize) {
                            FileItemSize.SMALL -> 12.dp
                            FileItemSize.MEDIUM -> 14.dp
                            FileItemSize.LARGE -> 16.dp
                        }
                        val titleBaseStyle = when (itemSize) {
                            FileItemSize.SMALL -> MaterialTheme.typography.bodyMedium
                            FileItemSize.MEDIUM -> MaterialTheme.typography.bodyLarge
                            FileItemSize.LARGE -> MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp)
                        }

                        Surface(
                            shape = RoundedCornerShape(badgeCorner),
                            color = iconTint.copy(alpha = 0.15f),
                            modifier = Modifier.size(badgeSize)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(iconSize)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(iconGap))

                        if (isWideLayout) {
                            Text(
                                text = file.name,
                                style = titleBaseStyle.copy(
                                    fontWeight = if (file.isDirectory) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Text(
                                text = if (file.isDirectory || file.lastModified.isEmpty()) "" else file.lastModified,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(132.dp)
                            )

                            Text(
                                text = if (file.isDirectory) "" else file.formattedSize,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                maxLines = 1,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(72.dp)
                            )
                        } else {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = file.name,
                                    style = titleBaseStyle.copy(
                                        fontWeight = if (file.isDirectory) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                if (!file.isDirectory) {
                                    Spacer(modifier = Modifier.height(2.dp))

                                    val details = mutableListOf(file.formattedSize)
                                    if (file.lastModified.isNotEmpty()) {
                                        details.add(file.lastModified)
                                    }

                                    Text(
                                        text = details.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Three-dot menu button (Android, Desktop, and TV D-pad navigable via Left/Right)
                    Box(modifier = Modifier.padding(end = 4.dp)) {
                        IconButton(
                            onClick = { showButtonMenu = true },
                            interactionSource = menuInteractionSource,
                            modifier = Modifier
                                .size(if (isWideLayout) 36.dp else 40.dp)
                                .clip(CircleShape)
                                .background(menuContainerColor)
                                .then(
                                    if (menuBorder != null) Modifier.border(menuBorder, CircleShape) else Modifier
                                )
                                .focusRequester(menuButtonFocusRequester)
                                .focusProperties {
                                    left = focusRequester
                                }
                                .onFocusChanged { state ->
                                    isMenuFocused = state.isFocused
                                    if (state.isFocused) {
                                        currentOnFocused?.invoke()
                                    }
                                }
                                .onKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyDown) {
                                        when (event.key) {
                                            Key.DirectionLeft -> {
                                                try {
                                                    focusRequester.requestFocus()
                                                    true
                                                } catch (_: Exception) {
                                                    false
                                                }
                                            }
                                            Key.DirectionUp -> {
                                                if (isFirstItem) false else focusManager.moveFocus(FocusDirection.Up)
                                            }
                                            Key.DirectionDown -> {
                                                if (isLastItem) false else focusManager.moveFocus(FocusDirection.Down)
                                            }
                                            Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                                                showButtonMenu = true
                                                true
                                            }
                                            else -> false
                                        }
                                    } else {
                                        false
                                    }
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More options for ${file.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(if (isWideLayout) 20.dp else 22.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showButtonMenu,
                            onDismissRequest = { showButtonMenu = false }
                        ) {
                            RemoteFileContextMenuItems(
                                file = file,
                                onDismiss = { showButtonMenu = false },
                                onOpen = onOpen,
                                onSaveToDevice = onSaveToDevice,
                                onShare = onShare,
                                onRename = onRename,
                                onDelete = onDelete,
                                onProperties = onProperties,
                                isWriteAllowed = isWriteAllowed
                            )
                        }
                    }
                }

                // Zero-size anchor box positioned at exact right-click location (Desktop)
                Box(
                    modifier = Modifier
                        .offset(x = contextMenuOffset.x, y = contextMenuOffset.y)
                        .size(0.dp)
                ) {
                    DropdownMenu(
                        expanded = showRowContextMenu,
                        onDismissRequest = { showRowContextMenu = false }
                    ) {
                        RemoteFileContextMenuItems(
                            file = file,
                            onDismiss = { showRowContextMenu = false },
                            onOpen = onOpen,
                            onSaveToDevice = onSaveToDevice,
                            onShare = onShare,
                            onRename = onRename,
                            onDelete = onDelete,
                            onProperties = onProperties,
                            isWriteAllowed = isWriteAllowed
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RemoteFileContextMenuItems(
    file: RemoteFile,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onSaveToDevice: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onProperties: () -> Unit,
    isWriteAllowed: Boolean
) {
    DropdownMenuItem(
        text = { Text("Open") },
        leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) },
        onClick = {
            onDismiss()
            onOpen()
        }
    )

    if (!file.isDirectory) {
        DropdownMenuItem(
            text = { Text("Save to Device") },
            leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
            onClick = {
                onDismiss()
                onSaveToDevice()
            }
        )
    }

    DropdownMenuItem(
        text = { Text("Share") },
        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
        onClick = {
            onDismiss()
            onShare()
        }
    )

    DropdownMenuItem(
        text = { Text("Rename") },
        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
        enabled = isWriteAllowed,
        onClick = {
            onDismiss()
            onRename()
        }
    )

    DropdownMenuItem(
        text = { Text("Delete") },
        leadingIcon = {
            Icon(
                Icons.Default.Delete,
                contentDescription = null,
                tint = if (isWriteAllowed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            )
        },
        enabled = isWriteAllowed,
        onClick = {
            onDismiss()
            onDelete()
        }
    )

    DropdownMenuItem(
        text = { Text("Properties") },
        leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
        onClick = {
            onDismiss()
            onProperties()
        }
    )
}
