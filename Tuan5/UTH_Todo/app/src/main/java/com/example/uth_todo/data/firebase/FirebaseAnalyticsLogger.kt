package com.example.uth_todo.data.firebase

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

class FirebaseAnalyticsLogger(context: Context) {

    private val analytics: FirebaseAnalytics? = try {
        FirebaseAnalytics.getInstance(context)
    } catch (e: Exception) {
        null
    }

    fun logLogin(method: String) {
        val bundle = Bundle().apply {
            putString(FirebaseAnalytics.Param.METHOD, method)
        }
        analytics?.logEvent(FirebaseAnalytics.Event.LOGIN, bundle)
    }

    fun logSignUp(method: String) {
        val bundle = Bundle().apply {
            putString(FirebaseAnalytics.Param.METHOD, method)
        }
        analytics?.logEvent(FirebaseAnalytics.Event.SIGN_UP, bundle)
    }

    fun logTaskCreated(category: String) {
        val bundle = Bundle().apply {
            putString("task_category", category)
        }
        analytics?.logEvent("task_created", bundle)
    }

    fun logTaskCompleted(taskId: String, category: String) {
        val bundle = Bundle().apply {
            putString("task_id", taskId)
            putString("task_category", category)
        }
        analytics?.logEvent("task_completed", bundle)
    }

    fun logTaskDeleted(taskId: String) {
        val bundle = Bundle().apply {
            putString("task_id", taskId)
        }
        analytics?.logEvent("task_deleted", bundle)
    }

    fun logCategoryFiltered(category: String) {
        val bundle = Bundle().apply {
            putString("category_name", category)
        }
        analytics?.logEvent("category_filtered", bundle)
        setUserPreferredCategory(category)
    }

    fun logAvatarUploaded() {
        analytics?.logEvent("avatar_uploaded", null)
    }

    fun logAllTasksCompleted() {
        analytics?.logEvent("all_tasks_completed", null)
    }

    fun setUserId(userId: String) {
        analytics?.setUserId(userId)
    }

    fun setUserPreferredCategory(category: String) {
        analytics?.setUserProperty("preferred_category", category)
    }
}
