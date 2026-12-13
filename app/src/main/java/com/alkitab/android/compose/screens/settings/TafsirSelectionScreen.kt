package com.alkitab.android.compose.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alkitab.android.R
import com.alkitab.android.api.DocPage
import com.alkitab.android.api.models.tafsir.TafsirInfoModel
import com.alkitab.android.components.tafsir.TafsirGroupModel
import com.alkitab.android.compose.components.common.AppBar
import com.alkitab.android.compose.components.common.ErrorMessageCard
import com.alkitab.android.compose.components.common.IconButton
import com.alkitab.android.compose.components.dialogs.SimpleTooltip
import com.alkitab.android.compose.components.dialogs.ConfirmationDialog
import com.alkitab.android.compose.components.importing.ContentImportSheet
import com.alkitab.android.compose.components.importing.TafsirImportDetails
import com.alkitab.android.compose.components.importing.tafsirImportFields
import com.alkitab.android.compose.utils.LocalAppLocale
import com.alkitab.android.compose.utils.preferences.AppPreferences
import com.alkitab.android.utils.reader.importing.ImportFieldId
import com.alkitab.android.utils.reader.tafsir.CustomTafsirImporter
import com.alkitab.android.utils.reader.translation.toTranslationManifest
import com.alkitab.android.utils.reader.translation.translationSlug
import com.alkitab.android.utils.managers.ResourceDownloadStatus
import com.alkitab.android.viewModels.TafsirEvent
import com.alkitab.android.viewModels.TafsirUiState
import com.alkitab.android.viewModels.TafsirViewModel

@Composable
fun TafsirSelectionScreen(embedded: Boolean = false) {
    val viewModel = viewModel<TafsirViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isDeveloperModeEnabled = AppPreferences.observeDeveloperModeEnabled()
    val importLabel = stringResource(R.string.labelImport)
    var importSheetOpen by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = if (embedded) WindowInsets(0) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            AppBar(
                title = if (embedded) null else stringResource(R.string.strTitleTafsir),
                showNavigationIcon = !embedded,
                windowInsets = if (embedded) WindowInsets(0) else null,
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

                    IconButton(
                        painterResource(R.drawable.dr_icon_refresh)
                    ) {
                        viewModel.onEvent(TafsirEvent.Refresh)
                    }
                }
            )
        }
    ) {
        TafsirPickerContent(
            uiState = uiState,
            onEvent = viewModel::onEvent,
            modifier = Modifier.padding(it),
        )
    }

    val importFields = tafsirImportFields()
    val existingKeys = remember(uiState.tafsirGroups) {
        uiState.tafsirGroups.flatMap { group -> group.tafsirs.map { it.key } }.toSet()
    }
    
    ContentImportSheet(
        isOpen = importSheetOpen,
        onDismiss = { importSheetOpen = false },
        title = importLabel,
        fields = importFields,
        doc = DocPage.CUSTOM_TAFSIR,
        successMessage = stringResource(R.string.content_import_tafsir_added),
        onImported = { viewModel.onEvent(TafsirEvent.RefreshQuiet) },
        details = { TafsirImportDetails(it, existingKeys) },
        canSubmit = { values ->
            translationSlug(
                values[ImportFieldId.LANG_CODE].orEmpty(),
                values[ImportFieldId.BOOK].orEmpty(),
            ) != null
        },
        onImport = { context, values, uri ->
            CustomTafsirImporter.import(context, values.toTranslationManifest(), uri)
        },
    )
}

@Composable
private fun TafsirPickerContent(
    uiState: TafsirUiState,
    onEvent: (TafsirEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val error = uiState.error
    Box(modifier) {
        when {
            uiState.isLoading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = colorScheme.primary,
                    modifier = Modifier.size(36.dp),
                    strokeWidth = 3.dp,
                )
            }

            error != null -> ErrorMessageCard(
                error = error,
                onRetry = { onEvent(TafsirEvent.Refresh) },
                modifier = Modifier.fillMaxSize(),
            )

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(uiState.tafsirGroups, key = { it.langCode }) { group ->
                    LanguageGroupCard(group, uiState, onEvent)
                }

                item { Spacer(modifier = Modifier.height(60.dp)) }
            }
        }
    }
}

