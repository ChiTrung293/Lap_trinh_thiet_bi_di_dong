package com.example.uth_todo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.uth_todo.ui.theme.PrimaryBlue
import com.example.uth_todo.ui.theme.PrimaryBlueDark

@Composable
fun ProgressSummaryCard(
    modifier: Modifier = Modifier,
    completedCount: Int = 2,
    totalCount: Int = 4,
    progressPercent: Int = 50,
    progressRatio: Float = 0.5f,
    motivationalQuote: String = "Đã hơn nửa chặng, cố lên!"
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        androidx.compose.material3.MaterialTheme.colorScheme.primary,
                        androidx.compose.material3.MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                    )
                ),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Bên trái (chữ trắng)
            Column(
                modifier = Modifier.weight(1f)
            ) {
                // Dòng 1 (nhỏ, mờ nhẹ)
                Text(
                    text = "Tiến độ hôm nay",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                // Dòng 2 (cỡ chữ lớn 26sp, in đậm): [completedTodayTasks]/[totalTodayTasks] việc
                Text(
                    text = "$completedCount/$totalCount việc",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                // Dòng 3 (nhỏ): Lời nhắc khích lệ
                Text(
                    text = motivationalQuote,
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Bên phải: Vòng tròn tiến độ (CircularProgressIndicator) màu trắng có hiển thị số [progressPercent]% ở chính giữa
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    progress = { progressRatio.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxSize(),
                    color = Color.White,
                    strokeWidth = 6.dp,
                    trackColor = Color.White.copy(alpha = 0.25f)
                )
                Text(
                    text = "$progressPercent%",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}
