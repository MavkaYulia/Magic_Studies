package com.mavka.magicstudiesapp.data.storage.session

import androidx.room.TypeConverter

class IntListConverter {
    @TypeConverter
    fun fromString(value: String?): List<Int> {
        if (value == null || value.isEmpty()) return emptyList()
        return value.split(",").map { it.toInt() }
    }

    @TypeConverter
    fun fromList(list: List<Int>?): String {
        return list?.joinToString(",") ?: ""
    }
}