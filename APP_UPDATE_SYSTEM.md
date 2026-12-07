# App Update Notification System

This document explains how the app update notification system works in the IWT (Interval Workout Timer) app.

## Overview

The app update system provides multiple ways to notify users when updates are available in the Google Play Store:

1. **Automatic checks on app startup**
2. **Periodic background checks** (every 24 hours)
3. **Manual checks from settings**
4. **Push notifications** when updates are detected

## Components

### 1. AppUpdateManager
- **Location**: `app/src/main/java/com/tatav/iwt/AppUpdateManager.kt`
- **Purpose**: Core class that handles checking for updates and managing update state
- **Features**:
  - Checks current app version vs available version
  - Manages update state (Idle, Checking, UpdateAvailable, UpdateInProgress, Error)
  - Provides UI dialogs for update notifications
  - Handles Play Store integration

### 2. AppUpdateService
- **Location**: `app/src/main/java/com/tatav/iwt/AppUpdateService.kt`
- **Purpose**: Background service for periodic update checks
- **Features**:
  - Runs every 24 hours using WorkManager
  - Shows push notifications when updates are available
  - Handles notification channels for Android 8+

### 3. UpdateNotificationDialog
- **Location**: `app/src/main/java/com/tatav/iwt/AppUpdateManager.kt`
- **Purpose**: Compose UI dialog for update notifications
- **Features**:
  - Shows update available dialog
  - Provides "Update Now" and "Open Play Store" options
  - Shows update progress dialog
  - Error handling dialog

## How It Works

### 1. App Startup
When the app starts, `MainActivity` automatically checks for updates:
```kotlin
LaunchedEffect(Unit) {
    onboardingComplete = isOnboardingComplete(context)
    // Check for app updates
    appUpdateManager.checkForUpdates()
    // Start periodic update checks
    AppUpdateService.startPeriodicUpdateCheck(context)
}
```

### 2. Update Check Process
1. Gets current app version code
2. Queries Google Play Store for available updates
3. Compares versions to determine if update is needed
4. Updates state accordingly

### 3. User Notifications
- **In-app dialog**: Shows immediately when update is detected
- **Push notification**: Sent by background service for periodic checks
- **Settings option**: Manual check available in settings screen

### 4. Update Installation
- Uses Google Play Core library for in-app updates
- Supports flexible updates (downloads in background)
- Falls back to Play Store if in-app update fails

## Configuration

### Dependencies
The system requires these dependencies in `app/build.gradle.kts`:
```kotlin
// Play Core for app updates
implementation("com.google.android.play:core:1.10.3")
implementation("com.google.android.play:core-ktx:1.8.1")
```

### Permissions
Required permissions in `AndroidManifest.xml`:
```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

### Services
The update service is registered in `AndroidManifest.xml`:
```xml
<service
    android:name=".AppUpdateService"
    android:enabled="true"
    android:exported="false" />
```

## Usage

### For Users
1. **Automatic**: Updates are checked automatically when app starts
2. **Manual**: Go to Settings → App Updates → "Check for Updates"
3. **Notifications**: Tap notification to open update dialog

### For Developers
1. **Testing**: Use internal testing track in Google Play Console
2. **Version Management**: Update `versionCode` and `versionName` in `build.gradle.kts`
3. **Monitoring**: Check logs with tag "AppUpdateManager"

## Logging

The system provides detailed logging for debugging:
- `AppUpdateManager`: Main update check logs
- `AppUpdateService`: Background service logs
- `AppUpdateWorker`: WorkManager logs

## Error Handling

The system handles various error scenarios:
- Network connectivity issues
- Play Store API failures
- Update installation failures
- Permission denials

All errors are logged and displayed to users through appropriate UI dialogs.

## Future Enhancements

Potential improvements:
1. Configurable update check intervals
2. Update priority levels (critical vs optional)
3. Changelog display
4. Update analytics tracking
5. Beta testing integration 