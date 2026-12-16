package com.hz_apps.foldershare.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

@Composable
fun StatusDot(
    isOnline: Boolean,
    modifier: Modifier = Modifier
) {
    val dotColor = if (isOnline) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    Box(
        modifier = modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(dotColor)
    )
}

@Composable
fun StatusBadge(
    isRunning: Boolean,
    text: String? = null,
    modifier: Modifier = Modifier
) {
    val badgeText = text ?: if (isRunning) "Running" else "Stopped"
    AppBadge(
        text = badgeText,
        tone = if (isRunning) AppBadgeTone.Tertiary else AppBadgeTone.Neutral,
        showDot = true,
        modifier = modifier
    )
}
