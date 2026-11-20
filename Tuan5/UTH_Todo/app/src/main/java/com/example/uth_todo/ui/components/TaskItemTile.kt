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
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.uth_todo.data.model.Task
import com.example.uth_todo.ui.theme.*

@Composable
fun TaskItemTile(
    modifier: Modifier = Modifier,
    task: Task,
    showDateBadge: Boolean = false,
    onToggleDone: (Int) -> Unit = {},
    onToggleSubtask: ((taskId: Int, subtaskIndex: Int) -> Unit)? = null,
    onDeleteClick: ((Int) -> Unit)? = null,
    onClick: () -> Unit = {}
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    Card(
        modifier = modifier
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
            // Bên trái: Checkbox hình tròn (24.dp)
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .then(
                        if (task.done) {
                            Modifier.background(primaryColor)
                        } else {
                            Modifier
                                .background(Color.Transparent)
                                .border(2.dp, BorderCircle, CircleShape)
                        }
                    )
                    .clickable { onToggleDone(task.id) },
                contentAlignment = Alignment.Center
            ) {
                if (task.done) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Hoàn thành",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Ở giữa: Tên công việc & Nhãn danh mục + giờ thực hiện
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = task.title,
                    fontSize = 15.sp,
                    fontWeight = if (task.done) FontWeight.Normal else FontWeight.SemiBold,
                    color = if (task.done) mutedColor else onSurfaceColor,
                    textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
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

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = if (showDateBadge) task.formatRelativeDateTime() else task.time,
                        fontSize = 12.sp,
                        color = mutedColor
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Bên phải: Icon mũi tên > (chevron_right) màu xám
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Chi tiết",
                tint = TextCompleted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
