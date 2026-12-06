package com.mindfulpace.app.data.local

import androidx.room.TypeConverter
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class RoomConverters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromStringList(tags: List<String>): String =
        json.encodeToString(tags)

    @TypeConverter
    fun toStringList(serialized: String): List<String> {
        if (serialized.isBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<String>>(serialized)
        }.getOrElse {
            serialized.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }
    }
}
