package com.hz_apps.foldershare.feature.share

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import com.hz_apps.foldershare.ui.components.AppSnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hz_apps.foldershare.core.server.ServerStatus
import com.hz_apps.foldershare.core.util.setClipboardText
import com.hz_apps.foldershare.data.database.FolderConfigEntity
import com.hz_apps.foldershare.feature.share.components.BackgroundPermissionRationaleDialog
import com.hz_apps.foldershare.feature.share.components.BackgroundRestrictionBanner
import com.hz_apps.foldershare.feature.share.components.FolderConfigDialog
import com.hz_apps.foldershare.feature.share.components.SharedFolderCard
import com.hz_apps.foldershare.feature.share.components.StoragePermissionBanner
import com.hz_apps.foldershare.feature.share.components.StoragePermissionRationaleDialog
import com.hz_apps.foldershare.ui.components.ActionProgressDialog
import com.hz_apps.foldershare.ui.components.AppCard
import com.hz_apps.foldershare.ui.components.AppScreenContainer
import com.hz_apps.foldershare.ui.components.SectionHeader
import kotlinx.coroutines.launch

@Composable
fun ShareScreen(
    viewModel: ShareViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedFolderForConfig by remember { mutableStateOf<FolderConfigEntity?>(null) }
    var newFolderForConfig by remember { mutableStateOf<FolderConfigEntity?>(null) }

    val scrollState = rememberScrollState()
    val clipboard = LocalClipboard.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val permissionLauncher = rememberBackgroundPermissionLauncher { status ->
        viewModel.onPermissionsResult(status)
    }
    val storagePermissionLauncher = rememberStoragePermissionLauncher { granted ->
        viewModel.onStoragePermissionResult(granted)
    }

    androidx.compose.runtime.LaunchedEffect(uiState.errorMessage) {
        val msg = uiState.errorMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearErrorMessage()
        }
    }

    // Folder picker launcher - opens configuration dialog for new folder setup before inserting to DB
    val folderPicker = rememberFolderPickerLauncher { path, name ->
        val emoji = when {
            name.lowercase().contains("download") -> "📥"
            name.lowercase().contains("document") -> "📄"
            name.lowercase().contains("music") || name.lowercase().contains("audio") -> "🎵"
            name.lowercase().contains("video") || name.lowercase().contains("movie") -> "🎬"
            name.lowercase().contains("picture") || name.lowercase().contains("image") || name.lowercase().contains("photo") || name.lowercase().contains("dcim") -> "🖼️"
            else -> "📁"
        }

        newFolderForConfig = FolderConfigEntity(
            name = name,
            path = path,
            iconEmoji = emoji,
            isReadAllowed = true,
            isWriteAllowed = false,
            isShared = true
        )
    }

    androidx.compose.runtime.LaunchedEffect(uiState.shouldLaunchFolderPicker) {
        if (uiState.shouldLaunchFolderPicker) {
            viewModel.onFolderPickerLaunched()
            folderPicker.launch()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { viewModel.onAddFolderClicked() },
                expanded = scrollState.value == 0,
                icon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null
                    )
                },
                text = { Text("Add Folder") }
            )
        }
    ) { paddingValues ->
        AppScreenContainer(
            title = "Share",
            scrollState = scrollState,
            modifier = Modifier.padding(paddingValues)
        ) {

                // Storage Permission Missing Warning Banner
                AnimatedVisibility(
                    visible = !uiState.isStoragePermissionGranted && uiState.folders.isNotEmpty(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column {
                        StoragePermissionBanner(
                            onGrantClick = { viewModel.onGrantStoragePermissionClicked() },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // Compact Background Restriction Warning Banner
                AnimatedVisibility(
                    visible = uiState.isBackgroundRestricted,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column {
                        BackgroundRestrictionBanner(
                            onFixClick = { viewModel.onFixBackgroundRestrictions() },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // Share Status & Primary URL Control Hero Card
                AppCard(
                    elevated = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                ) {
                    var copiedUrl by remember { mutableStateOf<String?>(null) }
                    LaunchedEffect(copiedUrl) {
                        if (copiedUrl != null) {
                            kotlinx.coroutines.delay(1500)
                            copiedUrl = null
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Single clickable Local Sharing pill row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleSharing() }
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Local Sharing",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (uiState.isSharing) {
                                        "Active on your Wi-Fi network"
                                    } else {
                                        "Tap to start sharing folders"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Switch(
                                checked = uiState.isSharing,
                                onCheckedChange = null
                            )
                        }

                        // Subtle, compact, tap-to-copy Share Addresses
                        AnimatedVisibility(
                            visible = uiState.isSharing && uiState.serverUrls.isNotEmpty(),
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                ) {
                                    Text(
                                        text = "Open in browser • Tap to copy",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        uiState.serverUrls.forEach { url ->
                                            val isCopied = copiedUrl == url
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = MaterialTheme.colorScheme.surfaceContainer,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(MaterialTheme.shapes.small)
                                                    .clickable {
                                                        copiedUrl = url
                                                        coroutineScope.launch {
                                                            setClipboardText(clipboard, url)
                                                            snackbarHostState.showSnackbar("Address copied")
                                                        }
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = url,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontFamily = FontFamily.Monospace
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Icon(
                                                        imageVector = if (isCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                                        contentDescription = "Copy Share Address",
                                                        tint = if (isCopied) {
                                                            MaterialTheme.colorScheme.tertiary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                                        },
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Section: Shared Folders Header
                SectionHeader(
                    title = "SHARED FOLDERS • ${uiState.folders.size}",
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Shared Folders List / Empty State with AnimatedContent
                if (uiState.isLoadingFolders && uiState.folders.isEmpty()) {
                    // While initial query from DB is resolving, avoid flashing the empty folders card
                    Box(modifier = Modifier.fillMaxWidth().height(100.dp))
                } else {
                    AnimatedContent(
                        targetState = uiState.folders.isEmpty(),
                        label = "SharedFoldersContent"
                    ) { isEmpty ->
                        if (isEmpty) {
                            AppCard(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FolderOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "No Shared Folders",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Click 'Add Folder' to share local directories over your Wi-Fi network.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    OutlinedButton(
                                        onClick = { viewModel.onAddFolderClicked() },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Select Folder")
                                    }
                                }
                            }
                        } else {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                uiState.folders.forEach { folder ->
                                    SharedFolderCard(
                                        folder = folder,
                                        onClick = { selectedFolderForConfig = folder },
                                        onConfigureClick = { selectedFolderForConfig = folder },
                                        onToggleShareClick = {
                                            viewModel.updateFolderConfig(folder.copy(isShared = !folder.isShared))
                                        },
                                        onDeleteClick = { viewModel.deleteFolder(folder.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(88.dp))
        }
    }

    // New Folder Setup Dialog (Shown after picking folder path)
    newFolderForConfig?.let { draftFolder ->
        FolderConfigDialog(
            folder = draftFolder,
            isNewFolder = true,
            onDismissRequest = { newFolderForConfig = null },
            onSaveConfig = { configuredFolder ->
                viewModel.addFolderConfig(configuredFolder)
            }
        )
    }

    // Existing Folder Configuration Dialog (Shown when clicking card or 3-dots configure)
    selectedFolderForConfig?.let { folder ->
        FolderConfigDialog(
            folder = folder,
            isNewFolder = false,
            onDismissRequest = { selectedFolderForConfig = null },
            onSaveConfig = { updated ->
                viewModel.updateFolderConfig(updated)
            },
            onDeleteFolder = { folderId ->
                viewModel.deleteFolder(folderId)
            }
        )
    }

    if (uiState.serverStatus == ServerStatus.STARTING) {
        ActionProgressDialog(
            title = "Starting Server",
            message = "Please wait while the sharing is starting...",
            onCancel = { },
            isCancellable = false
        )
    }

    if (uiState.serverStatus == ServerStatus.STOPPING) {
        ActionProgressDialog(
            title = "Stopping Server",
            message = "Please wait while the sharing is stopping...",
            onCancel = { },
            isCancellable = false
        )
    }

    if (uiState.showStoragePermissionDialog) {
        StoragePermissionRationaleDialog(
            onGrantClick = {
                storagePermissionLauncher.launchPermissionRequest()
            },
            onDismissRequest = {
                viewModel.onDismissStoragePermissionDialog()
            }
        )
    }

    if (uiState.showPermissionRationaleDialog) {
        BackgroundPermissionRationaleDialog(
            status = uiState.permissionStatus,
            onGrantClick = {
                permissionLauncher.launchPermissionRequest()
            },
            onSkipClick = {
                viewModel.onSkipPermissions()
            },
            onDismissRequest = {
                viewModel.onDismissPermissionDialog()
            }
        )
    }
}
