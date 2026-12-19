package com.winnr.app.core.database

import androidx.room.TypeConverter
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class Converters {
    private val json = Json { ignoreUnknownKeys = true }
    private val listSerializer = ListSerializer(String.serializer())

    @TypeConverter fun instantToLong(value: Instant?): Long? = value?.toEpochMilli()
    @TypeConverter fun longToInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)

    @TypeConverter fun localDateToLong(value: LocalDate?): Long? = value?.toEpochDay()
    @TypeConverter fun longToLocalDate(value: Long?): LocalDate? = value?.let(LocalDate::ofEpochDay)

    @TypeConverter fun localTimeToInt(value: LocalTime?): Int? = value?.toSecondOfDay()
    @TypeConverter fun intToLocalTime(value: Int?): LocalTime? = value?.let { LocalTime.ofSecondOfDay(it.toLong()) }

    @TypeConverter fun stringListToJson(value: List<String>?): String? = value?.let { json.encodeToString(listSerializer, it) }
    @TypeConverter fun jsonToStringList(value: String?): List<String>? =
        value?.let { runCatching { json.decodeFromString(listSerializer, it) }.getOrDefault(emptyList()) }

    @TypeConverter fun timerModeToString(value: TimerDisplayMode?): String? = value?.name
    @TypeConverter fun stringToTimerMode(value: String?): TimerDisplayMode? =
        value?.let { runCatching { TimerDisplayMode.valueOf(it) }.getOrDefault(TimerDisplayMode.FULL_PRECISION) }
}
