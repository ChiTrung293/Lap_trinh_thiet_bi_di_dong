package com.example.uth_todo.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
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
import com.example.uth_todo.ui.viewmodel.TaskDetailViewModel

/**
 * Màn hình Chi tiết công việc theo kiến trúc MVVM (khớp Prototype Slide 88):
 * - Gọi GET /mock/teach/tasks/{id} khi mở
 * - Quản lý việc nhỏ (Subtask): thêm, sửa tên, đánh dấu hoàn thành, xóa -> PATCH / PUT
 * - Đánh dấu hoàn thành công việc & Xóa công việc -> PATCH / DELETE
 */
@Composable
fun TaskDetailScreen(
    taskId: Int,
    backLabel: String = "Trang chủ",
    viewModel: TaskDetailViewModel,
    onBack: () -> Unit,
    onEditClick: (Task) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var editingSubtaskPair by remember { mutableStateOf<Pair<Int, String>?>(null) }

    LaunchedEffect(taskId) {
        viewModel.loadTaskDetail(taskId)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val backgroundColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outline

    val task = uiState.task

    Scaffold(
        containerColor = backgroundColor,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onBack() }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Quay lại",
                        tint = primaryColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = backLabel,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = primaryColor
                    )
                }

                if (task != null) {
                    Text(
                        text = "Sửa",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onEditClick(task) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        },
        bottomBar = {
            if (task != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(backgroundColor)
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = { viewModel.toggleTaskCompletion() },
                        enabled = !uiState.isOperating,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryColor,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = if (task.done) "Đánh dấu chưa xong" else "Đánh dấu hoàn thành",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    TextButton(
                        onClick = { showDeleteConfirmDialog = true },
                        enabled = !uiState.isOperating
                    ) {
                        Text(
                            text = "Xóa công việc",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFEF4444)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        when {
            uiState.isLoading && task == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = primaryColor)
                }
            }

            task == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = uiState.errorMessage ?: "Không tìm thấy công việc",
                            color = mutedColor,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = onBack) {
                            Text("Quay lại")
                        }
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Badges: Nhóm + Mức ưu tiên
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isLife = task.isLife
                        val catBg = if (isLife) LifeBadgeBg else StudyBadgeBg
                        val catText = if (isLife) LifeBadgeText else StudyBadgeText

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(catBg)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = task.displayCategory,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = catText
                            )
                        }

                        val (prioBg, prioText) = when (task.priority.lowercase()) {
                            "high" -> Color(0xFFFEE2E2) to Color(0xFFDC2626)
                            "low" -> surfaceVariantColor to mutedColor
                            else -> Color(0xFFFEF3C7) to Color(0xFFD97706)
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(prioBg)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = task.priorityDetailLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = prioText
                            )
                        }
                    }

                    // Tiêu đề lớn của công việc
                    Text(
                        text = task.title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = onSurfaceColor,
                        lineHeight = 32.sp
                    )

                    // Card Hạn chót & Nhắc nhở
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = surfaceColor,
                        border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = "Hạn chót",
                                    tint = mutedColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Hạn chót",
                                    fontSize = 14.sp,
                                    color = mutedColor,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = task.formatRelativeDateTime(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = onSurfaceColor
                                )
                            }

                            HorizontalDivider(color = outlineColor.copy(alpha = 0.45f))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsNone,
                                    contentDescription = "Nhắc nhở",
                                    tint = mutedColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Nhắc nhở",
                                    fontSize = 14.sp,
                                    color = mutedColor,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (task.remind) "Trước 15 phút" else "Tắt",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = onSurfaceColor
                                )
                            }
                        }
                    }

                    // Khu vực Ghi chú
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Ghi chú",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = mutedColor
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = surfaceColor,
                            border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = task.note.ifBlank { "Không có ghi chú" },
                                fontSize = 15.sp,
                                lineHeight = 22.sp,
                                color = if (task.note.isBlank()) mutedColor else onSurfaceColor,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }

                    // Khu vực Việc nhỏ (Subtasks)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Việc nhỏ",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = mutedColor
                            )
                            Text(
                                text = "${task.completedSubtasksCount}/${task.totalSubtasksCount}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = mutedColor
                            )
                        }

                        val subProgress = if (task.totalSubtasksCount > 0) {
                            task.completedSubtasksCount.toFloat() / task.totalSubtasksCount.toFloat()
                        } else 0f

                        LinearProgressIndicator(
                            progress = { subProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = primaryColor,
                            trackColor = surfaceVariantColor
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = surfaceColor,
                            border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.45f))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                task.subtasks.forEachIndexed { index, sub ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { viewModel.toggleSubtask(index) }
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .then(
                                                    if (sub.done) {
                                                        Modifier.background(primaryColor)
                                                    } else {
                                                        Modifier
                                                            .background(Color.Transparent)
                                                            .border(
                                                                1.5.dp,
                                                                mutedColor.copy(alpha = 0.55f),
                                                                RoundedCornerShape(6.dp)
                                                            )
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (sub.done) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Đã xong",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Text(
                                            text = sub.title,
                                            fontSize = 14.sp,
                                            color = if (sub.done) mutedColor else onSurfaceColor,
                                            textDecoration = if (sub.done) TextDecoration.LineThrough else TextDecoration.None,
                                            modifier = Modifier.weight(1f)
                                        )

                                        IconButton(
                                            onClick = { editingSubtaskPair = index to sub.title },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Sửa việc nhỏ",
                                                tint = mutedColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { viewModel.deleteSubtask(index) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Xóa việc nhỏ",
                                                tint = Color(0xFFEF4444).copy(alpha = 0.85f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = outlineColor.copy(alpha = 0.4f))
                                }

                                // Dòng thêm việc nhỏ ngay bên trong card
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Thêm việc nhỏ",
                                        tint = mutedColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (uiState.newSubtaskTitle.isEmpty()) {
                                            Text(
                                                text = "Thêm việc nhỏ",
                                                fontSize = 14.sp,
                                                color = mutedColor.copy(alpha = 0.7f)
                                            )
                                        }
                                        BasicTextField(
                                            value = uiState.newSubtaskTitle,
                                            onValueChange = viewModel::onNewSubtaskTitleChange,
                                            singleLine = true,
                                            textStyle = TextStyle(
                                                fontSize = 14.sp,
                                                color = onSurfaceColor
                                            ),
                                            cursorBrush = SolidColor(primaryColor),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    TextButton(
                                        onClick = { viewModel.addSubtask() },
                                        enabled = uiState.newSubtaskTitle.isNotBlank() && !uiState.isOperating
                                    ) {
                                        Text(
                                            text = "Thêm",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (uiState.newSubtaskTitle.isNotBlank()) primaryColor else mutedColor
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        // Hộp thoại sửa tên việc nhỏ
        editingSubtaskPair?.let { (subIndex, currentTitle) ->
            var editedTitle by remember(subIndex, currentTitle) { mutableStateOf(currentTitle) }
            AlertDialog(
                onDismissRequest = { editingSubtaskPair = null },
                title = { Text("Sửa việc nhỏ") },
                text = {
                    OutlinedTextField(
                        value = editedTitle,
                        onValueChange = { editedTitle = it },
                        label = { Text("Nội dung việc nhỏ") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (editedTitle.isNotBlank()) {
                                viewModel.editSubtask(subIndex, editedTitle)
                                editingSubtaskPair = null
                            }
                        }
                    ) {
                        Text("Lưu")
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = { editingSubtaskPair = null }) {
                        Text("Hủy")
                    }
                }
            )
        }

        // Hộp thoại xác nhận xóa công việc (DELETE /tasks/{id})
        if (showDeleteConfirmDialog && task != null) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirmDialog = false },
                title = { Text("Xóa công việc") },
                text = {
                    Text("Bạn có chắc chắn muốn xóa công việc \"${task.title}\" khỏi danh sách (HTTP DELETE)?")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showDeleteConfirmDialog = false
                            viewModel.deleteTask {
                                onBack()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                    ) {
                        Text("Xóa ngay", color = Color.White)
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = { showDeleteConfirmDialog = false }) {
                        Text("Hủy")
                    }
                }
            )
        }
    }
}

