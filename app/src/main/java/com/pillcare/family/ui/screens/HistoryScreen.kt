package com.pillcare.family.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pillcare.family.data.local.entity.MedicineReminderEntity
import com.pillcare.family.data.model.ReminderStatus
import com.pillcare.family.ui.components.ReminderStatusBadge
import com.pillcare.family.ui.theme.StatusTaken
import com.pillcare.family.ui.viewmodel.HistoryViewModel
import com.pillcare.family.util.TimeFormatUtils

@Composable
fun HistoryScreen(viewModel: HistoryViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Reminder History",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        if (state.memberNames.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = state.selectedMemberName == null,
                            onClick = { viewModel.selectMemberFilter(null) },
                            label = { Text("All Members") }
                        )
                    }
                    items(state.memberNames) { name ->
                        FilterChip(
                            selected = state.selectedMemberName == name,
                            onClick = { viewModel.selectMemberFilter(name) },
                            label = { Text(name) }
                        )
                    }
                }
            }
        }

        if (state.records.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text(
                            text = "No history records yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Taken, missed, and dismissed reminders will appear here and remain saved even if a medicine or family member is deleted.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(state.records, key = { it.id }) { record ->
                HistoryRecordCard(record = record)
            }
        }
    }
}

@Composable
private fun HistoryRecordCard(record: MedicineReminderEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = record.memberNameSnapshot,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                ReminderStatusBadge(status = record.status)
            }

            Text(
                text = record.medicineNameSnapshot,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "${record.relationshipType.displayName} ${record.mealType.displayName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Scheduled: ${TimeFormatUtils.formatMillisDateTime(record.scheduledDateTime)}",
                style = MaterialTheme.typography.bodyMedium
            )

            if (record.status == ReminderStatus.TAKEN && record.actualTakenAt != null) {
                Text(
                    text = "Taken at: ${TimeFormatUtils.formatMillisDateTime(record.actualTakenAt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusTaken,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
