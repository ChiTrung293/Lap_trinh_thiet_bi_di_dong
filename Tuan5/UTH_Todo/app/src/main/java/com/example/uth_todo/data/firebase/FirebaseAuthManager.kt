@file:Suppress("DEPRECATION")

package com.example.uth_todo.data.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

sealed class GoogleSignInOutcome {
    data class Success(val user: FirebaseUser?) : GoogleSignInOutcome()
    data object Cancelled : GoogleSignInOutcome()
    data class FallbackToLegacy(val reason: String?) : GoogleSignInOutcome()
    data class Error(
        val message: String,
        val needsAddGoogleAccount: Boolean = false
    ) : GoogleSignInOutcome()
}

class FirebaseAuthManager {

    companion object {
        const val DEFAULT_GUEST_NAME = "Khách"
        const val DEFAULT_GUEST_INITIALS = "K"
        const val MAX_GUEST_NAME_LENGTH = 40

        const val FALLBACK_WEB_CLIENT_ID =
            "450990388496-104aecf2n0812dgbgrpgdofvf1ecedna.apps.googleusercontent.com"

        fun resolveWebClientId(context: Context): String {
            return try {
                val resId = context.resources.getIdentifier(
                    "default_web_client_id",
                    "string",
                    context.packageName
                )
                if (resId != 0) {
                    context.getString(resId).takeIf { it.isNotBlank() } ?: FALLBACK_WEB_CLIENT_ID
                } else {
                    FALLBACK_WEB_CLIENT_ID
                }
            } catch (_: Exception) {
                FALLBACK_WEB_CLIENT_ID
            }
        }

        fun normalizeGuestName(raw: String?): String? {
            val cleaned = raw?.trim()?.replace(Regex("\\s+"), " ").orEmpty()
            if (cleaned.isEmpty()) return null
            return if (cleaned.length > MAX_GUEST_NAME_LENGTH) {
                cleaned.take(MAX_GUEST_NAME_LENGTH).trim()
            } else {
                cleaned
            }
        }

        fun computeInitials(displayName: String?, email: String?): String {
            val cleanName = displayName?.trim().orEmpty()
            if (cleanName.isNotEmpty()) {
                val parts = cleanName.split(Regex("\\s+")).filter { it.isNotEmpty() }
                return if (parts.size >= 2) {
                    "${parts.first().take(1)}${parts.last().take(1)}".uppercase()
                } else {
                    cleanName.take(2).uppercase()
                }
            }
            val cleanEmail = email?.trim().orEmpty()
            if (cleanEmail.isNotEmpty()) {
                return cleanEmail.take(2).uppercase()
            }
            return DEFAULT_GUEST_INITIALS
        }

        fun computeDisplayName(displayName: String?, email: String?): String {
            val cleanName = displayName?.trim().orEmpty()
            if (cleanName.isNotEmpty()) return cleanName
            val cleanEmail = email?.trim().orEmpty()
            if (cleanEmail.isNotEmpty()) {
                return cleanEmail.substringBefore("@").ifBlank { DEFAULT_GUEST_NAME }
            }
            return DEFAULT_GUEST_NAME
        }

        fun mapGoogleApiErrorCode(statusCode: Int, fallbackMessage: String?): GoogleSignInOutcome {
            return when (statusCode) {
                GoogleSignInStatusCodes.SIGN_IN_CANCELLED,
                CommonStatusCodes.CANCELED -> GoogleSignInOutcome.Cancelled

                CommonStatusCodes.NETWORK_ERROR -> GoogleSignInOutcome.Error(
                    message = "Không có kết nối mạng. Vui lòng kiểm tra Internet và thử lại."
                )

                CommonStatusCodes.DEVELOPER_ERROR -> GoogleSignInOutcome.Error(
                    message = "Lỗi cấu hình OAuth / SHA-1 trên Firebase (Mã 10). Vui lòng kiểm tra google-services.json."
                )

                GoogleSignInStatusCodes.SIGN_IN_FAILED -> GoogleSignInOutcome.Error(
                    message = "Không thể đăng nhập Google (Mã 12500). Hãy kiểm tra tài khoản Google trên thiết bị.",
                    needsAddGoogleAccount = true
                )

                else -> GoogleSignInOutcome.Error(
                    message = fallbackMessage?.takeIf { it.isNotBlank() }
                        ?: "Đăng nhập Google thất bại (Mã $statusCode)"
                )
            }
        }

        tailrec fun findActivity(context: Context): Activity? = when (context) {
            is Activity -> context
            is ContextWrapper -> findActivity(context.baseContext)
            else -> null
        }
    }

    private val auth: FirebaseAuth?
        get() = try {
            FirebaseAuth.getInstance()
        } catch (_: Exception) {
            null
        }

    val currentUser: FirebaseUser?
        get() = try {
            auth?.currentUser
        } catch (_: Exception) {
            null
        }

    val isAnonymous: Boolean
        get() = currentUser?.isAnonymous ?: true

    val isGoogleSignedIn: Boolean
        get() = isUserGoogleSignedIn(currentUser)

