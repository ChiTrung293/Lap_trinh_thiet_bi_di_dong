package com.example.uth_todo.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Share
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
import com.example.uth_todo.data.model.TaskItem
import com.example.uth_todo.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskBottomSheet(
    initialTask: TaskItem? = null,
    onDismiss: () -> Unit,
    onAddTask: (task: TaskItem, uri: Uri?) -> Unit,
    onDeleteTask: ((String) -> Unit)? = null
) {
    var title by remember(initialTask) { mutableStateOf(initialTask?.title ?: "") }
    var category by remember(initialTask) { mutableStateOf(initialTask?.category ?: "Học tập") }
    var time by remember(initialTask) { mutableStateOf(initialTask?.time ?: "09:00") }
    var isCompleted by remember(initialTask) { mutableStateOf(initialTask?.isCompleted ?: false) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    val context = LocalContext.current
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedImageUri = uri
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Text(
                text = if (initialTask != null) "Chỉnh sửa công việc (Firebase)" else "Thêm Công Việc Mới (Firebase)",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Tên công việc
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Tên công việc") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Giờ thực hiện
            OutlinedTextField(
                value = time,
                onValueChange = { time = it },
                label = { Text("Giờ thực hiện (VD: 09:00)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Chọn danh mục
            Text(
                text = "Danh mục:",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilterChip(
                    selected = category == "Học tập",
                    onClick = { category = "Học tập" },
                    label = { Text("Học tập") }
                )
                FilterChip(
                    selected = category == "Cuộc sống",
                    onClick = { category = "Cuộc sống" },
                    label = { Text("Cuộc sống") }
                )
            }

            if (initialTask != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = isCompleted,
                        onCheckedChange = { isCompleted = it }
                    )
                    Text(
                        text = if (isCompleted) "Đã hoàn thành" else "Chưa hoàn thành",
                        fontSize = 14.sp,
                        color = TextDark
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Đính kèm ảnh & Chia sẻ Deep Link
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { imagePickerLauncher.launch("image/*") },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = "Ảnh đính kèm"
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (selectedImageUri != null || !initialTask?.attachmentUrl.isNullOrEmpty()) "Đổi ảnh minh chứng" else "Đính kèm ảnh")
                }

                IconButton(
                    onClick = {
                        val taskIdSegment = initialTask?.id?.ifEmpty { "open" } ?: "open"
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Chia sẻ bài tập UTH")
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Cùng tớ hoàn thành nhiệm vụ: $title tại https://uth-smarttasks.web.app/task/$taskIdSegment"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Chia sẻ công việc qua"))
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Chia sẻ link",
                        tint = PrimaryBlue
                    )
                }
            }

            // Hiển thị ảnh preview nếu có
            val previewModel: Any? = selectedImageUri ?: initialTask?.attachmentUrl
            if (previewModel != null && previewModel.toString().isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                AsyncImage(
                    model = previewModel,
                    contentDescription = "Preview ảnh đính kèm",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Nút Lưu công việc
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        val taskToSave = initialTask?.copy(
                            title = title.trim(),
                            category = category,
                            time = time.trim(),
                            isCompleted = isCompleted
                        ) ?: TaskItem(
                            title = title.trim(),
                            category = category,
                            time = time.trim(),
                            isCompleted = false
                        )
                        onAddTask(taskToSave, selectedImageUri)
                        onDismiss()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
            ) {
                Text(
                    text = "Lưu Công Việc",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            // Nút Xóa công việc nếu đang chỉnh sửa
            if (initialTask != null && initialTask.id.isNotEmpty() && onDeleteTask != null) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        onDeleteTask(initialTask.id)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Xóa", tint = Color.Red)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Xóa Công Việc (Firebase)", fontWeight = FontWeight.Bold, color = Color.Red)
                }
            }
        }
    }
}
