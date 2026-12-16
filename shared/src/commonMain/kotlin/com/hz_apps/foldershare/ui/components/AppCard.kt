package com.hz_apps.foldershare.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object AppCardDefaults {
    val BorderWidth: Dp = 1.dp

    @Composable
    fun containerColor(elevated: Boolean = false): Color =
        if (elevated) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }

    @Composable
    fun border(
        color: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
        width: Dp = BorderWidth
    ): BorderStroke = BorderStroke(width, color)
}

/**
 * Standard surface card used across the app to keep elevation, container tones,
 * corner radius, and hairline borders consistent.
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    elevated: Boolean = false,
    shape: Shape = MaterialTheme.shapes.large,
    containerColor: Color = AppCardDefaults.containerColor(elevated),
    border: BorderStroke? = AppCardDefaults.border(),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = CardDefaults.cardColors(containerColor = containerColor)
    if (onClick != null) {
        Card(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
            shape = shape,
            colors = colors,
            border = border,
            content = content
        )
    } else {
        Card(
            modifier = modifier,
            shape = shape,
            colors = colors,
            border = border,
            content = content
        )
    }
}
