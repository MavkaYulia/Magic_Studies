package com.mavka.magicstudiesapp.domain.repository

import com.mavka.magicstudiesapp.domain.models.PathModel
import com.mavka.magicstudiesapp.domain.models.SessionModel
import kotlinx.coroutines.flow.Flow
import java.time.Instant

interface SessionRepository {

    /** Реактивний потік поточної активної сесії (де endAt == null) для UI таймера */
    fun observeActiveSession(): Flow<SessionModel?>

    /** Повний список усіх сесій для аналітики та статистики */
    fun observeAllSessions(): Flow<List<SessionModel>>

    /** Одноразове отримання активної сесії для службових перевірок при старті */
    suspend fun getActiveSession(): SessionModel?

    /** Створює нову сесію в БД та її перший SessionSubjectSegment (plannedDurationMinutes = null для секундоміра) */
    suspend fun startSession(
        locationId: Long?,
        plannedDurationMinutes: Int?,
        initialPathId: Int
    ): Long

    /** Закриває поточний сегмент предмета та відкриває новий для newPathId */
    suspend fun switchPath(sessionId: Long, newPathId: Int)

    /** Додає ID виконаного підквесту в активний сегмент поточного предмета */
    suspend fun addCompletedSubQuest(sessionId: Long, subQuestId: Int)

    /** Успішне завершення: ставить planned endAt, isInterrupted = false, закриває сегмент */
    suspend fun finishSession(sessionId: Long)

    /** Завершення на довільну вказану мітку часу (із коригуванням паузи у разі редагування кінця) */
    suspend fun finishSessionAtTime(sessionId: Long, endAt: Instant, isInterrupted: Boolean, pausedDurationMs: Long? = null)

    /** Дострокове переривання: ставить endAt = Instant.now(), isInterrupted = true, закриває сегмент */
    suspend fun interruptSession(sessionId: Long)

    /** Пряме оновлення об'єкта сесії (для авто-відновлення забутих/крашнутих сесій) */
    suspend fun updateSession(session: SessionModel)

    /** Повне видалення сесії з БД */
    suspend fun deleteSession(sessionId: Long)

    /** Отримує список предметів з вирахуваним часом фокусу */
    fun observePathsWithFocusTime(): Flow<List<PathModel>>

    /** Підраховує фокус-час за сьогодні у хвилинах */
    fun observeFocusTimeTodayMinutes(): Flow<Int>

    /** Кількість завершених сесій за сьогодні */
    fun observeCompletedSessionsTodayCount(): Flow<Int>

    /** Загальна кількість завершених сесій */
    fun observeTotalCompletedSessionsCount(): Flow<Int>

    /** Загальний фокус-час у годинах (безпечно, >= 0.0) */
    fun observeTotalFocusHours(): Flow<Double>

    /** Розподіл фокус-часу у хвилинах за предметами (Path) */
    fun observePerPathFocusTimeMinutes(): Flow<Map<Int, Long>>

    /** Розподіл фокус-часу у хвилинах за локаціями */
    fun observePerLocationFocusTimeMinutes(): Flow<Map<Long, Long>>
}
