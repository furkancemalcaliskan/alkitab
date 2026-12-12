package com.alkitab.android.compose.screens.export

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alkitab.android.R
import com.alkitab.android.backup.importBackup
import com.alkitab.android.backup.readImportFileName
import com.alkitab.android.backup.ExportKeys
import com.alkitab.android.compose.components.common.AlertCard
import com.alkitab.android.compose.components.common.AlertType
import com.alkitab.android.compose.components.dialogs.ConfirmationDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val uriSaver = Saver<Uri?, String>(
    save = { it?.toString().orEmpty() },
    restore = { saved -> saved.takeIf { it.isNotEmpty() }?.let(Uri::parse) },
)

@Composable
fun ImportPage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var importUri by rememberSaveable(stateSaver = uriSaver) { mutableStateOf(null) }
    var fileName by rememberSaveable { mutableStateOf<String?>(null) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        importUri = uri
        fileName = readImportFileName(context, uri)
    }
    var selectedItems by rememberSaveable(stateSaver = exportSelectionSaver) {
        mutableStateOf(setOf<String>())
    }
    var confirmImport by rememberSaveable { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    val selectedCount = selectedItems.size
    val fileSelected = fileName != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(modifier = Modifier.height(20.dp))
        OutlinedButton(
            enabled = !importing,
            onClick = {
                importLauncher.launch(
                    Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "*/*"
                        putExtra(
                            Intent.EXTRA_MIME_TYPES,
                            arrayOf("application/json", "application/gzip", "application/x-gzip", "application/zip", "application/x-zip-compressed"),
                        )
                    },
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            Icon(
                painter = painterResource(R.drawable.col_folder_open),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = fileName ?: stringResource(R.string.labelSelectFile),
                style = typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))

        if (fileSelected) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                CategorySelection(
                    forExport = false,
                    selectedItems = selectedItems,
                    onSelectedItemsChange = { selectedItems = it },
                )
                if (ExportKeys.SETTINGS in selectedItems) {
                    AlertCard(
                        type = AlertType.Warning,
                        modifier = Modifier.padding(vertical = 16.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.warnImportSettings),
                            style = typography.bodyMedium,
                        )
                    }
                }
            }

            SelectedActionButton(
                text = stringResource(R.string.labelImportSelected, selectedCount),
                icon = R.drawable.dr_icon_download,
                enabled = selectedCount > 0 && !importing,
                onClick = { confirmImport = true },
            )
        }
    }

    if (confirmImport) {
        ConfirmationDialog(
            isOpen = true,
            onDismiss = { confirmImport = false },
            title = stringResource(R.string.titleConfirmImport),
            confirmLabel = stringResource(R.string.labelImport),
            onConfirm = {
                val uri = importUri
                if (uri != null) {
                    val scopes = selectedScopes(selectedItems)
                    scope.launch {
                        importing = true
                        try {
                            withContext(Dispatchers.IO) { importBackup(context, uri, scopes) }
                        } finally {
                            importing = false
                        }
                    }
                }
            },
        ) {
            if (ExportKeys.SETTINGS in selectedItems) {
                Text(
                    text = stringResource(R.string.warnImportSettings),
                    style = typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
