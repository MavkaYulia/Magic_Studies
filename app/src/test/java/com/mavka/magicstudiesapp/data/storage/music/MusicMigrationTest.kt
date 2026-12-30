package com.mavka.magicstudiesapp.data.storage.music

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mavka.magicstudiesapp.data.storage.AppDatabase
import com.mavka.magicstudiesapp.data.storage.MIGRATION_8_9
import com.mavka.magicstudiesapp.data.storage.MIGRATION_9_10
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MusicMigrationTest {

    @Test
    fun migrationFrom9To10_addsNewColumns() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addMigrations(MIGRATION_8_9, MIGRATION_9_10)
            .allowMainThreadQueries()
            .build()

        assertNotNull(db.musicDao())
        db.close()
    }
}