    fun isUserGoogleSignedIn(user: FirebaseUser? = currentUser): Boolean {
        return user?.providerData?.any { it.providerId == GoogleAuthProvider.PROVIDER_ID } == true
    }

    fun getCurrentEmail(user: FirebaseUser? = currentUser): String? {
        return user?.email?.takeIf { it.isNotBlank() }
    }

    val userFlow: Flow<FirebaseUser?> = callbackFlow {
        val authInstance = auth
        if (authInstance == null) {
            trySend(null)
            awaitClose {}
            return@callbackFlow
        }
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        try {
            authInstance.addAuthStateListener(listener)
        } catch (_: Exception) {
            trySend(null)
        }
        awaitClose {
            try {
                authInstance.removeAuthStateListener(listener)
            } catch (_: Exception) {
            }
        }
    }

    fun getCurrentUserInitials(user: FirebaseUser? = currentUser): String {
        if (user == null) return DEFAULT_GUEST_INITIALS
        return computeInitials(user.displayName, user.email)
    }

    fun getCurrentDisplayName(user: FirebaseUser? = currentUser): String {
        if (user == null) return DEFAULT_GUEST_NAME
        return computeDisplayName(user.displayName, user.email)
    }

    /**
     * Luồng Credential Manager chính thức cho nút bấm "Đăng nhập bằng Google".
     * Tự báo FallbackToLegacy để UI chuyển sang GoogleSignInClient nếu Credential Manager chưa sẵn sàng.
     */
    fun signInWithGoogleCredentialManager(
        context: Context,
        scope: CoroutineScope,
        onOutcome: (GoogleSignInOutcome) -> Unit
    ) {
        val webClientId = resolveWebClientId(context)
        val uiContext: Context = findActivity(context) ?: context
        val credentialManager = CredentialManager.create(uiContext)
        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInWithGoogleOption)
            .build()

