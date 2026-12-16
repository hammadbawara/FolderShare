package com.hz_apps.foldershare.feature.explorer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hz_apps.foldershare.core.explorer.model.FileOpenOption
import com.hz_apps.foldershare.core.transfer.IncomingShareSession
import com.hz_apps.foldershare.feature.explorer.components.BackgroundContextMenu
import com.hz_apps.foldershare.feature.explorer.components.BreadcrumbsBar
import com.hz_apps.foldershare.feature.explorer.components.CreateFileDialog
import com.hz_apps.foldershare.feature.explorer.components.CreateFolderDialog
import com.hz_apps.foldershare.feature.explorer.components.DeleteConfirmDialog
import com.hz_apps.foldershare.feature.explorer.components.ExplorerColumnHeader
import com.hz_apps.foldershare.feature.explorer.components.ExplorerDropOverlay
import com.hz_apps.foldershare.feature.explorer.components.ExplorerMenuContent
import com.hz_apps.foldershare.feature.explorer.components.ExplorerSpeedDialFab
import com.hz_apps.foldershare.feature.explorer.components.ExplorerStatusBar
import com.hz_apps.foldershare.feature.explorer.components.FilePropertiesDialog
import com.hz_apps.foldershare.feature.explorer.components.FileTransferProgressDialog
import com.hz_apps.foldershare.feature.explorer.components.OpenFileOptionsDialog
import com.hz_apps.foldershare.feature.explorer.components.RemoteFileItemRow
import com.hz_apps.foldershare.feature.explorer.components.RenameDialog
import com.hz_apps.foldershare.feature.explorer.components.SortOptionsDialog
import com.hz_apps.foldershare.ui.components.AppSnackbarDefaults
import com.hz_apps.foldershare.ui.components.AppSnackbarHost
import com.hz_apps.foldershare.ui.components.BackHandler
import com.hz_apps.foldershare.ui.components.CascadingDropdownMenu
import com.hz_apps.foldershare.ui.components.VerticalScrollbar
import com.hz_apps.foldershare.ui.components.rememberRetainedFocusState
import com.hz_apps.foldershare.ui.components.rememberScrollbarAdapter

