package com.hz_apps.foldershare.feature.devices

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import com.hz_apps.foldershare.ui.components.AppSnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hz_apps.foldershare.core.explorer.model.RemoteTargetDevice
import com.hz_apps.foldershare.core.transfer.IncomingShareSession
import com.hz_apps.foldershare.core.util.AppLinks
import com.hz_apps.foldershare.feature.devices.components.ConnectingDialog
import com.hz_apps.foldershare.feature.devices.components.ConnectionErrorDialog
import com.hz_apps.foldershare.feature.devices.components.DeviceAuthDialog
import com.hz_apps.foldershare.feature.devices.components.DeviceItemRow
import com.hz_apps.foldershare.feature.devices.components.DiscoveryAnimation
import com.hz_apps.foldershare.feature.devices.components.ManualIpDialog
import com.hz_apps.foldershare.getPlatform
import com.hz_apps.foldershare.ui.components.AppScreenContainer
import com.hz_apps.foldershare.ui.components.QrCodeBox
import com.hz_apps.foldershare.ui.components.VerticalScrollbar
import com.hz_apps.foldershare.ui.components.rememberRetainedFocusState
import com.hz_apps.foldershare.ui.components.rememberScrollbarAdapter
import com.hz_apps.foldershare.ui.components.retainedFocusItem
import com.hz_apps.foldershare.ui.components.tvFocusContainer

