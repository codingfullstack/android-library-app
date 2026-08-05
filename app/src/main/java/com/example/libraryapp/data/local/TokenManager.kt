package com.example.libraryapp.data.local

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.libraryapp.BuildConfig
import com.example.libraryapp.util.SessionDebug

interface SessionTokenStore {
    fun saveToken(token: String)
    fun getToken(): String?
    fun clearToken()
    fun clearTokenForGeneration(generation: Long): Boolean
    fun currentSessionGeneration(): Long
    fun isLoggedIn(): Boolean
}

class TokenManager(context: Context) : SessionTokenStore {

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context.applicationContext,
        PREFS_NAME,
        MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    companion object {
        private const val PREFS_NAME = "library_secure_prefs"
        private const val KEY_TOKEN = "auth_token"
        private const val KEY_FCM_TOKEN = "fcm_token"
        private const val KEY_SESSION_GENERATION = "auth_session_generation"
    }

    @Synchronized
    override fun saveToken(token: String) {
        val nextGeneration = currentSessionGeneration() + 1
        prefs.edit()
            .putString(KEY_TOKEN, token)
            .putLong(KEY_SESSION_GENERATION, nextGeneration)
            .commit()
        if (BuildConfig.DEBUG) {
            Log.d("AUTH", "Token saved")
        }
        SessionDebug.log("Session token saved: generation=$nextGeneration")
    }

    override fun getToken(): String? {
        val token = prefs.getString(KEY_TOKEN, null)
        if (BuildConfig.DEBUG) {
            Log.d("AUTH", "Token read: present=${!token.isNullOrBlank()}")
        }
        return token
    }

    @Synchronized
    override fun clearToken() {
        prefs.edit().remove(KEY_TOKEN).commit()
        if (BuildConfig.DEBUG) {
            Log.d("AUTH", "TOKEN CLEARED")
        }
    }

    @Synchronized
    override fun clearTokenForGeneration(generation: Long): Boolean {
        val currentGeneration = currentSessionGeneration()
        val hasToken = !prefs.getString(KEY_TOKEN, null).isNullOrBlank()

        if (generation != currentGeneration || !hasToken) {
            SessionDebug.log(
                "Token clear skipped: requestedGeneration=$generation, currentGeneration=$currentGeneration, hasToken=$hasToken"
            )
            return false
        }

        prefs.edit().remove(KEY_TOKEN).commit()
        if (BuildConfig.DEBUG) {
            Log.d("AUTH", "TOKEN CLEARED")
        }
        SessionDebug.log("Token cleared: generation=$generation")
        return true
    }

    override fun currentSessionGeneration(): Long {
        return prefs.getLong(KEY_SESSION_GENERATION, 0L)
    }

    fun saveFcmToken(token: String) {
        prefs.edit().putString(KEY_FCM_TOKEN, token).apply()
    }

    fun getFcmToken(): String? {
        return prefs.getString(KEY_FCM_TOKEN, null)
    }

    fun clearFcmToken() {
        prefs.edit().remove(KEY_FCM_TOKEN).apply()
    }

    override fun isLoggedIn(): Boolean {
        return !getToken().isNullOrBlank()
    }
}







