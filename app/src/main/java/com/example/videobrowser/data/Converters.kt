package com.example.videobrowser.data

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromTagsList(tags: List<String>): String = tags.joinToString("|")

    @TypeConverter
    fun toTagsList(data: String): List<String> = if (data.isEmpty()) emptyList() else data.split("|")
}

