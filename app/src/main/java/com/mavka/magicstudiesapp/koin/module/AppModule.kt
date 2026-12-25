package com.mavka.magicstudiesapp.koin.module

import androidx.room.Room
import com.mavka.magicstudiesapp.data.mapper.IconMapper
import com.mavka.magicstudiesapp.data.repository.PathRepositoryImpl
import com.mavka.magicstudiesapp.data.repository.SessionRepositoryImpl
import com.mavka.magicstudiesapp.data.repository.TimerSettingsRepositoryImpl
import com.mavka.magicstudiesapp.data.service.AlarmSchedulerImpl
import com.mavka.magicstudiesapp.data.service.SoundAndVibrationManager
import com.mavka.magicstudiesapp.data.service.TimerServiceControllerImpl
import com.mavka.magicstudiesapp.data.storage.AppDatabase
import com.mavka.magicstudiesapp.data.storage.MIGRATION_6_7
import com.mavka.magicstudiesapp.data.storage.MIGRATION_7_8
import com.mavka.magicstudiesapp.domain.provider.AlarmScheduler
import com.mavka.magicstudiesapp.domain.provider.PathIconProvider
import com.mavka.magicstudiesapp.domain.provider.PathOverviewProvider
import com.mavka.magicstudiesapp.domain.provider.SessionProvider
import com.mavka.magicstudiesapp.domain.provider.TimerServiceController
import com.mavka.magicstudiesapp.domain.repository.PathRepository
import com.mavka.magicstudiesapp.domain.repository.SessionRepository
import com.mavka.magicstudiesapp.domain.repository.TimerSettingsRepository
import com.mavka.magicstudiesapp.domain.timer.TimerEngine
import com.mavka.magicstudiesapp.domain.usecase.InterruptSessionUseCase
import com.mavka.magicstudiesapp.domain.usecase.RecoverZombieSessionsUseCase
import com.mavka.magicstudiesapp.domain.usecase.StartSessionUseCase
import com.mavka.magicstudiesapp.domain.usecase.SwitchPathUseCase
import com.mavka.magicstudiesapp.presentation.screens.paths.PathsViewModel
import com.mavka.magicstudiesapp.presentation.screens.paths.details.DetailsViewModel
import com.mavka.magicstudiesapp.presentation.screens.paths.stats.StatsViewModel
import com.mavka.magicstudiesapp.presentation.screens.timer.TimerViewModel
import kotlinx.coroutines.CoroutineScope
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

fun dataModule(applicationScope: CoroutineScope) = module {

    single {
        Room.databaseBuilder(
            androidContext(),
            AppDatabase::class.java,
            "magic_studies_database"
        ).addMigrations(MIGRATION_6_7, MIGRATION_7_8)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    single { get<AppDatabase>().pathDao() }
    single { get<AppDatabase>().sessionDao() }

    single { IconMapper() }
    single<PathIconProvider> { get<IconMapper>() }

    single<PathRepository> {
        PathRepositoryImpl(
            pathDao = get(),
            mapper = get(),
            scope = applicationScope
        )
    }

    single<SessionRepository> {
        SessionRepositoryImpl(
            sessionDao = get(),
            mapper = get()
        )
    }

    single<TimerSettingsRepository> {
        TimerSettingsRepositoryImpl(androidContext())
    }

    single<AlarmScheduler> {
        AlarmSchedulerImpl(androidContext())
    }

    single<TimerServiceController> {
        TimerServiceControllerImpl(androidContext())
    }

    single {
        SoundAndVibrationManager(
            androidContext(),
            get()
        )
    }

    single {
        TimerEngine(
            sessionRepository = get(),
            timerSettingsRepository = get(),
            soundAndVibrationManager = get(),
            alarmScheduler = get(),
            timerServiceController = get(),
            scope = applicationScope
        )
    }

    single {
        PathOverviewProvider(
            pathRepository = get(),
            externalScope = applicationScope
        )
    }

    single {
        SessionProvider(
            sessionRepository = get()
        )
    }

    single { StartSessionUseCase(get(), get(), androidContext()) }
    single { SwitchPathUseCase(get()) }
    single { InterruptSessionUseCase(get(), get(), androidContext()) }
    single { RecoverZombieSessionsUseCase(get(), get()) }
}

val uiModule = module {
    viewModelOf(::PathsViewModel)
    viewModelOf(::DetailsViewModel)
    viewModelOf(::StatsViewModel)
    viewModelOf(::TimerViewModel)
}
