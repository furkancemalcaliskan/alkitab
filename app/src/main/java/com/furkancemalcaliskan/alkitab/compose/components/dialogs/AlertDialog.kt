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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

enum class AlertDialogActionStyle {
    Default,
    Primary,
    Danger,
}

data class AlertDialogAction(
    val text: String,
    val style: AlertDialogActionStyle = AlertDialogActionStyle.Default,
    val dismissOnClick: Boolean = true,
    val onClick: () -> Unit = {},
)

@Composable
fun AlertDialog(
    isOpen: Boolean,
    onClose: () -> Unit,
    title: String,
    properties: DialogProperties = DialogProperties(windowTitle = title),
    actions: List<AlertDialogAction> = emptyList(),
    content: (@Composable () -> Unit)? = null,
) {
    if (!isOpen) return

    var actionTaken by remember { mutableStateOf(false) }
    val onAction: (AlertDialogAction) -> Unit = { action ->
        if (!actionTaken) {
            if (action.dismissOnClick) {
                actionTaken = true
                onClose()
            }
            action.onClick()
        }
    }

    MaterialAlertDialog(
        onDismissRequest = onClose,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        title = { Text(title) },
        text = content?.let { body ->
            {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    body()
                }
            }
        },
        dismissButton = actions.dropLast(1).singleOrNull()?.let { action ->
            { DialogButton(action, enabled = !actionTaken, onClick = { onAction(action) }) }
        },
        confirmButton = {
            actions.lastOrNull()?.let { action ->
                DialogButton(action, enabled = !actionTaken, onClick = { onAction(action) })
            }
        },
        properties = properties,
    )
}

@Composable
private fun DialogButton(
    action: AlertDialogAction,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = if (action.style == AlertDialogActionStyle.Danger) {
        ButtonDefaults.textButtonColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        )
    } else {
        ButtonDefaults.textButtonColors()
    }

    TextButton(onClick = onClick, enabled = enabled, colors = colors) {
        Text(action.text)
    }
}
