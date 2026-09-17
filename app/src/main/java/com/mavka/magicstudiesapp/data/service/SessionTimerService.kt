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
        startForeground(NOTIFICATION_ID, createNotification("Starting timer..."))
        observeSession()
        return START_STICKY
    }

    private fun observeSession() {
        observationJob?.cancel()
        observationJob = serviceScope.launch {
            combine(
                sessionRepository.observeActiveSession(),
                sessionProvider.observeRemainingTimeMillis()
            ) { session, remainingTime ->
                session to remainingTime
            }.collect { (session, remainingTime) ->
                if (session == null) {
                    stopSelf()
                } else {
                    updateNotification(remainingTime)
                    scheduleAlarmIfNeeded(session)
                }
            }
        }
    }

    private fun updateNotification(remainingTimeMillis: Long) {
        val minutes = (remainingTimeMillis / 1000) / 60
        val seconds = (remainingTimeMillis / 1000) % 60
        val contentText = "Time remaining: %02d:%02d".format(minutes, seconds)
        
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, createNotification(contentText))
    }

    private fun createNotification(contentText: String): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, MagicApplication.TIMER_CHANNEL_ID)
            .setContentTitle("Study Session Active")
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_launcher_foreground) // Use appropriate icon
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun scheduleAlarmIfNeeded(session: SessionModel) {
        val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, TimerBroadcastReceiver::class.java).apply {
            putExtra(TimerBroadcastReceiver.EXTRA_SESSION_ID, session.id)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            this, session.id.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val plannedEnd = session.startAt.plus(Duration.ofMinutes(session.plannedDurationMinutes.toLong()))
        val triggerAtMillis = plannedEnd.toEpochMilli()

        if (Instant.now().isBefore(plannedEnd)) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    override fun onDestroy() {
        observationJob?.cancel()
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        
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
