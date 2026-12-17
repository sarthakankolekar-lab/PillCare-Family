package com.pillcare.family.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.pillcare.family.data.local.entity.MedicineReminderEntity
import com.pillcare.family.data.model.ReminderStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicineReminderDao {
    @Query(
        "SELECT * FROM medicine_reminders " +
            "WHERE scheduledDateTime >= :startMillis AND scheduledDateTime < :endMillis " +
            "ORDER BY scheduledDateTime ASC"
    )
    fun observeRemindersBetween(startMillis: Long, endMillis: Long): Flow<List<MedicineReminderEntity>>

    @Query("SELECT * FROM medicine_reminders ORDER BY scheduledDateTime DESC")
    fun observeAllReminders(): Flow<List<MedicineReminderEntity>>

    @Query(
        "SELECT * FROM medicine_reminders " +
            "WHERE memberNameSnapshot = :memberName " +
            "ORDER BY scheduledDateTime DESC"
    )
    fun observeRemindersByMemberName(memberName: String): Flow<List<MedicineReminderEntity>>

    @Query("SELECT DISTINCT memberNameSnapshot FROM medicine_reminders ORDER BY memberNameSnapshot ASC")
    fun observeDistinctMemberNamesInHistory(): Flow<List<String>>

    @Query("SELECT * FROM medicine_reminders WHERE id = :id")
    suspend fun getById(id: Long): MedicineReminderEntity?

    @Query(
        "SELECT * FROM medicine_reminders " +
            "WHERE scheduleId = :scheduleId AND scheduledDateTime >= :dayStart AND scheduledDateTime < :dayEnd " +
            "LIMIT 1"
    )
    suspend fun findForScheduleOnDay(
        scheduleId: Long,
        dayStart: Long,
        dayEnd: Long
    ): MedicineReminderEntity?

    @Query(
        "SELECT * FROM medicine_reminders " +
            "WHERE status IN ('PENDING', 'SNOOZED') AND scheduledDateTime >= :dayStart AND scheduledDateTime < :dayEnd"
    )
    suspend fun getOpenRemindersForDay(dayStart: Long, dayEnd: Long): List<MedicineReminderEntity>

    @Query("SELECT * FROM medicine_reminders WHERE status = 'SNOOZED' AND snoozedUntil > :nowMillis")
    suspend fun getActiveSnoozedReminders(nowMillis: Long): List<MedicineReminderEntity>

    @Query(
        "DELETE FROM medicine_reminders " +
            "WHERE medicineId = :medicineId AND status IN ('PENDING', 'SNOOZED') AND scheduledDateTime >= :fromMillis"
    )
    suspend fun deleteFutureOpenRemindersForMedicine(medicineId: Long, fromMillis: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: MedicineReminderEntity): Long

    @Update
    suspend fun update(reminder: MedicineReminderEntity)

    @Query(
        "UPDATE medicine_reminders " +
            "SET status = :status, actualTakenAt = :actualTakenAt, snoozedUntil = NULL " +
            "WHERE id = :id"
    )
    suspend fun updateStatus(id: Long, status: ReminderStatus, actualTakenAt: Long?)

    @Query(
        "UPDATE medicine_reminders " +
            "SET status = 'SNOOZED', snoozedUntil = :snoozedUntil " +
            "WHERE id = :id"
    )
    suspend fun markSnoozed(id: Long, snoozedUntil: Long)
}
