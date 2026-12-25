package com.mavka.magicstudiesapp.data.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.mavka.magicstudiesapp.R
import com.mavka.magicstudiesapp.domain.timer.TimerEngine
import com.mavka.magicstudiesapp.domain.timer.TimerPhase
import com.mavka.magicstudiesapp.presentation.MainActivity
import com.mavka.magicstudiesapp.presentation.MagicApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

class SessionTimerService : Service() {

    private val timerEngine: TimerEngine by inject()

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var observationJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                timerEngine.stopTimer()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SKIP -> {
                timerEngine.skipPhase()
            }
            ACTION_TOGGLE_PAUSE -> {
                timerEngine.toggleTimer()
            }
        }

        startForeground(NOTIFICATION_ID, createNotification("Focus Session", "Starting timer..."))
        observeEngineState()
        return START_STICKY
    }

    private fun observeEngineState() {
        observationJob?.cancel()
        observationJob = serviceScope.launch {
            timerEngine.stateFlow.collectLatest { state ->
                if (state.phase == TimerPhase.Idle) {
                    stopSelf()
                } else {
                    val isOpenEnded = state.plan.isOpenEnded
                    val title = if (isOpenEnded) "Stopwatch Session Active" else "Focus Session Active"
                    val remainingTimeMillis = state.timeRemainingMs
                    val minutes = (remainingTimeMillis / 1000) / 60
                    val seconds = (remainingTimeMillis / 1000) % 60

                    val contentText = if (isOpenEnded) {
                        "Focus time running"
                    } else if (state.isPaused) {
                        "Paused (%02d:%02d)".format(minutes, seconds)
                    } else {
                        "Time remaining: %02d:%02d".format(minutes, seconds)
                    }
                    updateNotification(title, contentText)
                }
            }
        }
    }

    private fun updateNotification(title: String, contentText: String) {
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, createNotification(title, contentText))
    }

    private fun createNotification(title: String, contentText: String): Notification {
        val mainIntent = Intent(this, MainActivity::class.java)
        val mainPendingIntent = PendingIntent.getActivity(
            this, 0, mainIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, SessionTimerService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 1, stopIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = Intent(this, SessionTimerService::class.java).apply {
            action = ACTION_TOGGLE_PAUSE
        }
        val togglePendingIntent = PendingIntent.getService(
            this, 2, toggleIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val state = timerEngine.stateFlow.value
        val isOpenEnded = state.plan.isOpenEnded

        val builder = NotificationCompat.Builder(this, MagicApplication.TIMER_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(mainPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                if (state.isPaused) R.drawable.ic_clock else R.drawable.ic_chevron_right,
                if (state.isPaused) "Resume" else "Pause",
                togglePendingIntent
            )
            .addAction(R.drawable.ic_clock, "Stop", stopPendingIntent)

        if (isOpenEnded) {
            builder.setUsesChronometer(true)
        } else {
            val skipIntent = Intent(this, SessionTimerService::class.java).apply {
                action = ACTION_SKIP
            }
            val skipPendingIntent = PendingIntent.getService(
                this, 3, skipIntent, PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(R.drawable.ic_chevron_right, "Skip", skipPendingIntent)
        }

        return builder.build()
    }

    override fun onDestroy() {
        observationJob?.cancel()
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "com.mavka.magicstudiesapp.ACTION_STOP"
        const val ACTION_SKIP = "com.mavka.magicstudiesapp.ACTION_SKIP"
        const val ACTION_TOGGLE_PAUSE = "com.mavka.magicstudiesapp.ACTION_TOGGLE_PAUSE"

        fun start(context: Context) {
            val intent = Intent(context, SessionTimerService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, SessionTimerService::class.java)
            context.stopService(intent)
        }
    }
}
