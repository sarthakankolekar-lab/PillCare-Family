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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pillcare.family.data.local.entity.MedicineReminderEntity
import com.pillcare.family.data.model.ReminderStatus
import com.pillcare.family.ui.components.MedicalDisclaimerCard
import com.pillcare.family.ui.components.ReminderStatusBadge
import com.pillcare.family.ui.theme.StatusMissed
import com.pillcare.family.ui.theme.StatusPending
import com.pillcare.family.ui.theme.StatusTaken
import com.pillcare.family.ui.viewmodel.HomeViewModel
import com.pillcare.family.util.TimeFormatUtils

@Composable
fun HomeScreen(viewModel: HomeViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshTodayReminders()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Today's Overview",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryStatCard(
                        label = "Total",
                        count = state.totalCount,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatCard(
                        label = "Taken",
                        count = state.takenCount,
                        accent = StatusTaken,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatCard(
                        label = "Pending",
                        count = state.pendingCount,
                        accent = StatusPending,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryStatCard(
                        label = "Missed",
                        count = state.missedCount,
                        accent = StatusMissed,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatCard(
                        label = "Upcoming",
                        count = state.upcomingCount,
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            MedicalDisclaimerCard()
        }

        if (state.totalCount == 0) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No reminders scheduled for today",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Add family members in Family and configure medicines with Before/After Meal schedules in Medicines.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            if (state.morningReminders.isNotEmpty()) {
                item { PeriodHeader("Morning") }
                items(state.morningReminders, key = { it.id }) { reminder ->
                    TodayReminderCard(
                        reminder = reminder,
                        onMarkTaken = { viewModel.markAsTaken(reminder.id) },
                        onSnooze5 = { viewModel.snooze(reminder.id, 5) }
                    )
                }
            }
            if (state.afternoonReminders.isNotEmpty()) {
                item { PeriodHeader("Afternoon") }
                items(state.afternoonReminders, key = { it.id }) { reminder ->
                    TodayReminderCard(
                        reminder = reminder,
                        onMarkTaken = { viewModel.markAsTaken(reminder.id) },
                        onSnooze5 = { viewModel.snooze(reminder.id, 5) }
                    )
                }
            }
            if (state.eveningReminders.isNotEmpty()) {
                item { PeriodHeader("Evening") }
                items(state.eveningReminders, key = { it.id }) { reminder ->
                    TodayReminderCard(
                        reminder = reminder,
                        onMarkTaken = { viewModel.markAsTaken(reminder.id) },
                        onSnooze5 = { viewModel.snooze(reminder.id, 5) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryStatCard(
    label: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PeriodHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 6.dp)
    )
}

@Composable
private fun TodayReminderCard(
    reminder: MedicineReminderEntity,
    onMarkTaken: () -> Unit,
    onSnooze5: () -> Unit
) {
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
                Text(
                    text = reminder.memberNameSnapshot,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                ReminderStatusBadge(status = reminder.status)
            }

            Text(
                text = reminder.medicineNameSnapshot,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            if (reminder.dosageSnapshot.isNotBlank()) {
                Text(
                    text = "Dosage: ${reminder.dosageSnapshot}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "${reminder.relationshipType.displayName} ${reminder.mealType.displayName} · ${TimeFormatUtils.formatMillisTime(reminder.scheduledDateTime)}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )

            if (reminder.status != ReminderStatus.TAKEN && reminder.status != ReminderStatus.DISMISSED) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onMarkTaken,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusTaken),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text("Mark as Taken")
                    }
                    if (reminder.status == ReminderStatus.PENDING || reminder.status == ReminderStatus.SNOOZED) {
                        OutlinedButton(
                            onClick = onSnooze5,
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Snooze 5m")
                        }
                    }
                }
            } else if (reminder.status == ReminderStatus.TAKEN && reminder.actualTakenAt != null) {
                Text(
                    text = "Taken at ${TimeFormatUtils.formatMillisTime(reminder.actualTakenAt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusTaken
                )
            }
        }
    }
}
