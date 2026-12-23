package com.mavka.magicstudiesapp.domain.models

data class SessionPreset(
    val id: String,
    val name: String,
    val description: String,
    val iconName: String = "",
    val focusDurationMinutes: Int?, // null = Stopwatch (open-ended)
    val restDurationMinutes: Int = 0,
    val longRestDurationMinutes: Int? = null,
    val cyclesPerRound: Int = 4,
)

data class TimerPlan(
    val focusDurationMinutes: Int?, // null = open-ended
    val restDurationMinutes: Int = 0,
    val longRestDurationMinutes: Int? = null,
    val cyclesPerRound: Int = 4,
) {
    val plannedDurationMinutes: Int?
        get() = focusDurationMinutes

    val isOpenEnded: Boolean
        get() = focusDurationMinutes == null
}

fun SessionPreset.toTimerPlan(): TimerPlan = TimerPlan(
    focusDurationMinutes = focusDurationMinutes,
    restDurationMinutes = restDurationMinutes,
    longRestDurationMinutes = longRestDurationMinutes,
    cyclesPerRound = cyclesPerRound,
)

object DefaultSessionPresets {
    val CLASSIC_POMODORO = SessionPreset(
        id = "classic",
        name = "CLASSIC POMODORO",
        description = "25 MIN FOCUS / 5 MIN REST",
        iconName = "Adjust",
        focusDurationMinutes = 25,
        restDurationMinutes = 5,
        longRestDurationMinutes = 15,
        cyclesPerRound = 4,
    )

    val DEEP_FOCUS = SessionPreset(
        id = "deep_focus",
        name = "DEEP FOCUS",
        description = "50 MIN FOCUS / 10 MIN REST",
        iconName = "NightsStay",
        focusDurationMinutes = 50,
        restDurationMinutes = 10,
        longRestDurationMinutes = null,
        cyclesPerRound = 4,
    )

    val QUICK_SPRINT = SessionPreset(
        id = "quick_sprint",
        name = "QUICK SPRINT",
        description = "15 MIN FOCUS / 3 MIN REST",
        iconName = "Bolt",
        focusDurationMinutes = 15,
        restDurationMinutes = 3,
        longRestDurationMinutes = null,
        cyclesPerRound = 4,
    )

    val MARATHON = SessionPreset(
        id = "marathon",
        name = "MARATHON",
        description = "90 MIN FOCUS / 20 MIN REST",
        iconName = "WbSunny",
        focusDurationMinutes = 90,
        restDurationMinutes = 20,
        longRestDurationMinutes = null,
        cyclesPerRound = 4,
    )

    val CUSTOM_INTERVALS = SessionPreset(
        id = "custom",
        name = "CUSTOM INTERVALS",
        description = "SET THY OWN RHYTHM",
        iconName = "Settings",
        focusDurationMinutes = 25,
        restDurationMinutes = 5,
        longRestDurationMinutes = null,
        cyclesPerRound = 4,
    )

    val STOPWATCH = SessionPreset(
        id = "stopwatch",
        name = "STOPWATCH",
        description = "OPEN-ENDED FOCUS SESSION",
        iconName = "Timer",
        focusDurationMinutes = null,
        restDurationMinutes = 0,
        longRestDurationMinutes = null,
        cyclesPerRound = 1,
    )

    val ALL = listOf(
        CLASSIC_POMODORO,
        DEEP_FOCUS,
        QUICK_SPRINT,
        MARATHON,
        CUSTOM_INTERVALS,
        STOPWATCH,
    )
}
