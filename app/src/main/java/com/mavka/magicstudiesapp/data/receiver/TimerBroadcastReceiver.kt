package com.mavka.magicstudiesapp.data.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mavka.magicstudiesapp.data.service.SoundAndVibrationManager
import com.mavka.magicstudiesapp.domain.repository.SessionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class TimerBroadcastReceiver : BroadcastReceiver(), KoinComponent {

    private val sessionRepository: SessionRepository by inject()
    private val soundAndVibrationManager: SoundAndVibrationManager by inject()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        val sessionId = intent.getLongExtra(EXTRA_SESSION_ID, -1L)
        if (sessionId == -1L) return

        scope.launch {
            sessionRepository.finishSession(sessionId)
            soundAndVibrationManager.playChimeAndVibrate()
        }
    }

    companion object {
        const val EXTRA_SESSION_ID = "extra_session_id"
    }
}
