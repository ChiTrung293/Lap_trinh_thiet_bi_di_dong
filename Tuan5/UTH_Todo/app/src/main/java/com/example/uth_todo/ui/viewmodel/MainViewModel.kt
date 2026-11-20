package com.example.uth_todo.ui.viewmodel

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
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
import com.google.firebase.auth.GoogleAuthProvider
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
    val displayName: String = FirebaseAuthManager.DEFAULT_GUEST_NAME,
    val email: String? = null,
    val initials: String = FirebaseAuthManager.DEFAULT_GUEST_INITIALS,
    val photoUrl: String? = null,
    val isLoggedIn: Boolean = false,
    val isAnonymous: Boolean = true,
    val isGoogleSignedIn: Boolean = false,
    val hasGuestName: Boolean = false
)

class MainViewModel(
    private val appContext: Context? = null
) : ViewModel() {

    private companion object {
        const val PREFS_NAME = "uth_user_prefs"
        const val KEY_LOCAL_AVATAR_PATH = "local_avatar_path"
        const val KEY_GUEST_TEMP_NAME = "guest_temp_name"
    }

    val authManager = FirebaseAuthManager()
    val taskRepository = FirebaseTaskRepository()
    val storageManager = FirebaseStorageManager()
    val remoteConfigManager = FirebaseRemoteConfigManager()
    var analyticsLogger: FirebaseAnalyticsLogger? = appContext?.let { FirebaseAnalyticsLogger(it) }

    private val _userUiState = MutableStateFlow(buildUserUiState(authManager.currentUser))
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

    private fun avatarPrefsKey(uid: String?): String = "${KEY_LOCAL_AVATAR_PATH}_${uid ?: "guest"}"

    private fun safeUidPrefix(uid: String?): String =
        (uid ?: "guest").replace(Regex("[^a-zA-Z0-9_-]"), "_")

    private fun loadSavedLocalAvatarUri(uid: String?): String? {
        val ctx = appContext ?: return null
        return try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val path = prefs.getString(avatarPrefsKey(uid), null) ?: return null
            val file = File(path)
            if (file.exists()) file.toURI().toString() else null
        } catch (_: Exception) {
            null
        }
    }

    private fun saveLocalAvatarFile(sourceUri: Uri, uid: String?): String? {
        val ctx = appContext ?: return null
        return try {
            val prefix = "user_avatar_${safeUidPrefix(uid)}_"
            // Xóa ảnh avatar cục bộ cũ của tài khoản hiện tại để tránh tích tụ file
            ctx.filesDir.listFiles { _, name ->
                name.startsWith(prefix) && name.endsWith(".jpg")
            }?.forEach { it.delete() }

            val targetFile = File(ctx.filesDir, "${prefix}${System.currentTimeMillis()}.jpg")
            ctx.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (!targetFile.exists() || targetFile.length() == 0L) return null

            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(avatarPrefsKey(uid), targetFile.absolutePath)
                .apply()

            targetFile.toURI().toString()
        } catch (_: Exception) {
            null
        }
    }

    private fun loadGuestTempName(): String? {
        val ctx = appContext ?: return null
        return try {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            FirebaseAuthManager.normalizeGuestName(prefs.getString(KEY_GUEST_TEMP_NAME, null))
        } catch (_: Exception) {
            null
        }
    }

    private fun saveGuestTempName(name: String) {
        val ctx = appContext ?: return
        try {
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_GUEST_TEMP_NAME, name)
                .apply()
        } catch (_: Exception) {}
    }

    private fun clearGuestTempName() {
        val ctx = appContext ?: return
        try {
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_GUEST_TEMP_NAME)
                .apply()
        } catch (_: Exception) {}
    }

    private fun buildUserUiState(user: FirebaseUser?): UserUiState {
        if (user == null) {
            return UserUiState()
        }
        val isAnon = user.isAnonymous
        val rawDisplayName = if (isAnon) {
            loadGuestTempName() ?: FirebaseAuthManager.normalizeGuestName(user.displayName)
        } else {
            user.displayName
        }
        val displayName = FirebaseAuthManager.computeDisplayName(rawDisplayName, user.email)
        val initials = FirebaseAuthManager.computeInitials(rawDisplayName, user.email)
        val email = authManager.getCurrentEmail(user)
        val isGoogle = authManager.isUserGoogleSignedIn(user)
        val hasGuestName = !isAnon || !rawDisplayName.isNullOrBlank()
        val remotePhoto = user.photoUrl?.toString()?.takeIf { it.isNotBlank() }
        val uidLocalPhoto = loadSavedLocalAvatarUri(user.uid)
        val resolvedPhotoUrl = uidLocalPhoto ?: remotePhoto

        return UserUiState(
            user = user,
            displayName = displayName,
            email = email,
            initials = initials,
            photoUrl = resolvedPhotoUrl,
            isLoggedIn = true,
            isAnonymous = isAnon,
            isGoogleSignedIn = isGoogle,
            hasGuestName = hasGuestName
        )
    }

    fun refreshUserState(user: FirebaseUser? = authManager.currentUser) {
        _userUiState.value = buildUserUiState(user)
    }

    private fun observeUserAndTasks() {
        viewModelScope.launch {
            authManager.userFlow.collect { user ->
                _userUiState.value = buildUserUiState(user)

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
        val currentUid = _userUiState.value.user?.uid
        val localUri = saveLocalAvatarFile(imageUri, currentUid) ?: imageUri.toString()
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

    fun ensureSignedInIfNeeded() {
        if (authManager.currentUser == null) {
            signInAnonymously { _, _ -> }
        }
    }

    fun onGoogleSignInSuccess(user: FirebaseUser? = authManager.currentUser) {
        val activeUser = user ?: authManager.currentUser
        refreshUserState(activeUser)
        analyticsLogger?.logLogin("google")
        syncFcmToken(notifyUser = false)
        _snackbarEvents.trySend(
            "Đăng nhập Google thành công: ${authManager.getCurrentDisplayName(activeUser)}"
        )
    }

    fun signInWithGoogleCredentialManager(
        context: Context,
        onOutcome: (GoogleSignInOutcome) -> Unit
    ) {
        authManager.signInWithGoogleCredentialManager(context, viewModelScope) { outcome ->
            if (outcome is GoogleSignInOutcome.Success) {
                onGoogleSignInSuccess(outcome.user)
            }
            onOutcome(outcome)
        }
    }

    fun handleLegacyGoogleSignInResult(
        data: Intent?,
        onOutcome: (GoogleSignInOutcome) -> Unit
    ) {
        authManager.handleLegacyGoogleSignInResult(data) { outcome ->
            if (outcome is GoogleSignInOutcome.Success) {
                onGoogleSignInSuccess(outcome.user)
            }
            onOutcome(outcome)
        }
    }

    fun signInAsGuest(rawName: String, onComplete: (Boolean, String?) -> Unit) {
        val cleanName = FirebaseAuthManager.normalizeGuestName(rawName)
        if (cleanName == null) {
            onComplete(false, "Vui lòng nhập tên gọi tạm thời")
            return
        }
        saveGuestTempName(cleanName)
        authManager.signInAnonymouslyWithName(cleanName) { success, error ->
            if (success) {
                refreshUserState(authManager.currentUser)
                analyticsLogger?.logLogin("anonymous")
                _snackbarEvents.trySend("Xin chào $cleanName!")
                onComplete(true, null)
            } else {
                if (authManager.currentUser == null) {
                    clearGuestTempName()
                }
                onComplete(false, error)
            }
        }
    }

    fun updateGuestDisplayName(rawName: String): Boolean {
        val cleanName = FirebaseAuthManager.normalizeGuestName(rawName) ?: return false
        saveGuestTempName(cleanName)
        authManager.updateDisplayName(cleanName)
        refreshUserState(authManager.currentUser)
        _snackbarEvents.trySend("Đã đổi tên tạm thời thành $cleanName")
        return true
    }

    fun signInAnonymously(onComplete: (Boolean, String?) -> Unit) {
        authManager.signInAnonymously { success, error ->
            if (success) analyticsLogger?.logLogin("anonymous")
            onComplete(success, error)
        }
    }

    fun signOut(context: Context? = null) {
        val currentUser = _userUiState.value.user ?: authManager.currentUser
        val ctx = context ?: appContext
        clearGuestTempName()
        if (ctx != null && currentUser?.isAnonymous == true) {
            try {
                ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .remove(avatarPrefsKey(currentUser.uid))
                    .remove(KEY_LOCAL_AVATAR_PATH)
                    .apply()
            } catch (_: Exception) {}
        }
        authManager.signOut(ctx, viewModelScope)
        _userUiState.value = UserUiState()
    }
}
