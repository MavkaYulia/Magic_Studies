package com.mavka.magicstudiesapp.presentation.screens.timer.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mavka.magicstudiesapp.presentation.theme.ui.MagicTypography

// Colors inspired by the design
val TimerBrown = Color(0xFF312117)
val TimerGold = Color(0xFFBB9A4C)
val TimerBeige = Color(0xFFE6D9B4)
val TimerBackground = Color(0xFFF1E6C9)

@Composable
fun PomodoroTimer(
    modifier: Modifier = Modifier,
    timeText: String,
    statusText: String,
    cycleText: String,
    progress: Float
) {
    Box(
        modifier = modifier.size(320.dp),
        contentAlignment = Alignment.Center
    ) {
        // Drawing the circles and progress
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Dashed outer circle
            drawCircle(
                color = TimerBeige,
                style = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                )
            )
            
            // Solid inner circle (the one that progress follows)
            drawCircle(
                color = TimerBeige.copy(alpha = 0.5f),
                radius = size.minDimension / 2 - 20.dp.toPx(),
                style = Stroke(width = 1.dp.toPx())
            )

            // Progress arc
            drawArc(
                color = TimerGold,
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
                tint = TimerBrown,
                modifier = Modifier.size(28.dp)
            )
            
            Text(
                text = timeText,
                fontSize = 90.sp, // Slightly larger
                color = TimerBrown,
                fontFamily = MagicTypography.MedievalFontFamily,
                fontWeight = FontWeight.Bold
            )
            
            Text(
                text = statusText,
                fontSize = 20.sp, // Slightly larger
                color = TimerBrown,
                fontFamily = MagicTypography.MedievalFontFamily
            )
            
            Text(
                text = cycleText,
                fontSize = 16.sp, // Slightly larger
                color = TimerBrown.copy(alpha = 0.7f),
                fontFamily = MagicTypography.MedievalFontFamily
            )
        }
    }
}

@Composable
fun StatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    value: String,
    label: String
) {
    Card(
        modifier = modifier.height(140.dp),
        colors = CardDefaults.cardColors(containerColor = TimerBeige.copy(alpha = 0.15f)),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, TimerBeige)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TimerGold,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = TimerBrown,
                fontFamily = MagicTypography.MedievalFontFamily
            )
            Text(
                text = label,
                fontSize = 14.sp,
                color = TimerBrown.copy(alpha = 0.8f),
                fontFamily = MagicTypography.MedievalFontFamily
            )
        }
    }
}

@Composable
fun TimerControlButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLarge: Boolean = false,
    backgroundColor: Color = TimerBeige.copy(alpha = 0.5f)
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(if (isLarge) 90.dp else 65.dp)
            .clip(CircleShape)
            .background(backgroundColor)
            .then(
                if (isLarge) Modifier.border(2.dp, TimerBrown.copy(alpha = 0.1f), CircleShape)
                else Modifier
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = TimerBrown,
            modifier = Modifier.size(if (isLarge) 48.dp else 28.dp)
        )
    }
}

@Composable
fun CycleIndicator(
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (isSelected) TimerBeige else Color.Transparent)
            .border(1.dp, TimerBeige, RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .border(1.dp, TimerBrown, CircleShape)
                .padding(2.dp)
        ) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(TimerBrown)
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = TimerBrown,
            fontFamily = MagicTypography.MedievalFontFamily
        )
    }
}
