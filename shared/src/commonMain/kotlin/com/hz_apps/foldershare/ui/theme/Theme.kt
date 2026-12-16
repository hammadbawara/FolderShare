package com.hz_apps.foldershare.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.materialkolor.PaletteStyle
import com.materialkolor.material3.rememberDynamicColorScheme

// Seed colors sampled directly from the app icon
private val BrandSeedColor = Color(0xFF0472F9)
private val BrandTertiarySeedColor = Color(0xFF42EFA0)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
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
    val defaultDarkColorScheme = rememberDynamicColorScheme(
        seedColor = BrandSeedColor,
        isDark = true,
        tertiary = BrandTertiarySeedColor,
        style = PaletteStyle.TonalSpot
    )
    val defaultLightColorScheme = rememberDynamicColorScheme(
        seedColor = BrandSeedColor,
        isDark = false,
        tertiary = BrandTertiarySeedColor,
        style = PaletteStyle.TonalSpot
    )

    val colorScheme = rememberPlatformColorScheme(
        darkTheme = darkTheme,
        dynamicColor = dynamicColor,
        defaultDarkColorScheme = defaultDarkColorScheme,
        defaultLightColorScheme = defaultLightColorScheme
    )

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = AppShapes
    ) {
        CompositionLocalProvider(LocalRippleConfiguration provides AppRippleConfiguration) {
            content()
        }
    }
}
