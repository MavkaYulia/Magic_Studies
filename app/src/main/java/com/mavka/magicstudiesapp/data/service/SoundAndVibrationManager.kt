package com.mavka.magicstudiesapp.data.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.mavka.magicstudiesapp.R
import com.mavka.magicstudiesapp.domain.repository.TimerSettingsRepository
import kotlinx.coroutines.flow.first

class SoundAndVibrationManager(
    private val context: Context,
    private val timerSettingsRepository: TimerSettingsRepository,
) {
    suspend fun playChimeAndVibrate() {
        val (autoStartRest, _, _, soundEnabled, vibrationEnabled) = timerSettingsRepository.settingsFlow.first()
        if (vibrationEnabled) {
            triggerVibration()
        }
        if (soundEnabled) {
            playChime()
        }
    }

    private fun triggerVibration() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager =
                    context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }

            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 400, 150, 400), -1))
        } catch (_: Exception) {
        }
    }

    private fun playChime() {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val focusRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(audioAttributes)
                .build()
        } else null

        if ((Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) && (focusRequest != null)) {
            audioManager.requestAudioFocus(focusRequest)
        }

        try {
            val mediaPlayer = MediaPlayer.create(context, R.raw.chime, audioAttributes, 0)
            if (mediaPlayer != null) {
                mediaPlayer.setOnCompletionListener { mp ->
                    mp.release()
                    if ((Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) && (focusRequest != null)) {
                        audioManager.abandonAudioFocusRequest(focusRequest)
                    }
                }
                mediaPlayer.start()
                return
            }
        } catch (_: Exception) {
        }

        try {
            val defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = RingtoneManager.getRingtone(context, defaultUri)
            ringtone?.audioAttributes = audioAttributes
            ringtone?.play()
        } catch (_: Exception) {
        }
    }
}
