package com.example.uth_todo.ui.viewmodel

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.core.app.NotificationCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.uth_todo.R
import com.example.uth_todo.data.firebase.*
import com.example.uth_todo.data.model.NotificationItem
import com.example.uth_todo.data.model.Task
import com.example.uth_todo.data.model.TaskItem
import com.example.uth_todo.ui.theme.PrimaryBlue
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

data class UserUiState(
    val user: FirebaseUser? = null,
    val displayName: String = "Minh Anh",
    val initials: String = "MA",
    val photoUrl: String? = null,
    val isLoggedIn: Boolean = false
)

class MainViewModel(
    private val appContext: Context? = null
) : ViewModel() {

    private companion object {
        const val PREFS_NAME = "uth_user_prefs"
        const val KEY_LOCAL_AVATAR_PATH = "local_avatar_path"
    }

    val authManager = FirebaseAuthManager()
    val taskRepository = FirebaseTaskRepository()
    val storageManager = FirebaseStorageManager()
    val remoteConfigManager = FirebaseRemoteConfigManager()
    var analyticsLogger: FirebaseAnalyticsLogger? = appContext?.let { FirebaseAnalyticsLogger(it) }

    private val _userUiState = MutableStateFlow(UserUiState(photoUrl = loadSavedLocalAvatarUri()))
    val userUiState: StateFlow<UserUiState> = _userUiState.asStateFlow()

    private val _tasks = MutableStateFlow<List<TaskItem>>(taskRepository.getSeedTasks())
    val tasks: StateFlow<List<TaskItem>> = _tasks.asStateFlow()

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow("Tất cả")
    val selectedCategoryFilter: StateFlow<String> = _selectedCategoryFilter.asStateFlow()

    private val _notifications = MutableStateFlow<List<NotificationItem>>(
        listOf(
            NotificationItem(
                id = "welcome_1",
                title = "Firebase Cloud Messaging",
                body = "Chào mừng bạn đến với UTH SmartTasks! Hệ thống đồng bộ REST API & Firebase đã sẵn sàng."
            ),
            NotificationItem(
                id = "welcome_2",
                title = "Tiến độ công việc hôm nay",
                body = "Bạn đã hoàn thành 2/4 công việc hôm nay (50%). Hãy cố gắng hoàn thành mục tiêu nhé!"
            )
        )
    )
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    private val _motivationalQuote = MutableStateFlow("Đã hơn nửa chặng, cố lên!")
    val motivationalQuote: StateFlow<String> = _motivationalQuote.asStateFlow()

    private val _primaryThemeColor = MutableStateFlow(PrimaryBlue)
    val primaryThemeColor: StateFlow<Color> = _primaryThemeColor.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(false)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _snackbarEvents = Channel<String>(Channel.BUFFERED)
    val snackbarEvents: Flow<String> = _snackbarEvents.receiveAsFlow()

    init {
        observeUserAndTasks()
        fetchRemoteConfig(notifyUser = false)
    }

    private fun loadSavedLocalAvatarUri(): String? {
        val ctx = appContext ?: return null
        return try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val path = prefs.getString(KEY_LOCAL_AVATAR_PATH, null) ?: return null
            val file = File(path)
            if (file.exists()) file.toURI().toString() else null
        } catch (_: Exception) {
            null
        }
    }

    private fun saveLocalAvatarFile(sourceUri: Uri): String? {
        val ctx = appContext ?: return null
        return try {
            // Xóa ảnh avatar cục bộ cũ để tránh tích tụ file và làm mới cache Coil
            ctx.filesDir.listFiles { _, name ->
                name.startsWith("user_avatar_") && name.endsWith(".jpg")
            }?.forEach { it.delete() }

            val targetFile = File(ctx.filesDir, "user_avatar_${System.currentTimeMillis()}.jpg")
            ctx.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (!targetFile.exists() || targetFile.length() == 0L) return null

            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LOCAL_AVATAR_PATH, targetFile.absolutePath)
                .apply()

            targetFile.toURI().toString()
        } catch (_: Exception) {
            null
        }
    }

    private fun observeUserAndTasks() {
        viewModelScope.launch {
            authManager.userFlow.collect { user ->
                val displayName = authManager.getCurrentDisplayName()
                val initials = authManager.getCurrentUserInitials()
                val remotePhoto = user?.photoUrl?.toString()?.takeIf { it.isNotBlank() }
                val persistedLocal = loadSavedLocalAvatarUri()
                val currentPhoto = _userUiState.value.photoUrl
                val resolvedPhotoUrl = remotePhoto ?: persistedLocal ?: currentPhoto

                _userUiState.value = UserUiState(
                    user = user,
                    displayName = displayName,
                    initials = initials,
                    photoUrl = resolvedPhotoUrl,
                    isLoggedIn = user != null
                )

                if (user != null) {
                    analyticsLogger?.setUserId(user.uid)
                    syncFcmToken(notifyUser = false)
                    listenNotifications(user.uid)
                }
            }
        }

        var taskJob: Job? = null
        viewModelScope.launch {
            authManager.userFlow.collect { user ->
                taskJob?.cancel()
                val uid = user?.uid ?: ""
                taskJob = launch {
                    taskRepository.getTasksFlow(uid).collect { taskList ->
                        _tasks.value = taskList
                        updateMotivationalQuote()
                    }
                }
            }
        }
    }

    fun syncFcmToken(notifyUser: Boolean = true) {
        val uid = _userUiState.value.user?.uid
        try {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                if (!uid.isNullOrEmpty()) {
                    FirebaseDatabase.getInstance().getReference("users")
                        .child(uid)
                        .child("fcmToken")
                        .setValue(token)
                }
                if (notifyUser) {
                    _snackbarEvents.trySend("Đã đồng bộ FCM Token thành công!")
                }
            }.addOnFailureListener {
                if (notifyUser) {
                    _snackbarEvents.trySend("Đã kiểm tra trạng thái FCM Token")
                }
            }
        } catch (_: Exception) {
            if (notifyUser) {
                _snackbarEvents.trySend("Đã kiểm tra FCM Token")
            }
        }
    }

    private fun listenNotifications(userId: String) {
        if (userId.isEmpty()) return
        try {
            val ref = FirebaseDatabase.getInstance().getReference("users")
                .child(userId).child("notifications")
            ref.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val list = mutableListOf<NotificationItem>()
                    for (child in snapshot.children) {
                        val item = child.getValue(NotificationItem::class.java)
                        if (item != null) {
                            list.add(0, item)
                        }
                    }
                    if (list.isNotEmpty()) {
                        _notifications.value = list
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
        } catch (_: Exception) {}
    }

    fun sendTestNotification(
        title: String = "Nhắc nhở công việc UTH SmartTasks",
        body: String = "Đừng quên hoàn thành bài tập Lập trình di động và ôn Cấu trúc dữ liệu hôm nay!"
    ) {
        val newId = "notif_${System.currentTimeMillis()}"
        val newItem = NotificationItem(
            id = newId,
            title = title,
            body = body,
            timestamp = System.currentTimeMillis()
        )
        _notifications.value = listOf(newItem) + _notifications.value

        val uid = _userUiState.value.user?.uid
        if (!uid.isNullOrEmpty()) {
            try {
                FirebaseDatabase.getInstance().getReference("users")
                    .child(uid)
                    .child("notifications")
                    .child(newId)
                    .setValue(newItem)
            } catch (_: Exception) {}
        }

        appContext?.let { ctx ->
            try {
                val channelId = "uth_smarttasks_notifications"
                val notificationManager =
                    ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val channel = NotificationChannel(
                        channelId,
                        "UTH SmartTasks Notifications",
                        NotificationManager.IMPORTANCE_DEFAULT
                    )
                    notificationManager.createNotificationChannel(channel)
                }
                val notification = NotificationCompat.Builder(ctx, channelId)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setAutoCancel(true)
                    .build()
                notificationManager.notify(System.currentTimeMillis().toInt(), notification)
            } catch (_: Exception) {}
        }
        _snackbarEvents.trySend("Đã gửi thông báo FCM mới!")
    }

    fun deleteNotification(notifId: String) {
        _notifications.value = _notifications.value.filter { it.id != notifId }
        val uid = _userUiState.value.user?.uid
        if (!uid.isNullOrEmpty()) {
            try {
                FirebaseDatabase.getInstance().getReference("users")
                    .child(uid)
                    .child("notifications")
                    .child(notifId)
                    .removeValue()
            } catch (_: Exception) {}
        }
    }

    fun clearAllNotifications() {
        _notifications.value = emptyList()
        val uid = _userUiState.value.user?.uid
        if (!uid.isNullOrEmpty()) {
            try {
                FirebaseDatabase.getInstance().getReference("users")
                    .child(uid)
                    .child("notifications")
                    .removeValue()
            } catch (_: Exception) {}
        }
        _snackbarEvents.trySend("Đã xóa toàn bộ thông báo")
    }

    fun updateMotivationalQuote() {
        val total = _tasks.value.size
        val completed = _tasks.value.count { it.isCompleted }
        val percent = if (total > 0) (completed * 100) / total else 0
        _motivationalQuote.value = remoteConfigManager.getMotivationalQuote(percent)
    }

    fun fetchRemoteConfig(notifyUser: Boolean = true) {
        remoteConfigManager.fetchAndActivate {
            updateMotivationalQuote()
            try {
                val hex = remoteConfigManager.getPrimaryColorHex()
                _primaryThemeColor.value = Color(android.graphics.Color.parseColor(hex))
            } catch (_: Exception) {}
            if (notifyUser) {
                _snackbarEvents.trySend("Đã đồng bộ cấu hình từ Firebase Remote Config!")
            }
        }
    }

    fun setPrimaryThemeColorHex(hex: String) {
        try {
            _primaryThemeColor.value = Color(android.graphics.Color.parseColor(hex))
        } catch (_: Exception) {}
    }

    fun setDarkTheme(enabled: Boolean) {
        _isDarkTheme.value = enabled
    }

    fun setSelectedTab(index: Int) {
        _selectedTab.value = index
    }

    fun setCategoryFilter(category: String) {
        _selectedCategoryFilter.value = category
        analyticsLogger?.logCategoryFiltered(category)
    }

    fun toggleTaskCompletion(task: TaskItem) {
        val uid = _userUiState.value.user?.uid ?: ""
        val updatedState = !task.isCompleted
        _tasks.value = _tasks.value.map {
            if (it.id == task.id) it.copy(isCompleted = updatedState) else it
        }
        updateMotivationalQuote()

        taskRepository.toggleTaskCompletion(uid, task.copy()) {
            if (updatedState) {
                analyticsLogger?.logTaskCompleted(task.id, task.category)
            }
            val total = _tasks.value.size
            val completed = _tasks.value.count { it.isCompleted }
            if (total > 0 && completed == total) {
                analyticsLogger?.logAllTasksCompleted()
            }
        }
    }

    fun saveTask(task: TaskItem, attachmentUri: Uri? = null) {
        val uid = _userUiState.value.user?.uid ?: ""
        val assignedId = task.id.ifEmpty { "task_${System.currentTimeMillis()}" }
        val preparedTask = task.copy(
            id = assignedId,
            userId = uid,
            attachmentUrl = attachmentUri?.toString() ?: task.attachmentUrl
        )

        val existingIdx = _tasks.value.indexOfFirst { it.id == assignedId }
        if (existingIdx != -1) {
            _tasks.value = _tasks.value.map { if (it.id == assignedId) preparedTask else it }
        } else {
            _tasks.value = listOf(preparedTask) + _tasks.value
        }

        if (uid.isNotEmpty()) {
            if (attachmentUri != null) {
                storageManager.uploadTaskAttachment(uid, assignedId, attachmentUri) { success, url ->
                    if (success && url != null) {
                        preparedTask.attachmentUrl = url
                    }
                    taskRepository.addTask(uid, preparedTask) { _, _ -> }
                }
            } else {
                taskRepository.addTask(uid, preparedTask) { _, _ -> }
            }
        }
        analyticsLogger?.logTaskCreated(preparedTask.category)
        _snackbarEvents.trySend("Đã lưu công việc \"${preparedTask.title}\" lên Firebase")
    }

    fun deleteTask(taskId: String) {
        val uid = _userUiState.value.user?.uid ?: ""
        _tasks.value = _tasks.value.filter { it.id != taskId }
        taskRepository.deleteTask(uid, taskId)
        analyticsLogger?.logTaskDeleted(taskId)
        _snackbarEvents.trySend("Đã xóa công việc khỏi Firebase")
    }

    fun syncApiTasksToFirebase(apiTasks: List<Task>) {
        val uid = _userUiState.value.user?.uid ?: ""
        val converted = apiTasks.map { it.toTaskItem(uid) }
        _tasks.value = converted
        if (uid.isNotEmpty()) {
            converted.forEach { item ->
                taskRepository.addTask(uid, item) { _, _ -> }
            }
        }
        _snackbarEvents.trySend("Đã đồng bộ ${converted.size} công việc từ REST API lên Firebase!")
    }

    fun uploadAvatar(imageUri: Uri) {
        val localUri = saveLocalAvatarFile(imageUri) ?: imageUri.toString()
        _userUiState.value = _userUiState.value.copy(photoUrl = localUri)
        _snackbarEvents.trySend("Đã cập nhật ảnh đại diện!")

        val user = _userUiState.value.user ?: return
        storageManager.uploadAvatar(user.uid, imageUri) { success, url ->
            if (success && !url.isNullOrBlank() && url.startsWith("http")) {
                val profileUpdates = userProfileChangeRequest {
                    photoUri = Uri.parse(url)
                }
                user.updateProfile(profileUpdates).addOnCompleteListener {
                    _userUiState.value = _userUiState.value.copy(photoUrl = url)
                    analyticsLogger?.logAvatarUploaded()
                }
                try {
                    FirebaseDatabase.getInstance().getReference("users")
                        .child(user.uid)
                        .child("photoUrl")
                        .setValue(url)
                } catch (_: Exception) {}
            }
        }
    }

    fun testCrashlyticsNonFatal() {
        try {
            throw Exception("UTH SmartTasks: Test Non-Fatal Exception for Firebase Crashlytics Lab!")
        } catch (e: Exception) {
            try {
                FirebaseCrashlytics.getInstance().recordException(e)
            } catch (_: Exception) {}
            _snackbarEvents.trySend("Đã gửi báo cáo Non-Fatal Exception lên Firebase Crashlytics!")
        }
    }

    fun testCrashlyticsFatal() {
        throw RuntimeException("UTH SmartTasks: Test Fatal Crash for Firebase Crashlytics Lab!")
    }

    fun signInAnonymously(onComplete: (Boolean, String?) -> Unit) {
        authManager.signInAnonymously { success, error ->
            if (success) analyticsLogger?.logLogin("anonymous")
            onComplete(success, error)
        }
    }

    fun signOut() {
        authManager.signOut()
    }
}
