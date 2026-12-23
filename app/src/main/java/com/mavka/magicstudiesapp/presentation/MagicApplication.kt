package com.mavka.magicstudiesapp.presentation

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.mavka.magicstudiesapp.domain.usecase.RecoverZombieSessionsUseCase
import com.mavka.magicstudiesapp.koin.module.dataModule
import com.mavka.magicstudiesapp.koin.module.uiModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext.startKoin

class MagicApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        startKoin {
            androidContext(this@MagicApplication)
            modules(dataModule(applicationScope), uiModule)
        }

        recoverSessions()
    }

    private fun recoverSessions() {
        applicationScope.launch {
            val recoverUseCase: RecoverZombieSessionsUseCase = get()
            recoverUseCase()
        }
    }

    private fun createNotificationChannel() {
        val name = "Study Timer"
        val descriptionText = "Active study session timer"
        val importance = NotificationManager.IMPORTANCE_LOW
        val channel = NotificationChannel(TIMER_CHANNEL_ID, name, importance).apply {
            description = descriptionText
        }
        val notificationManager: NotificationManager =
            getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    companion object {
        const val TIMER_CHANNEL_ID = "timer_channel"
    }
}
