package com.pillcare.family.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "medicines",
    foreignKeys = [
        ForeignKey(
            entity = FamilyMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["memberId"])]
)
data class MedicineEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val memberId: Long,
    val medicineName: String,
    val dosage: String = "",
    val instructions: String = "",
    val isActive: Boolean = true,
    val repeatDays: String, // Comma-separated DayOfWeek values: "1,2,3,4,5,6,7"
    val createdAt: Long = System.currentTimeMillis()
)
