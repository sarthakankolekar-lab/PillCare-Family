package com.pillcare.family.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pillcare.family.data.model.MealRelationship
import com.pillcare.family.data.model.MealType
import com.pillcare.family.data.model.ReminderStatus

@Entity(
    tableName = "medicine_reminders",
    foreignKeys = [
        ForeignKey(
            entity = MedicineEntity::class,
            parentColumns = ["id"],
            childColumns = ["medicineId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = FamilyMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["medicineId"]),
        Index(value = ["memberId"]),
        Index(value = ["scheduledDateTime"])
    ]
)
data class MedicineReminderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val medicineId: Long?,
    val memberId: Long?,
    val scheduleId: Long? = null,
    val medicineNameSnapshot: String,
    val memberNameSnapshot: String,
    val dosageSnapshot: String = "",
    val instructionsSnapshot: String = "",
    val scheduledDateTime: Long,
    val relationshipType: MealRelationship,
    val mealType: MealType,
    val status: ReminderStatus = ReminderStatus.PENDING,
    val actualTakenAt: Long? = null,
    val snoozedUntil: Long? = null
)
