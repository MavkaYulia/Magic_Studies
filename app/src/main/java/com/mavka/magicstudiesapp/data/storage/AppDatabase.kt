package com.mavka.magicstudiesapp.data.storage

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.mavka.magicstudiesapp.data.storage.music.FavoriteTrackEntity
import com.mavka.magicstudiesapp.data.storage.music.MusicDao
import com.mavka.magicstudiesapp.data.storage.music.PlaylistEntity
import com.mavka.magicstudiesapp.data.storage.music.PlaylistTrackEntity
import com.mavka.magicstudiesapp.data.storage.music.TrackEntity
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

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `track` (
                `id` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `artist` TEXT NOT NULL,
                `genre` TEXT NOT NULL,
                `durationMs` INTEGER NOT NULL,
                `sourceUri` TEXT NOT NULL,
                `sortOrder` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `playlist` (
                `id` TEXT NOT NULL,
                `name` TEXT NOT NULL,
                `iconKey` TEXT NOT NULL,
                `sortOrder` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `playlist_track` (
                `playlistId` TEXT NOT NULL,
                `trackId` TEXT NOT NULL,
                `position` INTEGER NOT NULL,
                PRIMARY KEY(`playlistId`, `trackId`),
                FOREIGN KEY(`playlistId`) REFERENCES `playlist`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`trackId`) REFERENCES `track`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """.trimIndent())

        db.execSQL("CREATE INDEX IF NOT EXISTS `index_playlist_track_playlistId` ON `playlist_track` (`playlistId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_playlist_track_trackId` ON `playlist_track` (`trackId`)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `favorite_track` (
                `trackId` TEXT NOT NULL,
                PRIMARY KEY(`trackId`)
            )
        """.trimIndent())
    }
}

val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `track` ADD COLUMN `licenseUrl` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `track` ADD COLUMN `licenseLabel` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `track` ADD COLUMN `attributionText` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `track` ADD COLUMN `sourceUrl` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `track` ADD COLUMN `coverUrl` TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE `track` ADD COLUMN `fetchedAt` INTEGER NOT NULL DEFAULT 0")

        db.execSQL("ALTER TABLE `playlist` ADD COLUMN `lastRefreshedAt` INTEGER NOT NULL DEFAULT 0")
    }
}

@Database(
    entities = [
        PathEntity::class,
        QuestEntity::class,
        SessionEntity::class,
        SessionPathSegmentEntity::class,
        TrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        FavoriteTrackEntity::class
    ],
    version = 10,
    exportSchema = false
)
@TypeConverters(PriorityConverter::class, InstantConverter::class, IntListConverter::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun pathDao(): PathDao
    abstract fun sessionDao(): SessionDao
    abstract fun musicDao(): MusicDao

}
