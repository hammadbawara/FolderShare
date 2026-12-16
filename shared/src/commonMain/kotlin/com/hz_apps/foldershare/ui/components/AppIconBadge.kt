package com.hz_apps.foldershare.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class AppIconBadgeTone {
    Primary,
    Neutral,
    Muted
}

enum class AppIconBadgeSize(val containerSize: Dp, val iconSize: Dp) {
    Small(36.dp, 20.dp),
    Medium(44.dp, 22.dp)
}

/**
 * Consistent tonal rounded-square icon container used in device rows, shared folder cards,
 * and settings rows.
 */
@Composable
fun AppIconBadge(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tone: AppIconBadgeTone = AppIconBadgeTone.Primary,
    size: AppIconBadgeSize = AppIconBadgeSize.Medium
) {
    val containerColor = when (tone) {
        AppIconBadgeTone.Primary -> MaterialTheme.colorScheme.primaryContainer
        AppIconBadgeTone.Neutral -> MaterialTheme.colorScheme.surfaceContainerHigh
        AppIconBadgeTone.Muted -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val iconTint = when (tone) {
        AppIconBadgeTone.Primary -> MaterialTheme.colorScheme.onPrimaryContainer
        AppIconBadgeTone.Neutral -> MaterialTheme.colorScheme.primary
        AppIconBadgeTone.Muted -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val shape = when (size) {
        AppIconBadgeSize.Small -> MaterialTheme.shapes.small
        AppIconBadgeSize.Medium -> MaterialTheme.shapes.medium
    }

    Box(
        modifier = modifier
            .size(size.containerSize)
            .clip(shape)
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(size.iconSize)
        )
    }
}