@Composable
private fun LanguageGroupCard(
    group: TafsirGroupModel,
    uiState: TafsirUiState,
    onEvent: (TafsirEvent) -> Unit,
) {
    val hasSelection = group.tafsirs.any { it.key == uiState.selectedTafsirKey }

    val chevronRotation by animateFloatAsState(
        targetValue = if (group.isExpanded) 90f else 0f,
        animationSpec = tween(250),
        label = "chevron"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = { onEvent(TafsirEvent.ToggleGroup(group.langCode)) })
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = group.langName,
                                style = MaterialTheme.typography.labelLarge,
                                color = colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (hasSelection) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = pluralStringResource(
                                R.plurals.item_count,
                                group.tafsirs.size,
                                group.tafsirs.size,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Icon(
                    painter = painterResource(R.drawable.dr_icon_chevron_right),
                    contentDescription = if (group.isExpanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(chevronRotation)
                )
            }

            AnimatedVisibility(
                visible = group.isExpanded,
                enter = expandVertically(tween(250)) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
            ) {
                Column {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        thickness = 0.5.dp
                    )

                    group.tafsirs.forEachIndexed { index, tafsir ->
                        TafsirPickerRow(tafsir, uiState, onEvent)

                        if (index < group.tafsirs.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 52.dp, end = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                thickness = 0.5.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TafsirPickerRow(
    tafsir: TafsirInfoModel,
    uiState: TafsirUiState,
    onEvent: (TafsirEvent) -> Unit,
) {
    val appLocale = LocalAppLocale.current
    val key = tafsir.key
    var confirmDelete by remember(key) { mutableStateOf(false) }
    var confirmCancelDownload by remember(key) { mutableStateOf(false) }
    val isDownloaded = key in uiState.downloadedTafsirKeys
    val isSelected = isDownloaded && key == uiState.selectedTafsirKey
    val canDownload = !uiState.isDownloading
    val downloadState = uiState.downloadStates[key] ?: ResourceDownloadStatus.Idle

    Row(
        modifier = Modifier
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .selectable(
                    selected = isSelected,
                    enabled = isDownloaded,
                    role = Role.RadioButton,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = colorScheme.primary),
                    onClick = { onEvent(TafsirEvent.SelectTafsir(key)) },
                )
                .padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
                .weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = isSelected,
                onClick = null,
                modifier = Modifier.padding(horizontal = 12.dp),
                enabled = isDownloaded,
                colors = RadioButtonDefaults.colors(
                    selectedColor = MaterialTheme.colorScheme.primary,
                    unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = tafsir.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    // Downloaded indicator
                    if (isDownloaded && downloadState == ResourceDownloadStatus.Idle) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            painter = painterResource(R.drawable.dr_icon_check),
                            contentDescription = stringResource(R.string.strLabelDownloaded),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                when (downloadState) {
                    is ResourceDownloadStatus.InProgress -> {
                        Text(
                            text = String.format(
                                appLocale.platformLocale,
                                $$"%1$s %2$d%%",
                                stringResource(R.string.textDownloading),
                                downloadState.progress
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    is ResourceDownloadStatus.Started -> {
                        Text(
                            text = stringResource(R.string.textDownloading),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    else -> {
                        Text(
                            text = tafsir.author,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        VerticalDivider(
            modifier = Modifier
                .height(38.dp)
                .width(1.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            thickness = 1.dp
        )

        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center
        ) {
            when (downloadState) {
                is ResourceDownloadStatus.Started -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                is ResourceDownloadStatus.InProgress -> {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { downloadState.progress / 100f },
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        IconButton(
                            onClick = { confirmCancelDownload = true },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.dr_icon_close),
                                contentDescription = stringResource(R.string.strLabelCancel),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                is ResourceDownloadStatus.Failed -> {
                    // Retry button
                    IconButton(
                        onClick = { onEvent(TafsirEvent.DownloadTafsir(key)) },
                        enabled = canDownload,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.dr_icon_refresh),
                            contentDescription = stringResource(R.string.strLabelRetry),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                else -> {
                    if (isDownloaded) {
                        IconButton(
                            onClick = {
                                confirmDelete = true
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.dr_icon_delete),
                                contentDescription = stringResource(R.string.strLabelDelete),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        IconButton(
                            onClick = { onEvent(TafsirEvent.DownloadTafsir(key)) },
                            modifier = Modifier.size(40.dp),
                            enabled = canDownload
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.dr_icon_download),
                                contentDescription = stringResource(R.string.labelDownload),
                                tint = if (canDownload) colorScheme.onSurfaceVariant
                                else colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    ConfirmationDialog(
        isOpen = confirmCancelDownload,
        onDismiss = { confirmCancelDownload = false },
        title = stringResource(R.string.titleCancelDownload),
        confirmLabel = stringResource(R.string.yesCancelDownload),
        onConfirm = { onEvent(TafsirEvent.CancelDownload(key)) },
        destructive = true,
        dismissLabel = stringResource(R.string.noContinueDownload),
    )

    ConfirmationDialog(
        isOpen = confirmDelete,
        onDismiss = { confirmDelete = false },
        title = stringResource(R.string.strTitleDeleteTafsir),
        confirmLabel = stringResource(R.string.strLabelDelete),
        onConfirm = { onEvent(TafsirEvent.DeleteTafsir(key)) },
        destructive = true,
    ) {
        Text(stringResource(R.string.strMsgDeleteTafsir, tafsir.name))
    }
}
