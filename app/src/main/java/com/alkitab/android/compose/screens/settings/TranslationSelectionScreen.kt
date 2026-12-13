package com.alkitab.android.compose.screens.settings

import com.alkitab.android.utils.reader.TranslUtils.TRANSL_MAX_SELECTION_LIMIT
import com.alkitab.android.compose.components.dialogs.AlertDialog
import com.alkitab.android.compose.components.dialogs.AlertDialogAction
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alkitab.android.R
import com.alkitab.android.api.DocPage
import com.alkitab.android.components.transls.TranslModel
import com.alkitab.android.components.transls.TranslationGroupModel
import com.alkitab.android.compose.components.common.AppBar
import com.alkitab.android.compose.components.common.ErrorMessageCard
import com.alkitab.android.compose.components.common.IconButton
import com.alkitab.android.compose.components.dialogs.SimpleTooltip
import com.alkitab.android.compose.components.dialogs.ConfirmationDialog
import com.alkitab.android.compose.components.importing.ContentImportSheet
import com.alkitab.android.compose.components.importing.TranslationImportDetails
import com.alkitab.android.compose.components.importing.translationImportFields
import com.alkitab.android.compose.utils.preferences.AppPreferences
import com.alkitab.android.utils.reader.importing.ImportFieldId
import com.alkitab.android.utils.reader.translation.CustomTranslationImporter
import com.alkitab.android.utils.reader.translation.toTranslationManifest
import com.alkitab.android.utils.reader.translation.translationSlug
import com.alkitab.android.viewModels.TranslationEvent
import com.alkitab.android.viewModels.TranslationViewModel

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import com.alkitab.android.compose.components.settings.TranslationDownloadList
import com.alkitab.android.viewModels.TranslationDownloadEvent
import com.alkitab.android.viewModels.TranslationDownloadUiEvent
import com.alkitab.android.viewModels.TranslationDownloadViewModel

@Composable
fun TranslationSelectionScreen(embedded: Boolean = false) {
    val selectionVm = viewModel<TranslationViewModel>()
    val selection by selectionVm.uiState.collectAsState()
    val downloadVm = viewModel<TranslationDownloadViewModel>()
    val download by downloadVm.uiState.collectAsState()
    val isDeveloperModeEnabled = AppPreferences.observeDeveloperModeEnabled()
    val importLabel = stringResource(R.string.labelImport)
    var importSheetOpen by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = if (embedded) WindowInsets(0) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            AppBar(
                title = if (embedded) null else stringResource(R.string.strTitleTranslations),
                showNavigationIcon = !embedded,
                windowInsets = if (embedded) WindowInsets(0) else null,
                searchPlaceholder = stringResource(R.string.strHintSearch),
                searchQuery = download.searchQuery,
                onSearchQueryChange = { downloadVm.onEvent(TranslationDownloadEvent.Search(it)) },
                actions = {
                    if (isDeveloperModeEnabled) {
                        SimpleTooltip(text = importLabel) {
                            IconButton(
                                painter = painterResource(R.drawable.ic_upload),
                                contentDescription = importLabel,
                            ) {
                                importSheetOpen = true
                            }
                        }
                    }
                    IconButton(painterResource(R.drawable.dr_icon_refresh)) {
                        selectionVm.onEvent(TranslationEvent.Refresh)
                        downloadVm.onEvent(TranslationDownloadEvent.Refresh)
                    }
                }
            )
        }
    ) { padding ->
        TranslationPickerContent(selectionVm, downloadVm, Modifier.padding(padding))
    }

    val importFields = translationImportFields()
    val existingSlugs = remember(selection.translationGroups) {
        selection.translationGroups
            .flatMap { group -> group.translations.map { it.bookInfo.slug } }
            .toSet()
    }
    ContentImportSheet(
        isOpen = importSheetOpen,
        onDismiss = { importSheetOpen = false },
        title = importLabel,
        fields = importFields,
        doc = DocPage.CUSTOM_TRANSLATION,
        successMessage = stringResource(R.string.content_import_translation_added),
        onImported = { selectionVm.onEvent(TranslationEvent.RefreshQuiet) },
        details = { TranslationImportDetails(it, existingSlugs) },
        canSubmit = { values ->
            translationSlug(
                values[ImportFieldId.LANG_CODE].orEmpty(),
                values[ImportFieldId.BOOK].orEmpty(),
            ) != null
        },
        onImport = { context, values, uri ->
            CustomTranslationImporter.import(context, values.toTranslationManifest(), uri)
        },
    )
}

