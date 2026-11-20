@file:Suppress("DEPRECATION")

package com.example.uth_todo

import com.example.uth_todo.data.firebase.FirebaseAuthManager
import com.example.uth_todo.data.firebase.GoogleSignInOutcome
import com.example.uth_todo.ui.viewmodel.UserUiState
import com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes
import com.google.android.gms.common.api.CommonStatusCodes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleAuthLogicTest {

    @Test
    fun normalizeGuestName_trimsCollapsesSpacesLimitsLengthAndRejectsBlank() {
        assertEquals("Chí Trung", FirebaseAuthManager.normalizeGuestName("  Chí   Trung  "))
        assertEquals("An", FirebaseAuthManager.normalizeGuestName("An"))
        assertNull(FirebaseAuthManager.normalizeGuestName(null))
        assertNull(FirebaseAuthManager.normalizeGuestName(""))
        assertNull(FirebaseAuthManager.normalizeGuestName("     "))
        val overLong = "A".repeat(60)
        assertEquals(FirebaseAuthManager.MAX_GUEST_NAME_LENGTH, FirebaseAuthManager.normalizeGuestName(overLong)?.length)
    }

    @Test
    fun computeInitials_handlesVietnameseNamesEmailsAndNeutralGuestFallback() {
        assertEquals("TT", FirebaseAuthManager.computeInitials("Trần Chí Trung", null))
        assertEquals("CT", FirebaseAuthManager.computeInitials("Chí   Trung", null))
        assertEquals("TR", FirebaseAuthManager.computeInitials("Trung", null))
        assertEquals("SV", FirebaseAuthManager.computeInitials("", "sv.uth@gmail.com"))
        assertEquals("K", FirebaseAuthManager.computeInitials(null, "   "))
        assertEquals("K", FirebaseAuthManager.computeInitials(null, null))
    }

    @Test
    fun computeDisplayName_prefersDisplayNameThenEmailPrefixThenNeutralGuest() {
        assertEquals("Trần Chí Trung", FirebaseAuthManager.computeDisplayName("  Trần Chí Trung  ", "trung@gmail.com"))
        assertEquals("trung.uth", FirebaseAuthManager.computeDisplayName("", "trung.uth@gmail.com"))
        assertEquals("Khách", FirebaseAuthManager.computeDisplayName(null, null))
        assertEquals("Khách", FirebaseAuthManager.computeDisplayName("   ", "@gmail.com"))
    }

    @Test
    fun mapGoogleApiErrorCode_mapsCancellationNetworkDeveloperErrorAndSignInFailed() {
        assertEquals(
            GoogleSignInOutcome.Cancelled,
            FirebaseAuthManager.mapGoogleApiErrorCode(GoogleSignInStatusCodes.SIGN_IN_CANCELLED, null)
        )
        assertEquals(
            GoogleSignInOutcome.Cancelled,
            FirebaseAuthManager.mapGoogleApiErrorCode(CommonStatusCodes.CANCELED, null)
        )

        val networkErr = FirebaseAuthManager.mapGoogleApiErrorCode(CommonStatusCodes.NETWORK_ERROR, null)
        assertTrue(networkErr is GoogleSignInOutcome.Error)
        assertTrue((networkErr as GoogleSignInOutcome.Error).message.contains("kết nối mạng"))
        assertFalse(networkErr.needsAddGoogleAccount)

        val devErr = FirebaseAuthManager.mapGoogleApiErrorCode(CommonStatusCodes.DEVELOPER_ERROR, null)
        assertTrue(devErr is GoogleSignInOutcome.Error)
        assertTrue((devErr as GoogleSignInOutcome.Error).message.contains("SHA-1"))

        val signInFailed = FirebaseAuthManager.mapGoogleApiErrorCode(GoogleSignInStatusCodes.SIGN_IN_FAILED, null)
        assertTrue(signInFailed is GoogleSignInOutcome.Error)
        assertTrue((signInFailed as GoogleSignInOutcome.Error).needsAddGoogleAccount)

        val unknown = FirebaseAuthManager.mapGoogleApiErrorCode(9999, "Custom failure")
        assertEquals(GoogleSignInOutcome.Error("Custom failure"), unknown)
    }

    @Test
    fun userUiState_defaultsAndGoogleProviderFieldsWorkCorrectly() {
        val guestDefault = UserUiState()
        assertEquals("Khách", guestDefault.displayName)
        assertEquals("K", guestDefault.initials)
        assertNull(guestDefault.email)
        assertNull(guestDefault.photoUrl)
        assertFalse(guestDefault.isLoggedIn)
        assertTrue(guestDefault.isAnonymous)
        assertFalse(guestDefault.isGoogleSignedIn)
        assertFalse(guestDefault.hasGuestName)

        val googleState = UserUiState(
            displayName = "Chí Trung",
            email = "chitrung@gmail.com",
            initials = "CT",
            photoUrl = "https://lh3.googleusercontent.com/a/avatar",
            isLoggedIn = true,
            isAnonymous = false,
            isGoogleSignedIn = true,
            hasGuestName = true
        )
        assertEquals("chitrung@gmail.com", googleState.email)
        assertEquals("https://lh3.googleusercontent.com/a/avatar", googleState.photoUrl)
        assertTrue(googleState.isLoggedIn)
        assertFalse(googleState.isAnonymous)
        assertTrue(googleState.isGoogleSignedIn)
        assertTrue(googleState.hasGuestName)
    }
}
