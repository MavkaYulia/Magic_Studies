package com.mavka.magicstudiesapp.presentation.screens.timer.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun MagicStillStudyingDialog(
    startAt: Instant,
    onKeepGoing: () -> Unit,
    onStopNow: () -> Unit,
    onStopAtTime: (Instant) -> Unit,
    onDismiss: () -> Unit
) {
    var showCustomTimePicker by remember { mutableStateOf(false) }

    if (!showCustomTimePicker) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Text(
                    text = "STILL STUDYING?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = "Your stopwatch has been running for a while. Are you still actively studying?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                )
            },
            confirmButton = {
                Button(
                    onClick = onKeepGoing,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Keep Going")
                }
            },
            dismissButton = {
                Row {
                    OutlinedButton(onClick = { showCustomTimePicker = true }) {
                        Text("Stop at...")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onStopNow) {
                        Text("Stop Now")
                    }
                }
            }
        )
    } else {
        val now = Instant.now()
        val formatter = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())

        AlertDialog(
            onDismissRequest = { showCustomTimePicker = false },
            title = {
                Text(
                    text = "CHOOSE END TIME",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "Session started at ${formatter.format(startAt)}. Pick an estimated finish time between start and now (${formatter.format(now)}).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Recorded end time: ${formatter.format(now.minusSeconds(1800))}", // 30m ago option sample
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onStopAtTime(now.minusSeconds(1800))
                }) {
                    Text("Confirm 30m Ago")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
