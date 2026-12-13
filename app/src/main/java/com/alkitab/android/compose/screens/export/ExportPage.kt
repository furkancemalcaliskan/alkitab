package com.alkitab.android.compose.screens.export

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alkitab.android.R
import com.alkitab.android.backup.AutoBackup
import com.alkitab.android.backup.ExportKeys
import com.alkitab.android.backup.ZIP_BACKUP_MIME
import com.alkitab.android.backup.ZIP_BACKUP_NAME
import com.alkitab.android.utils.Log
import com.alkitab.android.backup.showBackupFailure
import com.alkitab.android.backup.writeExport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ExportPage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingItems by rememberSaveable(stateSaver = exportSelectionSaver) {
        mutableStateOf(emptySet<String>())
    }
    var exporting by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val scopes = selectedScopes(pendingItems)
        pendingItems = emptySet()
        val uri = result.data?.data
        if (result.resultCode != Activity.RESULT_OK || uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            exporting = true
            try {
                withContext(Dispatchers.IO) { writeExport(context, uri, scopes) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.saveError(error, "exportData")
                showBackupFailure(context, error)
            } finally {
                exporting = false
            }
        }
    }

    var selectedItems by rememberSaveable(stateSaver = exportSelectionSaver) {
        mutableStateOf(setOf<String>())
    }
    val selectedCount = selectedItems.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(modifier = Modifier.height(20.dp))
            CategorySelection(
                forExport = true,
                selectedItems = selectedItems,
                onSelectedItemsChange = { selectedItems = it },
            )
            Spacer(modifier = Modifier.height(20.dp))
        }

        SelectedActionButton(
            text = stringResource(R.string.labelExportSelected, selectedCount),
            icon = R.drawable.ic_upload,
            enabled = selectedCount > 0 && !exporting && pendingItems.isEmpty(),
            onClick = {
                pendingItems = selectedItems
                val zip = ExportKeys.includesCustom(selectedScopes(pendingItems))
                exportLauncher.launch(
                    Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = if (zip) ZIP_BACKUP_MIME else "application/gzip"
                        putExtra(Intent.EXTRA_TITLE, if (zip) ZIP_BACKUP_NAME else AutoBackup.FILE_NAME)
                    },
                )
            },
        )
    }
}
