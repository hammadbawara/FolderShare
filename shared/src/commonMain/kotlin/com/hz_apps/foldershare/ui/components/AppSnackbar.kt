package com.hz_apps.foldershare.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

@Immutable
data class AppSnackbarColors(
    val containerColor: Color,
    val contentColor: Color,
    val actionColor: Color,
    val accentColor: Color
)

object AppSnackbarDefaults {
    val shape = RoundedCornerShape(12.dp)

    @Composable
    fun colors(isError: Boolean = false): AppSnackbarColors {
        val colorScheme = MaterialTheme.colorScheme
        if (isError) {
            return AppSnackbarColors(
                containerColor = colorScheme.errorContainer,
                contentColor = colorScheme.onErrorContainer,
                actionColor = colorScheme.error,
                accentColor = colorScheme.error
            )
        }
        val isDark = colorScheme.surface.luminance() < 0.5f
        return if (isDark) {
            AppSnackbarColors(
                containerColor = colorScheme.surfaceContainerHighest,
                contentColor = colorScheme.onSurface,
                actionColor = colorScheme.primary,
                accentColor = colorScheme.primary
            )
        } else {
            AppSnackbarColors(
                containerColor = colorScheme.inverseSurface,
                contentColor = colorScheme.inverseOnSurface,
                actionColor = colorScheme.inversePrimary,
                accentColor = colorScheme.inversePrimary
            )
        }
    }
}

/**
 * Shared [SnackbarHost] wrapper that uses dark-friendly surface colors in dark theme
 * instead of Material 3's light `inverseSurface` default.
 */
@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    snackbar: @Composable (SnackbarData) -> Unit = { data ->
        val colors = AppSnackbarDefaults.colors()
        Snackbar(
            snackbarData = data,
            shape = AppSnackbarDefaults.shape,
            containerColor = colors.containerColor,
            contentColor = colors.contentColor,
            actionColor = colors.actionColor
        )
    }
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier,
        snackbar = snackbar
    )
}
