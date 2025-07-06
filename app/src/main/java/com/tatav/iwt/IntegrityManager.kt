package com.tatav.iwt

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Advanced integrity manager that provides different levels of integrity checks
 * and maintains the integrity state of the application
 */
open class IntegrityManager(context: Context) {
    
    private val playIntegrityService = PlayIntegrityService(context)
    private val scope = CoroutineScope(Dispatchers.IO)
    
    private val _integrityState = MutableStateFlow(IntegrityState.UNKNOWN)
    val integrityState: StateFlow<IntegrityState> = _integrityState.asStateFlow()
    
    companion object {
        private const val TAG = "IntegrityManager"
    }
    
    /**
     * Perform a basic integrity check on app startup
     */
    fun performStartupIntegrityCheck() {
        scope.launch {
            _integrityState.value = IntegrityState.CHECKING
            try {
                val isGenuine = playIntegrityService.isDeviceGenuine()
                _integrityState.value = if (isGenuine) {
                    IntegrityState.VERIFIED
                } else {
                    IntegrityState.FAILED
                }
                Log.d(TAG, "Startup integrity check completed: $isGenuine")
            } catch (exception: Exception) {
                Log.e(TAG, "Startup integrity check failed", exception)
                _integrityState.value = IntegrityState.FAILED
            }
        }
    }
    
    /**
     * Perform integrity check before critical operations
     * @param operation The operation being performed
     * @return Result indicating if the operation should proceed
     */
    suspend fun checkIntegrityBeforeOperation(operation: String): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                Log.d(TAG, "Performing integrity check before: $operation")
                val isGenuine = playIntegrityService.isDeviceGenuine()
                
                if (isGenuine) {
                    Log.d(TAG, "Integrity check passed for operation: $operation")
                    Result.success(true)
                } else {
                    Log.w(TAG, "Integrity check failed for operation: $operation")
                    Result.success(false)
                }
            } catch (exception: Exception) {
                Log.e(TAG, "Error during integrity check for operation: $operation", exception)
                Result.failure(exception)
            }
        }
    }
    
    /**
     * Get the current integrity token for server verification
     * @return Result containing the integrity token
     */
    suspend fun getIntegrityToken(): Result<String> {
        return withContext(Dispatchers.IO) {
            try {
                val nonce = generateNonce()
                val tokenResponse = playIntegrityService.requestIntegrityToken(nonce)
                
                tokenResponse.fold(
                    onSuccess = { response ->
                        Result.success(response.token())
                    },
                    onFailure = { exception ->
                        Result.failure(exception)
                    }
                )
            } catch (exception: Exception) {
                Result.failure(exception)
            }
        }
    }
    
    /**
     * Check if the current integrity state allows the app to function normally
     */
    fun isAppIntegrityValid(): Boolean {
        return integrityState.value == IntegrityState.VERIFIED
    }
    
    /**
     * Force a new integrity check
     */
    fun refreshIntegrityCheck() {
        scope.launch {
            _integrityState.value = IntegrityState.CHECKING
            try {
                val isGenuine = playIntegrityService.isDeviceGenuine()
                _integrityState.value = if (isGenuine) {
                    IntegrityState.VERIFIED
                } else {
                    IntegrityState.FAILED
                }
            } catch (exception: Exception) {
                Log.e(TAG, "Refresh integrity check failed", exception)
                _integrityState.value = IntegrityState.FAILED
            }
        }
    }
    
    private fun generateNonce(): String {
        return "iwt_advanced_${System.currentTimeMillis()}_${(0..999999).random()}"
    }
}

/**
 * Represents the different states of app integrity
 */
enum class IntegrityState {
    UNKNOWN,        // Initial state, no check performed yet
    CHECKING,       // Integrity check is in progress
    VERIFIED,       // Integrity check passed
    FAILED          // Integrity check failed
} 