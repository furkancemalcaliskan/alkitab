package com.alkitab.android.compose.screens.settings

import android.text.format.Formatter
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alkitab.android.R
import com.alkitab.android.api.DocPage
import com.alkitab.android.compose.components.common.AppBar
import com.alkitab.android.compose.components.common.Chip
import com.alkitab.android.compose.components.common.IconButton as AppIconButton
import com.alkitab.android.compose.components.dialogs.AlertDialog
import com.alkitab.android.compose.components.dialogs.AlertDialogAction
import com.alkitab.android.compose.components.dialogs.AlertDialogActionStyle
import com.alkitab.android.compose.components.dialogs.ConfirmationDialog
import com.alkitab.android.compose.components.importing.ContentImportSheet
import com.alkitab.android.compose.components.importing.ImportField
import com.alkitab.android.compose.theme.alpha
import com.alkitab.android.compose.utils.LocalAppLocale
import com.alkitab.android.compose.utils.ThemeUtils
import com.alkitab.android.compose.utils.preferences.AppPreferences
import com.alkitab.android.compose.utils.preferences.ReaderPreferences
import com.alkitab.android.utils.managers.ResourceDownloadStatus
import com.alkitab.android.utils.reader.CustomQuranFonts
import com.alkitab.android.utils.reader.FontResolver
import com.alkitab.android.utils.reader.QuranScriptUtils
import com.alkitab.android.utils.reader.QuranScriptVariant
import com.alkitab.android.utils.reader.getQuranScriptFontPackSizeMb
import com.alkitab.android.utils.reader.getQuranScriptName
import com.alkitab.android.utils.reader.getQuranScriptPreview
import com.alkitab.android.utils.reader.getQuranScriptVariantName
import com.alkitab.android.utils.reader.isKFQPCScript
import com.alkitab.android.utils.reader.isPrebuiltAtlas
import com.alkitab.android.utils.reader.importing.ImportFieldId
import com.alkitab.android.viewModels.ScriptsUiState
import com.alkitab.android.viewModels.ScriptsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ScriptsScreen() {
    val viewModel = viewModel<ScriptsViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedScript = ReaderPreferences.observeQuranScript()
    val selectedVariant = ReaderPreferences.observeQuranScriptVariant()

    val developerMode = AppPreferences.observeDeveloperModeEnabled()
    val importLabel = stringResource(R.string.labelImport)
    var importOpen by rememberSaveable { mutableStateOf(false) }
    var pendingDownload by remember { mutableStateOf<String?>(null) }
    var pendingRemoval by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background),
        topBar = {
            AppBar(
                stringResource(R.string.strTitleScripts),
                actions = {
                    if (developerMode) {
                        AppIconButton(
                            painter = painterResource(R.drawable.ic_upload),
                            contentDescription = importLabel,
                            enabled = !uiState.isLoading,
                            onClick = { importOpen = true },
                        )
                    }
                },
            )
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(uiState.scripts.keys.toList(), key = { it }) { script ->
                ScriptItem(
                    script = script,
                    selected = script == selectedScript,
                    selectedVariant = selectedVariant,
                    uiState = uiState,
                    onDownload = { pendingDownload = script },
                    onCancelDownload = { viewModel.cancelDownload(script) },
                    onRemove = { pendingRemoval = script },
                    onSelect = { viewModel.selectScript(script, it) },
                )
            }
        }
    }

    if (developerMode) {
        ContentImportSheet(
            isOpen = importOpen,
            onDismiss = { importOpen = false },
            title = importLabel,
            fields = listOf(
                ImportField(
                    id = ImportFieldId.DISPLAY_NAME,
                    label = stringResource(R.string.content_import_short_name),
                    required = true,
                ),
            ),
            doc = DocPage.CUSTOM_FONT,
            successMessage = stringResource(R.string.content_import_font_added),
            onImported = viewModel::refreshCustomFonts,
            canSubmit = { it[ImportFieldId.DISPLAY_NAME].orEmpty().trim().length <= CustomQuranFonts.MAX_NAME_LENGTH },
            mimeTypes = emptyList(),
            onImport = { context, values, uri ->
                CustomQuranFonts.import(context, values[ImportFieldId.DISPLAY_NAME].orEmpty(), uri)
            },
        )
    }

    pendingDownload?.let { script ->
        ScriptDownloadRequestAlert(
            script = script,
            onDismiss = { pendingDownload = null },
            onDownload = { viewModel.downloadScript(script) },
        )
    }

    pendingRemoval?.let { script ->
        ConfirmationDialog(
            isOpen = true,
            onDismiss = { pendingRemoval = null },
            title = stringResource(R.string.titleScriptCleanup),
            confirmLabel = stringResource(R.string.strLabelDelete),
            onConfirm = { viewModel.removeScript(script) },
            destructive = true,
        ) {
            val scriptName = uiState.customFonts[script] ?: script.getQuranScriptName()
            Text(stringResource(R.string.msgScriptCleanup, scriptName))
        }
    }
}

