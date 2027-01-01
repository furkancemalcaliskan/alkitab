package com.alkitab.android.compose.screens.storageCleanup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alkitab.android.R
import com.alkitab.android.compose.components.dialogs.ConfirmationDialog
import com.alkitab.android.utils.mediaplayer.RecitationModelManager
import com.alkitab.android.viewModels.RecitationDownloadViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class ReciterCleanupRow(
    val id: String,
    val name: String,
    val downloadedCount: Int,
)

@Composable
fun StorageCleanupRecitationScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
) {
    val viewModel = viewModel<RecitationDownloadViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val modelManager = remember(context) { RecitationModelManager.get(context) }

    var storageRevision by remember { mutableIntStateOf(0) }
    val downloadedCounts by produceState<Map<String, Int>?>(null, modelManager, storageRevision, uiState.downloadStates) {
        value = withContext(Dispatchers.IO) { modelManager.getDownloadedAudioCounts() }
    }
    val rows = remember(downloadedCounts, uiState.quranReciters) {
        val reciters = uiState.quranReciters.associateBy { it.id }
        downloadedCounts.orEmpty().map { (id, count) ->
            ReciterCleanupRow(id, reciters[id]?.getReciterName() ?: id, count)
        }.sortedBy { it.name }
    }

    var pendingDelete by remember { mutableStateOf<ReciterCleanupRow?>(null) }

    val innerModifier = modifier.padding(contentPadding)

    when {
        downloadedCounts == null -> {
            Column(
                modifier = innerModifier
                    .fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator()
            }
        }

        rows.isEmpty() -> {
            Text(
                text = stringResource(R.string.nothingToCleanup),
                style = MaterialTheme.typography.bodyLarge,
                modifier = innerModifier
                    .fillMaxSize()
                    .padding(24.dp),
            )
        }

        else -> {
            LazyColumn(
                modifier = innerModifier
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                items(rows, key = { it.id }) { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.name,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = pluralStringResource(
                                    R.plurals.item_count,
                                    row.downloadedCount,
                                    row.downloadedCount,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            )
                        }
                        IconButton(onClick = { pendingDelete = row }) {
                            Icon(
                                painter = painterResource(R.drawable.dr_icon_delete),
                                contentDescription = stringResource(R.string.strLabelDelete),
                            )
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    val toDelete = pendingDelete
    ConfirmationDialog(
        isOpen = toDelete != null,
        onDismiss = { pendingDelete = null },
        title = stringResource(R.string.titleRecitationCleanup),
        confirmLabel = stringResource(R.string.strLabelDelete),
        onConfirm = {
            toDelete?.let { row ->
                scope.launch {
                    withContext(Dispatchers.IO) { modelManager.deleteReciterAudioDirectory(row.id) }
                    storageRevision++
                }
            }
        },
        destructive = true,
    ) {
        if (toDelete != null) {
            Text(
                text = stringResource(
                    R.string.msgRecitationCleanup,
                    toDelete.name,
                ),
            )
        }
    }
}
