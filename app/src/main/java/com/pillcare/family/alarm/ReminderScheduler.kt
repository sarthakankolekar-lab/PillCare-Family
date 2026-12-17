package com.pillcare.family.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.pillcare.family.data.local.entity.MedicineScheduleEntity
import com.pillcare.family.data.repository.PillCareRepository
import com.pillcare.family.util.TimeFormatUtils
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderScheduler(private val context: Context) {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    suspend fun rescheduleAll(repository: PillCareRepository) {
        repository.ensureTodayRemindersGenerated()
        val activeMedicines = repository.getActiveMedicinesWithSchedules()
        for (medWithSchedules in activeMedicines) {
            val repeatDays = TimeFormatUtils.parseRepeatDays(medWithSchedules.medicine.repeatDays)
            if (repeatDays.isEmpty()) continue
            for (schedule in medWithSchedules.schedules) {
                if (schedule.isEnabled) {
                    scheduleNextOccurrence(schedule, repeatDays)
                } else {
                    cancelScheduleAlarm(schedule.id)
                }
            }
        }

        val activeSnoozes = repository.getActiveSnoozedReminders()
        for (reminder in activeSnoozes) {
            val snoozedUntil = reminder.snoozedUntil ?: continue
            scheduleSnoozeAlarm(reminder.id, snoozedUntil)
        }
    }

    fun scheduleNextOccurrence(schedule: MedicineScheduleEntity, repeatDays: Set<DayOfWeek>) {
        if (!schedule.isEnabled || repeatDays.isEmpty()) {
            cancelScheduleAlarm(schedule.id)
            return
        }
        val triggerMillis = computeNextTriggerMillis(schedule.reminderTime, repeatDays) ?: return
        val pendingIntent = buildSchedulePendingIntent(schedule.id)
        setExactOrFallback(triggerMillis, pendingIntent)
    }

    fun scheduleSnoozeAlarm(reminderId: Long, triggerAtMillis: Long) {
        if (triggerAtMillis <= System.currentTimeMillis()) return
        val pendingIntent = buildSnoozePendingIntent(reminderId)
        setExactOrFallback(triggerAtMillis, pendingIntent)
    }

    fun cancelScheduleAlarm(scheduleId: Long) {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_SCHEDULE
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            scheduleRequestCode(scheduleId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun cancelSnoozeAlarm(reminderId: Long) {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_SNOOZE
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            snoozeRequestCode(reminderId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun setExactOrFallback(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        if (canScheduleExactAlarms()) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun buildSchedulePendingIntent(scheduleId: Long): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_SCHEDULE
            putExtra(EXTRA_SCHEDULE_ID, scheduleId)
        }
        return PendingIntent.getBroadcast(
            context,
            scheduleRequestCode(scheduleId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildSnoozePendingIntent(reminderId: Long): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_SNOOZE
            putExtra(EXTRA_REMINDER_ID, reminderId)
        }
        return PendingIntent.getBroadcast(
            context,
            snoozeRequestCode(reminderId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun computeNextTriggerMillis(
        reminderTime: String,
        repeatDays: Set<DayOfWeek>
    ): Long? {
        val targetTime = runCatching { TimeFormatUtils.parseStorageTime(reminderTime) }.getOrNull()
            ?: return null
        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        val today = LocalDate.now(zone)

        for (offset in 0L..7L) {
            val candidateDate = today.plusDays(offset)
            if (candidateDate.dayOfWeek !in repeatDays) continue
            val candidateDateTime = ZonedDateTime.of(candidateDate, targetTime, zone)
            if (candidateDateTime.isAfter(now.plusSeconds(2))) {
                return candidateDateTime.toInstant().toEpochMilli()
            }
        }
        return null
    }

    companion object {
        const val ACTION_TRIGGER_SCHEDULE = "com.pillcare.family.ACTION_TRIGGER_SCHEDULE"
        const val ACTION_TRIGGER_SNOOZE = "com.pillcare.family.ACTION_TRIGGER_SNOOZE"
        const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"

        private fun scheduleRequestCode(scheduleId: Long): Int =
            (scheduleId % 900_000L).toInt() + 10_000

        private fun snoozeRequestCode(reminderId: Long): Int =
            (reminderId % 900_000L).toInt() + 1_000_000
    }
}
