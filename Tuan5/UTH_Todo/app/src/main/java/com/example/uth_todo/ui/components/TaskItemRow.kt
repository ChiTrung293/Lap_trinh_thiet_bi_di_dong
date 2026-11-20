package com.example.uth_todo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.uth_todo.data.model.TaskItem
import com.example.uth_todo.ui.theme.*

@Composable
fun TaskItemRow(
    task: TaskItem,
    onToggleCompletion: (TaskItem) -> Unit,
    onDeleteClick: ((TaskItem) -> Unit)? = null,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Circle Checkbox (24.dp)
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .then(
                        if (task.isCompleted) {
                            Modifier.background(PrimaryBlue)
                        } else {
                            Modifier
                                .background(Color.Transparent)
                                .border(2.dp, BorderCircle, CircleShape)
                        }
                    )
                    .clickable { onToggleCompletion(task) },
                contentAlignment = Alignment.Center
            ) {
                if (task.isCompleted) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Hoàn thành",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Center Column: Task Title & Sub-info
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = task.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (task.isCompleted) TextCompleted else TextDark,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Category Badge
                    val isLife = task.category == "Cuộc sống"
                    val badgeBg = if (isLife) LifeBadgeBg else StudyBadgeBg
                    val badgeText = if (isLife) LifeBadgeText else StudyBadgeText

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeBg)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = task.category,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeText
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = task.time,
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }
            }

            // Hiển thị ảnh minh chứng đính kèm (Firebase Storage) nếu có
            if (!task.attachmentUrl.isNullOrEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
                AsyncImage(
                    model = task.attachmentUrl,
                    contentDescription = "Ảnh minh chứng",
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            if (onDeleteClick != null) {
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = { onDeleteClick(task) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Xóa",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Right Arrow ChevronRight
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Chi tiết",
                tint = TextCompleted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
