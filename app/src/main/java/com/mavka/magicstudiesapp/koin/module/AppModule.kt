package com.mavka.magicstudiesapp.koin.module

import androidx.room.Room
import com.mavka.magicstudiesapp.data.mapper.IconMapper
import com.mavka.magicstudiesapp.data.remote.music.MusicRemoteDataSource
import com.mavka.magicstudiesapp.data.remote.music.openverse.OpenverseApiService
import com.mavka.magicstudiesapp.data.remote.music.openverse.OpenverseRemoteDataSource
import com.mavka.magicstudiesapp.data.repository.PathRepositoryImpl
import com.mavka.magicstudiesapp.data.repository.SessionRepositoryImpl
import com.mavka.magicstudiesapp.data.repository.TimerSettingsRepositoryImpl
import com.mavka.magicstudiesapp.data.repository.music.MusicRepositoryImpl
import com.mavka.magicstudiesapp.data.service.AlarmSchedulerImpl
import com.mavka.magicstudiesapp.data.service.SoundAndVibrationManager
import com.mavka.magicstudiesapp.data.service.TimerServiceControllerImpl
import com.mavka.magicstudiesapp.data.service.music.Media3PlayerController
import com.mavka.magicstudiesapp.data.storage.AppDatabase
import com.mavka.magicstudiesapp.data.storage.MIGRATION_6_7
import com.mavka.magicstudiesapp.data.storage.MIGRATION_7_8
import com.mavka.magicstudiesapp.data.storage.MIGRATION_8_9
import com.mavka.magicstudiesapp.data.storage.MIGRATION_9_10
import com.mavka.magicstudiesapp.domain.provider.AlarmScheduler
import com.mavka.magicstudiesapp.domain.provider.PathIconProvider
import com.mavka.magicstudiesapp.domain.provider.PathOverviewProvider
import com.mavka.magicstudiesapp.domain.provider.SessionProvider
import com.mavka.magicstudiesapp.domain.provider.TimerServiceController
import com.mavka.magicstudiesapp.domain.repository.MusicRepository
import com.mavka.magicstudiesapp.domain.repository.PathRepository
import com.mavka.magicstudiesapp.domain.repository.PlayerController
import com.mavka.magicstudiesapp.domain.repository.SessionRepository
import com.mavka.magicstudiesapp.domain.repository.TimerSettingsRepository
import com.mavka.magicstudiesapp.domain.timer.TimerEngine
import com.mavka.magicstudiesapp.domain.usecase.InterruptSessionUseCase
import com.mavka.magicstudiesapp.domain.usecase.RecoverZombieSessionsUseCase
import com.mavka.magicstudiesapp.domain.usecase.StartSessionUseCase
import com.mavka.magicstudiesapp.domain.usecase.SwitchPathUseCase
import com.mavka.magicstudiesapp.presentation.screens.music.MiniPlayerViewModel
import com.mavka.magicstudiesapp.presentation.screens.music.MusicViewModel
import com.mavka.magicstudiesapp.presentation.screens.paths.PathsViewModel
import com.mavka.magicstudiesapp.presentation.screens.paths.details.DetailsViewModel
import com.mavka.magicstudiesapp.presentation.screens.paths.stats.StatsViewModel
import com.mavka.magicstudiesapp.presentation.screens.timer.TimerViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

fun dataModule(applicationScope: CoroutineScope) = module {

    single<CoroutineDispatcher> { Dispatchers.IO }

    single {
        Room.databaseBuilder(
            androidContext(),
            AppDatabase::class.java,
            "magic_studies_database"
        ).addMigrations(MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    single { get<AppDatabase>().pathDao() }
    single { get<AppDatabase>().sessionDao() }
    single { get<AppDatabase>().musicDao() }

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

    // Network & Openverse API (Anonymous access)
    single {
        // TODO: Attach AuthInterceptor here for future Openverse OAuth2 token authentication & refresh.
        OkHttpClient.Builder()
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            })
            .build()
    }

    single {
        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }
        Retrofit.Builder()
            .baseUrl("https://api.openverse.org/")
            .client(get())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    single<OpenverseApiService> { get<Retrofit>().create(OpenverseApiService::class.java) }

    single<MusicRemoteDataSource> { OpenverseRemoteDataSource(get()) }
    single<MusicRepository> { MusicRepositoryImpl(get(), get()) }
    single<PlayerController> { Media3PlayerController(androidContext(), applicationScope) }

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
    viewModelOf(::MusicViewModel)
    viewModelOf(::MiniPlayerViewModel)
}
