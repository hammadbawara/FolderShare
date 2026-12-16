package com.hz_apps.foldershare.feature.share.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hz_apps.foldershare.data.database.FolderConfigEntity
import com.hz_apps.foldershare.ui.components.AppBadge
import com.hz_apps.foldershare.ui.components.AppBadgeTone
import com.hz_apps.foldershare.ui.components.AppCard
import com.hz_apps.foldershare.ui.components.AppIconBadge
import com.hz_apps.foldershare.ui.components.AppIconBadgeSize
import com.hz_apps.foldershare.ui.components.AppIconBadgeTone

@Composable
fun SharedFolderCard(
    folder: FolderConfigEntity,
    onClick: () -> Unit,
    onConfigureClick: () -> Unit,
    onToggleShareClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    val isShared = folder.isShared
    val vectorIcon = getFolderVectorIcon(folder.name, folder.iconEmoji)

    val cardAlpha by animateFloatAsState(if (isShared) 1.0f else 0.6f)

    val containerColor by animateColorAsState(
        if (isShared) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    )

    AppCard(
        onClick = onClick,
        containerColor = containerColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .alpha(cardAlpha),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconBadge(
                icon = vectorIcon,
                contentDescription = null,
                tone = if (isShared) AppIconBadgeTone.Primary else AppIconBadgeTone.Muted,
                size = AppIconBadgeSize.Medium
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = folder.path,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)
                )

                val badgeTone = when {
                    !isShared -> AppBadgeTone.Neutral
                    folder.isReadAllowed && folder.isWriteAllowed -> AppBadgeTone.Tertiary
                    folder.isReadAllowed -> AppBadgeTone.Secondary
                    else -> AppBadgeTone.Error
                }
                val label = when {
                    !isShared -> "Paused"
                    folder.isReadAllowed && folder.isWriteAllowed -> "Read & Write"
                    folder.isReadAllowed -> "Read Only"
                    folder.isWriteAllowed -> "Write Only"
                    else -> "No Access"
                }

                AppBadge(
                    text = label,
                    tone = badgeTone
                )
            }

            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Folder options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Configure") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            showMenu = false
                            onConfigureClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isShared) "Pause Sharing" else "Resume Sharing") },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isShared) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            showMenu = false
                            onToggleShareClick()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Remove Folder",
                                color = MaterialTheme.colorScheme.error
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            showMenu = false
                            onDeleteClick()
                        }
                    )
                }
            }
        }
    }
}
