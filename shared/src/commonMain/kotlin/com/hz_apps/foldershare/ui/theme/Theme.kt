package com.hz_apps.foldershare.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class ExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
)

private val DarkExtendedColors = ExtendedColors(
    success = Color(0xFF42EFA0),
    onSuccess = Color(0xFF003820),
    successContainer = Color(0xFF0D3A29),
    onSuccessContainer = Color(0xFFB7FAD9),
)

private val LightExtendedColors = ExtendedColors(
    success = Color(0xFF0B875B),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFC8F7E3),
    onSuccessContainer = Color(0xFF002E1C),
)

val LocalExtendedColors = staticCompositionLocalOf { DarkExtendedColors }

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF5EB2FF),
    onPrimary = Color(0xFF002F5C),
    primaryContainer = Color(0xFF0A3A6B),
    onPrimaryContainer = Color(0xFFCBE6FF),
    secondary = Color(0xFF6AD5DE),
    onSecondary = Color(0xFF00363C),
    secondaryContainer = Color(0xFF143A42),
    onSecondaryContainer = Color(0xFFC2F0F4),
    tertiary = Color(0xFF42EFA0),
    onTertiary = Color(0xFF003820),
    tertiaryContainer = Color(0xFF0D3A29),
    onTertiaryContainer = Color(0xFFB7FAD9),
    background = Color(0xFF0D1117),
    onBackground = Color(0xFFE6EDF5),
    surface = Color(0xFF0D1117),
    onSurface = Color(0xFFE6EDF5),
    surfaceVariant = Color(0xFF1E2633),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF080B0F),
    surfaceContainerLow = Color(0xFF12171F),
    surfaceContainer = Color(0xFF171D27),
    surfaceContainerHigh = Color(0xFF1E2532),
    surfaceContainerHighest = Color(0xFF262F3F),
    outline = Color(0xFF3B4659),
    outlineVariant = Color(0xFF263040),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF5C1A1B),
    onErrorContainer = Color(0xFFFFDAD6),
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0472F9),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6EAFF),
    onPrimaryContainer = Color(0xFF00244D),
    secondary = Color(0xFF0E7F8C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCFF3F7),
    onSecondaryContainer = Color(0xFF002E33),
    tertiary = Color(0xFF0B875B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC8F7E3),
    onTertiaryContainer = Color(0xFF002E1C),
    background = Color(0xFFF5F8FC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFF5F8FC),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE6EEF7),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEEF3F9),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE6EEF7),
    surfaceContainerHighest = Color(0xFFDCE6F2),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFD5DFEC),
)

private val AppRippleConfiguration = RippleConfiguration(
    color = Color.Unspecified,
    rippleAlpha = RippleAlpha(
        draggedAlpha = 0.16f,
        focusedAlpha = 0.36f,
        hoveredAlpha = 0.14f,
        pressedAlpha = 0.24f,
    )
)

@Composable
fun FolderShareTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = rememberPlatformColorScheme(
        darkTheme = darkTheme,
        dynamicColor = dynamicColor,
        defaultDarkColorScheme = DarkColorScheme,
        defaultLightColorScheme = LightColorScheme
    )
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    MaterialTheme(
        colorScheme = colorScheme
    ) {
        CompositionLocalProvider(
            LocalRippleConfiguration provides AppRippleConfiguration,
            LocalExtendedColors provides extendedColors
        ) {
            content()
        }
    }
}
