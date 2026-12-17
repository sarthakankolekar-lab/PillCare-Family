package com.pillcare.family.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pillcare.family.data.local.entity.MedicineReminderEntity
import com.pillcare.family.data.repository.PillCareRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HistoryUiState(
    val memberNames: List<String> = emptyList(),
    val selectedMemberName: String? = null,
    val records: List<MedicineReminderEntity> = emptyList()
)

class HistoryViewModel(repository: PillCareRepository) : ViewModel() {
    private val selectedFilter = MutableStateFlow<String?>(null)

    val uiState: StateFlow<HistoryUiState> = combine(
        repository.observeAllHistory(),
        repository.observeDistinctHistoryMemberNames(),
        selectedFilter
    ) { allRecords, memberNames, filter ->
        val filtered = if (filter == null) {
            allRecords
        } else {
            allRecords.filter { it.memberNameSnapshot == filter }
        }
        HistoryUiState(
            memberNames = memberNames,
            selectedMemberName = filter,
            records = filtered
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HistoryUiState()
    )

    fun selectMemberFilter(memberName: String?) {
        selectedFilter.value = memberName
    }
}
