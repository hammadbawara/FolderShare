package com.hz_apps.foldershare.feature.share.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

data class PermissionClusterIcons(
    val center: ImageVector,
    val topLeft: ImageVector,
    val topRight: ImageVector,
    val bottomLeft: ImageVector,
    val bottomRight: ImageVector
)

@Composable
fun FullScreenPermissionView(
    title: String,
    subtitle: String,
    icons: PermissionClusterIcons,
    whyText: String? = null,
    grantButtonText: String = "Grant Permission",
    skipButtonText: String? = "Skip / Not now",
    onGrantClick: () -> Unit,
    onSkipClick: (() -> Unit)? = null,
    onDismissRequest: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 28.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 340.dp)
                        )

                        if (whyText != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = whyText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(max = 320.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        PermissionIconCluster(icons = icons)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        if (skipButtonText != null && onSkipClick != null) {
                            TextButton(
                                onClick = onSkipClick,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = skipButtonText,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        Button(
                            onClick = onGrantClick,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 32.dp, vertical = 16.dp),
                            modifier = Modifier.defaultMinSize(minWidth = 210.dp, minHeight = 52.dp)
                        ) {
                            Text(
                                text = grantButtonText,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionIconCluster(
    icons: PermissionClusterIcons
) {
    Box(
        modifier = Modifier.size(260.dp),
        contentAlignment = Alignment.Center
    ) {
        // Top-right decorative tilted tile
        DecorativeIconTile(
            icon = icons.topRight,
            tileSize = 84.dp,
            iconSize = 36.dp,
            shape = RoundedCornerShape(22.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            iconTint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier
                .offset(x = 68.dp, y = (-34).dp)
                .rotate(14f)
        )

        // Top-left decorative circle
        DecorativeIconTile(
            icon = icons.topLeft,
            tileSize = 56.dp,
            iconSize = 26.dp,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.offset(x = (-82).dp, y = (-58).dp)
        )

        // Bottom-left decorative rounded badge
        DecorativeIconTile(
            icon = icons.bottomLeft,
            tileSize = 54.dp,
            iconSize = 24.dp,
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            iconTint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier
                .offset(x = (-78).dp, y = 44.dp)
                .rotate(-12f)
        )

        // Center hero tilted tile
        DecorativeIconTile(
            icon = icons.center,
            tileSize = 132.dp,
            iconSize = 62.dp,
            shape = RoundedCornerShape(32.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            iconTint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.rotate(-10f)
        )

        // Bottom-right decorative circle
        DecorativeIconTile(
            icon = icons.bottomRight,
            tileSize = 64.dp,
            iconSize = 28.dp,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            iconTint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.offset(x = 76.dp, y = 48.dp)
        )
    }
}

@Composable
private fun DecorativeIconTile(
    icon: ImageVector,
    tileSize: Dp,
    iconSize: Dp,
    shape: Shape,
    containerColor: Color,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(tileSize),
        shape = shape,
        color = containerColor
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
