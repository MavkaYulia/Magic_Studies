package com.mavka.magicstudiesapp.presentation.screens.timer.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavka.magicstudiesapp.presentation.theme.ui.MagicStudiesAppTheme

@Composable
fun MagicTimer(
    modifier: Modifier = Modifier,
    timeText: String,
    statusText: String,
    cycleText: String,
    progress: Float
) {
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier.size(320.dp),
        contentAlignment = Alignment.Center
    ) {
        // Drawing the circles and progress
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Dashed outer circle
            drawCircle(
                color = outlineVariant,
                style = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                )
            )

            // Solid inner circle (the one that progress follows)
            drawCircle(
                color = outlineVariant.copy(alpha = 0.5f),
                radius = size.minDimension / 2 - 20.dp.toPx(),
                style = Stroke(width = 1.dp.toPx())
            )

            // Progress arc
            drawArc(
                color = primary,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                style = Stroke(
                    width = 6.dp.toPx(),
                    cap = StrokeCap.Round
                ),
                size = size.copy(
                    width = size.width - 40.dp.toPx(),
                    height = size.height - 40.dp.toPx()
                ),
                topLeft = Offset(20.dp.toPx(), 20.dp.toPx())
            )
        }

        // Content inside
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = null,
                tint = onSurface,
                modifier = Modifier.size(28.dp)
            )

            Text(
                text = timeText,
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 90.sp),
                color = onSurface,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = statusText,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp),
                color = onSurface
            )

            Text(
                text = cycleText,
                style = MaterialTheme.typography.bodyLarge,
                color = onSurface.copy(alpha = 0.7f)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TimerScreenPreview() {
    MagicStudiesAppTheme {
        MagicTimer(
            timeText = "test",
            statusText = "uiState.timerLabel",
            cycleText = "Cycle talCycles}",
            progress = 0.3f
        )
    }
}
