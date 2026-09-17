package com.mavka.magicstudiesapp.domain.repository

import com.mavka.magicstudiesapp.domain.models.PathModel
import com.mavka.magicstudiesapp.domain.models.SessionModel
import kotlinx.coroutines.flow.Flow

interface SessionRepository {

    /** Реактивний потік поточної активної сесії (де endAt == null) для UI таймера */
    fun observeActiveSession(): Flow<SessionModel?>

    /** Повний список усіх сесій для аналітики та статистики */
    fun observeAllSessions(): Flow<List<SessionModel>>

    /** Одноразове отримання активної сесії для службових перевірок при старті */
    suspend fun getActiveSession(): SessionModel?

    /** Створює нову сесію в БД та її перший SessionPathSegment */
    suspend fun startSession(
        locationId: Long?,
        plannedDurationMinutes: Int,
        initialPathId: Int
    ): Long

    /** Закриває поточний сегмент предмета та відкриває новий для newPathId */
    suspend fun switchPath(sessionId: Long, newPathId: Int)

    /** Додає ID виконаного підквесту в активний сегмент поточного предмета */
    suspend fun addCompletedSubQuest(sessionId: Long, subQuestId: Int)

    /** Успішне завершення: ставить planned endAt, isInterrupted = false, закриває сегмент */
    suspend fun finishSession(sessionId: Long)

    /** Дострокове переривання: ставить endAt = Instant.now(), isInterrupted = true, закриває сегмент */
    suspend fun interruptSession(sessionId: Long)

    /** Пряме оновлення об'єкта сесії (для авто-відновлення забутих/крашнутих сесій) */
    suspend fun updateSession(session: SessionModel)

    /** Повне видалення сесії з БД */
    suspend fun deleteSession(sessionId: Long)

    /** Отримує список предметів з вирахуваним часом фокусу */
    fun observePathsWithFocusTime(): Flow<List<PathModel>>
}
