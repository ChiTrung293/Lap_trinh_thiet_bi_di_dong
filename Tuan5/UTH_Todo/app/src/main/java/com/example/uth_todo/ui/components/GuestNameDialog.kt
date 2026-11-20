package com.example.uth_todo.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.uth_todo.data.firebase.FirebaseAuthManager

@Composable
fun GuestNameDialog(
    initialName: String = "",
    title: String = "Tên gọi tạm thời",
    subtitle: String = "Bạn muốn ứng dụng gọi mình là gì trong chế độ Khách?",
    confirmButtonText: String = "Tiếp tục",
    isLoading: Boolean = false,
    dismissible: Boolean = true,
    secondaryActionText: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var nameInput by remember(initialName) { mutableStateOf(initialName) }
    var validationError by remember { mutableStateOf<String?>(null) }

    fun trySubmit() {
        val clean = FirebaseAuthManager.normalizeGuestName(nameInput)
        if (clean == null) {
            validationError = "Vui lòng nhập tên của bạn để tiếp tục"
        } else {
            validationError = null
            onConfirm(clean)
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (dismissible && !isLoading) {
                onDismiss()
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { value ->
                        if (value.length <= FirebaseAuthManager.MAX_GUEST_NAME_LENGTH) {
                            nameInput = value
                            if (validationError != null) validationError = null
                        }
                    },
                    label = { Text("Nhập tên của bạn") },
                    singleLine = true,
                    enabled = !isLoading,
                    isError = validationError != null,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (!isLoading) trySubmit()
                        }
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                if (validationError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = validationError!!,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { trySubmit() },
                enabled = !isLoading,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(confirmButtonText, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            when {
                dismissible -> {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isLoading
                    ) {
                        Text("Hủy", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                !secondaryActionText.isNullOrBlank() && onSecondaryAction != null -> {
                    TextButton(
                        onClick = onSecondaryAction,
                        enabled = !isLoading
                    ) {
                        Text(secondaryActionText, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    )
}

