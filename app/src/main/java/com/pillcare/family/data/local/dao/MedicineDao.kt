package com.pillcare.family.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.pillcare.family.data.local.entity.MedicineEntity
import com.pillcare.family.data.local.entity.MedicineScheduleEntity
import com.pillcare.family.data.local.model.MedicineWithSchedules
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicineDao {
    @Transaction
    @Query("SELECT * FROM medicines ORDER BY createdAt DESC")
    fun observeAllMedicinesWithSchedules(): Flow<List<MedicineWithSchedules>>

    @Transaction
    @Query("SELECT * FROM medicines WHERE isActive = 1")
    suspend fun getActiveMedicinesWithSchedules(): List<MedicineWithSchedules>

    @Transaction
    @Query("SELECT * FROM medicines WHERE id = :medicineId")
    suspend fun getMedicineWithSchedulesById(medicineId: Long): MedicineWithSchedules?

    @Query("SELECT * FROM medicine_schedules WHERE id = :scheduleId")
    suspend fun getScheduleById(scheduleId: Long): MedicineScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicine(medicine: MedicineEntity): Long

    @Update
    suspend fun updateMedicine(medicine: MedicineEntity)

    @Delete
    suspend fun deleteMedicine(medicine: MedicineEntity)

    @Query("UPDATE medicines SET isActive = :isActive WHERE id = :medicineId")
    suspend fun setMedicineActive(medicineId: Long, isActive: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedules(schedules: List<MedicineScheduleEntity>): List<Long>

    @Query("DELETE FROM medicine_schedules WHERE medicineId = :medicineId")
    suspend fun deleteSchedulesForMedicine(medicineId: Long)

    @Query("SELECT * FROM medicine_schedules WHERE medicineId = :medicineId")
    suspend fun getSchedulesForMedicine(medicineId: Long): List<MedicineScheduleEntity>
}
