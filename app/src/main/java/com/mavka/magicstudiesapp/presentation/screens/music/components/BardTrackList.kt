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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mavka.magicstudiesapp.presentation.screens.music.models.TrackItemUi

@Composable
fun BardTrackList(
    tracks: List<TrackItemUi>,
    onTrackSelect: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val containerBgColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
    val containerBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val playingBgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
    val playingTextColor = MaterialTheme.colorScheme.primary
    val normalTitleColor = MaterialTheme.colorScheme.onSurface
    val textMuted = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
    val favoriteRed = MaterialTheme.colorScheme.secondary
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)

    val containerShape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(containerBgColor)
            .border(1.dp, containerBorderColor, containerShape)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            tracks.forEachIndexed { index, track ->
                val isCurrentPlaying = track.isCurrent
                val itemBg = if (isCurrentPlaying) playingBgColor else Color.Transparent
                val titleColor = if (isCurrentPlaying) playingTextColor else normalTitleColor
                val numberColor = if (isCurrentPlaying) playingTextColor else textMuted

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(itemBg)
                        .clickable { onTrackSelect(track.id) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Number Column
                    Text(
                        text = track.index.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = numberColor,
                        modifier = Modifier.width(28.dp)
                    )

                    // Title & Subtitle Column
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = titleColor
                        )
                        Text(
                            text = track.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = textMuted
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Favorite Button
                    IconButton(
                        onClick = { onToggleFavorite(track.id) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (track.isFavorite) favoriteRed else textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Duration Text
                    Text(
                        text = track.durationText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = textMuted
                    )
                }

                if (index < tracks.lastIndex) {
                    HorizontalDivider(color = dividerColor, thickness = 1.dp)
                }
            }
        }
    }
}
