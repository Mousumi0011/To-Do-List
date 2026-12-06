# To-Do-List

*Smart plans. Smooth days.*

To-Do-List is an offline Android daily planner. Capture tasks quickly, organize them by date, and see what you’ve finished.

## Features

- Add, edit, and delete tasks with optional notes.
- Browse tasks with a calendar or day arrows, and jump back to Today.
- See pending and completed tasks separately and track daily progress. Tasks can be marked complete on or after their scheduled date.
- Move overdue tasks to Today from the rollover prompt.
- Use Focus Mode with 15-, 25-, 45-, or 60-minute timer presets.
- Receive task creation and completion notifications when notifications are enabled.

## Run locally

You’ll need Android Studio, Android SDK 37, and an Android 7.0 (API 24) or newer emulator or phone. The repository includes the Gradle wrapper.

1. In Android Studio, choose **File → Open** and select the folder containing `settings.gradle.kts`.
2. Let Gradle sync finish and install the required Android SDK if prompted.
3. Select an emulator or connected phone, then click **Run**.

## Build and install a debug APK

From the repository root in Windows PowerShell:

```powershell
.\gradlew.bat :app:assembleDebug
```

After a successful build, find the APK at `app/build/outputs/apk/debug/app-debug.apk`. To install it on a device connected to ADB:

```powershell
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
```

If ADB is missing from your PATH, use the executable in your Android SDK’s `platform-tools` folder. Android requires matching signatures for an in-place update. Uninstalling an existing copy can erase its saved tasks.

## Project structure

The single `app` module uses Kotlin, Java, XML layouts, and Material 3 components.

| File | Purpose |
| --- | --- |
| [MainActivity.kt](app/src/main/java/com/android/to_do_list/MainActivity.kt) | Welcome screen, daily task list, task editor, and focus timer |
| [Task.java](app/src/main/java/com/android/to_do_list/Task.java) | Task model |
| [TaskViewModel.kt](app/src/main/java/com/android/to_do_list/TaskViewModel.kt) | Task list and local storage |
| [XML layouts](app/src/main/res/layout/) | Screen and task editor layouts |

## Data and privacy

The app uses no account. Task titles, notes, dates, and completion status are stored as JSON in Android SharedPreferences. Android backup is enabled, so backup and restore behavior depends on the device and its settings.
