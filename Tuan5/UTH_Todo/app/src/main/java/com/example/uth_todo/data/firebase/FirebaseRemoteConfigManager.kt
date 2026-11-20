package com.example.uth_todo.data.firebase

import com.example.uth_todo.R
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings

class FirebaseRemoteConfigManager {

    private val remoteConfig: FirebaseRemoteConfig? get() = try { FirebaseRemoteConfig.getInstance() } catch (e: Exception) { null }

    init {
        try {
            val configInstance = remoteConfig
            if (configInstance != null) {
                val configSettings = FirebaseRemoteConfigSettings.Builder()
                    .setMinimumFetchIntervalInSeconds(0) // 0s để fetch tức thì khi test trong Firebase Lab
                    .build()
                configInstance.setConfigSettingsAsync(configSettings)
                configInstance.setDefaultsAsync(R.xml.remote_config_defaults)
                fetchAndActivate()
            }
        } catch (_: Exception) {}
    }

    fun fetchAndActivate(onComplete: (Boolean) -> Unit = {}) {
        try {
            remoteConfig?.fetchAndActivate()
                ?.addOnCompleteListener { task ->
                    onComplete(task.isSuccessful)
                }
        } catch (_: Exception) {
            onComplete(false)
        }
    }

    fun getMotivationalQuote(completedPercent: Int): String {
        return try {
            val configInstance = remoteConfig ?: throw Exception("Not init")
            when {
                completedPercent == 100 -> configInstance.getString("motivational_quote_done").ifEmpty { "Xuất sắc! Bạn đã hoàn thành mọi mục tiêu hôm nay!" }
                completedPercent >= 50 -> configInstance.getString("motivational_quote_halfway").ifEmpty { "Đã hơn nửa chặng, cố lên!" }
                else -> configInstance.getString("motivational_quote_start").ifEmpty { "Khởi đầu ngày mới năng suất nhé!" }
            }
        } catch (_: Exception) {
            if (completedPercent >= 50) "Đã hơn nửa chặng, cố lên!" else "Khởi đầu ngày mới năng suất nhé!"
        }
    }

    fun getPrimaryColorHex(): String {
        return try {
            remoteConfig?.getString("primary_theme_color")?.ifEmpty { "#2563EB" } ?: "#2563EB"
        } catch (_: Exception) {
            "#2563EB"
        }
    }
}
