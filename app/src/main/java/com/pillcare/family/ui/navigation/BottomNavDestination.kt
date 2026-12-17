package com.pillcare.family.ui.navigation

enum class BottomNavDestination(
    val route: String,
    val label: String
) {
    HOME("home", "Home"),
    FAMILY("family", "Family"),
    MEDICINES("medicines", "Medicines"),
    HISTORY("history", "History"),
    SETTINGS("settings", "Settings")
}
