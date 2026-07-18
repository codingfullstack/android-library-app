package com.example.libraryapp.data.local

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.libraryapp.BuildConfig

class TokenManager(context: Context) {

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
    }

    fun saveToken(token: String) {
        prefs.edit().putString(KEY_TOKEN, token).commit()
        if (BuildConfig.DEBUG) {
            Log.d("AUTH", "Token saved")
        }
    }

    fun getToken(): String? {
        val token = prefs.getString(KEY_TOKEN, null)
        if (BuildConfig.DEBUG) {
            Log.d("AUTH", "Token read: present=${!token.isNullOrBlank()}")
        }
        return token
    }

    fun clearToken() {
        prefs.edit().remove(KEY_TOKEN).commit()
        if (BuildConfig.DEBUG) {
            Log.d("AUTH", "TOKEN CLEARED")
        }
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

    fun isLoggedIn(): Boolean {
        return !getToken().isNullOrBlank()
    }
}







