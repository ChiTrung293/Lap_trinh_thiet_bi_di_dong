package com.example.uth_todo.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.uth_todo.data.model.Task
import com.example.uth_todo.ui.theme.*
import com.example.uth_todo.ui.viewmodel.TaskListViewModel

/**
 * Màn hình Flow Danh sách (UI + API) theo kiến trúc MVVM, bám sát 100% UI Figma Slide 87:
 * - Header "Danh sách" + "X việc chưa xong"
 * - Thanh tìm kiếm "Tìm công việc"
 * - 3 Pill lọc: "Tất cả", "Học tập", "Cuộc sống"
 * - Phân nhóm "CẦN LÀM" (badge đỏ "Gấp" cho ưu tiên cao) và "ĐÃ XONG"
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    taskListViewModel: TaskListViewModel,
    onTaskClick: (Task) -> Unit = {}
) {
    val allTasks by taskListViewModel.allTasks.collectAsState()
    val todoTasks by taskListViewModel.todoTasks.collectAsState()
    val doneTasks by taskListViewModel.doneTasks.collectAsState()
    val incompleteTotalCount by taskListViewModel.incompleteTotalCount.collectAsState()
    val searchQuery by taskListViewModel.searchQuery.collectAsState()
    val selectedCategory by taskListViewModel.selectedCategory.collectAsState()
    val isLoading by taskListViewModel.isLoading.collectAsState()
    val isRefreshing by taskListViewModel.isRefreshing.collectAsState()

    val pullToRefreshState = rememberPullToRefreshState()

    val primaryColor = MaterialTheme.colorScheme.primary
    val backgroundColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
    val onBackgroundColor = MaterialTheme.colorScheme.onBackground
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outline

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(top = 12.dp)
    ) {
        // Header: Trái "Danh sách", Phải "X việc chưa xong"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Danh sách",
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = onBackgroundColor
            )

            Text(
                text = "$incompleteTotalCount việc chưa xong",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = mutedColor
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Thanh Tìm kiếm bo tròn
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(44.dp),
            shape = RoundedCornerShape(12.dp),
            color = surfaceVariantColor
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Tìm công việc",
                    tint = mutedColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Tìm công việc",
                            fontSize = 14.sp,
                            color = mutedColor
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = taskListViewModel::onSearchQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 14.sp,
                            color = onSurfaceColor
                        ),
                        cursorBrush = SolidColor(primaryColor),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { taskListViewModel.onSearchQueryChange("") },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Xóa tìm kiếm",
                            tint = mutedColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Hàng 3 Pill Filter: Tất cả / Học tập / Cuộc sống
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("Tất cả", "Học tập", "Cuộc sống").forEach { cat ->
                val selected = selectedCategory == cat
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) onBackgroundColor else surfaceColor,
                    border = if (selected) null else BorderStroke(1.dp, outlineColor),
                    onClick = { taskListViewModel.onCategorySelected(cat) }
                ) {
                    Text(
                        text = cat,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) backgroundColor else mutedColor,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { taskListViewModel.refreshTasks() },
            state = pullToRefreshState,
            modifier = Modifier.weight(1f)
        ) {
            when {
                isLoading && allTasks.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = primaryColor)
                    }
                }

                todoTasks.isEmpty() && doneTasks.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Không có công việc nào phù hợp",
                                fontSize = 14.sp,
                                color = mutedColor
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            TextButton(onClick = {
                                taskListViewModel.onCategorySelected("Tất cả")
                                taskListViewModel.onSearchQueryChange("")
                            }) {
                                Text("Xem tất cả")
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 4.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (todoTasks.isNotEmpty()) {
                            item(key = "header_todo") {
                                Text(
                                    text = "CẦN LÀM",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    color = mutedColor,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                )
                            }

                            items(
                                items = todoTasks,
                                key = { "todo_${it.id}" }
                            ) { task ->
                                TaskListTodoCard(
                                    task = task,
                                    onToggleDone = { taskListViewModel.toggleTaskDone(task.id) },
                                    onClick = { onTaskClick(task) }
                                )
                            }
                        }

                        if (doneTasks.isNotEmpty()) {
                            item(key = "header_done") {
                                Text(
                                    text = "ĐÃ XONG",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    color = mutedColor,
                                    modifier = Modifier.padding(top = 12.dp, bottom = 2.dp)
                                )
                            }

                            items(
                                items = doneTasks,
                                key = { "done_${it.id}" }
                            ) { task ->
                                TaskListDoneCard(
                                    task = task,
                                    onToggleDone = { taskListViewModel.toggleTaskDone(task.id) },
                                    onClick = { onTaskClick(task) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskListTodoCard(
    task: Task,
    onToggleDone: () -> Unit,
    onClick: () -> Unit
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outline

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .border(1.8.dp, outlineColor, CircleShape)
                    .clickable { onToggleDone() }
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = onSurfaceColor
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val isLife = task.isLife
                    val badgeBg = if (isLife) LifeBadgeBg else StudyBadgeBg
                    val badgeText = if (isLife) LifeBadgeText else StudyBadgeText

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeBg)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = task.displayCategory,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeText
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = task.formatRelativeDateTime(),
                        fontSize = 12.sp,
                        color = mutedColor
                    )
                }
            }

            if (task.isHighPriority) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFFEE2E2))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Gấp",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFDC2626)
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskListDoneCard(
    task: Task,
    onToggleDone: () -> Unit,
    onClick: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor.copy(alpha = 0.85f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(primaryColor)
                    .clickable { onToggleDone() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Hoàn thành",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Text(
                text = task.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                color = mutedColor,
                textDecoration = TextDecoration.LineThrough,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
