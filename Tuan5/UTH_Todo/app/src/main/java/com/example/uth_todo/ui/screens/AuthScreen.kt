package com.example.uth_todo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.uth_todo.ui.theme.*
import com.example.uth_todo.ui.viewmodel.MainViewModel

@Composable
fun AuthScreen(
    viewModel: MainViewModel,
    onAuthSuccess: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundGray)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "UTH SmartTasks",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PrimaryBlue
                )

                Text(
                    text = if (isSignUp) "Tạo tài khoản sinh viên UTH" else "Đăng nhập ứng dụng UTH Auth",
                    fontSize = 14.sp,
                    color = TextMuted
                )

                Spacer(modifier = Modifier.height(24.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email sinh viên / cá nhân") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Mật khẩu") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage!!,
                        color = Color.Red,
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        if (email.isNotBlank() && password.isNotBlank()) {
                            errorMessage = null
                            if (isSignUp) {
                                viewModel.authManager.signUpWithEmail(email, password) { success, error ->
                                    if (success) {
                                        viewModel.analyticsLogger?.logSignUp("email")
                                        onAuthSuccess()
                                    } else {
                                        errorMessage = error
                                    }
                                }
                            } else {
                                viewModel.authManager.signInWithEmail(email, password) { success, error ->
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                ) {
                    Text(
                        text = if (isSignUp) "Đăng Ký" else "Đăng Nhập",
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Google Sign-In Button
                OutlinedButton(
                    onClick = {
                        errorMessage = null
                        viewModel.authManager.signInWithGoogle(context, coroutineScope) { success, err ->
                            if (success) {
                                viewModel.analyticsLogger?.logLogin("google")
                                onAuthSuccess()
                            } else {
                                errorMessage = err ?: "Không thể đăng nhập bằng tài khoản Google"
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Đăng nhập bằng tài khoản Google", fontWeight = FontWeight.Bold, color = TextPrimary)
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Guest / Anonymous Sign-In Button
                OutlinedButton(
                    onClick = {
                        errorMessage = null
                        viewModel.signInAnonymously { success, error ->
                            if (success) onAuthSuccess() else errorMessage = error ?: "Không thể đăng nhập Khách"
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Đăng nhập Khách (Guest / Anonymous)", color = TextPrimary)
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Fast Demo Sign-In
                TextButton(
                    onClick = {
                        email = "sinhvien@uth.edu.vn"
                        password = "12345678"
                        viewModel.authManager.signUpWithEmail(email, password) { success, _ ->
                            if (success) {
                                viewModel.analyticsLogger?.logSignUp("demo_email")
                                onAuthSuccess()
                            } else {
                                viewModel.authManager.signInWithEmail(email, password) { ok, err ->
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
                    Text("Đăng nhập Demo Sinh Viên UTH", color = PrimaryBlue, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(
                    onClick = { isSignUp = !isSignUp }
                ) {
                    Text(
                        text = if (isSignUp) "Đã có tài khoản? Đăng nhập ngay" else "Chưa có tài khoản? Đăng ký ngay",
                        color = PrimaryBlue
                    )
                }
            }
        }
    }
}