@Composable
private fun TranslationPickerContent(
    selectionVm: TranslationViewModel,
    downloadVm: TranslationDownloadViewModel,
    modifier: Modifier = Modifier,
) {
    val selection by selectionVm.uiState.collectAsState()
    val download by downloadVm.uiState.collectAsState()
    val expansion = remember { mutableStateMapOf<String, Boolean>() }

    var pendingMessage by remember { mutableStateOf<TranslationDownloadUiEvent.ShowMessage?>(null) }
    LaunchedEffect(downloadVm) {
        downloadVm.events.collect { event ->
            when (event) {
                is TranslationDownloadUiEvent.ShowMessage -> pendingMessage = event
            }
        }
    }

    pendingMessage?.let { message ->
        AlertDialog(
            isOpen = true,
            onClose = { pendingMessage = null },
            title = message.title,
            actions = listOf(AlertDialogAction(stringResource(R.string.strLabelClose))),
            content = message.message?.let { { Text(it) } },
        )
    }

    if (selection.showSelectionLimit) {
        AlertDialog(
            isOpen = true,
            onClose = { selectionVm.onEvent(TranslationEvent.DismissSelectionLimit) },
            title = stringResource(R.string.strTitleInfo),
            actions = listOf(AlertDialogAction(stringResource(R.string.strLabelGotIt))),
        ) {
            Text(stringResource(R.string.strMsgTranslSelectionLimit, TRANSL_MAX_SELECTION_LIMIT))
        }
    }

    val installedSlugs = remember(selection.translationGroups) {
        selection.translationGroups.flatMap { group -> group.translations.map { it.bookInfo.slug } }.toSet()
    }
    val mergedGroups = remember(selection.translationGroups, download.groups) {
        val localByLanguage = selection.translationGroups.associateBy { it.langCode }
        val remoteByLanguage = download.groups.associateBy { it.langCode }
        (remoteByLanguage.keys + localByLanguage.keys).map { code ->
            val local = localByLanguage[code]
            val remote = remoteByLanguage[code]
            val books = (local?.translations.orEmpty() + remote?.translations.orEmpty())
                .distinctBy { it.bookInfo.slug }
            TranslationGroupModel(code, local?.langName ?: remote?.langName.orEmpty(), ArrayList(books))
        }
    }
    val groups = mergedGroups.map { group ->
        val isExpanded = expansion[group.langCode]
            ?: group.translations.any { it.bookInfo.slug in selection.selectedSlugs }
        group.copy(isExpanded = isExpanded)
    }

    TranslationDownloadList(
        groups = groups,
        searchQuery = download.searchQuery,
        downloadStates = download.downloadStates,
        onEvent = downloadVm::onEvent,
        modifier = modifier,
        installedSlugs = installedSlugs,
        onToggleGroup = { group -> expansion[group.langCode] = !group.isExpanded },
        installedRow = { transl ->
            val slug = transl.bookInfo.slug
            TranslationRow(
                translation = transl,
                isSelected = slug in selection.selectedSlugs,
                needsUpdate = slug in selection.outdatedSlugs,
                isUpdating = slug in selection.updatingSlugs,
                onCheckChanged = { selectionVm.onEvent(TranslationEvent.SelectionChanged(transl, it)) },
                onDelete = { selectionVm.onEvent(TranslationEvent.DeleteTranslation(slug)) },
                onUpdate = { selectionVm.onEvent(TranslationEvent.UpdateTranslation(slug)) },
            )
        },
    ) {
        if (download.isLoading && groups.isEmpty()) {
            item(key = "catalog_loading") {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
        download.error?.let { error ->
            item(key = "catalog_error") {
                ErrorMessageCard(
                    error = error,
                    onRetry = { downloadVm.onEvent(TranslationDownloadEvent.Refresh) },
                )
            }
        }
    }
}

@Composable
private fun TranslationRow(
    translation: TranslModel,
    isSelected: Boolean,
    needsUpdate: Boolean,
    isUpdating: Boolean,
    onCheckChanged: (isChecked: Boolean) -> Unit,
    onDelete: () -> Unit,
    onUpdate: () -> Unit,
) {
    val bookInfo = translation.bookInfo
    var confirmDelete by remember(bookInfo.slug) { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = colorScheme.primary),
                    onClick = { onCheckChanged(!isSelected) })
                .padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
                .weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = onCheckChanged,
                colors = CheckboxDefaults.colors(
                    checkedColor = colorScheme.primary,
                    uncheckedColor = colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.padding(0.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = bookInfo.bookName,
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        painter = painterResource(R.drawable.dr_icon_check),
                        contentDescription = stringResource(R.string.strLabelDownloaded),
                        tint = colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = bookInfo.authorName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Light,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (needsUpdate) {
                    Text(
                        text = stringResource(R.string.updateAvailable),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.tertiary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }

        VerticalDivider(
            modifier = Modifier
                .height(38.dp)
                .width(1.dp),
            color = colorScheme.outlineVariant.copy(alpha = 0.4f),
            thickness = 1.dp
        )

        Box(
            modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center
        ) {
            if (needsUpdate) {
                if (isUpdating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    IconButton(
                        onClick = onUpdate,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.dr_icon_refresh),
                            contentDescription = stringResource(R.string.strLabelUpdate),
                            tint = colorScheme.tertiary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            } else {
                IconButton(
                    onClick = {
                        confirmDelete = true
                    },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.dr_icon_delete),
                        contentDescription = stringResource(R.string.strLabelDelete),
                        tint = colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    ConfirmationDialog(
        isOpen = confirmDelete,
        onDismiss = { confirmDelete = false },
        title = stringResource(R.string.strTitleTranslDelete),
        confirmLabel = stringResource(R.string.strLabelDelete),
        onConfirm = onDelete,
        destructive = true,
    ) {
        Text(stringResource(R.string.msgDeleteTranslation, bookInfo.bookName, bookInfo.authorName))
    }
}
