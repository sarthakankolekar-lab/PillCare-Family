package com.pillcare.family.data.repository

import com.pillcare.family.data.local.PillCareDatabase
import com.pillcare.family.data.local.entity.FamilyMemberEntity
import com.pillcare.family.data.local.entity.MedicineEntity
import com.pillcare.family.data.local.entity.MedicineReminderEntity
import com.pillcare.family.data.local.entity.MedicineScheduleEntity
import com.pillcare.family.data.local.model.FamilyMemberWithMedicines
import com.pillcare.family.data.local.model.MedicineWithSchedules
import com.pillcare.family.data.model.ReminderStatus
import com.pillcare.family.util.TimeFormatUtils
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class PillCareRepository(private val database: PillCareDatabase) {
    private val familyDao = database.familyMemberDao()
    private val medicineDao = database.medicineDao()
    private val reminderDao = database.medicineReminderDao()

    fun observeMembersWithMedicines(): Flow<List<FamilyMemberWithMedicines>> =
        familyDao.observeMembersWithMedicines()

    fun observeAllMembers(): Flow<List<FamilyMemberEntity>> =
        familyDao.observeAllMembers()

    fun observeAllMedicinesWithSchedules(): Flow<List<MedicineWithSchedules>> =
        medicineDao.observeAllMedicinesWithSchedules()

    fun observeTodayReminders(date: LocalDate = LocalDate.now()): Flow<List<MedicineReminderEntity>> {
        val (start, end) = TimeFormatUtils.dayBoundsMillis(date)
        return reminderDao.observeRemindersBetween(start, end)
    }

    fun observeAllHistory(): Flow<List<MedicineReminderEntity>> =
        reminderDao.observeAllReminders()

    fun observeHistoryByMemberName(memberName: String): Flow<List<MedicineReminderEntity>> =
        reminderDao.observeRemindersByMemberName(memberName)

    fun observeDistinctHistoryMemberNames(): Flow<List<String>> =
        reminderDao.observeDistinctMemberNamesInHistory()

    suspend fun getMemberById(id: Long): FamilyMemberEntity? = familyDao.getById(id)

    suspend fun addFamilyMember(name: String): Long =
        familyDao.insert(FamilyMemberEntity(name = name.trim()))

    suspend fun updateFamilyMember(member: FamilyMemberEntity) {
        familyDao.update(member.copy(name = member.name.trim()))
    }

    suspend fun deleteFamilyMember(member: FamilyMemberEntity) {
        familyDao.delete(member)
    }

    suspend fun getMedicineWithSchedules(id: Long): MedicineWithSchedules? =
        medicineDao.getMedicineWithSchedulesById(id)

    suspend fun getActiveMedicinesWithSchedules(): List<MedicineWithSchedules> =
        medicineDao.getActiveMedicinesWithSchedules()

    suspend fun getScheduleById(scheduleId: Long): MedicineScheduleEntity? =
        medicineDao.getScheduleById(scheduleId)

    suspend fun saveMedicineWithSchedules(
        medicine: MedicineEntity,
        schedules: List<MedicineScheduleEntity>
    ): Long {
        val isNew = medicine.id == 0L
        val medicineId = if (isNew) {
            medicineDao.insertMedicine(medicine)
        } else {
            medicineDao.updateMedicine(medicine)
            // Clear future open reminders so updated schedules take effect cleanly
            reminderDao.deleteFutureOpenRemindersForMedicine(medicine.id, System.currentTimeMillis())
            medicineDao.deleteSchedulesForMedicine(medicine.id)
            medicine.id
        }

        val toInsert = schedules.map { it.copy(id = 0, medicineId = medicineId) }
        medicineDao.insertSchedules(toInsert)
        ensureTodayRemindersGenerated()
        return medicineId
    }

    suspend fun setMedicineActive(medicineId: Long, isActive: Boolean) {
        medicineDao.setMedicineActive(medicineId, isActive)
        if (!isActive) {
            reminderDao.deleteFutureOpenRemindersForMedicine(medicineId, System.currentTimeMillis())
        } else {
            ensureTodayRemindersGenerated()
        }
    }

    suspend fun deleteMedicine(medicine: MedicineEntity) {
        reminderDao.deleteFutureOpenRemindersForMedicine(medicine.id, System.currentTimeMillis())
        medicineDao.deleteMedicine(medicine)
    }

    suspend fun getReminderById(id: Long): MedicineReminderEntity? = reminderDao.getById(id)

    suspend fun getActiveSnoozedReminders(nowMillis: Long = System.currentTimeMillis()): List<MedicineReminderEntity> =
        reminderDao.getActiveSnoozedReminders(nowMillis)

    suspend fun markReminderTaken(reminderId: Long, takenAtMillis: Long = System.currentTimeMillis()) {
        reminderDao.updateStatus(reminderId, ReminderStatus.TAKEN, takenAtMillis)
    }

    suspend fun markReminderDismissed(reminderId: Long) {
        reminderDao.updateStatus(reminderId, ReminderStatus.DISMISSED, null)
    }

    suspend fun snoozeReminder(reminderId: Long, snoozeMinutes: Int): Long {
        val snoozedUntil = System.currentTimeMillis() + snoozeMinutes * 60_000L
        reminderDao.markSnoozed(reminderId, snoozedUntil)
        return snoozedUntil
    }

    suspend fun ensureTodayRemindersGenerated(
        today: LocalDate = LocalDate.now(),
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val (dayStart, dayEnd) = TimeFormatUtils.dayBoundsMillis(today)
        val todayDayOfWeek = today.dayOfWeek
        val activeMedicines = medicineDao.getActiveMedicinesWithSchedules()

        for (item in activeMedicines) {
            val medicine = item.medicine
            val memberName = item.member?.name ?: "Family Member"
            val repeatDays = TimeFormatUtils.parseRepeatDays(medicine.repeatDays)
            if (todayDayOfWeek !in repeatDays) continue

            for (schedule in item.schedules) {
                if (!schedule.isEnabled) continue
                val existing = reminderDao.findForScheduleOnDay(schedule.id, dayStart, dayEnd)
                if (existing != null) continue

                val localTime = TimeFormatUtils.parseStorageTime(schedule.reminderTime)
                val scheduledMillis = TimeFormatUtils.localDateTimeToMillis(today, localTime)

                // Avoid creating a missed reminder for a time that already passed before the medicine was created
                if (scheduledMillis < medicine.createdAt - 60_000L) continue

                reminderDao.insert(
                    MedicineReminderEntity(
                        medicineId = medicine.id,
                        memberId = medicine.memberId,
                        scheduleId = schedule.id,
                        medicineNameSnapshot = medicine.medicineName,
                        memberNameSnapshot = memberName,
                        dosageSnapshot = medicine.dosage,
                        instructionsSnapshot = medicine.instructions,
                        scheduledDateTime = scheduledMillis,
                        relationshipType = schedule.relationshipType,
                        mealType = schedule.mealType,
                        status = ReminderStatus.PENDING
                    )
                )
            }
        }

        // Transition overdue open reminders (30-minute grace window) to MISSED
        val graceMillis = 30 * 60_000L
        val openReminders = reminderDao.getOpenRemindersForDay(dayStart, dayEnd)
        for (reminder in openReminders) {
            val effectiveTarget = reminder.snoozedUntil ?: reminder.scheduledDateTime
            if (nowMillis > effectiveTarget + graceMillis) {
                reminderDao.updateStatus(reminder.id, ReminderStatus.MISSED, null)
            }
        }
    }

    /**
     * Ensures a reminder row exists for a triggered schedule (for example if an alarm fires
     * just after midnight before the UI opened).
     */
    suspend fun getOrCreateReminderForScheduleTrigger(
        scheduleId: Long,
        triggerMillis: Long = System.currentTimeMillis()
    ): MedicineReminderEntity? {
        val schedule = medicineDao.getScheduleById(scheduleId) ?: return null
        val medWithSchedules = medicineDao.getMedicineWithSchedulesById(schedule.medicineId) ?: return null
        val medicine = medWithSchedules.medicine
        if (!medicine.isActive || !schedule.isEnabled) return null

        val today = LocalDate.now()
        val (dayStart, dayEnd) = TimeFormatUtils.dayBoundsMillis(today)
        val existing = reminderDao.findForScheduleOnDay(schedule.id, dayStart, dayEnd)
        if (existing != null) return existing

        val localTime = TimeFormatUtils.parseStorageTime(schedule.reminderTime)
        val scheduledMillis = TimeFormatUtils.localDateTimeToMillis(today, localTime)
        val id = reminderDao.insert(
            MedicineReminderEntity(
                medicineId = medicine.id,
                memberId = medicine.memberId,
                scheduleId = schedule.id,
                medicineNameSnapshot = medicine.medicineName,
                memberNameSnapshot = medWithSchedules.member?.name ?: "Family Member",
                dosageSnapshot = medicine.dosage,
                instructionsSnapshot = medicine.instructions,
                scheduledDateTime = scheduledMillis,
                relationshipType = schedule.relationshipType,
                mealType = schedule.mealType,
                status = ReminderStatus.PENDING
            )
        )
        return reminderDao.getById(id)
    }
}
