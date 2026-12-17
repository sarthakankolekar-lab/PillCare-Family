package com.pillcare.family.data.model

enum class MealRelationship(val displayName: String) {
    BEFORE_MEAL("Before Meal"),
    AFTER_MEAL("After Meal")
}

enum class MealType(val displayName: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner")
}

enum class ReminderStatus(val displayName: String) {
    PENDING("Pending"),
    SNOOZED("Snoozed"),
    TAKEN("Taken"),
    MISSED("Missed"),
    DISMISSED("Dismissed")
}