@Composable
fun DevicesScreen(
    viewModel: DevicesViewModel,
    pendingShare: IncomingShareSession? = null,
    onCancelPendingShare: () -> Unit = {},
    onDeviceClick: (DeviceItem) -> Unit = {},
    onNavigateToFileExplorer: (RemoteTargetDevice, String?, String?) -> Unit = { _, _, _ -> },
    onGetOnOtherDevicesClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isTv = remember { getPlatform().isTv }
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val retainedFocusState = rememberRetainedFocusState()

    LaunchedEffect(uiState.devices) {
        if (uiState.devices.isNotEmpty()) {
            retainedFocusState.restoreFocus(
                itemKeys = uiState.devices.map { it.id },
                listState = listState,
                defaultIndex = 0
            )
        }
    }

    LaunchedEffect(uiState.connectionErrorMessage) {
        val errorMsg = uiState.connectionErrorMessage
        if (!errorMsg.isNullOrBlank() && !uiState.isErrorDialogOpen) {
            snackbarHostState.showSnackbar(errorMsg)
            viewModel.clearConnectionError()
        }
    }

    AppScreenContainer(
        title = "Devices",
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
        modifier = modifier,
        headerActions = {
            IconButton(
                onClick = onGetOnOtherDevicesClick
            ) {
                Icon(
                    imageVector = Icons.Default.QrCode2,
                    contentDescription = "Get Folder Share on other devices"
                )
            }

            IconButton(
                onClick = { viewModel.showManualIpDialog() }
            ) {
                Icon(
                    imageVector = Icons.Default.Lan,
                    contentDescription = "Connect manually"
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            ScanControlChip(
                isScanning = uiState.isSearching,
                onStartScan = { viewModel.startScanning() },
                onStopScan = { viewModel.stopScanning() },
                modifier = Modifier.padding(end = 8.dp)
            )
        },
        overlay = {
            if (uiState.devices.isNotEmpty()) {
                VerticalScrollbar(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight(),
                    adapter = rememberScrollbarAdapter(listState)
                )
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (pendingShare != null) {
                IncomingShareBanner(
                    pendingShare = pendingShare,
                    onCancel = onCancelPendingShare,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                )
            }

            AnimatedContent(
                targetState = uiState.devices.isEmpty(),
                label = "DevicesScreenContentAnimation",
                modifier = Modifier.weight(1f)
            ) { isEmpty ->
                    if (isEmpty) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 16.dp)
                        ) {
                            DiscoveryAnimation(
                                isScanning = uiState.isSearching,
                                modifier = Modifier.fillMaxWidth().height(180.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            AnimatedContent(
                                targetState = uiState.isSearching,
                                label = "ScanningStateTransition"
                            ) { isSearching ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (isSearching) {
                                        Text(
                                            text = "Looking for devices...",
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = if (isTv) {
                                                "Make sure your Android Phone, Windows PC, or Linux computer has Folder Share open with Sharing turned On, and is connected to the same Wi-Fi network."
                                            } else {
                                                "Make sure the other device has Folder Share open and is connected to the same Wi-Fi network."
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(20.dp))
                                        OutlinedButton(
                                            onClick = { viewModel.showManualIpDialog() }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Lan,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Connect manually")
                                        }
                                    } else {
                                        Text(
                                            text = "Scanning paused",
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Scanning was stopped. Click 'Scan again' to search for devices on your network.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(20.dp))
                                        OutlinedButton(
                                            onClick = { viewModel.startScanning() }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Scan again")
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        OutlinedButton(
                                            onClick = { viewModel.showManualIpDialog() }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Lan,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Connect manually")
                                        }
                                    }

                                    if (isTv) {
                                        Spacer(modifier = Modifier.height(24.dp))
                                        TvCrossDeviceSetupCard()
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .tvFocusContainer()
                        ) {
                            itemsIndexed(uiState.devices, key = { _, dev -> dev.id }) { index, device ->
                                DeviceItemRow(
                                    deviceName = device.name,
                                    category = device.category,
                                    platformDisplayName = device.platformDisplayName,
                                    hostAddress = device.hostAddress,
                                    port = device.port,
                                    endpoints = device.endpoints,
                                    isAuthRequired = device.isAuthRequired,
                                    isOnline = device.isOnline,
                                    isThisDevice = device.isThisDevice,
                                    networkLinksCount = device.networkLinksCount,
                                    isConnecting = uiState.connectingDeviceId == device.id,
                                    onClick = {
                                        retainedFocusState.onItemFocused(device.id)
                                        onDeviceClick(device)
                                    },
                                    modifier = Modifier
                                        .animateItem()
                                        .retainedFocusItem(device.id, retainedFocusState)
                                )
                            }
                        }
                    }
                }
        }
    }

    // Modal Dialogs
    if (uiState.isConnecting) {
        ConnectingDialog(
            device = uiState.connectingDevice,
            onCancel = { viewModel.cancelConnection() }
        )
    }

    if (uiState.isAuthDialogOpen) {
        DeviceAuthDialog(
            device = uiState.authDevice,
            username = uiState.authUsernameInput,
            password = uiState.authPasswordInput,
            isPasswordVisible = uiState.isAuthPasswordVisible,
            isAuthenticating = uiState.isAuthenticating,
            errorMessage = uiState.authErrorMessage,
            onUsernameChange = { viewModel.updateAuthUsername(it) },
            onPasswordChange = { viewModel.updateAuthPassword(it) },
            onTogglePasswordVisibility = { viewModel.toggleAuthPasswordVisibility() },
            onDismiss = { viewModel.hideAuthDialog() },
            onSubmit = { viewModel.submitAuthentication(onNavigateToFileExplorer) }
        )
    }

    if (uiState.isManualIpDialogOpen) {
        ManualIpDialog(
            host = uiState.manualHostInput,
            deviceName = uiState.manualDeviceNameInput,
            isConnecting = uiState.isConnectingManual,
            errorMessage = uiState.manualConnectionError,
            onHostChange = { viewModel.updateManualHost(it) },
            onDeviceNameChange = { viewModel.updateManualDeviceName(it) },
            onDismiss = { viewModel.hideManualIpDialog() },
            onConnect = {
                viewModel.connectToManualIp(
                    onNavigateToFileExplorer = onNavigateToFileExplorer
                )
            }
        )
    }

    if (uiState.isErrorDialogOpen) {
        ConnectionErrorDialog(
            device = uiState.errorDialogDevice,
            errorMessage = uiState.errorDialogMessage.orEmpty(),
            onDismiss = { viewModel.hideErrorDialog() },
            onRetry = uiState.errorDialogDevice?.let { dev ->
                { onDeviceClick(dev) }
            },
            onConnectViaIp = { viewModel.showManualIpDialog() }
        )
    }
}

@Composable
private fun ScanControlChip(
    isScanning: Boolean,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = if (isScanning) onStopScan else onStartScan,
        shape = RoundedCornerShape(18.dp),
        color = if (isScanning) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        contentColor = if (isScanning) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isScanning) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier.height(36.dp)
    ) {
        AnimatedContent(
            targetState = isScanning,
            label = "ScanControlChipContent"
        ) { scanning ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                if (scanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = LocalContentColor.current
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Scanning",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Stop scanning",
                        modifier = Modifier.size(16.dp),
                        tint = LocalContentColor.current.copy(alpha = 0.7f)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Scan",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun TvCrossDeviceSetupCard() {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.QrCode2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Need Folder Share on Your Phone or PC?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Sharing folders is not supported from Android TV. Install Folder Share on your Android Phone, Windows PC, or Linux computer to share folders to this TV:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    QrCodeBox(
                        data = AppLinks.DOWNLOAD_URL,
                        size = 136.dp,
                        quietZonePadding = 10.dp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Scan on Android Phone",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Android Mobile & Tablet",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Scan the QR code with your phone camera to download.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Windows & Linux PC",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Open ${AppLinks.DOWNLOAD_DISPLAY_URL} in any web browser.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IncomingShareBanner(
    pendingShare: IncomingShareSession,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sizeSuffix = if (pendingShare.totalBytes > 0L) {
        " (${formatShareByteCount(pendingShare.totalBytes)})"
    } else {
        ""
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.FileUpload,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Select a device to copy to",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${pendingShare.summaryLabel}$sizeSuffix",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onCancel) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cancel share"
                )
            }
        }
    }
}

private fun formatShareByteCount(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var group = 0
    while (value >= 1024.0 && group < units.lastIndex) {
        value /= 1024.0
        group++
    }
    return if (group == 0) "$bytes B" else "${kotlin.math.round(value * 10.0) / 10.0} ${units[group]}"
}


