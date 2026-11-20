package com.example.uth_todo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.uth_todo.ui.components.GoogleSignInButton
import com.example.uth_todo.ui.components.GuestNameDialog
import com.example.uth_todo.ui.components.rememberGoogleSignInTrigger
import com.example.uth_todo.ui.viewmodel.MainViewModel

@Composable
fun AuthScreen(
    viewModel: MainViewModel,
    canDismiss: Boolean = false,
    onDismiss: () -> Unit = {},
    onAuthSuccess: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(false) }
    var isEmailLoading by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var isGuestLoading by remember { mutableStateOf(false) }
    var showGuestNameDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showAddAccountAction by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val backgroundColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outline

    val triggerGoogleSignIn = rememberGoogleSignInTrigger(
        viewModel = viewModel,
        onLoadingChange = { isGoogleLoading = it },
        onSuccess = {
            errorMessage = null
            showAddAccountAction = false
            onAuthSuccess()
        },
        onError = { msg, needsAddAccount ->
            errorMessage = msg
            showAddAccountAction = needsAddAccount
        }
    )

    val isBusy = isEmailLoading || isGoogleLoading || isGuestLoading

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = surfaceColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (canDismiss) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        TextButton(
                            onClick = onDismiss,
                            enabled = !isBusy,
                            modifier = Modifier.align(Alignment.CenterStart),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Quay lại",
                                tint = primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Quay lại", color = primaryColor, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Text(
                    text = "UTH SmartTasks",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = primaryColor
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (isSignUp) "Tạo tài khoản sinh viên UTH" else "Đăng nhập & đồng bộ tài khoản",
                    fontSize = 14.sp,
                    color = mutedColor
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Nút Google Sign-In nổi bật chuẩn thương hiệu
                GoogleSignInButton(
                    text = "Tiếp tục với tài khoản Google",
                    isLoading = isGoogleLoading,
                    enabled = !isEmailLoading,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        errorMessage = null
                        showAddAccountAction = false
                        triggerGoogleSignIn()
                    }
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = outlineColor)
                    Text(
                        text = "  hoặc dùng Email  ",
                        fontSize = 12.sp,
                        color = mutedColor
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = outlineColor)
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email sinh viên / cá nhân") },
                    singleLine = true,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Mật khẩu") },
                    singleLine = true,
                    enabled = !isBusy,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = errorMessage!!,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontSize = 12.sp
                            )
                            if (showAddAccountAction) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { viewModel.authManager.openAddGoogleAccountSettings(context) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "Mở Cài đặt thêm tài khoản Google",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = primaryColor
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        if (email.isNotBlank() && password.isNotBlank()) {
                            errorMessage = null
                            showAddAccountAction = false
                            isEmailLoading = true
                            if (isSignUp) {
                                viewModel.authManager.signUpWithEmail(email.trim(), password) { success, error ->
                                    isEmailLoading = false
                                    if (success) {
                                        viewModel.analyticsLogger?.logSignUp("email")
                                        onAuthSuccess()
                                    } else {
                                        errorMessage = error
                                    }
                                }
                            } else {
                                viewModel.authManager.signInWithEmail(email.trim(), password) { success, error ->
                                    isEmailLoading = false
                                    if (success) {
                                        viewModel.analyticsLogger?.logLogin("email")
                                        onAuthSuccess()
                                    } else {
                                        errorMessage = error
                                    }
                                }
                            }
                        } else {
                            errorMessage = "Vui lòng nhập đầy đủ email và mật khẩu"
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                ) {
                    if (isEmailLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(
                            text = if (isSignUp) "Đăng Ký" else "Đăng Nhập",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        errorMessage = null
                        showAddAccountAction = false
                        showGuestNameDialog = true
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Tiếp tục chế độ Khách (Guest)", color = onSurfaceColor)
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(
                    enabled = !isBusy,
                    onClick = {
                        val demoEmail = "sinhvien@uth.edu.vn"
                        val demoPass = "12345678"
                        email = demoEmail
                        password = demoPass
                        errorMessage = null
                        showAddAccountAction = false
                        isEmailLoading = true
                        viewModel.authManager.signUpWithEmail(demoEmail, demoPass) { success, _ ->
                            if (success) {
                                isEmailLoading = false
                                viewModel.analyticsLogger?.logSignUp("demo_email")
                                onAuthSuccess()
                            } else {
                                viewModel.authManager.signInWithEmail(demoEmail, demoPass) { ok, err ->
                                    isEmailLoading = false
                                    if (ok) {
                                        viewModel.analyticsLogger?.logLogin("demo_email")
                                        onAuthSuccess()
                                    } else {
                                        errorMessage = err
                                    }
                                }
                            }
                        }
                    }
                ) {
                    Text(
                        "Đăng nhập Demo Sinh Viên UTH",
                        color = primaryColor,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                TextButton(
                    enabled = !isBusy,
                    onClick = {
                        isSignUp = !isSignUp
                        errorMessage = null
                        showAddAccountAction = false
                    }
                ) {
                    Text(
                        text = if (isSignUp) "Đã có tài khoản? Đăng nhập ngay" else "Chưa có tài khoản? Đăng ký ngay",
                        color = primaryColor
                    )
                }
            }
        }

        if (showGuestNameDialog) {
            GuestNameDialog(
                initialName = "",
                isLoading = isGuestLoading,
                onDismiss = {
                    if (!isGuestLoading) showGuestNameDialog = false
                },
                onConfirm = { guestName ->
                    isGuestLoading = true
                    viewModel.signInAsGuest(guestName) { success, error ->
                        isGuestLoading = false
                        showGuestNameDialog = false
                        if (success) {
                            onAuthSuccess()
                        } else {
                            errorMessage = error ?: "Không thể đăng nhập Khách"
                        }
                    }
                }
            )
        }
    }
}
