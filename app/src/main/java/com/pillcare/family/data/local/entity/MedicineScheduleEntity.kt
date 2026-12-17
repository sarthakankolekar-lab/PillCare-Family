package com.pillcare.family.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pillcare.family.data.model.MealRelationship
import com.pillcare.family.data.model.MealType

@Entity(
    tableName = "medicine_schedules",
    foreignKeys = [
        ForeignKey(
            entity = MedicineEntity::class,
            parentColumns = ["id"],
            childColumns = ["medicineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["medicineId"])]
)
data class MedicineScheduleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val medicineId: Long,
    val relationshipType: MealRelationship,
    val mealType: MealType,
    val reminderTime: String, // "HH:mm" 24-hour format, user-selected only
    val isEnabled: Boolean = true
)
