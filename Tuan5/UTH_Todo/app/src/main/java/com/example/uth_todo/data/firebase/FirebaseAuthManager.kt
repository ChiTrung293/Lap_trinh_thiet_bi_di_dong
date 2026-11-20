package com.example.uth_todo.data.firebase

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

class FirebaseAuthManager {

    private val auth: FirebaseAuth? get() = try { FirebaseAuth.getInstance() } catch (e: Exception) { null }

    val currentUser: FirebaseUser?
        get() = try { auth?.currentUser } catch (e: Exception) { null }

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
        } catch (e: Exception) {
            trySend(null)
        }
        awaitClose {
            try { authInstance.removeAuthStateListener(listener) } catch (_: Exception) {}
        }
    }

    fun getCurrentUserInitials(): String {
        val user = currentUser ?: return "MA"
        val name = user.displayName
        if (!name.isNullOrEmpty()) {
            val parts = name.trim().split(" ")
            return if (parts.size >= 2) {
                "${parts.first().take(1)}${parts.last().take(1)}".uppercase()
            } else {
                name.take(2).uppercase()
            }
        }
        val email = user.email
        if (!email.isNullOrEmpty()) {
            return email.take(2).uppercase()
        }
        return "MA"
    }

    fun getCurrentDisplayName(): String {
        val name = currentUser?.displayName
        if (!name.isNullOrEmpty()) return name
        val email = currentUser?.email
        if (!email.isNullOrEmpty()) return email.substringBefore("@")
        return "Minh Anh"
    }

    fun signInWithGoogle(
        context: Context,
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
                    auth?.signInWithCredential(authCredential)
                        ?.addOnSuccessListener { onResult(true, null) }
                        ?.addOnFailureListener { e -> onResult(false, e.localizedMessage) }
                } else {
                    onResult(false, "Không thể xác thực danh tính Google")
                }
            } catch (e: Exception) {
                onResult(false, e.localizedMessage)
            }
        }
    }

    fun signInAnonymously(onResult: (Boolean, String?) -> Unit) {
        try {
            auth?.signInAnonymously()
                ?.addOnSuccessListener {
                    onResult(true, null)
                }
                ?.addOnFailureListener { e ->
                    onResult(false, e.localizedMessage)
                }
        } catch (e: Exception) {
            onResult(false, e.localizedMessage)
        }
    }

    fun signInWithEmail(email: String, pass: String, onResult: (Boolean, String?) -> Unit) {
        try {
            auth?.signInWithEmailAndPassword(email, pass)
                ?.addOnSuccessListener { onResult(true, null) }
                ?.addOnFailureListener { e -> onResult(false, e.localizedMessage) }
        } catch (e: Exception) {
            onResult(false, e.localizedMessage)
        }
    }

    fun signUpWithEmail(email: String, pass: String, onResult: (Boolean, String?) -> Unit) {
        try {
            auth?.createUserWithEmailAndPassword(email, pass)
                ?.addOnSuccessListener { onResult(true, null) }
                ?.addOnFailureListener { e -> onResult(false, e.localizedMessage) }
        } catch (e: Exception) {
            onResult(false, e.localizedMessage)
        }
    }

    fun signOut() {
        try {
            auth?.signOut()
        } catch (_: Exception) {}
    }
}
