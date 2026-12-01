package com.wallpaperstudio.app.ui.components
import com.wallpaperstudio.app.ui.theme.AppColors

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * A lightweight themed dialog with a title, optional action content, and an
 * optional cancel button. Used instead of AlertDialog for full control over
 * spacing and cards.
 */
@Composable
fun Prompt(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String?,
    onConfirm: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            shape = RoundedCornerShape(24.dp),
            color = AppColors.surface
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.onBackground
                )
                Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
                    content()
                }
                if (confirmText != null) {
                    TextButton(
                        onClick = { onConfirm?.invoke() },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(confirmText, color = AppColors.primary)
                    }
                }
            }
        }
    }
}