package com.mavka.magicstudiesapp.presentation.screens.timer.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Timer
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
    cycleText: String = "",
    progress: Float
) {
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val progressColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
    val onSurface = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier.size(290.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Inner dashed circle
            drawCircle(
                color = outlineVariant,
                radius = size.minDimension / 2 - 28.dp.toPx(),
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                )
            )

            // Outer progress track background
            drawCircle(
                color = outlineVariant.copy(alpha = 0.3f),
                radius = size.minDimension / 2 - 10.dp.toPx(),
                style = Stroke(width = 4.dp.toPx())
            )

            // Outer progress arc
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                style = Stroke(
                    width = 6.dp.toPx(),
                    cap = StrokeCap.Round
                ),
                size = size.copy(
                    width = size.width - 20.dp.toPx(),
                    height = size.height - 20.dp.toPx()
                ),
                topLeft = Offset(10.dp.toPx(), 10.dp.toPx())
            )
        }

        // Content inside
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Outlined.Timer,
                contentDescription = null,
                tint = onSurface.copy(alpha = 0.8f),
                modifier = Modifier.size(26.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = timeText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = onSurface
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = statusText,
                style = MaterialTheme.typography.titleMedium,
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
            timeText = "25:00",
            statusText = "Ready to begin",
            cycleText = "",
            progress = 0.3f
        )
    }
}
