package com.pillcare.family.alarm

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pillcare.family.PillCareApplication
import com.pillcare.family.data.datastore.AppSettings
import com.pillcare.family.data.local.entity.MedicineReminderEntity
import com.pillcare.family.ui.theme.PillCareFamilyTheme
import com.pillcare.family.ui.theme.StatusTaken
import com.pillcare.family.util.TimeFormatUtils
import kotlinx.coroutines.launch

class ReminderAlarmActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        val app = application as PillCareApplication

        setContent {
            val settings by app.settingsRepository.settingsFlow.collectAsStateWithLifecycle(
                initialValue = AppSettings()
            )
            var reminder by remember { mutableStateOf<MedicineReminderEntity?>(null) }
            val scope = rememberCoroutineScope()

            LaunchedEffect(reminderId) {
                if (reminderId > 0L) {
                    reminder = app.repository.getReminderById(reminderId)
                }
            }

            PillCareFamilyTheme(themeMode = settings.themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val current = reminder
                    if (current == null) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Medicine Reminder", style = MaterialTheme.typography.headlineMedium)
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = { finish() }) {
                                Text("Close")
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Medicine Reminder",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = current.memberNameSnapshot,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = current.medicineNameSnapshot,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (current.dosageSnapshot.isNotBlank()) {
                                        Text(
                                            text = "Dosage: ${current.dosageSnapshot}",
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    }
                                    Text(
                                        text = "${current.relationshipType.displayName} ${current.mealType.displayName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Scheduled: ${TimeFormatUtils.formatMillisTime(current.scheduledDateTime)}",
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    if (current.instructionsSnapshot.isNotBlank()) {
                                        Text(
                                            text = "Instructions: ${current.instructionsSnapshot}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            Button(
                                onClick = {
                                    scope.launch {
                                        app.repository.markReminderTaken(current.id)
                                        app.reminderScheduler.cancelSnoozeAlarm(current.id)
                                        NotificationHelper.cancelNotification(this@ReminderAlarmActivity, current.id)
                                        finish()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StatusTaken),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Mark as Taken", style = MaterialTheme.typography.titleMedium)
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val until = app.repository.snoozeReminder(current.id, 5)
                                            app.reminderScheduler.scheduleSnoozeAlarm(current.id, until)
                                            NotificationHelper.cancelNotification(this@ReminderAlarmActivity, current.id)
                                            finish()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Snooze 5m")
                                }

                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val until = app.repository.snoozeReminder(current.id, 10)
                                            app.reminderScheduler.scheduleSnoozeAlarm(current.id, until)
                                            NotificationHelper.cancelNotification(this@ReminderAlarmActivity, current.id)
                                            finish()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Snooze 10m")
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            TextButton(
                                onClick = {
                                    scope.launch {
                                        app.repository.markReminderDismissed(current.id)
                                        app.reminderScheduler.cancelSnoozeAlarm(current.id)
                                        NotificationHelper.cancelNotification(this@ReminderAlarmActivity, current.id)
                                        finish()
                                    }
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
    }
}
