package com.pillcare.family.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.pillcare.family.data.local.dao.FamilyMemberDao
import com.pillcare.family.data.local.dao.MedicineDao
import com.pillcare.family.data.local.dao.MedicineReminderDao
import com.pillcare.family.data.local.entity.FamilyMemberEntity
import com.pillcare.family.data.local.entity.MedicineEntity
import com.pillcare.family.data.local.entity.MedicineReminderEntity
import com.pillcare.family.data.local.entity.MedicineScheduleEntity

@Database(
    entities = [
        FamilyMemberEntity::class,
        MedicineEntity::class,
        MedicineScheduleEntity::class,
        MedicineReminderEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class PillCareDatabase : RoomDatabase() {
    abstract fun familyMemberDao(): FamilyMemberDao
    abstract fun medicineDao(): MedicineDao
    abstract fun medicineReminderDao(): MedicineReminderDao

    companion object {
        @Volatile
        private var INSTANCE: PillCareDatabase? = null

        fun getInstance(context: Context): PillCareDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PillCareDatabase::class.java,
                    "pillcare_family.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
