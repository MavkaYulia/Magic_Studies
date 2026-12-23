package com.mavka.magicstudiesapp.data.service

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.mavka.magicstudiesapp.R
import com.mavka.magicstudiesapp.data.receiver.TimerBroadcastReceiver
import com.mavka.magicstudiesapp.domain.models.SessionModel
import com.mavka.magicstudiesapp.domain.provider.SessionProvider
import com.mavka.magicstudiesapp.domain.repository.SessionRepository
import com.mavka.magicstudiesapp.presentation.MainActivity
import com.mavka.magicstudiesapp.presentation.MagicApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import java.time.Duration
import java.time.Instant

class SessionTimerService : Service() {

    private val sessionRepository: SessionRepository by inject()
    private val sessionProvider: SessionProvider by inject()

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var observationJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                serviceScope.launch {
                    val activeSession = sessionRepository.getActiveSession()
                    if (activeSession?.isOpenEnded == true) {
                        sessionRepository.finishSession(activeSession.id)
                    } else if (activeSession != null) {
                        sessionRepository.interruptSession(activeSession.id)
                    }
                    stopSelf()
                }
                return START_NOT_STICKY
            }
            ACTION_SKIP -> {
                serviceScope.launch {
                    val activeSession = sessionRepository.getActiveSession()
                    if (activeSession != null) {
                        sessionRepository.finishSession(activeSession.id)
                    }
                }
            }
        }

        startForeground(NOTIFICATION_ID, createNotification(null, "Focusing", "Starting timer..."))
        observeSession()
        return START_STICKY
    }

    private fun observeSession() {
        observationJob?.cancel()
        observationJob = serviceScope.launch {
            combine(
                sessionRepository.observeActiveSession(),
                sessionProvider.observeRemainingTimeMillis(),
            ) { session, remainingTime ->
                session to remainingTime
            }.collect { (session, remainingTime) ->
                if (session == null) {
                    stopSelf()
                } else {
                    val title = if (session.isOpenEnded) "Stopwatch Session Active" else "Focus Session Active"
                    val contentText = if (session.isOpenEnded) {
                        "Focus time running"
                    } else {
                        val minutes = (remainingTime / 1000) / 60
                        val seconds = (remainingTime / 1000) % 60
                        "Time remaining: %02d:%02d".format(minutes, seconds)
                    }
                    updateNotification(session, title, contentText)
                    scheduleAlarmIfNeeded(session)
                }
            }
        }
    }

    private fun updateNotification(session: SessionModel, title: String, contentText: String) {
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, createNotification(session, title, contentText))
    }

    private fun createNotification(session: SessionModel?, title: String, contentText: String): Notification {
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

        val builder = NotificationCompat.Builder(this, MagicApplication.TIMER_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(mainPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(R.drawable.ic_clock, "Stop", stopPendingIntent)

        if ((session != null) && session.isOpenEnded) {
            builder.setUsesChronometer(true)
                .setWhen(session.startAt.toEpochMilli())
        } else if ((session != null) && !session.isOpenEnded) {
            val skipIntent = Intent(this, SessionTimerService::class.java).apply {
                action = ACTION_SKIP
            }
            val skipPendingIntent = PendingIntent.getService(
                this, 2, skipIntent, PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(R.drawable.ic_chevron_right, "Skip", skipPendingIntent)
        }

        return builder.build()
    }

    private fun scheduleAlarmIfNeeded(session: SessionModel) {
        val plannedMinutes = session.plannedDurationMinutes ?: return
        val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, TimerBroadcastReceiver::class.java).apply {
            putExtra(TimerBroadcastReceiver.EXTRA_SESSION_ID, session.id)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            this, session.id.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val plannedEnd = session.startAt.plus(Duration.ofMinutes(plannedMinutes.toLong()))
        val triggerAtMillis = plannedEnd.toEpochMilli()

        if (Instant.now().isBefore(plannedEnd)) {
            val canScheduleExact = alarmManager.canScheduleExactAlarms()
            if (canScheduleExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }
    }

    override fun onDestroy() {
        observationJob?.cancel()
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "com.mavka.magicstudiesapp.ACTION_STOP"
        const val ACTION_SKIP = "com.mavka.magicstudiesapp.ACTION_SKIP"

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
