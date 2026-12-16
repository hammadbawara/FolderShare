package com.hz_apps.foldershare.feature.share.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.runtime.Composable
import com.hz_apps.foldershare.core.permissions.BackgroundPermissionStatus

@Composable
fun BackgroundPermissionRationaleDialog(
    status: BackgroundPermissionStatus,
    onGrantClick: () -> Unit,
    onSkipClick: () -> Unit,
    onDismissRequest: () -> Unit
) {
    val needsNotifications = !status.isNotificationGranted
    val needsBattery = !status.isBatteryOptimizationIgnored

    val title: String
    val subtitle: String
    val whyText: String
    val icons: PermissionClusterIcons

    when {
        needsNotifications && !needsBattery -> {
            title = "Notifications"
            subtitle = "Allow notifications to show active sharing status."
            whyText = "Android requires a visible notification to keep sharing active in the background."
            icons = PermissionClusterIcons(
                center = Icons.Default.Notifications,
                topLeft = Icons.Default.Share,
                topRight = Icons.Default.Sync,
                bottomLeft = Icons.Default.NotificationsActive,
                bottomRight = Icons.Default.WifiTethering
            )
        }
        !needsNotifications && needsBattery -> {
            title = "Battery Optimization"
            subtitle = "Allow unrestricted battery for uninterrupted file sharing."
            whyText = "Prevents Android from pausing transfers when you leave the app or lock your screen."
            icons = PermissionClusterIcons(
                center = Icons.Default.BatteryChargingFull,
                topLeft = Icons.Default.Power,
                topRight = Icons.Default.Sync,
                bottomLeft = Icons.Default.Bolt,
                bottomRight = Icons.Default.WifiTethering
            )
        }
        else -> {
            title = "Background & Battery"
            subtitle = "Allow notifications and unrestricted battery so sharing stays active."
            whyText = "Prevents Android from pausing file sharing when you leave the app or lock your screen."
            icons = PermissionClusterIcons(
                center = Icons.Default.BatteryChargingFull,
                topLeft = Icons.Default.Notifications,
                topRight = Icons.Default.Power,
                bottomLeft = Icons.Default.Sync,
                bottomRight = Icons.Default.Share
            )
        }
    }

    FullScreenPermissionView(
        title = title,
        subtitle = subtitle,
        whyText = whyText,
        icons = icons,
        grantButtonText = "Grant Permission",
        skipButtonText = "Skip / Not now",
        onGrantClick = onGrantClick,
        onSkipClick = onSkipClick,
        onDismissRequest = onDismissRequest
    )
}
