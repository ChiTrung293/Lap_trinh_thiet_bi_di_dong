package com.example.uth_todo.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.uth_todo.data.firebase.GoogleSignInOutcome
import com.example.uth_todo.ui.viewmodel.MainViewModel

@Composable
fun GoogleLogoIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val strokeWidth = size.minDimension * 0.22f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        // Đỏ (phần trên)
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 210f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Vàng (cạnh trái)
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 150f,
            sweepAngle = 62f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Xanh lá (cạnh dưới)
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 107f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Xanh dương (góc phải dưới + thanh ngang chữ G)
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -4f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width - inset * 0.35f, size.height * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt
        )
    }
}

@Composable
fun GoogleSignInButton(
    text: String = "Đăng nhập bằng Google",
    isLoading: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val containerColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        Color.White
    }
    val contentColor = MaterialTheme.colorScheme.onSurface
    val borderColor = MaterialTheme.colorScheme.outline

    OutlinedButton(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                GoogleLogoIcon()
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (isLoading) "Đang kết nối Google..." else text,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = contentColor
            )
        }
    }
}

/**
 * Helper Compose dùng chung để kích hoạt Google Sign-In 2 tầng:
 * Credential Manager -> tự động fallback GoogleSignInClient ActivityResult khi cần.
 */
@Composable
fun rememberGoogleSignInTrigger(
    viewModel: MainViewModel,
    onLoadingChange: (Boolean) -> Unit,
    onSuccess: () -> Unit,
    onError: (message: String, needsAddGoogleAccount: Boolean) -> Unit
): () -> Unit {
    val context = LocalContext.current

    fun handleOutcome(outcome: GoogleSignInOutcome) {
        when (outcome) {
            is GoogleSignInOutcome.Success -> {
                onLoadingChange(false)
                onSuccess()
            }
            is GoogleSignInOutcome.Cancelled -> {
                onLoadingChange(false)
            }
            is GoogleSignInOutcome.FallbackToLegacy -> Unit
            is GoogleSignInOutcome.Error -> {
                onLoadingChange(false)
                onError(outcome.message, outcome.needsAddGoogleAccount)
            }
        }
    }

    val legacyGoogleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.handleLegacyGoogleSignInResult(result.data) { outcome ->
            handleOutcome(outcome)
        }
    }

    return {
        onLoadingChange(true)
        viewModel.signInWithGoogleCredentialManager(context) { outcome ->
            if (outcome is GoogleSignInOutcome.FallbackToLegacy) {
                try {
                    val intent = viewModel.authManager.createGoogleSignInIntent(context)
                    legacyGoogleLauncher.launch(intent)
                } catch (e: Exception) {
                    onLoadingChange(false)
                    onError(
                        e.localizedMessage ?: "Không thể mở hộp thoại đăng nhập Google",
                        true
                    )
                }
            } else {
                handleOutcome(outcome)
            }
        }
    }
}

