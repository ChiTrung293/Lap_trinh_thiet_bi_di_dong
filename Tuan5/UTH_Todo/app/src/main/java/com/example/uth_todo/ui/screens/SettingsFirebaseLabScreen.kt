package com.example.uth_todo.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.uth_todo.ui.components.GoogleSignInButton
import com.example.uth_todo.ui.components.GuestNameDialog
import com.example.uth_todo.ui.components.rememberGoogleSignInTrigger
import com.example.uth_todo.ui.theme.AvatarBg
import com.example.uth_todo.ui.theme.AvatarText
import com.example.uth_todo.ui.viewmodel.MainViewModel

@Composable
fun SettingsFirebaseLabScreen(
    viewModel: MainViewModel,
    onSignOut: () -> Unit,
    onOpenAuthScreen: () -> Unit = {},
    onSyncApiToFirebase: () -> Unit = {}
) {
    val userState by viewModel.userUiState.collectAsState()
    val primaryColor by viewModel.primaryThemeColor.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val context = LocalContext.current

    var isGoogleLoading by remember { mutableStateOf(false) }
    var googleErrorMessage by remember { mutableStateOf<String?>(null) }
    var showAddGoogleAccountAction by remember { mutableStateOf(false) }
    var showEditGuestNameDialog by remember { mutableStateOf(false) }

    val triggerGoogleSignIn = rememberGoogleSignInTrigger(
        viewModel = viewModel,
        onLoadingChange = { isGoogleLoading = it },
        onSuccess = {
            googleErrorMessage = null
            showAddGoogleAccountAction = false
        },
        onError = { msg, needsAddAccount ->
            googleErrorMessage = msg
            showAddGoogleAccountAction = needsAddAccount
        }
    )

    val backgroundColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outline

    val avatarLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.uploadAvatar(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Cài Đặt & Firebase Lab",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = onSurfaceColor
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Card Thông tin Người Dùng & Ảnh đại diện (đồng bộ trực tiếp với HomeHeader)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = surfaceColor)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(AvatarBg)
                            .clickable { avatarLauncher.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        if (!userState.photoUrl.isNullOrEmpty()) {
                            AsyncImage(
                                model = userState.photoUrl,
                                contentDescription = "Avatar",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Text(
                                text = userState.initials,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = AvatarText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = userState.displayName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = onSurfaceColor
                            )
                            if (userState.isAnonymous && !userState.isGoogleSignedIn) {
                                IconButton(
                                    onClick = { showEditGuestNameDialog = true },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Đổi tên tạm thời",
                                        tint = primaryColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        when {
                            userState.isGoogleSignedIn -> {
                                Surface(
                                    color = Color(0xFF16A34A).copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Đã liên kết Google",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF16A34A),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                if (!userState.email.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = userState.email!!,
                                        fontSize = 12.sp,
                                        color = mutedColor
                                    )
                                }
                            }
                            userState.isAnonymous -> {
                                Text(
                                    text = "Chế độ Khách (Guest)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = mutedColor
                                )
                                Text(
                                    text = "Đăng nhập Google để đồng bộ hồ sơ",
                                    fontSize = 11.sp,
                                    color = mutedColor
                                )
                            }
                            else -> {
                                Text(
                                    text = userState.email ?: "UID: ${userState.user?.uid ?: "UTH"}",
                                    fontSize = 12.sp,
                                    color = mutedColor
                                )
                            }
                        }
                    }
                }

                if (!userState.isGoogleSignedIn) {
                    Spacer(modifier = Modifier.height(14.dp))

                    GoogleSignInButton(
                        text = "Đăng nhập bằng tài khoản Google",
                        isLoading = isGoogleLoading,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            googleErrorMessage = null
                            showAddGoogleAccountAction = false
                            triggerGoogleSignIn()
                        }
                    )

                    if (googleErrorMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = googleErrorMessage!!,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                if (showAddGoogleAccountAction) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = { viewModel.authManager.openAddGoogleAccountSettings(context) },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "Thêm tài khoản Google trên thiết bị",
                                            fontSize = 12.sp,
                                            color = primaryColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { avatarLauncher.launch("image/*") },
                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                    ) {
                        Text("Đổi Ảnh Đại Diện")
                    }

                    if (userState.isAnonymous && !userState.isGoogleSignedIn) {
                        OutlinedButton(onClick = onOpenAuthScreen) {
                            Text("Tài khoản khác", color = primaryColor)
                        }
                    } else {
                        OutlinedButton(onClick = {
                            viewModel.signOut(context)
                            onSignOut()
                        }) {
                            Text("Đăng Xuất", color = Color.Red)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Card Giao diện Tối (Dark Mode) & Màu Chủ Đạo Động (không hiện snackbar làm phiền)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = surfaceColor)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.DarkMode,
                            contentDescription = "Giao diện Tối",
                            tint = primaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Giao diện Tối (Dark Mode)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = onSurfaceColor
                            )
                            Text(
                                text = if (isDarkTheme) "Đang bật chế độ nền tối" else "Đang dùng chế độ nền sáng",
                                fontSize = 12.sp,
                                color = mutedColor
                            )
                        }
                    }

                    Switch(
                        checked = isDarkTheme,
                        onCheckedChange = { viewModel.setDarkTheme(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = primaryColor
                        )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = outlineColor.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Màu Chủ Đạo Động (Remote Config Theme)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = onSurfaceColor
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val themeColors = listOf(
                        "#2563EB" to Color(0xFF2563EB),
                        "#059669" to Color(0xFF059669),
                        "#7C3AED" to Color(0xFF7C3AED),
                        "#EA580C" to Color(0xFFEA580C),
                        "#E11D48" to Color(0xFFE11D48)
                    )
                    themeColors.forEach { (hex, swatch) ->
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(
                                    width = if (primaryColor == swatch) 3.dp else 0.dp,
                                    color = if (primaryColor == swatch) onSurfaceColor else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { viewModel.setPrimaryThemeColorHex(hex) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Card Trạng Thái Kết Nối REST API & Firebase Suite
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = surfaceColor)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Trạng Thái REST API & Firebase Suite (100%)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = onSurfaceColor
                )
                Spacer(modifier = Modifier.height(10.dp))

                val services = listOf(
                    "0. REST API (GET, POST, PUT, PATCH, DELETE - share.tryapps.store)",
                    "1. Firebase Analytics (Tracking User & Events)",
                    "2. Firebase Authentication (Google, Email, Guest)",
                    "3. Realtime DB & Firestore (Đồng bộ song song & Offline)",
                    "4. Firebase Cloud Messaging (FCM Token & Dynamic Push)",
                    "5. Firebase Remote Config (Dynamic Quote & Theme Color)",
                    "6. Firebase Crashlytics (Fatal & Non-Fatal Reporting)",
                    "7. Firebase In-App Messaging (Completion Trigger Event)",
                    "8. App Indexing & Deep Links (Mở trực tiếp Task)"
                )

                services.forEach { service ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "Active",
                            tint = Color(0xFF16A34A),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = service, fontSize = 13.sp, color = onSurfaceColor)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Card Kiểm Tra Firebase Lab Buttons
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = surfaceColor)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Công Cụ Kiểm Thử (Testing Tools)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = onSurfaceColor
                )
                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = { viewModel.fetchRemoteConfig(notifyUser = true) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                ) {
                    Text("Fetch Firebase Remote Config Mới")
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onSyncApiToFirebase,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Đồng bộ công việc REST API lên Firebase")
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { viewModel.testCrashlyticsNonFatal() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Test Crashlytics (Non-Fatal Exception)")
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { viewModel.testCrashlyticsFatal() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red)
                ) {
                    Text("Test Crashlytics (Fatal Crash - Buộc dừng ứng dụng)", color = Color.Red)
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Tải App UTH SmartTasks")
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Tải ngay UTH SmartTasks tại: https://uth-smarttasks.web.app/task/download"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Chia sẻ App UTH qua"))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Chia Sẻ Link Tải App UTH SmartTasks")
                }
            }
        }

        Spacer(modifier = Modifier.height(80.dp))
    }

    if (showEditGuestNameDialog) {
        GuestNameDialog(
            initialName = if (userState.hasGuestName) userState.displayName else "",
            title = "Đổi tên tạm thời",
            subtitle = "Nhập tên gọi tạm thời hiển thị trong chế độ Khách",
            confirmButtonText = "Lưu tên",
            onDismiss = { showEditGuestNameDialog = false },
            onConfirm = { newName ->
                if (viewModel.updateGuestDisplayName(newName)) {
                    showEditGuestNameDialog = false
                }
            }
        )
    }
}
