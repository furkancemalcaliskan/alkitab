package com.furkancemalcaliskan.alkitab.compose.components.dialogs

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.furkancemalcaliskan.alkitab.R

@Composable
fun ConfirmationDialog(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    destructive: Boolean = false,
    dismissLabel: String? = null,
    content: (@Composable () -> Unit)? = null,
) {
    if (!isOpen) return

    AlertDialog(
        isOpen = true,
        onClose = onDismiss,
        title = title,
        actions = listOf(
            AlertDialogAction(dismissLabel ?: stringResource(R.string.strLabelCancel)),
            AlertDialogAction(
                text = confirmLabel,
                style = if (destructive) AlertDialogActionStyle.Danger else AlertDialogActionStyle.Primary,
                onClick = onConfirm,
            ),
        ),
        content = content,
    )
}
