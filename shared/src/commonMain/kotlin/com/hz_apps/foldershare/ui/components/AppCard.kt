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

object AppFocusDefaults {
    @Composable
    fun containerColor(
        isFocused: Boolean,
        isHovered: Boolean,
        restingColor: Color = MaterialTheme.colorScheme.surfaceContainer
    ): Color = when {
        isFocused -> MaterialTheme.colorScheme.surfaceContainerHighest
        isHovered -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> restingColor
    }

    @Composable
    fun border(
        isFocused: Boolean,
        isHovered: Boolean,
        restingBorder: BorderStroke? = AppCardDefaults.border()
    ): BorderStroke? = when {
        isFocused -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
        isHovered -> restingBorder?.let {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        }
        else -> restingBorder
    }

    @Composable
    fun borderColor(
        isFocused: Boolean,
        isHovered: Boolean,
        restingColor: Color = Color.Transparent
    ): Color = when {
        isFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        isHovered && restingColor != Color.Transparent -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        else -> restingColor
    }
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
