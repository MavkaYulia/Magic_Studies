package com.mavka.magicstudiesapp.domain.provider

interface AlarmScheduler {
    fun scheduleAlarm(sessionId: Long, triggerAtEpochMs: Long)
    fun cancelAlarm(sessionId: Long)
}

interface TimerServiceController {
    fun startService()
    fun stopService()
}