@Composable
fun FileExplorerScreen(
    viewModel: FileExplorerViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    pendingShare: IncomingShareSession? = null,
    onCancelPendingShare: () -> Unit = {},
    onPendingShareUploaded: () -> Unit = {},
    onNavigateToFolder: ((String) -> Unit)? = null,

) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val device = uiState.device
    val snackbarHostState = remember { SnackbarHostState() }
    
    var showBackgroundMenu by remember { mutableStateOf(false) }
    var backgroundMenuOffset by remember { mutableStateOf(DpOffset.Zero) }
    var showTopBarMenu by remember { mutableStateOf(false) }
    var showNewMenu by remember { mutableStateOf(false) }
    var isSearchExpanded by remember { mutableStateOf(false) }
    var isFilterFieldFocused by remember { mutableStateOf(false) }
    var activeSnackbarIsError by remember { mutableStateOf(false) }
    var isDraggingOver by remember { mutableStateOf(false) }

    val isUploadEnabled = !uiState.isLoading && !uiState.isActionLoading && uiState.transferProgress == null
    val isCreateEnabled = !uiState.isLoading && !uiState.isActionLoading

    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val filePickerLauncher = rememberFilePickerLauncher { localFileSources ->
        viewModel.uploadFiles(localFileSources)
    }
    val dragOutCallbacks = remember(viewModel) {
        FileDragOutCallbacks(
            onDownloadForDragOut = { file -> viewModel.downloadFileForDragOut(file) },
            onGetDownloadUrl = { file -> viewModel.getDragOutUrl(file) }
        )
    }

    val retainedFocusState = rememberRetainedFocusState()
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.currentPath) {
        isSearchExpanded = false
    }

    LaunchedEffect(uiState.currentPath, uiState.isLoading) {
        if (!uiState.isLoading && uiState.files.isNotEmpty() && uiState.searchQuery.isEmpty()) {
            retainedFocusState.restoreFocus(
                itemKeys = uiState.files.map { it.path },
                listState = listState,
                fallbackKey = uiState.targetFocusPath,
                defaultIndex = 0
            )
        }
    }

    val renderFolderMenu: @Composable (Boolean, () -> Unit, DpOffset) -> Unit = { expanded, onDismiss, offset ->
        BackgroundContextMenu(
            expanded = expanded,
            onDismissRequest = onDismiss,
            sortOption = uiState.sortOption,
            onRefresh = { viewModel.refresh() },
            onToggleShowHiddenFiles = { viewModel.toggleShowHiddenFiles() },
            onUpdateSortOption = { option -> viewModel.updateSortOption(option) },
            onUploadFile = { filePickerLauncher.launch() },
            onCreateFolder = { viewModel.showCreateFolderDialog() },
            onCreateFile = { viewModel.showCreateFileDialog() },
            isWriteAllowed = uiState.isCurrentFolderWriteAllowed,
            isUploadEnabled = isUploadEnabled,
            isCreateEnabled = isCreateEnabled,
            fileItemSize = uiState.fileItemSize,
            onUpdateFileItemSize = { size -> viewModel.updateFileItemSize(size) },
            showStatusBar = uiState.showStatusBar,
            onToggleShowStatusBar = { viewModel.toggleShowStatusBar() },
            offset = offset
        )
    }

    BackHandler(enabled = true) {
        when {
            showNewMenu -> showNewMenu = false
            showTopBarMenu -> showTopBarMenu = false
            showBackgroundMenu -> showBackgroundMenu = false
            isSearchExpanded || uiState.searchQuery.isNotBlank() -> {
                isSearchExpanded = false
                viewModel.clearSearchQuery()
            }
            uiState.transferProgress != null -> viewModel.cancelTransfer()
            uiState.showCreateFolderDialog -> viewModel.dismissCreateFolderDialog()
            uiState.showCreateFileDialog -> viewModel.dismissCreateFileDialog()
            uiState.showSortDialog -> viewModel.dismissSortDialog()
            uiState.selectedFileForProperties != null -> viewModel.dismissPropertiesDialog()
            uiState.selectedFileForRename != null -> viewModel.dismissRenameDialog()
            uiState.selectedFileForDelete != null -> viewModel.dismissDeleteDialog()
            uiState.selectedFileForOpenOptions != null -> viewModel.dismissOpenFileOptionsDialog()
            else -> {
                if (onNavigateToFolder != null) {
                    onBackClick()
                } else if (!viewModel.navigateUp()) {
                    onBackClick()
                }
            }
        }
    }

    LaunchedEffect(uiState.userMessage, uiState.isUserMessageError) {
        val msg = uiState.userMessage
        if (!msg.isNullOrBlank()) {
            activeSnackbarIsError = uiState.isUserMessageError
            snackbarHostState.showSnackbar(msg)
            viewModel.clearUserMessage()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideLayout = maxWidth >= 640.dp
        val horizontalGutter = if (isWideLayout) 16.dp else 12.dp

        Scaffold(
            topBar = {
                @OptIn(ExperimentalMaterial3Api::class)
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = device?.name ?: "Remote Device Explorer",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (device != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.tertiary)
                                    )
                                    Text(
                                        text = "${device.hostAddress}:${device.port}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!uiState.isCurrentFolderWriteAllowed) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            shape = MaterialTheme.shapes.extraSmall
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Lock,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Text(
                                                    text = "Read-only",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                if (onNavigateToFolder != null) {
                                    onBackClick()
                                } else if (!viewModel.navigateUp()) {
                                    onBackClick()
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    },
                    actions = {
                        if (isWideLayout) {
                            if (isSearchExpanded || uiState.searchQuery.isNotEmpty()) {
                                ExplorerFilterField(
                                    query = uiState.searchQuery,
                                    onQueryChange = { viewModel.updateSearchQuery(it) },
                                    onClear = {
                                        viewModel.clearSearchQuery()
                                        isSearchExpanded = false
                                    },
                                    showCloseWhenEmpty = true,
                                    autoFocus = true,
                                    onFocusChanged = { isFilterFieldFocused = it },
                                    modifier = Modifier
                                        .width(200.dp)
                                        .padding(end = 4.dp)
                                )
                            } else {
                                IconButton(onClick = { isSearchExpanded = true }) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Filter Files"
                                    )
                                }
                            }

                            IconButton(
                                onClick = { viewModel.refresh() },
                                enabled = !uiState.isLoading && !uiState.isActionLoading
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh"
                                )
                            }

                            if (uiState.isCurrentFolderWriteAllowed) {
                                Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                                    TextButton(
                                        onClick = { showNewMenu = true },
                                        enabled = isCreateEnabled,
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "New",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = showNewMenu,
                                        onDismissRequest = { showNewMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Upload File...") },
                                            leadingIcon = { Icon(Icons.Default.FileUpload, contentDescription = null) },
                                            enabled = isUploadEnabled,
                                            onClick = {
                                                showNewMenu = false
                                                filePickerLauncher.launch()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("New Folder") },
                                            leadingIcon = { Icon(Icons.Default.CreateNewFolder, contentDescription = null) },
                                            enabled = isCreateEnabled,
                                            onClick = {
                                                showNewMenu = false
                                                viewModel.showCreateFolderDialog()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("New File") },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = null) },
                                            enabled = isCreateEnabled,
                                            onClick = {
                                                showNewMenu = false
                                                viewModel.showCreateFileDialog()
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    if (isSearchExpanded || uiState.searchQuery.isNotEmpty()) {
                                        isSearchExpanded = false
                                        viewModel.clearSearchQuery()
                                    } else {
                                        isSearchExpanded = true
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (isSearchExpanded) Icons.Default.Close else Icons.Default.Search,
                                    contentDescription = if (isSearchExpanded) "Close Filter" else "Filter Files"
                                )
                            }
                        }

                        Box {
                            IconButton(onClick = { showTopBarMenu = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "More Options"
                                )
                            }

                            CascadingDropdownMenu(
                                expanded = showTopBarMenu,
                                onDismissRequest = { showTopBarMenu = false }
                            ) {
                                ExplorerMenuContent(
                                    sortOption = uiState.sortOption,
                                    onRefresh = { viewModel.refresh() },
                                    onToggleShowHiddenFiles = { viewModel.toggleShowHiddenFiles() },
                                    onUpdateSortOption = { option -> viewModel.updateSortOption(option) },
                                    onUploadFile = { filePickerLauncher.launch() },
                                    onCreateFolder = { viewModel.showCreateFolderDialog() },
                                    onCreateFile = { viewModel.showCreateFileDialog() },
                                    isWriteAllowed = uiState.isCurrentFolderWriteAllowed,
                                    isUploadEnabled = isUploadEnabled,
                                    isCreateEnabled = isCreateEnabled,
                                    fileItemSize = uiState.fileItemSize,
                                    onUpdateFileItemSize = { size -> viewModel.updateFileItemSize(size) },
                                    showStatusBar = uiState.showStatusBar,
                                    onToggleShowStatusBar = { viewModel.toggleShowStatusBar() }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            floatingActionButton = {
                if (pendingShare == null && !isWideLayout && uiState.isCurrentFolderWriteAllowed && !uiState.isLoading && uiState.errorMessage == null && uiState.transferProgress == null) {
                    ExplorerSpeedDialFab(
                        onUploadFile = { filePickerLauncher.launch() },
                        onCreateFolder = { viewModel.showCreateFolderDialog() },
                        onCreateFile = { viewModel.showCreateFileDialog() },
                        enabled = isCreateEnabled
                    )
                }
            },
            bottomBar = {
                if (pendingShare != null) {
                    CopyHereBottomBar(
                        pendingShare = pendingShare,
                        isLoading = uiState.isLoading,
                        isActionLoading = uiState.isActionLoading,
                        hasError = uiState.errorMessage != null,
                        isTransferInProgress = uiState.transferProgress != null,
                        isWriteAllowed = uiState.isCurrentFolderWriteAllowed,
                        currentPath = uiState.currentPath,
                        onCopyHere = {
                            viewModel.uploadFiles(
                                localFileSources = pendingShare.files,
                                onUploadSuccess = onPendingShareUploaded
                            )
                        },
                        onCancel = onCancelPendingShare
                    )
                }
            },
            snackbarHost = {
            AppSnackbarHost(hostState = snackbarHostState) { snackbarData ->
                val rawMessage = snackbarData.visuals.message
                val isSuccessTick = rawMessage.startsWith("✓ ")
                val cleanMessage = if (isSuccessTick) rawMessage.removePrefix("✓ ") else rawMessage
                val isError = activeSnackbarIsError && !isSuccessTick
                val colors = AppSnackbarDefaults.colors(isError = isError)

                Snackbar(
                    modifier = Modifier.padding(16.dp),
                    shape = AppSnackbarDefaults.shape,
                    containerColor = colors.containerColor,
                    contentColor = colors.contentColor,
                    actionContentColor = colors.actionColor
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isSuccessTick) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Success",
                                tint = colors.accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        } else if (isError) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Error",
                                tint = colors.accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = cleanMessage,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DirectionUp -> focusManager.moveFocus(FocusDirection.Up)
                        Key.DirectionDown -> focusManager.moveFocus(FocusDirection.Down)
                        Key.DirectionLeft -> if (isFilterFieldFocused) false else focusManager.moveFocus(FocusDirection.Left)
                        Key.DirectionRight -> if (isFilterFieldFocused) false else focusManager.moveFocus(FocusDirection.Right)
                        else -> false
                    }
                } else {
                    false
                }
            }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Action Loading Bar
            if (uiState.isActionLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (!isWideLayout && (isSearchExpanded || uiState.searchQuery.isNotEmpty())) {
                ExplorerFilterField(
                    query = uiState.searchQuery,
                    onQueryChange = { viewModel.updateSearchQuery(it) },
                    onClear = {
                        viewModel.clearSearchQuery()
                        isSearchExpanded = false
                    },
                    showCloseWhenEmpty = true,
                    autoFocus = true,
                    onFocusChanged = { isFilterFieldFocused = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            // Breadcrumbs Path Bar (aligned with content container)
            BreadcrumbsBar(
                pathSegments = uiState.pathSegments,
                onSegmentClick = { segment ->
                    if (onNavigateToFolder != null) {
                        onNavigateToFolder(segment.fullPath)
                    } else {
                        viewModel.loadDirectory(segment.fullPath)
                    }
                },
                horizontalPadding = horizontalGutter,
                onRenderFolderMenu = renderFolderMenu,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Main Content Area
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .fileDropTarget(
                        enabled = !uiState.isLoading && uiState.errorMessage == null,
                        onDragStateChanged = { isDraggingOver = it },
                        onFilesDropped = { result ->
                            viewModel.onFilesDropped(
                                localFileSources = result.files,
                                skippedDirectoriesCount = result.skippedDirectoriesCount
                            )
                        }
                    )
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                    val change = event.changes.firstOrNull()
                                    if (change != null && !change.isConsumed) {
                                        val xDp = with(density) { change.position.x.toDp() }
                                        val yDp = with(density) { change.position.y.toDp() }
                                        backgroundMenuOffset = DpOffset(xDp, yDp)
                                        change.consume()
                                        showBackgroundMenu = true
                                    }
                                }
                            }
                        }
                    }
            ) {
                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    when {
                        uiState.isLoading -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Connecting to device & fetching files...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        uiState.errorMessage != null -> {
                            ExplorerErrorState(
                                errorMessage = uiState.errorMessage ?: "Something went wrong.",
                                onRetry = { viewModel.refresh() },
                                onGoBack = {
                                    if (onNavigateToFolder != null) {
                                        onBackClick()
                                    } else if (!viewModel.navigateUp()) {
                                        onBackClick()
                                    }
                                }
                            )
                        }

                        uiState.files.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                    modifier = Modifier.size(72.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.FolderOpen,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Text(
                                    text = if (uiState.isFiltered) "No Matching Items" else "Directory is Empty",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (uiState.isFiltered) {
                                        "No files or folders match \"${uiState.searchQuery.trim()}\"."
                                    } else if (uiState.isCurrentFolderWriteAllowed) {
                                        "No files or subfolders found. Use + New or drag files here to upload."
                                    } else {
                                        "No files or subfolders found in this directory."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                if (uiState.isFiltered) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    OutlinedButton(
                                        onClick = {
                                            isSearchExpanded = false
                                            viewModel.clearSearchQuery()
                                        }
                                    ) {
                                        Text("Clear Filter")
                                    }
                                }
                            }
                        }

                        else -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (isWideLayout) {
                                    ExplorerColumnHeader(
                                        sortOption = uiState.sortOption,
                                        onToggleSort = { field -> viewModel.toggleSortByField(field) },
                                        onRenderFolderMenu = renderFolderMenu
                                    )
                                }

                                LazyColumn(
                                    state = listState,
                                    contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .weight(1f)
                                ) {
                                    itemsIndexed(
                                        items = uiState.files,
                                        key = { _, file -> file.path }
                                    ) { index, file ->
                                        val itemFocusRequester = retainedFocusState.getRequester(file.path)
                                        RemoteFileItemRow(
                                            file = file,
                                            focusRequester = itemFocusRequester,
                                            isWideLayout = isWideLayout,
                                            itemSize = uiState.fileItemSize,
                                            onFocused = {
                                                retainedFocusState.onItemFocused(file.path)
                                                viewModel.setFocusedPath(file.path)
                                            },
                                            onOpen = {
                                                retainedFocusState.onItemFocused(file.path)
                                                viewModel.setFocusedPath(file.path)
                                                if (file.isDirectory) {
                                                    if (onNavigateToFolder != null) {
                                                        onNavigateToFolder(file.path)
                                                    } else {
                                                        viewModel.navigateToFolder(file)
                                                    }
                                                } else {
                                                    viewModel.showOpenFileOptionsDialog(file)
                                                }
                                            },
                                            onSaveToDevice = { viewModel.saveToDevice(file) },
                                            onShare = { viewModel.shareFile(file) },
                                            onRename = { viewModel.showRenameDialog(file) },
                                            onDelete = { viewModel.showDeleteDialog(file) },
                                            onProperties = { viewModel.showPropertiesDialog(file) },
                                            isWriteAllowed = uiState.isCurrentFolderWriteAllowed,
                                            dragOutCallbacks = dragOutCallbacks
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Empty space background right-click context menu (positioned at click location)
                Box(
                    modifier = Modifier
                        .offset(x = backgroundMenuOffset.x, y = backgroundMenuOffset.y)
                        .size(0.dp)
                ) {
                    renderFolderMenu(
                        showBackgroundMenu,
                        { showBackgroundMenu = false },
                        DpOffset.Zero
                    )
                }

                if (uiState.files.isNotEmpty()) {
                    VerticalScrollbar(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight(),
                        adapter = rememberScrollbarAdapter(listState)
                    )
                }

                ExplorerDropOverlay(
                    visible = isDraggingOver,
                    isWriteAllowed = uiState.isCurrentFolderWriteAllowed,
                    targetFolderName = uiState.pathSegments.lastOrNull()?.name ?: "current folder"
                )
            }

            if (uiState.showStatusBar && !uiState.isLoading && uiState.errorMessage == null) {
                ExplorerStatusBar(
                    folderCount = uiState.folderCount,
                    fileCount = uiState.fileCount,
                    totalFileBytes = uiState.totalFileBytes,
                    isFiltered = uiState.isFiltered,
                    unfilteredCount = uiState.visibleUnfilteredCount,
                    sortOption = uiState.sortOption,
                    horizontalPadding = if (isWideLayout) 24.dp else 20.dp,
                    onRenderFolderMenu = renderFolderMenu
                )
            }
        }

        // Render Dialogs
        if (uiState.showCreateFolderDialog) {
            CreateFolderDialog(
                onDismiss = { viewModel.dismissCreateFolderDialog() },
                onCreate = { folderName -> viewModel.createFolder(folderName) }
            )
        }

        if (uiState.showCreateFileDialog) {
            CreateFileDialog(
                onDismiss = { viewModel.dismissCreateFileDialog() },
                onCreate = { fileName, content -> viewModel.createFile(fileName, content) }
            )
        }

        if (uiState.showSortDialog) {
            SortOptionsDialog(
                currentOption = uiState.sortOption,
                onDismiss = { viewModel.dismissSortDialog() },
                onApply = { option -> viewModel.updateSortOption(option) }
            )
        }

        uiState.selectedFileForRename?.let { file ->
            RenameDialog(
                file = file,
                onDismiss = { viewModel.dismissRenameDialog() },
                onRename = { newName -> viewModel.renameFile(file, newName) }
            )
        }

        uiState.selectedFileForDelete?.let { file ->
            DeleteConfirmDialog(
                file = file,
                onDismiss = { viewModel.dismissDeleteDialog() },
                onConfirmDelete = { viewModel.deleteFile(file) }
            )
        }

        uiState.selectedFileForProperties?.let { file ->
            FilePropertiesDialog(
                file = file,
                downloadUrl = uiState.propertiesDownloadUrl.orEmpty(),
                onDismiss = { viewModel.dismissPropertiesDialog() },
                onCopyLink = { url -> viewModel.copyToClipboard(url) }
            )
        }

        uiState.selectedFileForOpenOptions?.let { file ->
            OpenFileOptionsDialog(
                file = file,
                onDismiss = { viewModel.dismissOpenFileOptionsDialog() },
                onConfirm = { option ->
                    when (option) {
                        FileOpenOption.DIRECT_OPEN -> viewModel.directOpenFile(file)
                        FileOpenOption.TEMPORARY_SAVE_AND_OPEN -> viewModel.tempSaveAndOpenFile(file)
                    }
                }
            )
        }

        uiState.transferProgress?.let { progress ->
            FileTransferProgressDialog(
                transferProgress = progress,
                targetDeviceName = uiState.device?.name,
                isShowMoreExpanded = uiState.isTransferShowMoreExpanded,
                onToggleShowMore = { expanded -> viewModel.setTransferShowMoreExpanded(expanded) },
                onCancel = { viewModel.cancelTransfer() },
                onRetry = { viewModel.retryTransfer() }
            )
        }
    }
    }
}

@Composable
private fun ExplorerFilterField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    showCloseWhenEmpty: Boolean = false,
    autoFocus: Boolean = false,
    onFocusChanged: (Boolean) -> Unit = {}
) {
    val focusRequester = remember { FocusRequester() }

    if (autoFocus) {
        LaunchedEffect(Unit) {
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.height(34.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )

            Spacer(modifier = Modifier.width(6.dp))

            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.weight(1f)
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Filter...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { onFocusChanged(it.isFocused) }
                        .then(if (autoFocus) Modifier.focusRequester(focusRequester) else Modifier)
                )
            }

            if (query.isNotEmpty() || showCloseWhenEmpty) {
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.size(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear Filter",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExplorerErrorState(
    errorMessage: String,
    onRetry: () -> Unit,
    onGoBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 480.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Error",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Couldn't open folder",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = onGoBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Go Back")
                }
                Button(onClick = onRetry) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Retry Connection")
                }
            }
        }
    }
}

@Composable
private fun CopyHereBottomBar(
    pendingShare: IncomingShareSession,
    isLoading: Boolean,
    isActionLoading: Boolean,
    hasError: Boolean,
    isTransferInProgress: Boolean,
    isWriteAllowed: Boolean,
    currentPath: String,
    onCopyHere: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCopyEnabled = !isLoading && !isActionLoading && !hasError && !isTransferInProgress && isWriteAllowed
    val buttonLabel = when {
        !isWriteAllowed && currentPath == "/" -> "Open a folder to copy here"
        !isWriteAllowed -> "Folder is Read-Only"
        else -> "Copy Here"
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.FileUpload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Ready to copy: ${pendingShare.summaryLabel}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onCancel) {
                        Text("Cancel")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onCopyHere,
                    enabled = isCopyEnabled,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Icon(
                        imageVector = if (!isWriteAllowed) Icons.Default.Lock else Icons.Default.FileUpload,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = buttonLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
