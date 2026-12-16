package com.hz_apps.foldershare.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.FolderShared
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class NavDestination(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DEVICES("Devices", Icons.Filled.Devices, Icons.Outlined.Devices),
    SHARE("Share", Icons.Filled.FolderShared, Icons.Outlined.FolderShared),
    SETTINGS("Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}
