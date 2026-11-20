package com.example.uth_todo.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.uth_todo.data.model.Task
import com.example.uth_todo.ui.viewmodel.AddEditTaskViewModel
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Màn hình Thêm mới / Chỉnh sửa công việc theo kiến trúc MVVM:
 * - Tích hợp Lịch (DatePickerDialog) chọn Thứ/Ngày/Tháng cụ thể (mặc định ngày hiện tại thiết bị)
 * - Chọn Giờ (TimePickerDialog), Nhắc tôi, Nhóm, Mức ưu tiên
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTaskScreen(
    viewModel: AddEditTaskViewModel,
    onCancel: () -> Unit,
    onSaved: (Task) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showDatePicker by remember { mutableStateOf(false) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outline

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Hủy",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = primaryColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onCancel() }
                        .padding(vertical = 4.dp, horizontal = 4.dp)
                )

                Text(
                    text = if (uiState.isEditMode) "Chỉnh sửa việc" else "Việc mới",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = onSurfaceColor
                )

                Text(
                    text = if (uiState.isSaving) "..." else "Lưu",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (uiState.canSave) primaryColor else mutedColor.copy(alpha = 0.5f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = uiState.canSave) {
                            viewModel.saveTask(onSaved)
                        }
                        .padding(vertical = 4.dp, horizontal = 4.dp)
                )
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Button(
                    onClick = { viewModel.saveTask(onSaved) },
                    enabled = uiState.canSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryColor,
                        contentColor = Color.White,
                        disabledContainerColor = surfaceVariantColor,
                        disabledContentColor = mutedColor
                    )
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Text(
                            text = if (uiState.isEditMode) "Cập nhật công việc" else "Lưu công việc",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Card 1: Tên công việc + Ghi chú
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = surfaceColor,
                border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "Tên công việc",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = mutedColor
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (uiState.title.isEmpty()) {
                                Text(
                                    text = "Ví dụ: Ôn chương 4 – Giải thuật",
                                    fontSize = 16.sp,
                                    color = mutedColor.copy(alpha = 0.6f)
                                )
                            }
                            BasicTextField(
                                value = uiState.title,
                                onValueChange = viewModel::onTitleChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = onSurfaceColor
                                ),
                                cursorBrush = SolidColor(primaryColor),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (uiState.errorMessage != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = uiState.errorMessage!!,
                                fontSize = 11.sp,
                                color = Color(0xFFDC2626)
                            )
                        }
                    }

                    HorizontalDivider(color = outlineColor.copy(alpha = 0.45f))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "Ghi chú",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = mutedColor
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 64.dp)
                        ) {
                            if (uiState.note.isEmpty()) {
                                Text(
                                    text = "Thêm ghi chú (không bắt buộc)",
                                    fontSize = 15.sp,
                                    color = mutedColor.copy(alpha = 0.6f)
                                )
                            }
                            BasicTextField(
                                value = uiState.note,
                                onValueChange = viewModel::onNoteChange,
                                textStyle = TextStyle(
                                    fontSize = 15.sp,
                                    color = onSurfaceColor,
                                    lineHeight = 22.sp
                                ),
                                cursorBrush = SolidColor(primaryColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 64.dp)
                            )
                        }
                    }
                }
            }

            // Section: Nhóm (Học tập / Cuộc sống)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Nhóm",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = mutedColor
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    listOf("study" to "Học tập", "life" to "Cuộc sống").forEach { (code, label) ->
                        val selected = uiState.category == code
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) primaryColor.copy(alpha = 0.1f) else surfaceColor,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) primaryColor else outlineColor
                            ),
                            onClick = { viewModel.onCategoryChange(code) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) primaryColor else onSurfaceColor
                                )
                            }
                        }
                    }
                }
            }

            // Card 2: Thời gian & Nhắc nhở (Chọn Ngày qua Lịch Thứ/Ngày/Tháng, Giờ, Nhắc tôi)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Thời gian & Nhắc nhở",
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
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Row 1: Ngày (Mở Lịch DatePickerDialog hiển thị Thứ/Ngày/Tháng)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDatePicker = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = "Ngày",
                                    tint = mutedColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Ngày",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = onSurfaceColor
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = surfaceVariantColor,
                                onClick = { showDatePicker = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = Task.formatVietnameseFullDate(uiState.date),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = onSurfaceColor
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = "Mở lịch",
                                        tint = primaryColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = outlineColor.copy(alpha = 0.45f))

                        // Row 2: Giờ
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = "Giờ",
                                    tint = mutedColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Giờ",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = onSurfaceColor
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = surfaceVariantColor,
                                onClick = {
                                    val parts = uiState.time.split(":")
                                    val initialHour = parts.getOrNull(0)?.toIntOrNull() ?: 19
                                    val initialMinute = parts.getOrNull(1)?.toIntOrNull() ?: 0
                                    TimePickerDialog(
                                        context,
                                        { _, hour, minute ->
                                            viewModel.onTimeChange(
                                                String.format(Locale.US, "%02d:%02d", hour, minute)
                                            )
                                        },
                                        initialHour,
                                        initialMinute,
                                        true
                                    ).show()
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = uiState.time,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = onSurfaceColor
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.AccessTime,
                                        contentDescription = "Chọn giờ",
                                        tint = mutedColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = outlineColor.copy(alpha = 0.45f))

                        // Row 3: Nhắc tôi
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsNone,
                                    contentDescription = "Nhắc tôi",
                                    tint = mutedColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Nhắc tôi",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = onSurfaceColor
                                    )
                                    Text(
                                        text = if (uiState.remind) "Trước 15 phút" else "Không nhắc nhở",
                                        fontSize = 12.sp,
                                        color = mutedColor
                                    )
                                }
                            }

                            Switch(
                                checked = uiState.remind,
                                onCheckedChange = viewModel::onRemindChange,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color(0xFF34C759)
                                )
                            )
                        }
                    }
                }
            }

            // Section: Mức ưu tiên (Segmented control Thấp / Vừa / Cao)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Mức ưu tiên",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = mutedColor
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = surfaceVariantColor
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            "low" to "Thấp",
                            "medium" to "Vừa",
                            "high" to "Cao"
                        ).forEach { (code, label) ->
                            val selected = uiState.priority == code
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) surfaceColor else Color.Transparent,
                                shadowElevation = if (selected) 2.dp else 0.dp,
                                onClick = { viewModel.onPriorityChange(code) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        fontSize = 14.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) onSurfaceColor else mutedColor
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Hộp thoại Lịch chọn ngày cụ thể (UTC để không bị lệch múi giờ)
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = isoDateToUtcMillis(uiState.date)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            viewModel.onDateSelected(utcMillisToIsoDate(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Chọn", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Hủy")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun isoDateToUtcMillis(isoDate: String): Long {
    val parts = isoDate.trim().split("-")
    val utc = TimeZone.getTimeZone("UTC")
    val cal = Calendar.getInstance(utc).apply {
        clear()
        if (parts.size == 3) {
            val y = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            val d = parts[2].toIntOrNull()
            if (y != null && m != null && d != null) {
                set(y, m - 1, d, 0, 0, 0)
            }
        }
    }
    return cal.timeInMillis
}

private fun utcMillisToIsoDate(millis: Long): String {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = millis
    }
    return String.format(
        Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )
}
