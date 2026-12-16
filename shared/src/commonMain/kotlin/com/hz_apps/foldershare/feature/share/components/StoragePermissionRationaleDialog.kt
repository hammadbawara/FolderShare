package com.hz_apps.foldershare.feature.share.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Storage
import androidx.compose.runtime.Composable

@Composable
fun StoragePermissionRationaleDialog(
    onGrantClick: () -> Unit,
    onDismissRequest: () -> Unit
) {
    FullScreenPermissionView(
        title = "Files & Storage",
        subtitle = "Required to access and share folders from your device over local Wi-Fi.",
        whyText = "Only the folders you add and enable will be shared.",
        icons = PermissionClusterIcons(
            center = Icons.Default.FolderOpen,
            topLeft = Icons.Default.Description,
            topRight = Icons.Default.Storage,
            bottomLeft = Icons.Default.SdStorage,
            bottomRight = Icons.Default.FolderShared
        ),
        grantButtonText = "Grant Permission",
        skipButtonText = "Not now",
        onGrantClick = onGrantClick,
        onSkipClick = onDismissRequest,
        onDismissRequest = onDismissRequest
    )
}
