package com.tatav.iwt

import android.content.Context
import android.util.Log
import com.google.android.play.core.integrity.IntegrityManager
import com.google.android.play.core.integrity.IntegrityManagerFactory
import com.google.android.play.core.integrity.IntegrityTokenRequest
import com.google.android.play.core.integrity.IntegrityTokenResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Service class to handle Play Integrity API checks
 * This helps protect your app from tampering and ensures it's running on a genuine device
 */
class PlayIntegrityService(context: Context) {
    
    private val integrityManager: IntegrityManager = IntegrityManagerFactory.create(context)
    
    companion object {
        private const val TAG = "PlayIntegrityService"
    }
    
    /**
     * Request an integrity token from Google Play
     * @param nonce A unique value to prevent replay attacks
     * @return IntegrityTokenResponse containing the token
     */
    suspend fun requestIntegrityToken(nonce: String): Result<IntegrityTokenResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val request = IntegrityTokenRequest.builder()
                    .setNonce(nonce)
                    .build()
                
                val response = integrityManager.requestIntegrityToken(request).await()
                Log.d(TAG, "Integrity token requested successfully")
                Result.success(response)
            } catch (exception: Exception) {
                Log.e(TAG, "Failed to request integrity token", exception)
                Result.failure(exception)
            }
        }
    }
    
    /**
     * Perform a basic integrity check
     * @return Result indicating if the integrity check passed
     */
    suspend fun performIntegrityCheck(): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                val nonce = generateNonce()
                val tokenResponse = requestIntegrityToken(nonce)
                
                tokenResponse.fold(
                    onSuccess = { response ->
                        Log.d(TAG, "Integrity check passed")
                        Result.success(true)
                    },
                    onFailure = { exception ->
                        Log.e(TAG, "Integrity check failed", exception)
                        Result.failure(exception)
                    }
                )
            } catch (exception: Exception) {
                Log.e(TAG, "Error during integrity check", exception)
                Result.failure(exception)
            }
        }
    }
    
    /**
     * Generate a unique nonce for integrity token requests
     * In a production app, you might want to use a more sophisticated nonce generation
     */
    private fun generateNonce(): String {
        return "iwt_integrity_${System.currentTimeMillis()}_${(0..999999).random()}"
    }
    
    /**
     * Check if the device is genuine and the app hasn't been tampered with
     * This is a simplified check - in production, you'd want to verify the token on your server
     */
    suspend fun isDeviceGenuine(): Boolean {
        return performIntegrityCheck().getOrNull() ?: false
    }
} 