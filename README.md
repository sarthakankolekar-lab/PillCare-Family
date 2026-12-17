# PillCare Family

**PillCare Family** is a private, 100% offline Android medicine reminder application built with Kotlin, Jetpack Compose, and Material 3. It helps families manage medicines and receive reliable local reminders without any login, cloud services, internet connection, or paid APIs.

> **Medical Disclaimer:** PillCare Family is a reminder tool only. It does not recommend medicines, calculate dosages, or suggest when a medicine should be taken. Prescribed instructions from your healthcare professional always take priority.

## Features

- **Manual Before/After Meal Scheduling (No Predefined Times):**
  - Step 1: Select **Before Meal** or **After Meal**
  - Step 2: Select **Breakfast**, **Lunch**, or **Dinner**
  - Step 3: Manually select the exact reminder time via the time picker (no default or predefined times)
  - Supports multiple schedules per medicine, duplicate schedule prevention, and repeat-day selection (**Every day** or individual **Monday–Sunday** days)
- **Home Dashboard:**
  - Today's summary counts: Total, Taken, Pending, Missed, and Upcoming reminders
  - Grouped by **Morning**, **Afternoon**, and **Evening**
  - Quick **Mark as Taken** and **Snooze 5m** actions
- **Family Management:**
  - Add, edit, and delete family members
  - View each member's assigned medicines and medicine counts
  - Deleting a member preserves historical reminder records
- **Medicine Management:**
  - Add, edit, delete, and activate/deactivate medicines
  - Supports optional dosage and instructions, repeat days, and multiple schedules
- **Alarm & Notification System:**
  - Uses `AlarmManager`, `BroadcastReceiver`, and `NotificationManager`
  - Notification actions: **Mark as Taken**, **Snooze 5m**, **Snooze 10m**, and **Dismiss**
  - Full-screen reminder presentation where supported and permitted by Android
  - Reschedules valid alarms after device reboot, time changes, or timezone changes
- **History:**
  - Tracks **Taken**, **Missed**, and **Dismissed** reminders with actual taken timestamps
  - Filterable by family member
  - Preserves snapshots even if a medicine or family member is deleted
- **Settings:**
  - Toggle reminder sound and vibration
  - Theme selection: **Light**, **Dark**, or **System**
  - Live Android permission status and shortcuts for Notifications, Exact Alarms, and Full-Screen Intents

## Technologies

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Architecture:** MVVM with `StateFlow` and Kotlin Coroutines
- **Local Persistence:** Room Database + Jetpack DataStore (Preferences)
- **Navigation:** Navigation Compose
- **Scheduling & Alerts:** `AlarmManager`, `BroadcastReceiver`, `NotificationManager`

## Build Instructions

1. Open the project in Android Studio or run from the project root (`D:\Github_Projects\pillcare-family`).
2. Build the debug APK using Gradle:

```powershell
.\gradlew.bat assembleDebug
```

## APK Location

After a successful debug build, the APK is generated at:

```
app/build/outputs/apk/debug/app-debug.apk
```

## Required Permissions

- `POST_NOTIFICATIONS` (Android 13+): Display reminder notifications and action buttons.
- `SCHEDULE_EXACT_ALARM` (Android 12+): Trigger reminders at the exact user-selected minute.
- `RECEIVE_BOOT_COMPLETED`: Reschedule active reminders after device reboot.
- `VIBRATE` & `WAKE_LOCK`: Deliver vibration alerts and wake the device for scheduled alarms.
- `USE_FULL_SCREEN_INTENT` (Android 14+): Present full-screen reminder alerts when the screen is locked, if permitted by the user/system.

## Known Android Limitations

- **Full-Screen Alarms:** Full-screen reminder presentation is not guaranteed on every Android device or OS version; on Android 14+ it requires the user-granted `USE_FULL_SCREEN_INTENT` permission and depends on OEM lock-screen policies.
- **OEM Battery Optimization:** Aggressive battery-saving modes on some devices may delay background alarms unless PillCare Family is set to **Unrestricted** battery usage in Android App Info.
- **Exact Alarms:** If the Exact Alarm permission is revoked on Android 12+, the system falls back to inexact alarms (`setAndAllowWhileIdle`).
