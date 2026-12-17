package com.pillcare.family.data.local.model

import androidx.room.Embedded
import androidx.room.Relation
import com.pillcare.family.data.local.entity.FamilyMemberEntity
import com.pillcare.family.data.local.entity.MedicineEntity
import com.pillcare.family.data.local.entity.MedicineScheduleEntity

data class FamilyMemberWithMedicines(
    @Embedded val member: FamilyMemberEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "memberId"
    )
    val medicines: List<MedicineEntity>
)

data class MedicineWithSchedules(
    @Embedded val medicine: MedicineEntity,
    @Relation(
        parentColumn = "memberId",
        entityColumn = "id"
    )
    val member: FamilyMemberEntity?,
    @Relation(
        parentColumn = "id",
        entityColumn = "medicineId"
    )
    val schedules: List<MedicineScheduleEntity>
)
