package com.furkancemalcaliskan.alkitab.compose.components.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog as MaterialAlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import com.furkancemalcaliskan.alkitab.R

@Composable
fun ConfirmationDialog(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    destructive: Boolean = false,
    content: (@Composable () -> Unit)? = null,
) {
    if (!isOpen) return

    var confirmed by remember { mutableStateOf(false) }

    MaterialAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = content?.let { body ->
            {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    body()
                }
            }
        },
        confirmButton = {
            val colors = if (destructive) {
                ButtonDefaults.textButtonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                )
            } else {
                ButtonDefaults.textButtonColors()
            }

            TextButton(
                onClick = {
                    if (!confirmed) {
                        confirmed = true
                        onDismiss()
                        onConfirm()
                    }
                },
                enabled = !confirmed,
                colors = colors,
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.strLabelCancel))
            }
        },
        properties = DialogProperties(windowTitle = title),
    )
}
