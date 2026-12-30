package com.mavka.magicstudiesapp.presentation.screens.music.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mavka.magicstudiesapp.domain.models.RepeatMode
import com.mavka.magicstudiesapp.presentation.screens.music.models.NowPlayingUi
import com.mavka.magicstudiesapp.presentation.screens.music.models.formatDurationMs
import com.mavka.magicstudiesapp.presentation.theme.ui.MagicColor

@Composable
fun BardPlayerCard(
    nowPlaying: NowPlayingUi?,
    positionMs: Long,
    onTogglePlayPause: () -> Unit,
    onPreviousTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val cardBackground = MagicColor.IronInk
    val artworkContainerColor = MagicColor.DeepNight
    val artworkBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val goldAccent = MagicColor.CandleLight
    val textGold = MagicColor.Parchment
    val textSubGold = MagicColor.OldPaper
    val textMuted = MagicColor.FadedGold
    val trackBgColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)

    val cardShape = RoundedCornerShape(20.dp)
    val artworkShape = MaterialTheme.shapes.extraLarge

    val titleText = nowPlaying?.title?.uppercase() ?: "NO TRACK SELECTED"
    val artistText = nowPlaying?.artist ?: "The Bard"
    val creditLineText = nowPlaying?.creditLine ?: "Select a track to begin"
    val isPlaying = nowPlaying?.isPlaying ?: false
    val isShuffleOn = nowPlaying?.shuffle ?: false
    val repeatMode = nowPlaying?.repeat ?: RepeatMode.OFF
    val volume = nowPlaying?.volume ?: 1f
    val durationMs = nowPlaying?.durationMs ?: 0L

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(cardBackground)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Album Artwork Box
            Box(
                modifier = Modifier
                    .size(135.dp)
                    .clip(artworkShape)
                    .background(artworkContainerColor)
                    .border(1.dp, artworkBorderColor, artworkShape),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = "Artwork",
                        tint = textMuted,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    // Equalizer Bar Graphic
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.height(24.dp)
                    ) {
                        val barHeights = listOf(8, 12, 16, 10, 14, 20, 12, 16, 24)
                        barHeights.forEach { height ->
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(height.dp)
                                    .clip(MaterialTheme.shapes.extraSmall)
                                    .background(textMuted.copy(alpha = 0.8f))
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Metadata Header
            Text(
                text = "NOW PLAYING",
                style = MaterialTheme.typography.bodySmall,
                color = textMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Track Title
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleMedium,
                color = textGold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Artist Name
            Text(
                text = artistText,
                style = MaterialTheme.typography.bodyLarge,
                color = textSubGold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(2.dp))

            // Credit Line / Genre
            Text(
                text = creditLineText,
                style = MaterialTheme.typography.bodyMedium,
                color = textMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Seek / Progress Bar
            val progressFraction = if (durationMs > 0) {
                (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
            } else 0f

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(trackBgColor)
                    .pointerInput(durationMs) {
                        detectTapGestures { offset ->
                            if (durationMs > 0) {
                                val fraction = (offset.x / size.width).coerceIn(0f, 1f)
                                onSeekTo((fraction * durationMs).toLong())
                            }
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(goldAccent)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Timestamps
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDurationMs(positionMs),
                    style = MaterialTheme.typography.bodySmall,
                    color = textMuted
                )
                Text(
                    text = formatDurationMs(durationMs),
                    style = MaterialTheme.typography.bodySmall,
                    color = textMuted
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Main Playback Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (isShuffleOn) textGold else textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(onClick = onPreviousTrack) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        tint = textGold,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Play / Pause Circle Button
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(goldAccent)
                        .clickable { onTogglePlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = cardBackground,
                        modifier = Modifier.size(32.dp)
                    )
                }

                IconButton(onClick = onNextTrack) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        tint = textGold,
                        modifier = Modifier.size(28.dp)
                    )
                }

                IconButton(onClick = onCycleRepeat) {
                    Icon(
                        imageVector = Icons.Default.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatMode != RepeatMode.OFF) textGold else textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Volume Bar Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Volume",
                    tint = textMuted,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .width(130.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(trackBgColor)
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val newVolume = (offset.x / size.width).coerceIn(0f, 1f)
                                onVolumeChange(newVolume)
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(volume.coerceIn(0f, 1f))
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(textSubGold)
                    )
                }
            }
        }
    }
}
