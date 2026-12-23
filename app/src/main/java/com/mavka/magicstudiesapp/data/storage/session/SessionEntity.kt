package com.mavka.magicstudiesapp.data.storage.session

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.mavka.magicstudiesapp.data.storage.path.PathEntity
import java.time.Instant

@Entity(
    tableName = "sessions",
    indices = [Index(value = ["location_id"])]
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "location_id")
    val locationId: Long? = null,
    @ColumnInfo(name = "planned_duration_minutes")
    val plannedDurationMinutes: Int? = null,
    @ColumnInfo(name = "start_at")
    val startAt: Instant,
    @ColumnInfo(name = "end_at")
    val endAt: Instant? = null,
    @ColumnInfo(name = "is_interrupted")
    val isInterrupted: Boolean = false,
    @ColumnInfo(name = "paused_duration_ms")
    val pausedDurationMs: Long = 0L
)

@Entity(
    tableName = "session_path_segments",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PathEntity::class,
            parentColumns = ["id"],
            childColumns = ["path_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["session_id"]),
        Index(value = ["path_id"])
    ]
)
data class SessionPathSegmentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "session_id")
    val sessionId: Long,
    @ColumnInfo(name = "path_id")
    val pathId: Int,
    @ColumnInfo(name = "start_at")
    val startAt: Instant,
    @ColumnInfo(name = "end_at")
    val endAt: Instant? = null,
    @ColumnInfo(name = "completed_quest_ids")
    val completedQuestIds: List<Int> = emptyList(),
    @ColumnInfo(name = "paused_duration_ms")
    val pausedDurationMs: Long = 0L
)
