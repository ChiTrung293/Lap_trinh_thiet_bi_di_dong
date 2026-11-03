package com.example.firebase.config

import android.graphics.Color as AndroidColor
import android.util.Log
import androidx.compose.ui.graphics.Color
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings

class RemoteConfigManager {

    private val remoteConfig: FirebaseRemoteConfig? = try {
        FirebaseRemoteConfig.getInstance().apply {
            val configSettings = FirebaseRemoteConfigSettings.Builder()
                .setMinimumFetchIntervalInSeconds(3600)
                .build()
            setConfigSettingsAsync(configSettings)
            setDefaultsAsync(mapOf("primary_color_hex" to "#2563EB"))
        }
    } catch (e: Exception) {
        Log.e("RemoteConfigManager", "Failed to get FirebaseRemoteConfig", e)
        null
    }

    fun fetchAndActivate(onComplete: (Color?) -> Unit) {
        val rc = remoteConfig ?: run {
            onComplete(null)
            return
        }
        rc.fetchAndActivate().addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val hexColor = rc.getString("primary_color_hex")
                Log.d("RemoteConfigManager", "Fetched primary_color_hex: $hexColor")
                val parsedColor = try {
                    Color(AndroidColor.parseColor(hexColor))
                } catch (_: Exception) {
                    Color(0xFF2563EB)
                }
                onComplete(parsedColor)
            } else {
                Log.w("RemoteConfigManager", "Fetch failed, using default color")
                onComplete(null)
            }
        }
    }

    fun getPrimaryColorHex(): String {
        return remoteConfig?.getString("primary_color_hex") ?: "#2563EB"
    }
}
