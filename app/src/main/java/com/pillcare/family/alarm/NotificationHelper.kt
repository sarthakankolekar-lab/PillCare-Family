package com.pillcare.family.alarm

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.pillcare.family.MainActivity
import com.pillcare.family.R
import com.pillcare.family.data.datastore.AppSettings
import com.pillcare.family.data.local.entity.MedicineReminderEntity
import com.pillcare.family.util.TimeFormatUtils

object NotificationHelper {
    private const val CHANNEL_SOUND_VIBE = "pillcare_reminder_sv"
    private const val CHANNEL_SOUND_ONLY = "pillcare_reminder_s"
    private const val CHANNEL_VIBE_ONLY = "pillcare_reminder_v"
    private const val CHANNEL_SILENT = "pillcare_reminder_silent"

    private val vibrationPattern = longArrayOf(0, 400, 250, 400)

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channels = listOf(
            NotificationChannel(
                CHANNEL_SOUND_VIBE,
                "Medicine Reminders (Sound & Vibration)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Medicine reminder alerts with sound and vibration"
                setSound(alarmSound, audioAttributes)
                enableVibration(true)
                vibrationPattern = this@NotificationHelper.vibrationPattern
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
            NotificationChannel(
                CHANNEL_SOUND_ONLY,
                "Medicine Reminders (Sound Only)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Medicine reminder alerts with sound"
                setSound(alarmSound, audioAttributes)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
            NotificationChannel(
                CHANNEL_VIBE_ONLY,
                "Medicine Reminders (Vibration Only)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Medicine reminder alerts with vibration"
                setSound(null, null)
                enableVibration(true)
                vibrationPattern = this@NotificationHelper.vibrationPattern
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
            NotificationChannel(
                CHANNEL_SILENT,
                "Medicine Reminders (Silent)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Silent medicine reminder notifications"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        )
        manager.createNotificationChannels(channels)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            manager.canUseFullScreenIntent()
        } else {
            true
        }
    }

    fun showReminderNotification(
        context: Context,
        reminder: MedicineReminderEntity,
        settings: AppSettings
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val channelId = when {
            settings.soundEnabled && settings.vibrationEnabled -> CHANNEL_SOUND_VIBE
            settings.soundEnabled && !settings.vibrationEnabled -> CHANNEL_SOUND_ONLY
            !settings.soundEnabled && settings.vibrationEnabled -> CHANNEL_VIBE_ONLY
            else -> CHANNEL_SILENT
        }

        val formattedTime = TimeFormatUtils.formatMillisTime(reminder.scheduledDateTime)
        val mealInfo = "${reminder.relationshipType.displayName} ${reminder.mealType.displayName}"
        val title = "${reminder.memberNameSnapshot}: ${reminder.medicineNameSnapshot}"
        val summaryParts = buildList {
            if (reminder.dosageSnapshot.isNotBlank()) add(reminder.dosageSnapshot)
            add(mealInfo)
            add(formattedTime)
        }
        val shortText = summaryParts.joinToString(" · ")
        val bigText = buildString {
            append(shortText)
            if (reminder.instructionsSnapshot.isNotBlank()) {
                append("\nInstructions: ")
                append(reminder.instructionsSnapshot)
            }
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            reminder.id.toInt(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val fullScreenIntent = Intent(context, ReminderAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(ReminderAlarmActivity.EXTRA_REMINDER_ID, reminder.id)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            reminder.id.toInt() + 2_000_000,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val takenIntent = buildActionPendingIntent(
            context,
            ReminderActionReceiver.ACTION_MARK_TAKEN,
            reminder.id,
            1
        )
        val snooze5Intent = buildActionPendingIntent(
            context,
            ReminderActionReceiver.ACTION_SNOOZE_5,
            reminder.id,
            2
        )
        val snooze10Intent = buildActionPendingIntent(
            context,
            ReminderActionReceiver.ACTION_SNOOZE_10,
            reminder.id,
            3
        )
        val dismissIntent = buildActionPendingIntent(
            context,
            ReminderActionReceiver.ACTION_DISMISS,
            reminder.id,
            4
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_pill)
            .setContentTitle(title)
            .setContentText(shortText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppIntent)
            .setAutoCancel(false)
            .setOngoing(true)
            .addAction(0, "Mark as Taken", takenIntent)
            .addAction(0, "Snooze 5m", snooze5Intent)
            .addAction(0, "Snooze 10m", snooze10Intent)
            .addAction(0, "Dismiss", dismissIntent)

        if (canUseFullScreenIntent(context)) {
            builder.setFullScreenIntent(fullScreenPendingIntent, true)
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId(reminder.id), builder.build())
    }

    fun cancelNotification(context: Context, reminderId: Long) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(notificationId(reminderId))
    }

    private fun notificationId(reminderId: Long): Int = (reminderId % 100_000L).toInt() + 5000

    private fun buildActionPendingIntent(
        context: Context,
        action: String,
        reminderId: Long,
        offset: Int
    ): PendingIntent {
        val intent = Intent(context, ReminderActionReceiver::class.java).apply {
            this.action = action
            putExtra(ReminderActionReceiver.EXTRA_REMINDER_ID, reminderId)
        }
        val requestCode = (reminderId % 100_000L).toInt() * 10 + offset
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
