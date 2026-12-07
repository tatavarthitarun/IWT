# App Integrity Check System

This document explains how the app integrity check system works in the IWT (Interval Workout Timer) app.

## Overview

The integrity check system ensures that the app is running on a genuine device and hasn't been tampered with. It uses Google Play Integrity API to verify the app's authenticity.

## Features

1. **Automatic integrity checks on app startup**
2. **Manual integrity checks from settings**
3. **Real-time integrity status monitoring**
4. **User-friendly status dialogs**

## Components

### 1. IntegrityManager
- **Location**: `app/src/main/java/com/tatav/iwt/IntegrityManager.kt`
- **Purpose**: Core class that manages integrity checks and state
- **Features**:
  - Performs startup integrity checks
  - Provides manual integrity check functionality
  - Manages integrity state (UNKNOWN, CHECKING, VERIFIED, FAILED)
  - Integrates with Play Integrity API

### 2. PlayIntegrityService
- **Location**: `app/src/main/java/com/tatav/iwt/PlayIntegrityService.kt`
- **Purpose**: Handles Google Play Integrity API interactions
- **Features**:
  - Requests integrity tokens from Google Play
  - Performs device genuineness checks
  - Generates secure nonces for token requests

### 3. IntegrityStatusDialog
- **Location**: `app/src/main/java/com/tatav/iwt/AppUpdateManager.kt`
- **Purpose**: Compose UI dialog for integrity status
- **Features**:
  - Shows integrity check progress
  - Displays verification success/failure messages
  - Provides user-friendly status information

## How It Works

### 1. App Startup
When the app starts, `MainActivity` automatically performs an integrity check:
```kotlin
LaunchedEffect(Unit) {
    onboardingComplete = isOnboardingComplete(context)
    // Check for app updates
    appUpdateManager.checkForUpdates()
    // Start periodic update checks
    AppUpdateService.startPeriodicUpdateCheck(context)
    // Perform integrity check on startup
    integrityManager.performStartupIntegrityCheck()
}
```

### 2. Integrity Check Process
1. Generates a unique nonce for security
2. Requests integrity token from Google Play
3. Verifies token authenticity
4. Updates integrity state accordingly

### 3. User Notifications
- **Status dialogs**: Show integrity check results
- **Settings option**: Manual check available in settings screen
- **Real-time monitoring**: Integrity state is tracked throughout app lifecycle

### 4. Integrity States
- **UNKNOWN**: Initial state, no check performed yet
- **CHECKING**: Integrity check is in progress
- **VERIFIED**: Integrity check passed successfully
- **FAILED**: Integrity check failed

## Configuration

### Dependencies
The system requires these dependencies in `app/build.gradle.kts`:
```kotlin
// Play Integrity API
implementation(libs.play.integrity)
implementation(libs.kotlinx.coroutines.play.services)
```

### Permissions
Required permissions in `AndroidManifest.xml`:
```xml
<uses-permission android:name="android.permission.INTERNET" />
```

## Usage

### For Users
1. **Automatic**: Integrity is checked automatically when app starts
2. **Manual**: Go to Settings → App Integrity → "Check Integrity"
3. **Status**: View integrity status through dialogs

### For Developers
1. **Testing**: Use Google Play Console for integrity testing
2. **Monitoring**: Check logs with tag "IntegrityManager"
3. **Customization**: Modify integrity check frequency and behavior

## Logging

The system provides detailed logging for debugging:
- `IntegrityManager`: Main integrity check logs
- `PlayIntegrityService`: API interaction logs
- State transitions and error conditions

## Error Handling

The system handles various error scenarios:
- Network connectivity issues
- Google Play API failures
- Token verification failures
- Device compatibility issues

All errors are logged and displayed to users through appropriate UI dialogs.

## Security Features

### 1. Nonce Generation
- Unique nonces prevent replay attacks
- Time-based and random components
- Secure token request process

### 2. Token Verification
- Verifies app authenticity
- Checks device genuineness
- Prevents tampering detection

### 3. State Management
- Secure state transitions
- Error handling for failed checks
- Graceful degradation on failures

## Integration with App Features

### 1. Workout Functionality
- Integrity checks before critical operations
- Ensures app security during workouts
- Maintains user trust

### 2. Settings Integration
- Manual integrity checks
- User control over verification
- Transparent security processes

### 3. UI Integration
- Status dialogs for user feedback
- Progress indicators during checks
- Clear success/failure messages

## Future Enhancements

Potential improvements:
1. Server-side token verification
2. Advanced tampering detection
3. Integrity check scheduling
4. Security analytics tracking
5. Custom integrity policies

## Best Practices

### 1. User Experience
- Non-blocking integrity checks
- Clear status communication
- Graceful error handling

### 2. Security
- Regular integrity monitoring
- Secure token handling
- Comprehensive logging

### 3. Performance
- Efficient API usage
- Minimal impact on app startup
- Background check optimization

## Troubleshooting

### Common Issues
1. **Network failures**: Check internet connectivity
2. **API errors**: Verify Google Play Services
3. **Token failures**: Check app signing
4. **State issues**: Restart app for reset

### Debug Information
- Check logs with tag "IntegrityManager"
- Monitor integrity state transitions
- Verify API responses
- Test with different device configurations 