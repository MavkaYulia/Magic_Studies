package com.mavka.magicstudiesapp.domain

import com.mavka.magicstudiesapp.domain.models.DefaultSessionPresets
import com.mavka.magicstudiesapp.domain.models.SessionPreset
import com.mavka.magicstudiesapp.domain.models.toTimerPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionPresetTest {

    @Test
    fun `classic pomodoro resolves to expected plan`() {
        val preset = DefaultSessionPresets.CLASSIC_POMODORO
        val plan = preset.toTimerPlan()

        assertEquals(25, plan.plannedDurationMinutes)
        assertEquals(25, plan.focusDurationMinutes)
        assertEquals(5, plan.restDurationMinutes)
        assertEquals(15, plan.longRestDurationMinutes)
        assertEquals(4, plan.cyclesPerRound)
    }

    @Test
    fun `stopwatch preset resolves to open ended plan`() {
        val preset = DefaultSessionPresets.STOPWATCH
        val plan = preset.toTimerPlan()

        assertNull(plan.plannedDurationMinutes)
        assertNull(plan.focusDurationMinutes)
        assertTrue(plan.isOpenEnded)
    }

    @Test
    fun `marathon resolves to expected plan without long rest`() {
        val preset = DefaultSessionPresets.MARATHON
        val plan = preset.toTimerPlan()

        assertEquals(90, plan.plannedDurationMinutes)
        assertEquals(90, plan.focusDurationMinutes)
        assertEquals(20, plan.restDurationMinutes)
        assertNull(plan.longRestDurationMinutes)
        assertEquals(4, plan.cyclesPerRound)
    }

    @Test
    fun `classic pomodoro 25 min and custom 25 min yield identical plannedDurationMinutes`() {
        val classicPlan = DefaultSessionPresets.CLASSIC_POMODORO.toTimerPlan()
        val custom25Preset = SessionPreset(
            id = "custom_25",
            name = "CUSTOM",
            description = "Custom 25 focus",
            focusDurationMinutes = 25,
            restDurationMinutes = 5,
            longRestDurationMinutes = null,
            cyclesPerRound = 4
        )
        val customPlan = custom25Preset.toTimerPlan()

        assertEquals(classicPlan.plannedDurationMinutes, customPlan.plannedDurationMinutes)
        assertEquals(25, classicPlan.plannedDurationMinutes)
    }
}
