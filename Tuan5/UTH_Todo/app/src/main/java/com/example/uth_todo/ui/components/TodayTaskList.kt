package com.example.uth_todo.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.uth_todo.data.model.Task
import com.example.uth_todo.ui.theme.PrimaryBlue
import com.example.uth_todo.ui.theme.TextMuted
import com.example.uth_todo.ui.theme.TextPrimary

@Composable
fun TodayTaskList(
    modifier: Modifier = Modifier,
    tasks: List<Task>,
    onToggleDone: (Int) -> Unit = {},
    onToggleSubtask: ((Int, Int) -> Unit)? = null,
    onDeleteTask: ((Int) -> Unit)? = null,
    onSeeAllClick: () -> Unit = {},
    onTaskClick: (Task) -> Unit = {}
) {
    Column(modifier = modifier.fillMaxWidth()) {
        // Thanh tiêu đề: Bên trái "Việc hôm nay", bên phải "Xem tất cả"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Việc hôm nay",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onBackground
            )
            TextButton(onClick = onSeeAllClick) {
                Text(
                    text = "Xem tất cả",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryBlue
                )
            }
        }

        if (tasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Chưa có công việc nào trong ngày hôm nay.",
                    fontSize = 14.sp,
                    color = TextMuted
                )
            }
        } else {
            // Danh sách các thẻ công việc
            tasks.forEach { task ->
                Box(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp)
                ) {
                    TaskItemTile(
                        task = task,
                        onToggleDone = onToggleDone,
                        onToggleSubtask = onToggleSubtask,
                        onDeleteClick = onDeleteTask,
                        onClick = { onTaskClick(task) }
                    )
                }
            }
        }
    }
}
