package com.example.firebase.auth

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserProfile(
    val uid: String,
    val displayName: String?,
    val email: String?,
    val photoUrl: String?,
    val isAnonymous: Boolean,
    val providerId: String
)

class AuthManager private constructor(private val context: Context) {

    private var auth: FirebaseAuth? = null

    private val _currentUser = MutableStateFlow<UserProfile?>(null)
    val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()

    private val _isFirebaseConfigured = MutableStateFlow(false)
    val isFirebaseConfigured: StateFlow<Boolean> = _isFirebaseConfigured.asStateFlow()

    init {
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                auth = FirebaseAuth.getInstance()
                _isFirebaseConfigured.value = true
                auth?.addAuthStateListener { firebaseAuth ->
                    updateUser(firebaseAuth.currentUser)
                }
                updateUser(auth?.currentUser)
            } else {
                _isFirebaseConfigured.value = false
            }
        } catch (e: Exception) {
            Log.e("AuthManager", "Firebase initialization check failed", e)
            _isFirebaseConfigured.value = false
        }
    }

    private fun updateUser(user: FirebaseUser?) {
        if (user != null) {
            val provider = user.providerData.lastOrNull()?.providerId ?: if (user.isAnonymous) "Anonymous" else "Firebase"
            _currentUser.value = UserProfile(
                uid = user.uid,
                displayName = user.displayName ?: if (user.isAnonymous) "Khách (Anonymous)" else user.email?.substringBefore("@"),
                email = user.email ?: if (user.isAnonymous) "Tài khoản ẩn danh" else "Không có email",
                photoUrl = user.photoUrl?.toString(),
                isAnonymous = user.isAnonymous,
                providerId = provider
            )
            syncFcmToken(user.uid)
        } else {
            _currentUser.value = null
        }
    }

    fun syncFcmToken(uid: String? = auth?.currentUser?.uid) {
        val targetUid = uid ?: return
        try {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                if (!token.isNullOrEmpty()) {
                    FirebaseDatabase.getInstance().getReference("users")
                        .child(targetUid)
                        .child("fcmToken")
                        .setValue(token)
                }
            }
        } catch (e: Exception) {
            Log.e("AuthManager", "Failed to sync FCM Token", e)
        }
    }

    fun signInAnonymously(
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val currentAuth = auth
        if (currentAuth == null || !_isFirebaseConfigured.value) {
            onError("Chưa khởi tạo Firebase. Vui lòng kiểm tra lại file google-services.json trong thư mục app/")
            return
        }

        currentAuth.signInAnonymously()
            .addOnSuccessListener { result ->
                updateUser(result.user)
                onSuccess("Đăng nhập ẩn danh thành công!")
            }
            .addOnFailureListener { exception ->
                val errorMsg = exception.localizedMessage ?: "Đăng nhập ẩn danh thất bại"
                Log.e("AuthManager", "signInAnonymously failed", exception)
                onError(errorMsg)
            }
    }

    fun signInWithEmail(
        email: String,
        pass: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val currentAuth = auth
        if (currentAuth == null || !_isFirebaseConfigured.value) {
            onError("Chưa khởi tạo Firebase. Vui lòng kiểm tra lại file google-services.json trong thư mục app/")
            return
        }

        currentAuth.signInWithEmailAndPassword(email, pass)
            .addOnSuccessListener { result ->
                updateUser(result.user)
                onSuccess("Đăng nhập thành công!")
            }
            .addOnFailureListener { exception ->
                val errorMsg = exception.localizedMessage ?: "Đăng nhập thất bại"
                Log.e("AuthManager", "signInWithEmail failed", exception)
                onError(errorMsg)
            }
    }

    fun signUpWithEmail(
        email: String,
        pass: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val currentAuth = auth
        if (currentAuth == null || !_isFirebaseConfigured.value) {
            onError("Chưa khởi tạo Firebase. Vui lòng kiểm tra lại file google-services.json trong thư mục app/")
            return
        }

        currentAuth.createUserWithEmailAndPassword(email, pass)
            .addOnSuccessListener { result ->
                updateUser(result.user)
                onSuccess("Tạo tài khoản & Đăng nhập thành công!")
            }
            .addOnFailureListener { exception ->
                val errorMsg = exception.localizedMessage ?: "Tạo tài khoản thất bại"
                Log.e("AuthManager", "signUpWithEmail failed", exception)
                onError(errorMsg)
            }
    }

    fun signInWithGoogleIdToken(
        idToken: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val currentAuth = auth
        if (currentAuth == null || !_isFirebaseConfigured.value) {
            onError("Chưa khởi tạo Firebase. Vui lòng kiểm tra lại file google-services.json trong thư mục app/")
            return
        }

        val credential = GoogleAuthProvider.getCredential(idToken, null)
        currentAuth.signInWithCredential(credential)
            .addOnSuccessListener { result ->
                updateUser(result.user)
                onSuccess("Đăng nhập Google thành công!")
            }
            .addOnFailureListener { exception ->
                val errorMsg = exception.localizedMessage ?: "Đăng nhập Google thất bại"
                Log.e("AuthManager", "signInWithCredential failed", exception)
                onError(errorMsg)
            }
    }

    fun signOut() {
        auth?.signOut()
        _currentUser.value = null
    }

    companion object {
        @Volatile
        private var INSTANCE: AuthManager? = null

        fun getInstance(context: Context): AuthManager {
            return INSTANCE ?: synchronized(this) {
                val instance = AuthManager(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }
}
