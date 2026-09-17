package com.mavka.magicstudiesapp.data.storage

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.mavka.magicstudiesapp.data.storage.path.PathDao
import com.mavka.magicstudiesapp.data.storage.path.PathEntity
import com.mavka.magicstudiesapp.data.storage.path.PriorityConverter
import com.mavka.magicstudiesapp.data.storage.path.QuestEntity
import com.mavka.magicstudiesapp.data.storage.session.InstantConverter
import com.mavka.magicstudiesapp.data.storage.session.IntListConverter
import com.mavka.magicstudiesapp.data.storage.session.SessionDao
import com.mavka.magicstudiesapp.data.storage.session.SessionEntity
import com.mavka.magicstudiesapp.data.storage.session.SessionPathSegmentEntity

@Database(
    entities = [
        PathEntity::class,
        QuestEntity::class,
        SessionEntity::class,
        SessionPathSegmentEntity::class
    ],
    version = 6,
    exportSchema = false
)
@TypeConverters(PriorityConverter::class, InstantConverter::class, IntListConverter::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun pathDao(): PathDao
    abstract fun sessionDao(): SessionDao

}