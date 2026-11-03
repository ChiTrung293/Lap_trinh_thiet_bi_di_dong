package com.example.firebase.analytics

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.analytics.FirebaseAnalytics

class FirebaseAnalyticsLogger(context: Context) {

    private val analytics: FirebaseAnalytics? = try {
        FirebaseAnalytics.getInstance(context.applicationContext)
    } catch (e: Exception) {
        Log.e("AnalyticsLogger", "Failed to get FirebaseAnalytics instance", e)
        null
    }

    fun logAllTasksCompleted() {
        try {
            analytics?.logEvent("all_tasks_completed", Bundle().apply {
                putString("status", "100_percent_completed")
                putLong("timestamp", System.currentTimeMillis())
            })
            Log.d("AnalyticsLogger", "Event 'all_tasks_completed' logged successfully")
        } catch (e: Exception) {
            Log.e("AnalyticsLogger", "Failed to log 'all_tasks_completed'", e)
        }
    }

    fun logCustomEvent(eventName: String, params: Bundle? = null) {
        try {
            analytics?.logEvent(eventName, params)
        } catch (e: Exception) {
            Log.e("AnalyticsLogger", "Failed to log event: $eventName", e)
        }
    }
}
