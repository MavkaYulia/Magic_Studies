package com.mavka.magicstudiesapp.presentation.screens.music.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavka.magicstudiesapp.presentation.screens.music.models.PlaylistItemUi

@Composable
fun BardPlaylistList(
    playlists: List<PlaylistItemUi>,
    onPlaylistSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cardBgColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
    val cardBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val selectedBgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
    val selectedBorderColor = MaterialTheme.colorScheme.outline
    val iconBgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    val titleColor = MaterialTheme.colorScheme.onSurface
    val textMuted = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
    val dotGold = MaterialTheme.colorScheme.primary

    val cardShape = RoundedCornerShape(18.dp)
    val iconShape = MaterialTheme.shapes.large

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        playlists.forEach { playlist ->
            val isSelected = playlist.isActive
            val bg = if (isSelected) selectedBgColor else cardBgColor
            val border = if (isSelected) selectedBorderColor else cardBorderColor

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(bg)
                    .border(1.dp, border, cardShape)
                    .clickable { onPlaylistSelect(playlist.id) }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Icon Box
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(iconShape)
                            .background(iconBgColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = getEmojiForIconKey(playlist.iconKey),
                            fontSize = 22.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    // Title & Track Count Column
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = playlist.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = titleColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = playlist.trackCountText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = textMuted
                        )
                    }

                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotGold)
                        )
                    }
                }
            }
        }
    }
}

private fun getEmojiForIconKey(key: String): String {
    return when (key) {
        "tavern" -> "🍺"
        "monastery" -> "⛪"
        "forest" -> "🌲"
        "castle" -> "🏰"
        else -> "🎵"
    }
}
