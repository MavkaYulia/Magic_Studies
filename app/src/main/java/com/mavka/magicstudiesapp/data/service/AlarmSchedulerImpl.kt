package com.mavka.magicstudiesapp.data.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.mavka.magicstudiesapp.data.receiver.TimerBroadcastReceiver
import com.mavka.magicstudiesapp.domain.provider.AlarmScheduler
import com.mavka.magicstudiesapp.domain.provider.TimerServiceController

class AlarmSchedulerImpl(
    private val context: Context,
) : AlarmScheduler {
    override fun scheduleAlarm(sessionId: Long, triggerAtEpochMs: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, TimerBroadcastReceiver::class.java).apply {
            putExtra(TimerBroadcastReceiver.EXTRA_SESSION_ID, sessionId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context, sessionId.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canScheduleExact = alarmManager.canScheduleExactAlarms()
        if (canScheduleExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtEpochMs, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtEpochMs, pendingIntent)
        }
    }

    override fun cancelAlarm(sessionId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, TimerBroadcastReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, sessionId.toInt(), intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}

class TimerServiceControllerImpl(
    private val context: Context,
) : TimerServiceController {
    override fun startService() {
        SessionTimerService.start(context)
    }

    override fun stopService() {
        SessionTimerService.stop(context)
    }
}
