package com.pillcare.family

import android.app.Application
import com.pillcare.family.alarm.NotificationHelper
import com.pillcare.family.alarm.ReminderScheduler
import com.pillcare.family.data.datastore.SettingsRepository
import com.pillcare.family.data.local.PillCareDatabase
import com.pillcare.family.data.repository.PillCareRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PillCareApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: PillCareDatabase by lazy { PillCareDatabase.getInstance(this) }
    val repository: PillCareRepository by lazy { PillCareRepository(database) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        applicationScope.launch {
            reminderScheduler.rescheduleAll(repository)
        }
    }
}
