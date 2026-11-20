package com.example.uth_todo.ui.components

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.uth_todo.data.model.Subtask
import com.example.uth_todo.data.model.Task
import com.example.uth_todo.ui.theme.*

/**
 * BottomSheet hoàn chỉnh 100% phục vụ cho các phương thức REST API:
 * - GET /{id}: Tải/đồng bộ chi tiết công việc từ server
 * - POST:      Thêm mới công việc (kèm đầy đủ remind, priority, note, subtasks)
 * - PUT:       Cập nhật toàn bộ công việc và danh sách công việc con (subtasks)
 * - DELETE:    Xóa công việc khỏi máy chủ
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiTaskBottomSheet(
    initialTask: Task? = null,
    defaultDate: String = "2026-10-20",
    onDismiss: () -> Unit,
    onCreateTask: (
        title: String,
        category: String,
        time: String,
        date: String,
        priority: String,
        note: String,
        remind: Boolean,
        subtasks: List<Subtask>
    ) -> Unit,
    onUpdateTask: (Task) -> Unit,
    onDeleteTask: (Int) -> Unit,
    onFetchTaskById: ((Int, (Task?) -> Unit) -> Unit)? = null
) {
    val isEditMode = initialTask != null
    val context = LocalContext.current

    var title by remember(initialTask) { mutableStateOf(initialTask?.title ?: "") }
    var note by remember(initialTask) { mutableStateOf(initialTask?.note ?: "") }
    var category by remember(initialTask) {
        mutableStateOf(if (initialTask?.isLife == true) "Cuộc sống" else "Học tập")
    }
    var time by remember(initialTask) { mutableStateOf(initialTask?.time ?: "09:00") }
    var date by remember(initialTask) { mutableStateOf(initialTask?.date ?: defaultDate) }
    var priority by remember(initialTask) { mutableStateOf(initialTask?.priority ?: "medium") }
    var remind by remember(initialTask) { mutableStateOf(initialTask?.remind ?: true) }
    var done by remember(initialTask) { mutableStateOf(initialTask?.done ?: false) }
    var subtasks by remember(initialTask) {
        mutableStateOf(initialTask?.subtasks ?: emptyList())
    }
    var newSubtaskTitle by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Tiêu đề Sheet + Badge HTTP Method
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isEditMode) Icons.Default.Edit else Icons.Default.PostAdd,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isEditMode) "Chi Tiết & Cập Nhật (#${initialTask?.id})" else "Thêm Công Việc Mới",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = if (isEditMode) "Endpoint: /mock/teach/tasks/${initialTask?.id}" else "Endpoint: /mock/teach/tasks",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                }

                // Badge hiển thị phương thức HTTP tương ứng
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isEditMode) Color(0xFFFEF3C7) else Color(0xFFDCFCE7)
                ) {
                    Text(
                        text = if (isEditMode) "PUT / DELETE" else "HTTP POST",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isEditMode) Color(0xFFB45309) else Color(0xFF15803D)
                    )
                }
            }

            // Thanh công cụ GET /{id} và Chia sẻ nếu đang ở chế độ xem/sửa
            if (initialTask != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onFetchTaskById != null) {
                        OutlinedButton(
                            onClick = {
                                onFetchTaskById(initialTask.id) { fetched ->
                                    if (fetched != null) {
                                        title = fetched.title
                                        note = fetched.note
                                        category = if (fetched.isLife) "Cuộc sống" else "Học tập"
                                        time = fetched.time
                                        date = fetched.date
                                        priority = fetched.priority
                                        remind = fetched.remind
                                        done = fetched.done
                                        subtasks = fetched.subtasks
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Đồng bộ [GET /${initialTask.id}]", fontSize = 12.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Chia sẻ công việc UTH SmartTasks")
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Công việc: $title ($date - $time)\nXem trực tiếp tại: https://uth-smarttasks.web.app/task/${initialTask.id}"
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Chia sẻ công việc qua"))
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Chia sẻ", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Deep Link", fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Tên công việc
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    if (it.isNotBlank()) validationError = null
                },
                label = { Text("Tên công việc (*)") },
                placeholder = { Text("VD: Ôn chương 4 – Thuật toán") },
                isError = validationError != null,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            if (validationError != null) {
                Text(
                    text = validationError!!,
                    color = Color.Red,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 2.dp, start = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Ghi chú công việc
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Ghi chú chi tiết") },
                placeholder = { Text("Nhập nội dung cần lưu ý...") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                maxLines = 3
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Giờ và ngày thực hiện
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it },
                    label = { Text("Giờ (HH:mm)") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Ngày (YYYY-MM-DD)") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Chọn Danh mục & Mức độ ưu tiên
            Text(
                text = "Danh mục:",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = category == "Học tập",
                    onClick = { category = "Học tập" },
                    label = { Text("Học tập (Study)") }
                )
                FilterChip(
                    selected = category == "Cuộc sống",
                    onClick = { category = "Cuộc sống" },
                    label = { Text("Cuộc sống (Life)") }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Mức độ ưu tiên:",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(
                    "low" to "Thấp (Low)",
                    "medium" to "Vừa (Medium)",
                    "high" to "Cao (High)"
                ).forEach { (code, label) ->
                    FilterChip(
                        selected = priority == code,
                        onClick = { priority = code },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Hàng tùy chọn Nhắc nhở (Remind) & Trạng thái Hoàn thành (Done)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = if (remind) PrimaryBlue else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Bật nhắc nhở (Remind)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextDark
                    )
                }
                Switch(
                    checked = remind,
                    onCheckedChange = { remind = it }
                )
            }

            if (isEditMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = done,
                        onCheckedChange = { done = it }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (done) "Trạng thái: Đã hoàn thành" else "Trạng thái: Chưa hoàn thành",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (done) Color(0xFF16A34A) else TextDark
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = Color(0xFFE2E8F0))
            Spacer(modifier = Modifier.height(10.dp))

            // Quản lý Danh sách Công việc con (Subtasks)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Công việc con (Subtasks: ${subtasks.count { it.done }}/${subtasks.size})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Ô nhập thêm Subtask mới
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newSubtaskTitle,
                    onValueChange = { newSubtaskTitle = it },
                    placeholder = { Text("Thêm bước thực hiện nhỏ...", fontSize = 13.sp) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalIconButton(
                    onClick = {
                        if (newSubtaskTitle.isNotBlank()) {
                            subtasks = subtasks + Subtask(title = newSubtaskTitle.trim(), done = false)
                            newSubtaskTitle = ""
                        }
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Thêm Subtask")
                }
            }

            if (subtasks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF8FAFC), RoundedCornerShape(10.dp))
                        .padding(8.dp)
                ) {
                    subtasks.forEachIndexed { index, subtask ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = subtask.done,
                                onCheckedChange = { checked ->
                                    subtasks = subtasks.mapIndexed { idx, item ->
                                        if (idx == index) item.copy(done = checked) else item
                                    }
                                }
                            )
                            Text(
                                text = subtask.title,
                                fontSize = 13.sp,
                                color = if (subtask.done) TextCompleted else TextDark,
                                textDecoration = if (subtask.done) TextDecoration.LineThrough else TextDecoration.None,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    subtasks = subtasks.filterIndexed { idx, _ -> idx != index }
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Xóa subtask",
                                    tint = TextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Nút Lưu / Cập nhật chính (POST hoặc PUT)
            Button(
                onClick = {
                    if (title.isBlank()) {
                        validationError = "Vui lòng nhập tên công việc"
                        return@Button
                    }
                    // Nếu người dùng đang gõ dở 1 subtask mà chưa bấm dấu +, tự động thêm luôn
                    val finalSubtasks = if (newSubtaskTitle.isNotBlank()) {
                        subtasks + Subtask(title = newSubtaskTitle.trim(), done = false)
                    } else {
                        subtasks
                    }

                    if (initialTask != null) {
                        val updatedTask = initialTask.copy(
                            title = title.trim(),
                            note = note.trim(),
                            category = if (category == "Cuộc sống") "life" else "study",
                            time = time.trim(),
                            date = date.trim(),
                            priority = priority,
                            remind = remind,
                            done = done,
                            subtasks = finalSubtasks
                        )
                        onUpdateTask(updatedTask)
                    } else {
                        onCreateTask(
                            title.trim(),
                            category,
                            time.trim(),
                            date.trim(),
                            priority,
                            note.trim(),
                            remind,
                            finalSubtasks
                        )
                    }
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
            ) {
                Text(
                    text = if (isEditMode) "Lưu Thay Đổi (Gửi HTTP PUT)" else "Tạo Công Việc (Gửi HTTP POST)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            // Nút Xóa (DELETE) nếu đang ở chế độ chỉnh sửa
            if (initialTask != null) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showDeleteConfirmDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Xóa",
                        tint = Color.Red,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Xóa Công Việc Này (Gửi HTTP DELETE)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Red
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Hộp thoại xác nhận trước khi xóa
        if (showDeleteConfirmDialog && initialTask != null) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirmDialog = false },
                title = { Text("Xác Nhận Xóa Công Việc") },
                text = { Text("Bạn có chắc chắn muốn xóa công việc \"${initialTask.title}\" (#${initialTask.id}) trên máy chủ (HTTP DELETE)?") },
                confirmButton = {
                    Button(
                        onClick = {
                            showDeleteConfirmDialog = false
                            onDeleteTask(initialTask.id)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                    ) {
                        Text("Xóa Ngay [DELETE]", color = Color.White)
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
