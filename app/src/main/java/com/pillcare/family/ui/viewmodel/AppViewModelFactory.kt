package com.pillcare.family.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.pillcare.family.PillCareApplication

class AppViewModelFactory(private val app: PillCareApplication) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) ->
                HomeViewModel(app, app.repository, app.reminderScheduler) as T
            modelClass.isAssignableFrom(FamilyViewModel::class.java) ->
                FamilyViewModel(app.repository, app.reminderScheduler) as T
            modelClass.isAssignableFrom(MedicinesViewModel::class.java) ->
                MedicinesViewModel(app.repository, app.reminderScheduler) as T
            modelClass.isAssignableFrom(HistoryViewModel::class.java) ->
                HistoryViewModel(app.repository) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(app.settingsRepository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
