package com.mavka.magicstudiesapp.koin

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.mavka.magicstudiesapp.koin.module.dataModule
import com.mavka.magicstudiesapp.koin.module.uiModule
import com.mavka.magicstudiesapp.presentation.screens.music.MusicViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppModuleTest {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        startKoin {
            androidContext(context)
            modules(dataModule(applicationScope), uiModule)
        }
    }

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun musicViewModel_canBeResolvedByKoin() {
        val viewModel: MusicViewModel = GlobalContext.get().get()
        assertNotNull(viewModel)
    }
}
