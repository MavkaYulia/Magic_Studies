package com.mavka.magicstudiesapp.data.storage

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.mavka.magicstudiesapp.data.storage.path.PathDao
import com.mavka.magicstudiesapp.data.storage.path.PathEntity
import com.mavka.magicstudiesapp.data.storage.path.PriorityConverter
import com.mavka.magicstudiesapp.data.storage.path.QuestEntity
import com.mavka.magicstudiesapp.data.storage.session.InstantConverter
import com.mavka.magicstudiesapp.data.storage.session.IntListConverter
import com.mavka.magicstudiesapp.data.storage.session.SessionDao
import com.mavka.magicstudiesapp.data.storage.session.SessionEntity
import com.mavka.magicstudiesapp.data.storage.session.SessionPathSegmentEntity

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE sessions ADD COLUMN paused_duration_ms INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE session_path_segments ADD COLUMN paused_duration_ms INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("PRAGMA foreign_keys=OFF;")
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `sessions_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `location_id` INTEGER,
                `planned_duration_minutes` INTEGER,
                `start_at` INTEGER NOT NULL,
                `end_at` INTEGER,
                `is_interrupted` INTEGER NOT NULL DEFAULT 0,
                `paused_duration_ms` INTEGER NOT NULL DEFAULT 0
            )
        """.trimIndent())

        db.execSQL("""
            INSERT INTO `sessions_new` (`id`, `location_id`, `planned_duration_minutes`, `start_at`, `end_at`, `is_interrupted`, `paused_duration_ms`)
            SELECT `id`, `location_id`, `planned_duration_minutes`, `start_at`, `end_at`, `is_interrupted`, `paused_duration_ms` FROM `sessions`
        """.trimIndent())

        db.execSQL("DROP TABLE `sessions`")
        db.execSQL("ALTER TABLE `sessions_new` RENAME TO `sessions`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sessions_location_id` ON `sessions` (`location_id`)")
        db.execSQL("PRAGMA foreign_keys=ON;")
    }
}

@Database(
    entities = [
        PathEntity::class,
        QuestEntity::class,
        SessionEntity::class,
        SessionPathSegmentEntity::class
    ],
    version = 8,
    exportSchema = false
)
@TypeConverters(PriorityConverter::class, InstantConverter::class, IntListConverter::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun pathDao(): PathDao
    abstract fun sessionDao(): SessionDao

}
