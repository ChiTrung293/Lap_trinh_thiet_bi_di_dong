package com.example.firebase.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.firebase.R

@Composable
fun UthTodoLogo(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap = remember(context) {
        try {
            BitmapFactory.decodeResource(context.resources, R.drawable.uth_todo)?.asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "UTH Todo Logo",
            modifier = modifier.size(92.dp)
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.ic_app_logo),
            contentDescription = "UTH Todo Logo",
            modifier = modifier.size(92.dp)
        )
    }
}

@Composable
fun GoogleLogoIcon(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap = remember(context) {
        try {
            BitmapFactory.decodeResource(context.resources, R.drawable.google_logo)?.asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "Google Logo",
            modifier = modifier.size(22.dp)
        )
    } else {
        CanvasGoogleLogo(modifier = modifier.size(22.dp))
    }
}

@Composable
private fun CanvasGoogleLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val strokeWidth = width * 0.22f
        val radius = (width - strokeWidth) / 2f
        val center = Offset(width / 2f, height / 2f)

        val redColor = Color(0xFFEA4335)
        val yellowColor = Color(0xFFFBBC05)
        val greenColor = Color(0xFF34A853)
        val blueColor = Color(0xFF4285F4)

        // Red arc (top)
        drawArc(
            color = redColor,
            startAngle = -45f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )

        // Yellow arc (left)
        drawArc(
            color = yellowColor,
            startAngle = 55f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )

        // Green arc (bottom)
        drawArc(
            color = greenColor,
            startAngle = 145f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )

        // Blue arc & horizontal line (right)
        drawArc(
            color = blueColor,
            startAngle = 235f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )

        // Blue center line
        drawLine(
            color = blueColor,
            start = Offset(center.x, center.y),
            end = Offset(width - (strokeWidth / 4), center.y),
            strokeWidth = strokeWidth
        )
    }
}
