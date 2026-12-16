package com.hz_apps.foldershare.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class AppBadgeTone {
    Primary,
    Secondary,
    Tertiary,
    Neutral,
    Error
}

/**
 * Reusable semantic pill/tag badge backed strictly by [MaterialTheme.colorScheme] roles.
 */
@Composable
fun AppBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: AppBadgeTone = AppBadgeTone.Neutral,
    showDot: Boolean = false,
    shape: Shape = if (showDot) CircleShape else MaterialTheme.shapes.extraSmall
) {
    val containerColor = when (tone) {
        AppBadgeTone.Primary -> MaterialTheme.colorScheme.primaryContainer
        AppBadgeTone.Secondary -> MaterialTheme.colorScheme.secondaryContainer
        AppBadgeTone.Tertiary -> MaterialTheme.colorScheme.tertiaryContainer
        AppBadgeTone.Neutral -> MaterialTheme.colorScheme.surfaceContainerHighest
        AppBadgeTone.Error -> MaterialTheme.colorScheme.errorContainer
    }
    val contentColor = when (tone) {
        AppBadgeTone.Primary -> MaterialTheme.colorScheme.onPrimaryContainer
        AppBadgeTone.Secondary -> MaterialTheme.colorScheme.onSecondaryContainer
        AppBadgeTone.Tertiary -> MaterialTheme.colorScheme.onTertiaryContainer
        AppBadgeTone.Neutral -> MaterialTheme.colorScheme.onSurfaceVariant
        AppBadgeTone.Error -> MaterialTheme.colorScheme.onErrorContainer
    }
    val dotColor = when (tone) {
        AppBadgeTone.Primary -> MaterialTheme.colorScheme.primary
        AppBadgeTone.Secondary -> MaterialTheme.colorScheme.secondary
        AppBadgeTone.Tertiary -> MaterialTheme.colorScheme.tertiary
        AppBadgeTone.Neutral -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        AppBadgeTone.Error -> MaterialTheme.colorScheme.error
    }

    val horizontalPadding = if (showDot) 10.dp else 8.dp
    val verticalPadding = if (showDot) 4.dp else 3.dp
    val textStyle = if (showDot) {
        MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium)
    } else {
        MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
    }

    Row(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = textStyle,
            color = contentColor
        )
    }
}
