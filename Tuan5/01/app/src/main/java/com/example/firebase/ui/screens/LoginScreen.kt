package com.example.firebase.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.firebase.auth.AuthManager
import com.example.firebase.auth.GoogleAuthHelper
import com.example.firebase.ui.components.GoogleLogoIcon
import com.example.firebase.ui.components.UthTodoLogo
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    authManager: AuthManager,
    onLoginSuccess: () -> Unit,
    onBackClicked: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var isLoading by remember { mutableStateOf(false) }
    var showEmailDialog by remember { mutableStateOf(false) }
    var showNoAccountDialog by remember { mutableStateOf(false) }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var isSignUpMode by remember { mutableStateOf(false) }

    fun handleSuccess(message: String) {
        isLoading = false
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        scope.launch {
            snackbarHostState.showSnackbar(message)
        }
        onLoginSuccess()
    }

    fun handleError(errorMsg: String) {
        isLoading = false
        if (errorMsg.contains("Không tìm thấy tài khoản Google")) {
            showNoAccountDialog = true
        } else {
            Toast.makeText(context, "Lỗi: $errorMsg", Toast.LENGTH_LONG).show()
            scope.launch {
                snackbarHostState.showSnackbar("Đăng nhập thất bại: $errorMsg")
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.White
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.Start
            ) {
                // Back Button
                IconButton(
                    onClick = onBackClicked,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFF1E293B),
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))

                // App Logo
                UthTodoLogo()

                Spacer(modifier = Modifier.height(28.dp))

                // Title
                Text(
                    text = "Chào mừng đến với\nUTH Todo",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    lineHeight = 36.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Subtitle
                Text(
                    text = "Đăng nhập để lưu công việc và đồng bộ\ntrên mọi thiết bị của bạn.",
                    fontSize = 15.sp,
                    color = Color(0xFF64748B),
                    lineHeight = 22.sp
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Feature items
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Tự động sao lưu, không lo mất dữ liệu",
                        fontSize = 15.sp,
                        color = Color(0xFF334155),
                        fontWeight = FontWeight.Normal
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Smartphone,
                        contentDescription = null,
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Dùng trên iPhone, iPad và Mac",
                        fontSize = 15.sp,
                        color = Color(0xFF334155),
                        fontWeight = FontWeight.Normal
                    )
                }

                Spacer(modifier = Modifier.height(44.dp))

                // Google Sign In Button
                OutlinedButton(
                    onClick = {
                        isLoading = true
                        GoogleAuthHelper.launchGoogleSignIn(
                            context = context,
                            scope = scope,
                            onSuccess = { idToken ->
                                authManager.signInWithGoogleIdToken(
                                    idToken = idToken,
                                    onSuccess = { msg -> handleSuccess(msg) },
                                    onError = { err -> handleError(err) }
                                )
                            },
                            onError = { err ->
                                // If Google sign in encounters missing client ID or cancelled, fallback to demo/email option
                                handleError(err)
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(27.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFF1E293B)
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        GoogleLogoIcon(modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Tiếp tục với Google",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Divider "hoặc"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = Color(0xFFE2E8F0)
                    )
                    Text(
                        text = "hoặc",
                        color = Color(0xFF94A3B8),
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = Color(0xFFE2E8F0)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Anonymous Sign In / Guest Mode
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Dùng thử không cần tài khoản",
                        color = Color(0xFF2563EB),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable {
                                isLoading = true
                                authManager.signInAnonymously(
                                    onSuccess = { msg -> handleSuccess(msg) },
                                    onError = { err -> handleError(err) }
                                )
                            }
                            .padding(vertical = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Email / Password Option Button
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(onClick = { showEmailDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = Color(0xFF64748B),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Đăng nhập bằng Email / Mật khẩu",
                            color = Color(0xFF64748B),
                            fontSize = 14.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Footer terms
                val annotatedString = buildAnnotatedString {
                    append("Khi tiếp tục, bạn đồng ý với ")
                    withStyle(
                        style = SpanStyle(
                            color = Color(0xFF475569),
                            textDecoration = TextDecoration.Underline,
                            fontWeight = FontWeight.Medium
                        )
                    ) {
                        append("Điều khoản sử dụng")
                    }
                    append(" và ")
                    withStyle(
                        style = SpanStyle(
                            color = Color(0xFF475569),
                            textDecoration = TextDecoration.Underline,
                            fontWeight = FontWeight.Medium
                        )
                    ) {
                        append("Chính sách quyền riêng tư")
                    }
                    append(" của UTH Todo.")
                }

                Text(
                    text = annotatedString,
                    fontSize = 13.sp,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Loading overlay
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFF2563EB))
                }
            }
        }
    }

    // Dialog for Email/Password Sign-In
    if (showEmailDialog) {
        AlertDialog(
            onDismissRequest = { showEmailDialog = false },
            title = {
                Text(
                    text = if (isSignUpMode) "Đăng ký tài khoản" else "Đăng nhập Email",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text("Mật khẩu") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = { isSignUpMode = !isSignUpMode },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(
                            text = if (isSignUpMode) "Đã có tài khoản? Đăng nhập" else "Chưa có tài khoản? Đăng ký",
                            fontSize = 13.sp,
                            color = Color(0xFF2563EB)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (emailInput.isBlank() || passwordInput.isBlank()) {
                            Toast.makeText(context, "Vui lòng nhập đầy đủ Email và Mật khẩu", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        showEmailDialog = false
                        isLoading = true
                        if (isSignUpMode) {
                            authManager.signUpWithEmail(
                                email = emailInput.trim(),
                                pass = passwordInput.trim(),
                                onSuccess = { msg -> handleSuccess(msg) },
                                onError = { err -> handleError(err) }
                            )
                        } else {
                            authManager.signInWithEmail(
                                email = emailInput.trim(),
                                pass = passwordInput.trim(),
                                onSuccess = { msg -> handleSuccess(msg) },
                                onError = { err -> handleError(err) }
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Text(if (isSignUpMode) "Tạo tài khoản" else "Đăng nhập")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmailDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }

    // Dialog when no Google Account is present on device
    if (showNoAccountDialog) {
        AlertDialog(
            onDismissRequest = { showNoAccountDialog = false },
            title = {
                Text(
                    text = "Chưa có tài khoản Google",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Thiết bị/Máy ảo của bạn chưa đăng nhập tài khoản Google nào.\n\nBạn có thể thêm tài khoản Google trong Cài đặt thiết bị, hoặc dùng phương thức Đăng nhập bằng Email / Mật khẩu hoặc Dùng thử không cần tài khoản."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNoAccountDialog = false
                        GoogleAuthHelper.openAddAccountSettings(context)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Text("Mở Cài đặt")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoAccountDialog = false }) {
                    Text("Đóng")
                }
            }
        )
    }
}
