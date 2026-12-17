package com.pillcare.family.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pillcare.family.alarm.NotificationHelper
import com.pillcare.family.alarm.ReminderScheduler
import com.pillcare.family.data.local.entity.MedicineReminderEntity
import com.pillcare.family.data.model.ReminderStatus
import com.pillcare.family.data.repository.PillCareRepository
import com.pillcare.family.util.TimeFormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val totalCount: Int = 0,
    val takenCount: Int = 0,
    val pendingCount: Int = 0,
    val missedCount: Int = 0,
    val upcomingCount: Int = 0,
    val morningReminders: List<MedicineReminderEntity> = emptyList(),
    val afternoonReminders: List<MedicineReminderEntity> = emptyList(),
    val eveningReminders: List<MedicineReminderEntity> = emptyList()
)

class HomeViewModel(
    private val appContext: Context,
    private val repository: PillCareRepository,
    private val scheduler: ReminderScheduler
) : ViewModel() {

    init {
        refreshTodayReminders()
    }

    val uiState: StateFlow<HomeUiState> = repository.observeTodayReminders()
        .map { reminders ->
            val now = System.currentTimeMillis()
            val taken = reminders.count { it.status == ReminderStatus.TAKEN }
            val missed = reminders.count { it.status == ReminderStatus.MISSED }
            val pending = reminders.count {
                it.status == ReminderStatus.PENDING || it.status == ReminderStatus.SNOOZED
            }
            val upcoming = reminders.count {
                (it.status == ReminderStatus.PENDING || it.status == ReminderStatus.SNOOZED) &&
                    (it.snoozedUntil ?: it.scheduledDateTime) > now
            }

            val grouped = reminders.groupBy { TimeFormatUtils.timePeriodLabel(it.scheduledDateTime) }
            HomeUiState(
                totalCount = reminders.size,
                takenCount = taken,
                pendingCount = pending,
                missedCount = missed,
                upcomingCount = upcoming,
                morningReminders = grouped["Morning"].orEmpty(),
                afternoonReminders = grouped["Afternoon"].orEmpty(),
                eveningReminders = grouped["Evening"].orEmpty()
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = HomeUiState()
        )

    fun refreshTodayReminders() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureTodayRemindersGenerated()
        }
    }

    fun markAsTaken(reminderId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.markReminderTaken(reminderId)
            scheduler.cancelSnoozeAlarm(reminderId)
            NotificationHelper.cancelNotification(appContext, reminderId)
        }
    }

    fun snooze(reminderId: Long, minutes: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val until = repository.snoozeReminder(reminderId, minutes)
            scheduler.scheduleSnoozeAlarm(reminderId, until)
            NotificationHelper.cancelNotification(appContext, reminderId)
        }
    }

    fun dismiss(reminderId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.markReminderDismissed(reminderId)
            scheduler.cancelSnoozeAlarm(reminderId)
            NotificationHelper.cancelNotification(appContext, reminderId)
        }
    }
}
