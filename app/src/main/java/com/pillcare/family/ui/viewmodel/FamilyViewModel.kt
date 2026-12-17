package com.pillcare.family.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pillcare.family.alarm.ReminderScheduler
import com.pillcare.family.data.local.entity.FamilyMemberEntity
import com.pillcare.family.data.local.model.FamilyMemberWithMedicines
import com.pillcare.family.data.repository.PillCareRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FamilyViewModel(
    private val repository: PillCareRepository,
    private val scheduler: ReminderScheduler
) : ViewModel() {

    val membersWithMedicines: StateFlow<List<FamilyMemberWithMedicines>> =
        repository.observeMembersWithMedicines()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    fun addMember(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.addFamilyMember(name)
        }
    }

    fun updateMember(member: FamilyMemberEntity, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateFamilyMember(member.copy(name = newName))
        }
    }

    fun deleteMember(item: FamilyMemberWithMedicines) {
        viewModelScope.launch(Dispatchers.IO) {
            // Cancel alarms for any medicines belonging to this member before deleting
            for (med in item.medicines) {
                val full = repository.getMedicineWithSchedules(med.id)
                full?.schedules?.forEach { scheduler.cancelScheduleAlarm(it.id) }
            }
            repository.deleteFamilyMember(item.member)
        }
    }
}
