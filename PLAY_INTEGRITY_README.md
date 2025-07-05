# Play Integrity API Integration

This document explains how the Play Integrity API has been integrated into the IWT (Interval Walking Training) Android application.

## Overview

The Play Integrity API helps protect your app from tampering and ensures it's running on genuine devices. This integration provides multiple layers of security:

1. **Local Integrity Checks** - Verify app integrity on the device
2. **UI Integration** - Visual feedback for integrity status
3. **Operation Protection** - Prevent critical operations when integrity is compromised

## Components

### 1. PlayIntegrityService
The core service that handles communication with Google Play's Integrity API.

**Key Features:**
- Request integrity tokens from Google Play
- Perform basic integrity checks
- Generate unique nonces for security

**Usage:**
```kotlin
val integrityService = PlayIntegrityService(context)
val isGenuine = integrityService.isDeviceGenuine()
```

### 2. IntegrityManager
Advanced manager that provides different levels of integrity checks and maintains application state.

**Key Features:**
- Startup integrity verification
- Operation-specific integrity checks
- State management with StateFlow

**Usage:**
```kotlin
val integrityManager = IntegrityManager(context)
integrityManager.performStartupIntegrityCheck()

// Check before critical operations
val canProceed = integrityManager.checkIntegrityBeforeOperation("start_workout")
```

## UI Integration

### Integrity Status Indicator
The app includes a visual integrity status indicator in the top-right corner:
- 🟢 **Green Lock** - Integrity verified
- 🔴 **Red Wrench** - Integrity check failed
- 🟡 **Yellow Wrench** - Checking integrity
- ⚪ **Gray Wrench** - Unknown status

### Integrity Dialog
Users can tap the integrity indicator to view detailed status information and refresh the integrity check.

### Workout Protection
The workout start button is disabled until integrity is verified, preventing compromised apps from accessing workout features.

## Implementation Details

### Dependencies
The integration uses the official Play Integrity API library:
```kotlin
implementation("com.google.android.play:integrity:1.2.0")
```

### Permissions
No additional permissions are required for basic integrity checks.

### Configuration
1. **Local Checks**: No additional configuration required
2. **Custom Nonces**: Modify nonce generation in `PlayIntegrityService.kt` for production use

## Security Best Practices

### 1. Nonce Generation
In production, use cryptographically secure nonce generation:
```kotlin
private fun generateSecureNonce(): String {
    val random = SecureRandom()
    val bytes = ByteArray(32)
    random.nextBytes(bytes)
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
}
```

### 2. Error Handling
Handle integrity check failures gracefully:
- Don't crash the app on integrity failures
- Provide clear user feedback
- Log integrity issues for monitoring
- Implement fallback mechanisms

### 3. Performance
- Cache integrity results appropriately
- Don't check integrity too frequently
- Use background threads for integrity checks
- Implement timeout mechanisms

## Testing

### Local Testing
1. Run the app on a genuine device
2. Verify integrity status shows as verified
3. Test integrity dialog functionality
4. Verify workout protection works

### Emulator Testing
1. Run the app on an emulator
2. Verify integrity status shows as failed
3. Test that workout features are disabled
4. Verify error handling works correctly

## Troubleshooting

### Common Issues

1. **Integrity Check Always Fails**
   - Ensure the app is installed from Google Play Store
   - Check that Google Play Services is up to date
   - Verify the device is not rooted or modified

2. **Performance Issues**
   - Reduce frequency of integrity checks
   - Implement caching mechanisms
   - Use background threads for checks

### Debug Logging
Enable debug logging to troubleshoot issues:
```kotlin
Log.d("PlayIntegrityService", "Integrity token requested successfully")
Log.e("PlayIntegrityService", "Failed to request integrity token", exception)
```

## Production Considerations

### 1. Monitoring
Monitor integrity check results:
- Track success/failure rates
- Monitor for unusual patterns
- Set up alerts for integrity failures
- Log integrity events for analysis

### 2. User Experience
- Provide clear feedback for integrity issues
- Don't block all app functionality unnecessarily
- Implement graceful degradation
- Consider user privacy implications

## Additional Resources

- [Google Play Integrity API Documentation](https://developer.android.com/google/play/integrity)
- [Integrity API Reference](https://developer.android.com/reference/com/google/android/play/core/integrity/package-summary)
- [Best Practices for App Security](https://developer.android.com/topic/security/best-practices)

## Support

For issues related to the Play Integrity API integration:
1. Check the troubleshooting section above
2. Review Google's official documentation
3. Test on different devices and configurations 