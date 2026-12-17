package com.pillcare.family.data.local

import androidx.room.TypeConverter
import com.pillcare.family.data.model.MealRelationship
import com.pillcare.family.data.model.MealType
import com.pillcare.family.data.model.ReminderStatus

class RoomConverters {
    @TypeConverter
    fun fromMealRelationship(value: MealRelationship): String = value.name

    @TypeConverter
    fun toMealRelationship(value: String): MealRelationship = MealRelationship.valueOf(value)

    @TypeConverter
    fun fromMealType(value: MealType): String = value.name

    @TypeConverter
    fun toMealType(value: String): MealType = MealType.valueOf(value)

    @TypeConverter
    fun fromReminderStatus(value: ReminderStatus): String = value.name

    @TypeConverter
    fun toReminderStatus(value: String): ReminderStatus = ReminderStatus.valueOf(value)
}
