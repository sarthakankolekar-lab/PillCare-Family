package com.pillcare.family.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.pillcare.family.PillCareApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        if (reminderId <= 0L) return

        val app = context.applicationContext as PillCareApplication
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_MARK_TAKEN -> {
                        app.repository.markReminderTaken(reminderId)
                        app.reminderScheduler.cancelSnoozeAlarm(reminderId)
                        NotificationHelper.cancelNotification(context, reminderId)
                    }
                    ACTION_SNOOZE_5 -> {
                        val snoozedUntil = app.repository.snoozeReminder(reminderId, 5)
                        app.reminderScheduler.scheduleSnoozeAlarm(reminderId, snoozedUntil)
                        NotificationHelper.cancelNotification(context, reminderId)
                    }
                    ACTION_SNOOZE_10 -> {
                        val snoozedUntil = app.repository.snoozeReminder(reminderId, 10)
                        app.reminderScheduler.scheduleSnoozeAlarm(reminderId, snoozedUntil)
                        NotificationHelper.cancelNotification(context, reminderId)
                    }
                    ACTION_DISMISS -> {
                        app.repository.markReminderDismissed(reminderId)
                        app.reminderScheduler.cancelSnoozeAlarm(reminderId)
                        NotificationHelper.cancelNotification(context, reminderId)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_TAKEN = "com.pillcare.family.ACTION_MARK_TAKEN"
        const val ACTION_SNOOZE_5 = "com.pillcare.family.ACTION_SNOOZE_5"
        const val ACTION_SNOOZE_10 = "com.pillcare.family.ACTION_SNOOZE_10"
        const val ACTION_DISMISS = "com.pillcare.family.ACTION_DISMISS"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
    }
}