@Composable
private fun ScriptItem(
    script: String,
    selected: Boolean,
    selectedVariant: QuranScriptVariant?,
    uiState: ScriptsUiState,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onRemove: () -> Unit,
    onSelect: (QuranScriptVariant?) -> Unit,
) {
    val isDark = ThemeUtils.observeDarkTheme()
    val variants = uiState.scripts.getValue(script)
    val isInstalled = uiState.isInstalled(script)
    val scriptName = uiState.customFonts[script] ?: script.getQuranScriptName()
    val isBundled = script.isPrebuiltAtlas()
    val isCustom = CustomQuranFonts.isKey(script)
    val isRemoving = script in uiState.removingScripts
    val canSelect = uiState.canSelect(script)
    val downloadState = uiState.downloadStates[script] ?: ResourceDownloadStatus.Idle
    val isDownloading = uiState.isDownloading(script)
    val applyTint = script != QuranScriptUtils.SCRIPT_KFQPC_V4

    Surface(
        Modifier
            .fillMaxWidth()
            .clip(shape = MaterialTheme.shapes.medium)
            .border(1.dp, colorScheme.outline.alpha(0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(),
        ) {
            val previewModifier = Modifier.fillMaxWidth()
                .height(64.dp)
                .clickable(enabled = canSelect && !selected) { onSelect(variants.firstOrNull()) }
                .padding(horizontal = 12.dp)
            if (isCustom) {
                CustomFontPreview(script, previewModifier)
            } else {
                Image(
                    painter = painterResource(script.getQuranScriptPreview(isDark)),
                    contentDescription = scriptName,
                    modifier = previewModifier.padding(vertical = 12.dp),
                    contentScale = ContentScale.Fit,
                    colorFilter = if (applyTint) ColorFilter.tint(colorScheme.onSurface) else null,
                )
            }

            HorizontalDivider(
                color = colorScheme.outline.alpha(0.2f),
            )

            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .selectable(
                                selected = selected && canSelect,
                                enabled = canSelect,
                                role = Role.RadioButton,
                                onClick = { if (!selected) onSelect(variants.firstOrNull()) },
                            )
                            .padding(horizontal = 4.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selected && canSelect,
                            enabled = canSelect,
                            onClick = null,
                            modifier = Modifier.size(24.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = scriptName,
                                    style = typography.labelLarge,
                                    color = if (selected && canSelect) colorScheme.primary else colorScheme.onSurface,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (isInstalled && !isBundled && !isCustom && !isRemoving) {
                                    Icon(
                                        painter = painterResource(R.drawable.dr_icon_check),
                                        contentDescription = stringResource(R.string.strLabelDownloaded),
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                            if (isDownloading) {
                                Text(
                                    text = scriptDownloadLabel(script, downloadState),
                                    style = typography.labelMedium.copy(fontStyle = FontStyle.Italic),
                                    color = colorScheme.primary,
                                )
                            }
                        }
                    }
                    if (!isBundled) {
                        VerticalDivider(
                            modifier = Modifier.height(38.dp),
                            color = colorScheme.outlineVariant.copy(alpha = 0.4f),
                        )
                        ScriptDownloadAction(
                            state = downloadState,
                            busy = uiState.isLoading || isRemoving,
                            isInstalled = isInstalled,
                            onDownload = onDownload,
                            onCancel = onCancelDownload,
                            onRemove = onRemove,
                        )
                    }
                }

                if (selected && canSelect && variants.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.padding(start = 40.dp, top = 4.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        variants.forEach { variant ->
                            Chip(
                                label = { Text(variant.getQuranScriptVariantName()) },
                                selected = selectedVariant == variant,
                            ) {
                                onSelect(variant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomFontPreview(script: String, modifier: Modifier) {
    val context = LocalContext.current.applicationContext
    val fontFamily by produceState<FontFamily?>(null, script, context) {
        value = withContext(Dispatchers.IO) {
            FontResolver.getInstance(context).fontFamily(script, pageNo = 1, isDark = false)
        }
    }

    Box(modifier, contentAlignment = Alignment.Center) {
        fontFamily?.let {
            Text(
                text = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ",
                fontFamily = it,
                fontSize = 28.sp,
                style = typography.bodyLarge.copy(textDirection = TextDirection.Rtl),
            )
        }
    }
}

@Composable
private fun scriptDownloadLabel(script: String, state: ResourceDownloadStatus): String {
    val downloading = stringResource(
        if (script.isKFQPCScript()) R.string.msgDownloadingFonts else R.string.textDownloading
    )
    val progress = (state as? ResourceDownloadStatus.InProgress)?.progress
    return when {
        progress != null && progress in 0..100 ->
            String.format(LocalAppLocale.current.platformLocale, "%1\$s (%2\$d%%)", downloading, progress)
        progress != null && progress > 100 -> stringResource(R.string.msgExtractingFonts)
        else -> downloading
    }
}

@Composable
private fun ScriptDownloadAction(
    state: ResourceDownloadStatus,
    busy: Boolean,
    isInstalled: Boolean,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit,
) {
    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        val progress = (state as? ResourceDownloadStatus.InProgress)?.progress
        if (busy || state == ResourceDownloadStatus.Started || progress != null) {
            if (progress != null && progress in 0..100) {
                CircularProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.5.dp,
                    trackColor = colorScheme.surfaceVariant,
                )
            } else {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            }
            if (!busy) {
                IconButton(onClick = onCancel, modifier = Modifier.size(40.dp)) {
                    Icon(
                        painter = painterResource(R.drawable.dr_icon_close),
                        contentDescription = stringResource(R.string.strLabelCancel),
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        } else {
            val failed = state is ResourceDownloadStatus.Failed
            IconButton(
                onClick = if (isInstalled) onRemove else onDownload,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    painter = painterResource(
                        when {
                            isInstalled -> R.drawable.dr_icon_delete
                            failed -> R.drawable.dr_icon_refresh
                            else -> R.drawable.dr_icon_download
                        }
                    ),
                    contentDescription = stringResource(
                        when {
                            isInstalled -> R.string.strLabelDelete
                            failed -> R.string.strLabelRetry
                            else -> R.string.labelDownload
                        }
                    ),
                    tint = if (isInstalled || failed) colorScheme.error else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ScriptDownloadRequestAlert(
    script: String,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
) {
    val context = LocalContext.current
    val (downloadSize, extractedSize) = script.getQuranScriptFontPackSizeMb()

    AlertDialog(
        isOpen = true,
        onClose = onDismiss,
        title = stringResource(R.string.titleDownloadScriptResources),
        actions = listOf(
            AlertDialogAction(text = stringResource(R.string.strLabelCancel)),
            AlertDialogAction(
                text = stringResource(R.string.labelDownload),
                style = AlertDialogActionStyle.Primary,
                onClick = onDownload,
            ),
        )
    ) {
        if (script.isKFQPCScript()) {
            Text(
                stringResource(R.string.msgDownloadKFQPCResources) + "\n\n" +
                    stringResource(R.string.msgDownloadFontsSize, downloadSize / 1000, extractedSize / 1000)
            )
        } else {
            Text(
                script.getQuranScriptName() + "\n" +
                    stringResource(
                        R.string.estimatedSize,
                        Formatter.formatFileSize(context, downloadSize * 1000L),
                    )
            )
        }
    }
}
