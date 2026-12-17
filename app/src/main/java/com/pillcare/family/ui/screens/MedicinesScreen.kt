package com.pillcare.family.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pillcare.family.data.local.entity.FamilyMemberEntity
import com.pillcare.family.data.local.model.MedicineWithSchedules
import com.pillcare.family.data.model.MealRelationship
import com.pillcare.family.data.model.MealType
import com.pillcare.family.ui.components.ConfirmDeleteDialog
import com.pillcare.family.ui.viewmodel.MedicinesViewModel
import com.pillcare.family.ui.viewmodel.ScheduleDraft
import com.pillcare.family.util.TimeFormatUtils
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun MedicinesScreen(viewModel: MedicinesViewModel) {
    val medicines by viewModel.medicines.collectAsStateWithLifecycle()
    val members by viewModel.familyMembers.collectAsStateWithLifecycle()

    var showEditor by remember { mutableStateOf(false) }
    var editingMedicine by remember { mutableStateOf<MedicineWithSchedules?>(null) }
    var deletingMedicine by remember { mutableStateOf<MedicineWithSchedules?>(null) }
    var showNoMembersNotice by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Medicines",
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            if (medicines.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(24.dp)) {
                            Text(
                                text = "No medicines added yet",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap the + button to add a medicine and set its Before/After Meal reminder times.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(medicines, key = { it.medicine.id }) { item ->
                    MedicineCard(
                        item = item,
                        onToggleActive = { active -> viewModel.toggleActive(item, active) },
                        onEdit = {
                            editingMedicine = item
                            showEditor = true
                        },
                        onDelete = { deletingMedicine = item }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = {
                if (members.isEmpty()) {
                    showNoMembersNotice = true
                } else {
                    editingMedicine = null
                    showEditor = true
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add medicine")
        }
    }

    if (showNoMembersNotice) {
        AlertDialog(
            onDismissRequest = { showNoMembersNotice = false },
            title = { Text("Add a Family Member First") },
            text = {
                Text("Please add at least one family member on the Family tab before creating a medicine.")
            },
            confirmButton = {
                TextButton(onClick = { showNoMembersNotice = false }) {
                    Text("OK")
                }
            }
        )
    }

    if (showEditor) {
        AddEditMedicineDialog(
            editingItem = editingMedicine,
            members = members,
            onSave = { memberId, name, dosage, instructions, repeatDays, schedules, isActive ->
                viewModel.saveMedicine(
                    editingMedicine = editingMedicine?.medicine,
                    memberId = memberId,
                    medicineName = name,
                    dosage = dosage,
                    instructions = instructions,
                    repeatDays = repeatDays,
                    scheduleDrafts = schedules,
                    isActive = isActive
                )
                showEditor = false
                editingMedicine = null
            },
            onDismiss = {
                showEditor = false
                editingMedicine = null
            }
        )
    }

    deletingMedicine?.let { item ->
        ConfirmDeleteDialog(
            title = "Delete ${item.medicine.medicineName}?",
            message = "This removes the medicine and cancels its upcoming reminders. Past reminder history records will be preserved.",
            onConfirm = {
                viewModel.deleteMedicine(item)
                deletingMedicine = null
            },
            onDismiss = { deletingMedicine = null }
        )
    }
}

@Composable
private fun MedicineCard(
    item: MedicineWithSchedules,
    onToggleActive: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val med = item.medicine
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.member?.name ?: "Family Member",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = med.medicineName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Switch(
                    checked = med.isActive,
                    onCheckedChange = onToggleActive
                )
            }

            if (med.dosage.isNotBlank()) {
                Text(
                    text = "Dosage: ${med.dosage}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (med.instructions.isNotBlank()) {
                Text(
                    text = "Instructions: ${med.instructions}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Repeat: ${TimeFormatUtils.formatRepeatDaysSummary(med.repeatDays)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (item.schedules.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Schedules",
                            style = MaterialTheme.typography.labelLarge
                        )
                        item.schedules.forEach { schedule ->
                            Text(
                                text = "• ${schedule.relationshipType.displayName} ${schedule.mealType.displayName} — ${TimeFormatUtils.formatStorageTimeForDisplay(schedule.reminderTime)}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = null)
                    Spacer(modifier = Modifier.padding(horizontal = 2.dp))
                    Text("Edit")
                }
                TextButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.padding(horizontal = 2.dp))
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddEditMedicineDialog(
    editingItem: MedicineWithSchedules?,
    members: List<FamilyMemberEntity>,
    onSave: (
        memberId: Long,
        name: String,
        dosage: String,
        instructions: String,
        repeatDays: Set<DayOfWeek>,
        schedules: List<ScheduleDraft>,
        isActive: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMemberId by remember(editingItem, members) {
        mutableStateOf(
            editingItem?.medicine?.memberId ?: members.firstOrNull()?.id
        )
    }
    var memberDropdownExpanded by remember { mutableStateOf(false) }

    var medicineName by remember(editingItem) {
        mutableStateOf(editingItem?.medicine?.medicineName ?: "")
    }
    var dosage by remember(editingItem) {
        mutableStateOf(editingItem?.medicine?.dosage ?: "")
    }
    var instructions by remember(editingItem) {
        mutableStateOf(editingItem?.medicine?.instructions ?: "")
    }
    var isActive by remember(editingItem) {
        mutableStateOf(editingItem?.medicine?.isActive ?: true)
    }
    var selectedDays by remember(editingItem) {
        mutableStateOf(
            if (editingItem != null) {
                TimeFormatUtils.parseRepeatDays(editingItem.medicine.repeatDays)
            } else {
                emptySet()
            }
        )
    }
    var scheduleDrafts by remember(editingItem) {
        mutableStateOf<List<ScheduleDraft>>(
            editingItem?.schedules?.map {
                ScheduleDraft(
                    localId = it.id,
                    relationshipType = it.relationshipType,
                    mealType = it.mealType,
                    reminderTime = it.reminderTime
                )
            } ?: emptyList()
        )
    }

    var validationError by remember { mutableStateOf<String?>(null) }
    var showScheduleBuilder by remember { mutableStateOf(false) }
    var editingDraft by remember { mutableStateOf<ScheduleDraft?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(if (editingItem == null) "Add Medicine" else "Edit Medicine")
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                val memberId = selectedMemberId
                                when {
                                    memberId == null ->
                                        validationError = "Please select a family member."
                                    medicineName.isBlank() ->
                                        validationError = "Please enter the medicine name."
                                    selectedDays.isEmpty() ->
                                        validationError = "Please select at least one repeat day."
                                    scheduleDrafts.isEmpty() ->
                                        validationError = "Please add at least one reminder schedule."
                                    else -> {
                                        onSave(
                                            memberId,
                                            medicineName,
                                            dosage,
                                            instructions,
                                            selectedDays,
                                            scheduleDrafts,
                                            isActive
                                        )
                                    }
                                }
                            }
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (validationError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = validationError!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Family member dropdown
                ExposedDropdownMenuBox(
                    expanded = memberDropdownExpanded,
                    onExpandedChange = { memberDropdownExpanded = !memberDropdownExpanded }
                ) {
                    val selectedMemberName =
                        members.firstOrNull { it.id == selectedMemberId }?.name ?: "Select family member"
                    OutlinedTextField(
                        value = selectedMemberName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Family Member *") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = memberDropdownExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = memberDropdownExpanded,
                        onDismissRequest = { memberDropdownExpanded = false }
                    ) {
                        members.forEach { member ->
                            DropdownMenuItem(
                                text = { Text(member.name) },
                                onClick = {
                                    selectedMemberId = member.id
                                    memberDropdownExpanded = false
                                    validationError = null
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = medicineName,
                    onValueChange = {
                        medicineName = it
                        validationError = null
                    },
                    label = { Text("Medicine Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = dosage,
                    onValueChange = { dosage = it },
                    label = { Text("Dosage (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Instructions (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Active", style = MaterialTheme.typography.titleMedium)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }

                HorizontalDivider()

                // Repeat days
                Text("Repeat Days *", style = MaterialTheme.typography.titleMedium)
                val allDays = DayOfWeek.entries.toSet()
                val isEveryDay = selectedDays.size == 7
                FilterChip(
                    selected = isEveryDay,
                    onClick = {
                        selectedDays = if (isEveryDay) emptySet() else allDays
                        validationError = null
                    },
                    label = { Text("Every day") }
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DayOfWeek.entries.forEach { day ->
                        val selected = day in selectedDays
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedDays = if (selected) selectedDays - day else selectedDays + day
                                validationError = null
                            },
                            label = {
                                Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault()))
                            }
                        )
                    }
                }

                HorizontalDivider()

                // Schedules section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Reminder Schedules *", style = MaterialTheme.typography.titleMedium)
                    Button(
                        onClick = {
                            editingDraft = null
                            showScheduleBuilder = true
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.padding(horizontal = 2.dp))
                        Text("Add Schedule")
                    }
                }

                if (scheduleDrafts.isEmpty()) {
                    Text(
                        text = "No schedules added yet. Tap 'Add Schedule' to choose Before/After Meal, Meal, and your exact time.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        scheduleDrafts.forEach { draft ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${draft.relationshipType.displayName} ${draft.mealType.displayName}",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = TimeFormatUtils.formatStorageTimeForDisplay(draft.reminderTime),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Row {
                                        IconButton(
                                            onClick = {
                                                editingDraft = draft
                                                showScheduleBuilder = true
                                            }
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit schedule")
                                        }
                                        IconButton(
                                            onClick = {
                                                scheduleDrafts = scheduleDrafts.filterNot {
                                                    it.localId == draft.localId
                                                }
                                            }
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Remove schedule",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showScheduleBuilder) {
        ScheduleBuilderDialog(
            initialDraft = editingDraft,
            existingDrafts = scheduleDrafts,
            onConfirm = { newDraft ->
                scheduleDrafts = if (editingDraft != null) {
                    scheduleDrafts.map { if (it.localId == newDraft.localId) newDraft else it }
                } else {
                    scheduleDrafts + newDraft
                }
                validationError = null
                showScheduleBuilder = false
                editingDraft = null
            },
            onDismiss = {
                showScheduleBuilder = false
                editingDraft = null
            }
        )
    }
}

/**
 * Enforces the exact 3-step manual reminder scheduling flow:
 * Step 1: Before Meal / After Meal
 * Step 2: Breakfast / Lunch / Dinner
 * Step 3: User manually selects the exact time (no predefined or default time!)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleBuilderDialog(
    initialDraft: ScheduleDraft?,
    existingDrafts: List<ScheduleDraft>,
    onConfirm: (ScheduleDraft) -> Unit,
    onDismiss: () -> Unit
) {
    var relationship by remember(initialDraft) {
        mutableStateOf(initialDraft?.relationshipType)
    }
    var mealType by remember(initialDraft) {
        mutableStateOf(initialDraft?.mealType)
    }
    var reminderTime by remember(initialDraft) {
        mutableStateOf(initialDraft?.reminderTime)
    }
    var showTimePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialDraft == null) "Add Reminder Schedule" else "Edit Reminder Schedule",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Step 1
                Text(
                    text = "Step 1: Select Meal Relationship",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MealRelationship.entries.forEach { option ->
                        FilterChip(
                            selected = relationship == option,
                            onClick = {
                                relationship = option
                                errorText = null
                            },
                            label = { Text(option.displayName) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Step 2
                Text(
                    text = "Step 2: Select Meal",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MealType.entries.forEach { meal ->
                        FilterChip(
                            selected = mealType == meal,
                            onClick = {
                                mealType = meal
                                errorText = null
                            },
                            label = { Text(meal.displayName) }
                        )
                    }
                }

                // Step 3
                Text(
                    text = "Step 3: Enter Reminder Time",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = reminderTime?.let { TimeFormatUtils.formatStorageTimeForDisplay(it) }
                            ?: "Select Time (Required)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val rel = relationship
                    val meal = mealType
                    val time = reminderTime
                    when {
                        rel == null -> errorText = "Please select Before Meal or After Meal."
                        meal == null -> errorText = "Please select Breakfast, Lunch, or Dinner."
                        time == null -> errorText = "Please select the reminder time."
                        else -> {
                            val isDuplicate = existingDrafts.any {
                                it.localId != initialDraft?.localId &&
                                    it.relationshipType == rel &&
                                    it.mealType == meal &&
                                    it.reminderTime == time
                            }
                            if (isDuplicate) {
                                errorText = "This schedule already exists for this medicine."
                            } else {
                                onConfirm(
                                    ScheduleDraft(
                                        localId = initialDraft?.localId ?: System.nanoTime(),
                                        relationshipType = rel,
                                        mealType = meal,
                                        reminderTime = time
                                    )
                                )
                            }
                        }
                    }
                }
            ) {
                Text("Confirm", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showTimePicker) {
        val parsed = reminderTime?.let { runCatching { TimeFormatUtils.parseStorageTime(it) }.getOrNull() }
        val pickerState = rememberTimePickerState(
            initialHour = parsed?.hour ?: 0,
            initialMinute = parsed?.minute ?: 0,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Reminder Time") },
            text = {
                TimePicker(state = pickerState)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        reminderTime = TimeFormatUtils.toStorageTime(
                            pickerState.hour,
                            pickerState.minute
                        )
                        errorText = null
                        showTimePicker = false
                    }
                ) {
                    Text("Set Time", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
