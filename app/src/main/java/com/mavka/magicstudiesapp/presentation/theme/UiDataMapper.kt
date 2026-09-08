package com.mavka.magicstudiesapp.presentation.theme

import com.mavka.magicstudiesapp.domain.models.Priority
import com.mavka.magicstudiesapp.presentation.theme.designsystem.MagicPriority

fun Priority.toMagicPriority(): MagicPriority {
    return when (this) {
        Priority.URGENT -> {
            MagicPriority.URGENT
        }

        Priority.NORMAL -> {
            MagicPriority.NORMAL
        }

        Priority.LOW -> {
            MagicPriority.LOW
        }
    }
}
