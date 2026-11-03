package com.example.firebase

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.firebase.auth.AuthManager
import com.example.firebase.auth.GoogleAuthHelper
import com.example.firebase.ui.screens.HomeScreen
import com.example.firebase.ui.screens.LoginScreen
import com.example.firebase.ui.screens.ProfileScreen
import com.example.firebase.ui.theme.FireBaseTheme

enum class Screen {
    LOGIN,
    HOME,
    PROFILE
}

class MainActivity : ComponentActivity() {

    private lateinit var authManager: AuthManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        authManager = AuthManager.getInstance(applicationContext)

        setContent {
            FireBaseTheme {
                MainAppNavHost(authManager = authManager)
            }
        }
    }
}

@Composable
fun MainAppNavHost(authManager: AuthManager) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val currentUser by authManager.currentUser.collectAsState()
    var currentScreen by remember { mutableStateOf(if (currentUser != null) Screen.HOME else Screen.LOGIN) }

    // If user signs out or logs in, keep screen in sync
    if (currentUser == null && currentScreen != Screen.LOGIN) {
        currentScreen = Screen.LOGIN
    }

    fun handleLogout() {
        authManager.signOut()
        GoogleAuthHelper.clearSession(context, scope)
        currentScreen = Screen.LOGIN
    }

    when (currentScreen) {
        Screen.LOGIN -> {
            LoginScreen(
                authManager = authManager,
                onLoginSuccess = {
                    currentScreen = Screen.HOME
                },
                onBackClicked = {
                    // Optional back press action on login
                }
            )
        }
        Screen.HOME -> {
            HomeScreen(
                userProfile = currentUser,
                onNavigateToProfile = {
                    currentScreen = Screen.PROFILE
                },
                onLogout = {
                    handleLogout()
                }
            )
        }
        Screen.PROFILE -> {
            ProfileScreen(
                userProfile = currentUser,
                onBackToHome = {
                    currentScreen = Screen.HOME
                },
                onLogout = {
                    handleLogout()
                }
            )
        }
    }
}
