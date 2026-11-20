# Hướng Dẫn Sửa Lỗi & Hoàn Thiện 100% Toàn Bộ Dịch Vụ Firebase (UTH SmartTasks)

Tài liệu này tổng hợp toàn bộ các bước và mã nguồn chi tiết để khắc phục các dịch vụ Firebase chưa hoàn thiện trong đồ án **UTH SmartTasks (BT 02)**.

---

## MỤC LỤC
1. [Bổ sung Google Sign-In với Credential Manager (Firebase Auth)](#1-bổ-sung-google-sign-in-với-credential-manager-firebase-auth)
2. [Sửa lỗi FCM Token & Hiển thị thông báo động (FCM)](#2-sửa-lỗi-fcm-token--hiển-thị-thông-báo-động-fcm)
3. [Xử lý Deep Link điều hướng trực tiếp đến Task (Deep Links / Hosting)](#3-xử-lý-deep-link-điều-hướng-trực-tiếp-đến-task-deep-links--hosting)
4. [Hiển thị ảnh đính kèm Task & Cập nhật Profile vĩnh viễn (Storage)](#4-hiển-thị-ảnh-đính-kèm-task--cập-nhật-profile-vĩnh-viễn-storage)
5. [Bổ sung Trigger Event cho In-App Messaging khi đạt 100%](#5-bổ-sung-trigger-event-cho-in-app-messaging-khi-đạt-100)
6. [Thêm nút Test Fatal Crash trên UI Cài đặt (Crashlytics)](#6-thêm-nút-test-fatal-crash-trên-ui-cài-đặt-crashlytics)
7. [Tích hợp Cloud Firestore song song với Realtime Database](#7-tích-hợp-cloud-firestore-song-song-với-realtime-database)
8. [Áp dụng mã màu động từ Remote Config vào Theme](#8-áp-dụng-mã-màu-động-từ-remote-config-vào-theme)

---

## 1. Bổ sung Google Sign-In với Credential Manager (Firebase Auth)

### Vấn đề:
- Hiện tại app chỉ có Email/Password và Anonymous. Thiếu Google Sign-In dù Gradle đã có sẵn `credentials` và `googleid`.

### Cách khắc phục:
1. Trong `FirebaseAuthManager.kt`, bổ sung hàm `signInWithGoogle`:
```kotlin
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.CustomCredential
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

fun signInWithGoogle(
    context: android.content.Context,
    scope: CoroutineScope,
    onResult: (Boolean, String?) -> Unit
) {
    val credentialManager = CredentialManager.create(context)
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId("450990388496-104aecf2n0812dgbgrpgdofvf1ecedna.apps.googleusercontent.com")
        .setAutoSelectEnabled(false)
        .build()

    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch(Dispatchers.Main) {
        try {
            val response = credentialManager.getCredential(context = context, request = request)
            val credential = response.credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                auth.signInWithCredential(authCredential)
                    .addOnSuccessListener { onResult(true, null) }
                    .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
            } else {
                onResult(false, "Không thể xác thực danh tính Google")
            }
        } catch (e: Exception) {
            onResult(false, e.localizedMessage)
        }
    }
}
```

2. Thêm nút bấm vào `AuthScreen.kt`:
```kotlin
val coroutineScope = rememberCoroutineScope()
val context = LocalContext.current

OutlinedButton(
    onClick = {
        viewModel.authManager.signInWithGoogle(context, coroutineScope) { success, err ->
            if (success) {
                viewModel.analyticsLogger?.logLogin("google")
                onAuthSuccess()
            } else {
                errorMessage = err
            }
        }
    },
    modifier = Modifier.fillMaxWidth().height(48.dp),
    shape = RoundedCornerShape(12.dp)
) {
    Text("Đăng nhập bằng tài khoản Google", fontWeight = FontWeight.Bold)
}
```

---

## 2. Sửa lỗi FCM Token & Hiển thị thông báo động (FCM)

### Vấn đề:
1. Token không được lưu khi user login sau thời điểm `onNewToken` chạy.
2. Danh sách thông báo trên tab "Thông báo" bị hardcode dữ liệu giả.

### Cách khắc phục:
1. Thêm hàm đồng bộ FCM Token vào `MainViewModel.kt`:
```kotlin
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.database.FirebaseDatabase

fun syncFcmToken() {
    val uid = _userUiState.value.user?.uid ?: return
    FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
        FirebaseDatabase.getInstance().getReference("users")
            .child(uid)
            .child("fcmToken")
            .setValue(token)
    }
}
```
Gọi hàm này trong `observeUserAndTasks()` ngay khi `user != null`.

2. Khi nhận thông báo FCM trong `UthFirebaseMessagingService.kt`, ghi thông báo vào Realtime DB:
```kotlin
override fun onMessageReceived(remoteMessage: RemoteMessage) {
    super.onMessageReceived(remoteMessage)
    val title = remoteMessage.notification?.title ?: remoteMessage.data["title"] ?: "UTH SmartTasks"
    val message = remoteMessage.notification?.body ?: remoteMessage.data["message"] ?: "Bạn có thông báo mới!"

    showNotification(title, message)

    // Lưu vào database nếu người dùng đã đăng nhập
    val uid = FirebaseAuth.getInstance().currentUser?.uid
    if (uid != null) {
        val notifRef = FirebaseDatabase.getInstance().getReference("users").child(uid).child("notifications").push()
        val notifItem = mapOf("id" to notifRef.key, "title" to title, "body" to message, "timestamp" to System.currentTimeMillis())
        notifRef.setValue(notifItem)
    }
}
```

3. Lắng nghe thông báo real-time trong `MainViewModel.kt` để hiển thị lên `NotificationScreen.kt`.

---

## 3. Xử lý Deep Link điều hướng trực tiếp đến Task (Deep Links / Hosting)

### Vấn đề:
- Hàm `handleDeepLink(intent)` trong `MainActivity.kt` hiện đang bỏ trống.

### Cách khắc phục:
Cập nhật trong `MainActivity.kt`:
```kotlin
private var pendingTaskId: String? = null

private fun handleDeepLink(intent: Intent?) {
    val action = intent?.action
    val data = intent?.data
    if (Intent.ACTION_VIEW == action && data != null) {
        val taskId = data.lastPathSegment
        if (!taskId.isNullOrEmpty() && taskId != "open" && taskId != "download" && taskId != "share") {
            pendingTaskId = taskId
        }
    }
}
```
Trong UI Compose:
```kotlin
LaunchedEffect(pendingTaskId, viewModel.tasks.collectAsState().value) {
    val id = pendingTaskId
    if (!id.isNullOrEmpty()) {
        val matchedTask = viewModel.tasks.value.find { it.id == id }
        if (matchedTask != null) {
            taskToEdit = matchedTask
            showAddTaskSheet = true
            pendingTaskId = null
        }
    }
}
```

---

## 4. Hiển thị ảnh đính kèm Task & Cập nhật Profile vĩnh viễn (Storage)

### Vấn đề:
- `TaskItemRow.kt` chưa hiển thị ảnh minh chứng `attachmentUrl`.
- Upload ảnh đại diện chưa cập nhật vào `FirebaseUser.updateProfile`.

### Cách khắc phục:
1. Thêm ảnh thumbnail vào `TaskItemRow.kt`:
```kotlin
if (!task.attachmentUrl.isNullOrEmpty()) {
    Spacer(modifier = Modifier.width(8.dp))
    AsyncImage(
        model = task.attachmentUrl,
        contentDescription = "Minh chứng",
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(6.dp)),
        contentScale = ContentScale.Crop
    )
}
```

2. Cập nhật `FirebaseUser` Profile trong `MainViewModel.kt`:
```kotlin
import com.google.firebase.auth.userProfileChangeRequest

fun uploadAvatar(imageUri: Uri) {
    val user = _userUiState.value.user ?: return
    storageManager.uploadAvatar(user.uid, imageUri) { success, url ->
        if (success && url != null) {
            val profileUpdates = userProfileChangeRequest {
                photoUri = Uri.parse(url)
            }
            user.updateProfile(profileUpdates).addOnCompleteListener {
                _userUiState.value = _userUiState.value.copy(photoUrl = url)
                analyticsLogger?.logAvatarUploaded()
            }
        }
    }
}
```

---

## 5. Bổ sung Trigger Event cho In-App Messaging khi đạt 100%

### Vấn đề:
- In-App Messaging cần một Custom Event làm điều kiện hiển thị thông điệp chúc mừng.

### Cách khắc phục:
Trong `FirebaseAnalyticsLogger.kt`, thêm hàm:
```kotlin
fun logAllTasksCompleted() {
    analytics?.logEvent("all_tasks_completed", null)
}
```
Trong `MainViewModel.kt`, tại hàm `toggleTaskCompletion()`:
```kotlin
val total = _tasks.value.size
val completed = _tasks.value.count { it.isCompleted }
if (total > 0 && completed == total) {
    analyticsLogger?.logAllTasksCompleted()
}
```
Khi cấu hình chiến dịch In-App Messaging trên Firebase Console, chọn điều kiện Trigger là event `all_tasks_completed`.

---

## 6. Thêm nút Test Fatal Crash trên UI Cài đặt (Crashlytics)

### Vấn đề:
- `MainViewModel.kt` đã có `testCrashlyticsFatal()` nhưng `SettingsFirebaseLabScreen.kt` chưa có nút bấm.

### Cách khắc phục:
Mở `SettingsFirebaseLabScreen.kt` và thêm nút vào khu vực "Công Cụ Kiểm Thử":
```kotlin
OutlinedButton(
    onClick = { viewModel.testCrashlyticsFatal() },
    modifier = Modifier.fillMaxWidth(),
    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red)
) {
    Text("Test Crashlytics (Fatal Crash - Buộc dừng ứng dụng)")
}
```

---

## 7. Tích hợp Cloud Firestore song song với Realtime Database

### Vấn đề:
- Firestore chưa được sử dụng trong codebase.

### Cách khắc phục:
Tạo phương thức đồng bộ song song với Firestore trong `FirebaseTaskRepository.kt`:
```kotlin
import com.google.firebase.firestore.FirebaseFirestore

class FirebaseTaskRepository {
    private val firestore: FirebaseFirestore get() = FirebaseFirestore.getInstance()

    // Đồng bộ song song khi thêm/sửa task
    fun syncTaskToFirestore(userId: String, task: TaskItem) {
        if (userId.isEmpty() || task.id.isEmpty()) return
        firestore.collection("users")
            .document(userId)
            .collection("tasks")
            .document(task.id)
            .set(task)
            .addOnFailureListener { recordException(it) }
    }

    // Đồng bộ khi xóa task
    fun deleteTaskFromFirestore(userId: String, taskId: String) {
        if (userId.isEmpty() || taskId.isEmpty()) return
        firestore.collection("users")
            .document(userId)
            .collection("tasks")
            .document(taskId)
            .delete()
            .addOnFailureListener { recordException(it) }
    }
}
```

---

## 8. Áp dụng mã màu động từ Remote Config vào Theme

### Vấn đề:
- `getPrimaryColorHex()` đã lấy màu từ Remote Config nhưng `Theme.kt` vẫn dùng màu tĩnh.

### Cách khắc phục:
Trong `MainViewModel.kt`, expose `primaryThemeColor`:
```kotlin
private val _primaryThemeColor = MutableStateFlow(PrimaryBlue)
val primaryThemeColor: StateFlow<Color> = _primaryThemeColor.asStateFlow()

fun fetchRemoteConfig() {
    remoteConfigManager.fetchAndActivate {
        _isAdsEnabled.value = remoteConfigManager.isAdsBannerEnabled()
        updateMotivationalQuote()
        try {
            val hex = remoteConfigManager.getPrimaryColorHex()
            _primaryThemeColor.value = Color(android.graphics.Color.parseColor(hex))
        } catch (_: Exception) {}
    }
}
```
Truyền màu này vào `MaterialTheme` trong `MainActivity.kt` để toàn bộ giao diện tự đổi màu đồng bộ theo Remote Config!

---
*Tài liệu được tạo tự động bởi Antigravity Agent để hướng dẫn hoàn thiện 100% BT 02 UTH SmartTasks.*
