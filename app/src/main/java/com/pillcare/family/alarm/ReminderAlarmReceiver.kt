package com.pillcare.family.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.pillcare.family.PillCareApplication
import com.pillcare.family.data.model.ReminderStatus
import com.pillcare.family.util.TimeFormatUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as PillCareApplication
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = app.settingsRepository.getCurrentSettings()
                when (intent.action) {
                    ReminderScheduler.ACTION_TRIGGER_SCHEDULE -> {
                        val scheduleId = intent.getLongExtra(ReminderScheduler.EXTRA_SCHEDULE_ID, -1L)
                        if (scheduleId > 0L) {
                            val reminder = app.repository.getOrCreateReminderForScheduleTrigger(scheduleId)
                            if (reminder != null &&
                                (reminder.status == ReminderStatus.PENDING || reminder.status == ReminderStatus.SNOOZED)
                            ) {
                                NotificationHelper.showReminderNotification(context, reminder, settings)
                            }
                            // Schedule next recurring occurrence
                            val schedule = app.repository.getScheduleById(scheduleId)
                            if (schedule != null && schedule.isEnabled) {
                                val medWithSchedules = app.repository.getMedicineWithSchedules(schedule.medicineId)
                                if (medWithSchedules != null && medWithSchedules.medicine.isActive) {
                                    val repeatDays = TimeFormatUtils.parseRepeatDays(
                                        medWithSchedules.medicine.repeatDays
                                    )
                                    app.reminderScheduler.scheduleNextOccurrence(schedule, repeatDays)
                                }
                            }
                        }
                    }

                    ReminderScheduler.ACTION_TRIGGER_SNOOZE -> {
                        val reminderId = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, -1L)
                        if (reminderId > 0L) {
                            val reminder = app.repository.getReminderById(reminderId)
                            if (reminder != null && reminder.status == ReminderStatus.SNOOZED) {
                                NotificationHelper.showReminderNotification(context, reminder, settings)
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
