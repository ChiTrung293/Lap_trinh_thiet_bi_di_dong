package com.example.uth_todo.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.uth_todo.data.model.NotificationItem
import com.example.uth_todo.data.model.NotificationType
import com.example.uth_todo.ui.theme.UTH_TodoTheme
import com.example.uth_todo.ui.viewmodel.NotificationViewModel

/**
 * Màn hình Thông báo theo mô hình MVVM (Thực hành 1 - Slide 51):
 * - Hiển thị danh sách thông báo từ NotificationViewModel ("Sắp đến hạn", "Đã quá hạn", "Làm tốt lắm!", "Nhắc việc").
 * - Tự động đếm ngược 10 giây trong ViewModel rồi làm rỗng danh sách để chuyển sang NotificationEmptyView.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    notificationViewModel: NotificationViewModel = viewModel(),
    onAddTaskClick: () -> Unit = {},
    onReminderSettingsClick: () -> Unit = {}
) {
    val notifications by notificationViewModel.notifications.collectAsState()
    val hasUnread by notificationViewModel.hasUnread.collectAsState()
    val isRefreshing by notificationViewModel.isRefreshing.collectAsState()
    val pullToRefreshState = rememberPullToRefreshState()

    // Kích hoạt đếm ngược 10 giây ngay khi mở màn hình Thông báo
    LaunchedEffect(Unit) {
        notificationViewModel.startAutoClearCountdown()
    }

    val backgroundColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onBackgroundColor = MaterialTheme.colorScheme.onBackground
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outline

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(top = 12.dp)
    ) {
        // Header: Trái "Thông báo", Phải "Đánh dấu đã đọc" (ẩn khi danh sách rỗng như Slide 51)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Thông báo",
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = onBackgroundColor
            )

            if (notifications.isNotEmpty()) {
                Text(
                    text = "Đánh dấu đã đọc",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hasUnread) primaryColor else mutedColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = hasUnread) {
                            notificationViewModel.markAllAsRead()
                        }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { notificationViewModel.reloadSampleNotifications() },
            state = pullToRefreshState,
            modifier = Modifier.fillMaxSize()
        ) {
            Crossfade(
                targetState = notifications.isEmpty(),
                label = "notification_empty_crossfade",
                modifier = Modifier.fillMaxSize()
            ) { isEmpty ->
                if (isEmpty) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 28.dp)
                            .padding(bottom = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        NotificationEmptyView(
                            onAddTaskClick = onAddTaskClick,
                            onReminderSettingsClick = onReminderSettingsClick
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 16.dp,
                            bottom = 96.dp
                        )
                    ) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = surfaceColor),
                                border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.45f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    notifications.forEachIndexed { index, item ->
                                        NotificationRow(
                                            item = item,
                                            onClick = { notificationViewModel.markAsRead(item.id) }
                                        )
                                        if (index < notifications.lastIndex) {
                                            HorizontalDivider(
                                                color = outlineColor.copy(alpha = 0.45f),
                                                thickness = 0.8.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(
    item: NotificationItem,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    val rowBackground = if (!item.isRead) {
        primaryColor.copy(alpha = if (isDark) 0.14f else 0.055f)
    } else {
        surfaceColor
    }

    val (icon, badgeBg, iconTint) = rememberNotificationVisuals(item.resolveType(), isDark)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = item.title,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = onSurfaceColor,
                    modifier = Modifier.weight(1f)
                )

                if (item.timeLabel.isNotBlank()) {
                    Text(
                        text = item.timeLabel,
                        fontSize = 12.sp,
                        color = mutedColor
                    )
                }

                if (!item.isRead) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(primaryColor)
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = item.body,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = mutedColor
            )
        }
    }
}

private data class NotificationVisualSpec(
    val icon: ImageVector,
    val badgeBg: Color,
    val iconTint: Color
)

@Composable
private fun rememberNotificationVisuals(
    type: NotificationType,
    isDark: Boolean
): NotificationVisualSpec {
    return when (type) {
        NotificationType.UPCOMING,
        NotificationType.REMINDER -> NotificationVisualSpec(
            icon = Icons.Outlined.Alarm,
            badgeBg = if (isDark) Color(0xFF1E3A8A).copy(alpha = 0.45f) else Color(0xFFE8F0FE),
            iconTint = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
        )

        NotificationType.OVERDUE -> NotificationVisualSpec(
            icon = Icons.Outlined.WarningAmber,
            badgeBg = if (isDark) Color(0xFF7F1D1D).copy(alpha = 0.45f) else Color(0xFFFEECEB),
            iconTint = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
        )

        NotificationType.SUCCESS -> NotificationVisualSpec(
            icon = Icons.Default.Check,
            badgeBg = if (isDark) Color(0xFF14532D).copy(alpha = 0.45f) else Color(0xFFE6F7ED),
            iconTint = if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
        )
    }
}

/**
 * Giao diện emptyView hiển thị khi danh sách thông báo rỗng (sau 10 giây), bám sát 100% Slide 51.
 */
@Composable
fun NotificationEmptyView(
    onAddTaskClick: () -> Unit = {},
    onReminderSettingsClick: () -> Unit = {}
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val backgroundColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onBackgroundColor = MaterialTheme.colorScheme.onBackground
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(116.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(primaryColor.copy(alpha = if (isDark) 0.16f else 0.08f))
            )

            Surface(
                modifier = Modifier.size(80.dp),
                shape = CircleShape,
                color = surfaceColor,
                shadowElevation = 2.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = "Chưa có thông báo nào",
                        tint = primaryColor,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-10).dp, y = (-10).dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (isDark) backgroundColor else Color.White)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2E9E5B)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "Chưa có thông báo nào",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = onBackgroundColor,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Khi có việc sắp đến hạn, quá hạn hoặc\nlời nhắc, bạn sẽ thấy chúng ở đây.",
            fontSize = 13.5.sp,
            lineHeight = 20.sp,
            color = mutedColor,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(22.dp))

        Button(
            onClick = onAddTaskClick,
            modifier = Modifier.height(44.dp),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 22.dp),
            colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Thêm việc cần làm",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(onClick = onReminderSettingsClick) {
            Text(
                text = "Cài đặt nhắc việc",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = primaryColor
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun NotificationScreenListPreview() {
    val previewVm = remember {
        NotificationViewModel(autoStartCountdown = false)
    }
    UTH_TodoTheme {
        NotificationScreen(notificationViewModel = previewVm)
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun NotificationScreenEmptyPreview() {
    val emptyVm = remember {
        NotificationViewModel(initialNotifications = emptyList(), autoStartCountdown = false)
    }
    UTH_TodoTheme {
        NotificationScreen(notificationViewModel = emptyVm)
    }
}
