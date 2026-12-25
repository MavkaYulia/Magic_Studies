package com.mavka.magicstudiesapp.presentation.theme.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavka.magicstudiesapp.R
import com.mavka.magicstudiesapp.presentation.theme.ui.ColorPalette
import com.mavka.magicstudiesapp.presentation.theme.ui.MagicStudiesAppTheme
import java.util.Locale

@Composable
fun MagicPathCard(
    title: String,
    image: Int,
    priority: MagicPriority? = null,
    urgentCount: Int = 0,
    progress: Float,
    color: Color,
    completedQuestsCount: Int,
    totalQuestsCount: Int,
    totalPlannedTimeMinutes: Int,
    totalFocusTimeMinutes: Long = 0,
    taskRemaining: Int,
    onDetailsClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayHoursText = if (totalFocusTimeMinutes > 0) {
        val hoursDouble = totalFocusTimeMinutes / 60.0
        if (totalFocusTimeMinutes % 60 == 0L) {
            "${totalFocusTimeMinutes / 60}h"
        } else {
            String.format(Locale.getDefault(), "%.1fh", hoursDouble)
        }
    } else if (totalPlannedTimeMinutes > 0) {
        val hoursDouble = totalPlannedTimeMinutes / 60.0
        if (totalPlannedTimeMinutes % 60 == 0) {
            "${totalPlannedTimeMinutes / 60}h"
        } else {
            String.format(Locale.getDefault(), "%.1fh", hoursDouble)
        }
    } else {
        "0h"
    }

    val isUrgent = urgentCount > 0 || priority == MagicPriority.URGENT

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onDetailsClicked() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MagicIconPlate(
                icon = image,
                size = 52.dp
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (isUrgent) {
                        val countLabel = if (urgentCount > 0) "$urgentCount urgent" else "1 urgent"
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = countLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Progress bar
                MagicProgressBar(
                    progress = progress,
                    color = color,
                    modifier = Modifier.height(6.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "$completedQuestsCount/$totalQuestsCount quests",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Text(
                            text = displayHoursText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                        )
                    }

                    Text(
                        text = "$taskRemaining remaining",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = color
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MagicPathCardPreview() {
    MagicStudiesAppTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            MagicPathCard(
                title = "Alchemy",
                image = R.drawable.img_magic_1,
                priority = MagicPriority.URGENT,
                urgentCount = 1,
                progress = 0.5f,
                color = ColorPalette.getAt(4),
                completedQuestsCount = 2,
                totalQuestsCount = 4,
                totalPlannedTimeMinutes = 1470,
                totalFocusTimeMinutes = 1470,
                taskRemaining = 2,
                onDetailsClicked = {}
            )
        }
    }
}
