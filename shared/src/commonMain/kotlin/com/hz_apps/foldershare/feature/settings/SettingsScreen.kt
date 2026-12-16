package com.hz_apps.foldershare.feature.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hz_apps.foldershare.feature.settings.components.AuthCredentialsDialog
import com.hz_apps.foldershare.feature.settings.components.DeviceNameDialog
import com.hz_apps.foldershare.ui.components.AppAlertDialog
import com.hz_apps.foldershare.ui.components.AppScreenContainer
import com.hz_apps.foldershare.ui.components.PillPosition
import com.hz_apps.foldershare.ui.components.SettingsPillGroup
import com.hz_apps.foldershare.ui.components.SettingsPillItem
import com.hz_apps.foldershare.ui.components.SettingsSwitchPillItem

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit,
    onShowDownloadDevicesClick: () -> Unit = {},
    onAboutClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (!uiState.isLoaded) {
        Box(
            modifier = modifier.fillMaxSize().statusBarsPadding()
        )
        return
    }

    val scrollState = rememberScrollState()

    if (uiState.showHttpsWarningDialog) {
        AppAlertDialog(
            onDismissRequest = { viewModel.dismissHttpsWarningDialog() },
            title = {
                Text(
                    text = "Enable Secure HTTPS?",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "This feature encrypts your traffic over the local network, so it is recommended if you are on an untrusted network.\n\n⚠️ Warning: Browsers and third-party file managers will display a 'Secure Connection Error' or untrusted certificate warning due to self-signed TLS certificates."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.confirmEnableHttps() }
                ) {
                    Text("Enable HTTPS")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.dismissHttpsWarningDialog() }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (uiState.showDeviceNameDialog) {
        DeviceNameDialog(
            currentDeviceName = uiState.deviceName,
            defaultDeviceName = uiState.defaultDeviceName,
            onDismiss = { viewModel.dismissDeviceNameDialog() },
            onSave = { viewModel.updateDeviceName(it) }
        )
    }

    if (uiState.showAuthCredentialsDialog) {
        AuthCredentialsDialog(
            initialUsername = uiState.username,
            initialPassword = uiState.password,
            isEnablingAuth = uiState.isEnablingAuth,
            onDismiss = { viewModel.dismissCredentialsDialog() },
            onSave = { username, password -> viewModel.saveAuthCredentials(username, password) }
        )
    }

    AppScreenContainer(
        title = "Settings",
        scrollState = scrollState,
        modifier = modifier
    ) {
        SettingsPillGroup(title = "DEVICE") {
            SettingsPillItem(
                title = "Device Name",
                subtitle = uiState.deviceName.ifBlank { "${uiState.defaultDeviceName} (Default)" },
                icon = Icons.Default.Devices,
                position = PillPosition.Single,
                onClick = { viewModel.openDeviceNameDialog() }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        SettingsPillGroup(title = "SECURITY & NETWORK") {
            SettingsSwitchPillItem(
                title = "Enable Secure HTTPS",
                subtitle = if (uiState.isHttpsEnabled) {
                    "HTTPS / SSL encrypted traffic active"
                } else {
                    "HTTP protocol active (unencrypted)"
                },
                icon = Icons.Default.Security,
                position = PillPosition.Top,
                checked = uiState.isHttpsEnabled,
                onCheckedChange = { viewModel.onHttpsToggleRequested(it) }
            )

            SettingsSwitchPillItem(
                title = "Require Authentication",
                subtitle = if (uiState.isAuthRequired) {
                    "Protected • Remote devices must sign in"
                } else {
                    "Disabled • Anyone on network can view files"
                },
                icon = Icons.Default.Lock,
                position = if (uiState.isAuthRequired) PillPosition.Middle else PillPosition.Bottom,
                checked = uiState.isAuthRequired,
                onCheckedChange = { viewModel.onAuthToggleRequested(it) }
            )

            if (uiState.isAuthRequired) {
                SettingsPillItem(
                    title = "Host Credentials",
                    subtitle = "Username: ${uiState.username} • Tap to change",
                    icon = Icons.Default.Key,
                    position = PillPosition.Bottom,
                    onClick = { viewModel.openCredentialsDialog() }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        SettingsPillGroup(title = "MORE") {
            SettingsPillItem(
                title = "Get on Other Devices",
                subtitle = "QR code & download links for TV, Phone & PC",
                icon = Icons.Default.QrCode2,
                position = PillPosition.Top,
                onClick = onShowDownloadDevicesClick
            )

            SettingsPillItem(
                title = "About Folder Share",
                subtitle = "Version ${uiState.version}",
                icon = Icons.Default.Info,
                position = PillPosition.Bottom,
                onClick = onAboutClick
            )
        }
    }
}
