package com.pillcare.family.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pillcare.family.alarm.ReminderScheduler
import com.pillcare.family.data.local.entity.FamilyMemberEntity
import com.pillcare.family.data.local.entity.MedicineEntity
import com.pillcare.family.data.local.entity.MedicineScheduleEntity
import com.pillcare.family.data.local.model.MedicineWithSchedules
import com.pillcare.family.data.model.MealRelationship
import com.pillcare.family.data.model.MealType
import com.pillcare.family.data.repository.PillCareRepository
import com.pillcare.family.util.TimeFormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek

data class ScheduleDraft(
    val localId: Long = System.nanoTime(),
    val relationshipType: MealRelationship,
    val mealType: MealType,
    val reminderTime: String // "HH:mm"
)

class MedicinesViewModel(
    private val repository: PillCareRepository,
    private val scheduler: ReminderScheduler
) : ViewModel() {

    val medicines: StateFlow<List<MedicineWithSchedules>> =
        repository.observeAllMedicinesWithSchedules()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    val familyMembers: StateFlow<List<FamilyMemberEntity>> =
        repository.observeAllMembers()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    fun saveMedicine(
        editingMedicine: MedicineEntity?,
        memberId: Long,
        medicineName: String,
        dosage: String,
        instructions: String,
        repeatDays: Set<DayOfWeek>,
        scheduleDrafts: List<ScheduleDraft>,
        isActive: Boolean
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            if (editingMedicine != null) {
                val existing = repository.getMedicineWithSchedules(editingMedicine.id)
                existing?.schedules?.forEach { scheduler.cancelScheduleAlarm(it.id) }
            }

            val entity = MedicineEntity(
                id = editingMedicine?.id ?: 0L,
                memberId = memberId,
                medicineName = medicineName.trim(),
                dosage = dosage.trim(),
                instructions = instructions.trim(),
                isActive = isActive,
                repeatDays = TimeFormatUtils.encodeRepeatDays(repeatDays),
                createdAt = editingMedicine?.createdAt ?: System.currentTimeMillis()
            )

            val scheduleEntities = scheduleDrafts.map { draft ->
                MedicineScheduleEntity(
                    medicineId = entity.id,
                    relationshipType = draft.relationshipType,
                    mealType = draft.mealType,
                    reminderTime = draft.reminderTime,
                    isEnabled = true
                )
            }

            repository.saveMedicineWithSchedules(entity, scheduleEntities)
            scheduler.rescheduleAll(repository)
        }
    }

    fun toggleActive(item: MedicineWithSchedules, active: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setMedicineActive(item.medicine.id, active)
            if (!active) {
                item.schedules.forEach { scheduler.cancelScheduleAlarm(it.id) }
            } else {
                scheduler.rescheduleAll(repository)
            }
        }
    }

    fun deleteMedicine(item: MedicineWithSchedules) {
        viewModelScope.launch(Dispatchers.IO) {
            item.schedules.forEach { scheduler.cancelScheduleAlarm(it.id) }
            repository.deleteMedicine(item.medicine)
        }
    }
}
