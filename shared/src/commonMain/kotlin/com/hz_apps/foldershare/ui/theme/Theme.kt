package com.hz_apps.foldershare.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val BaseBlue = Color(0xFF2563EB)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFADC6FF),
)

private val LightColorScheme = lightColorScheme(
    primary = BaseBlue,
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

    MaterialTheme(
        colorScheme = colorScheme
    ) {
        CompositionLocalProvider(LocalRippleConfiguration provides AppRippleConfiguration) {
            content()
        }
    }
}
