package com.example.uth_todo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.uth_todo.data.model.Task
import com.example.uth_todo.ui.components.*
import com.example.uth_todo.ui.viewmodel.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    homeViewModel: HomeViewModel = viewModel(),
    displayName: String = "Minh Anh",
    avatarLetter: String = "MA",
    photoUrl: String? = null,
    hasNotification: Boolean = true,
    onAvatarClick: () -> Unit = {},
    onSeeAllClick: () -> Unit = {},
    onCategoryClick: (String) -> Unit = { onSeeAllClick() },
    onNotificationClick: () -> Unit = {},
    onTaskClick: (Task) -> Unit = {},
    onAddClick: () -> Unit = {}
) {
    val isLoading by homeViewModel.isLoading.collectAsState()
    val isRefreshing by homeViewModel.isRefreshing.collectAsState()
    val errorMessage by homeViewModel.errorMessage.collectAsState()
    val allTasks by homeViewModel.allTasks.collectAsState()

    val todayTasks by homeViewModel.todayTasks.collectAsState()
    val totalTodayCount by homeViewModel.totalTodayCount.collectAsState()
    val completedTodayCount by homeViewModel.completedTodayCount.collectAsState()
    val progressPercent by homeViewModel.progressPercent.collectAsState()
    val progressRatio by homeViewModel.progressRatio.collectAsState()
    val motivationalQuote by homeViewModel.motivationalQuote.collectAsState()
    val remainingStudyCount by homeViewModel.remainingStudyCount.collectAsState()
    val remainingLifeCount by homeViewModel.remainingLifeCount.collectAsState()

    val pullToRefreshState = rememberPullToRefreshState()

    val backgroundColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { homeViewModel.refreshTasks() },
            state = pullToRefreshState,
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                // Trạng thái Đang tải API lần đầu
                isLoading && allTasks.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = primaryColor,
                                strokeWidth = 4.dp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Đang tải dữ liệu...",
                                fontSize = 14.sp,
                                color = mutedColor
                            )
                        }
                    }
                }

                // Trạng thái Lỗi mạng khi chưa có dữ liệu
                errorMessage != null && allTasks.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = surfaceColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudOff,
                                    contentDescription = "Lỗi kết nối",
                                    tint = Color.Red,
                                    modifier = Modifier.size(54.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Không thể kết nối đến máy chủ",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = onSurfaceColor,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = errorMessage ?: "Đã xảy ra lỗi mạng hoặc quá thời gian chờ",
                                    fontSize = 13.sp,
                                    color = mutedColor,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Button(
                                    onClick = { homeViewModel.retry() },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Thử lại")
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { homeViewModel.useFallbackData() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Dùng dữ liệu mẫu")
                                }
                            }
                        }
                    }
                }

                // Giao diện Trang chủ chuẩn 100% thiết kế Figma
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 90.dp)
                    ) {
                        // 1. Header (Avatar đồng bộ với Cài đặt, ngày, lời chào tên tài khoản, chuông thông báo)
                        item {
                            HomeHeader(
                                dateText = homeViewModel.displayHeaderDate,
                                greetingText = "Chào $displayName!",
                                avatarLetter = avatarLetter,
                                photoUrl = photoUrl,
                                hasNotification = hasNotification,
                                onAvatarClick = onAvatarClick,
                                onNotificationClick = onNotificationClick
                            )
                        }

                        // 2. Card "Tiến độ hôm nay"
                        item {
                            ProgressSummaryCard(
                                completedCount = completedTodayCount,
                                totalCount = totalTodayCount,
                                progressPercent = progressPercent,
                                progressRatio = progressRatio,
                                motivationalQuote = motivationalQuote
                            )
                        }

                        // 3. Khu vực 2 Card Danh mục ("Học tập" & "Cuộc sống")
                        item {
                            CategorySummaryRow(
                                remainingStudyCount = remainingStudyCount,
                                remainingLifeCount = remainingLifeCount,
                                onCategoryClick = { category ->
                                    homeViewModel.setCategoryFilter(category)
                                    onCategoryClick(category)
                                }
                            )
                        }

                        // 4. Khu vực "Việc hôm nay" (Danh sách việc ngày 2026-10-20)
                        item {
                            TodayTaskList(
                                tasks = todayTasks,
                                onToggleDone = { taskId -> homeViewModel.toggleTaskDone(taskId) },
                                onSeeAllClick = {
                                    homeViewModel.setCategoryFilter("Tất cả")
                                    onSeeAllClick()
                                },
                                onTaskClick = onTaskClick
                            )
                        }
                    }
                }
            }
        }
    }
}
