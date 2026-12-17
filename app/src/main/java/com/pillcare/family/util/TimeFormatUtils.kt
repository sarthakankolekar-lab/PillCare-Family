package com.pillcare.family.util

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object TimeFormatUtils {
    private val storageTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val displayTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    private val displayDateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a", Locale.getDefault())

    fun toStorageTime(hour: Int, minute: Int): String =
        LocalTime.of(hour, minute).format(storageTimeFormatter)

    fun parseStorageTime(time: String): LocalTime =
        LocalTime.parse(time, storageTimeFormatter)

    fun formatStorageTimeForDisplay(time: String): String =
        runCatching { parseStorageTime(time).format(displayTimeFormatter) }.getOrDefault(time)

    fun formatMillisTime(epochMillis: Long): String {
        val dt = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalTime()
        return dt.format(displayTimeFormatter)
    }

    fun formatMillisDateTime(epochMillis: Long): String {
        val dt = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDateTime()
        return dt.format(displayDateTimeFormatter)
    }

    fun parseRepeatDays(repeatDays: String): Set<DayOfWeek> {
        if (repeatDays.isBlank()) return emptySet()
        return repeatDays.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .map { DayOfWeek.of(it) }
            .toSet()
    }

    fun encodeRepeatDays(days: Set<DayOfWeek>): String =
        days.sortedBy { it.value }.joinToString(",") { it.value.toString() }

    fun formatRepeatDaysSummary(repeatDays: String): String {
        val days = parseRepeatDays(repeatDays)
        if (days.size == 7) return "Every day"
        if (days.isEmpty()) return "No days selected"
        return days.sortedBy { it.value }
            .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
    }

    fun dayBoundsMillis(date: LocalDate = LocalDate.now()): Pair<Long, Long> {
        val zone = ZoneId.systemDefault()
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return start to end
    }

    fun localDateTimeToMillis(date: LocalDate, time: LocalTime): Long =
        LocalDateTime.of(date, time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun timePeriodLabel(epochMillis: Long): String {
        val hour = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).hour
        return when {
            hour < 12 -> "Morning"
            hour < 17 -> "Afternoon"
            else -> "Evening"
        }
    }
}