        scope.launch(Dispatchers.Main) {
            try {
                val response = credentialManager.getCredential(context = uiContext, request = request)
                val credential = response.credential
                if (credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    signInWithGoogleIdToken(googleIdToken, onOutcome)
                } else {
                    onOutcome(GoogleSignInOutcome.Error("Không thể xác thực danh tính Google"))
                }
            } catch (_: GetCredentialCancellationException) {
                onOutcome(GoogleSignInOutcome.Cancelled)
            } catch (e: NoCredentialException) {
                onOutcome(GoogleSignInOutcome.FallbackToLegacy(e.localizedMessage))
            } catch (e: GetCredentialUnsupportedException) {
                onOutcome(GoogleSignInOutcome.FallbackToLegacy(e.localizedMessage))
            } catch (e: GetCredentialProviderConfigurationException) {
                onOutcome(GoogleSignInOutcome.FallbackToLegacy(e.localizedMessage))
            } catch (e: GoogleIdTokenParsingException) {
                onOutcome(
                    GoogleSignInOutcome.Error(
                        e.localizedMessage ?: "Dữ liệu xác thực Google không hợp lệ"
                    )
                )
            } catch (e: GetCredentialException) {
                onOutcome(GoogleSignInOutcome.FallbackToLegacy(e.localizedMessage))
            } catch (e: Exception) {
                onOutcome(
                    GoogleSignInOutcome.Error(
                        e.localizedMessage ?: "Không thể mở hộp thoại đăng nhập Google"
                    )
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    fun createGoogleSignInIntent(context: Context): Intent {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(resolveWebClientId(context))
            .requestEmail()
            .requestProfile()
            .build()
        return GoogleSignIn.getClient(context, gso).signInIntent
    }

    @Suppress("DEPRECATION")
    fun handleLegacyGoogleSignInResult(
        data: Intent?,
        onOutcome: (GoogleSignInOutcome) -> Unit
    ) {
        if (data == null) {
            onOutcome(GoogleSignInOutcome.Cancelled)
            return
        }
        try {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            val account = task.getResult(ApiException::class.java)
            val idToken = account.idToken
            if (!idToken.isNullOrBlank()) {
                signInWithGoogleIdToken(idToken, onOutcome)
            } else {
                onOutcome(
                    GoogleSignInOutcome.Error("Không lấy được Google ID Token. Kiểm tra Web Client ID.")
                )
            }
        } catch (e: ApiException) {
            onOutcome(mapGoogleApiErrorCode(e.statusCode, e.localizedMessage))
        } catch (e: Exception) {
            onOutcome(
                GoogleSignInOutcome.Error(
                    e.localizedMessage ?: "Đăng nhập Google thất bại"
                )
            )
        }
    }

    fun signInWithGoogleIdToken(
        idToken: String,
        onOutcome: (GoogleSignInOutcome) -> Unit
    ) {
        val authInstance = auth
        if (authInstance == null) {
            onOutcome(GoogleSignInOutcome.Error("Firebase Auth chưa sẵn sàng"))
            return
        }
        try {
            val authCredential = GoogleAuthProvider.getCredential(idToken, null)
            authInstance.signInWithCredential(authCredential)
                .addOnSuccessListener { result ->
                    onOutcome(GoogleSignInOutcome.Success(result.user))
                }
                .addOnFailureListener { e ->
                    onOutcome(
                        GoogleSignInOutcome.Error(
                            e.localizedMessage ?: "Firebase Auth từ chối xác thực Google"
                        )
                    )
                }
        } catch (e: Exception) {
            onOutcome(
                GoogleSignInOutcome.Error(
                    e.localizedMessage ?: "Không thể kết nối Firebase Auth"
                )
            )
        }
    }

    /** Overload giữ tương thích ngược cho các caller cũ. */
    fun signInWithGoogle(
        context: Context,
        scope: CoroutineScope,
        onResult: (Boolean, String?) -> Unit
    ) {
        signInWithGoogleCredentialManager(context, scope) { outcome ->
            when (outcome) {
                is GoogleSignInOutcome.Success -> onResult(true, null)
                is GoogleSignInOutcome.Cancelled -> onResult(false, "Đã hủy đăng nhập Google")
                is GoogleSignInOutcome.FallbackToLegacy -> onResult(
                    false,
                    outcome.reason ?: "Không tìm thấy tài khoản Google sẵn có trên thiết bị"
                )
                is GoogleSignInOutcome.Error -> onResult(false, outcome.message)
            }
        }
    }

    fun openAddGoogleAccountSettings(context: Context): Boolean {
        return try {
            val addIntent = Intent(Settings.ACTION_ADD_ACCOUNT).apply {
                putExtra(Settings.EXTRA_ACCOUNT_TYPES, arrayOf("com.google"))
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(addIntent)
            true
        } catch (_: Exception) {
            try {
                val syncIntent = Intent(Settings.ACTION_SYNC_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(syncIntent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun updateDisplayName(newName: String, onComplete: ((Boolean) -> Unit)? = null) {
        val user = currentUser
        if (user == null) {
            onComplete?.invoke(false)
            return
        }
        try {
            val updates = userProfileChangeRequest {
                displayName = newName
            }
            user.updateProfile(updates)
                .addOnSuccessListener { onComplete?.invoke(true) }
                .addOnFailureListener { onComplete?.invoke(false) }
        } catch (_: Exception) {
            onComplete?.invoke(false)
        }
    }

    fun signInAnonymouslyWithName(
        guestName: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val cleanName = normalizeGuestName(guestName)
        if (cleanName == null) {
            onResult(false, "Vui lòng nhập tên tạm thời")
            return
        }
        val existingUser = currentUser
        if (existingUser != null && existingUser.isAnonymous) {
            updateDisplayName(cleanName)
            onResult(true, null)
            return
        }
        val authInstance = auth
        if (authInstance == null) {
            onResult(false, "Firebase Auth chưa sẵn sàng")
            return
        }
        try {
            authInstance.signInAnonymously()
                .addOnSuccessListener { result ->
                    try {
                        val updates = userProfileChangeRequest {
                            displayName = cleanName
                        }
                        result.user?.updateProfile(updates)
                    } catch (_: Exception) {
                    }
                    onResult(true, null)
                }
                .addOnFailureListener { e ->
                    onResult(false, e.localizedMessage)
                }
        } catch (e: Exception) {
            onResult(false, e.localizedMessage)
        }
    }

    fun signInAnonymously(onResult: (Boolean, String?) -> Unit) {
        val authInstance = auth
        if (authInstance == null) {
            onResult(false, "Firebase Auth chưa sẵn sàng")
            return
        }
        try {
            authInstance.signInAnonymously()
                .addOnSuccessListener { onResult(true, null) }
                .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
        } catch (e: Exception) {
            onResult(false, e.localizedMessage)
        }
    }

    fun signInWithEmail(email: String, pass: String, onResult: (Boolean, String?) -> Unit) {
        val authInstance = auth
        if (authInstance == null) {
            onResult(false, "Firebase Auth chưa sẵn sàng")
            return
        }
        try {
            authInstance.signInWithEmailAndPassword(email, pass)
                .addOnSuccessListener { onResult(true, null) }
                .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
        } catch (e: Exception) {
            onResult(false, e.localizedMessage)
        }
    }

    fun signUpWithEmail(email: String, pass: String, onResult: (Boolean, String?) -> Unit) {
        val authInstance = auth
        if (authInstance == null) {
            onResult(false, "Firebase Auth chưa sẵn sàng")
            return
        }
        try {
            authInstance.createUserWithEmailAndPassword(email, pass)
                .addOnSuccessListener { onResult(true, null) }
                .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
        } catch (e: Exception) {
            onResult(false, e.localizedMessage)
        }
    }

    fun signOut(context: Context? = null, scope: CoroutineScope? = null) {
        try {
            auth?.signOut()
        } catch (_: Exception) {
        }

        if (context != null) {
            try {
                @Suppress("DEPRECATION")
                val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestEmail()
                    .build()
                @Suppress("DEPRECATION")
                GoogleSignIn.getClient(context, gso).signOut()
            } catch (_: Exception) {
            }

            scope?.launch {
                try {
                    CredentialManager.create(context)
                        .clearCredentialState(ClearCredentialStateRequest())
                } catch (_: Exception) {
                }
            }
        }
    }
}
