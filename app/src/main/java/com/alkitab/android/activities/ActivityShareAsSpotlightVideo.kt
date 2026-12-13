package com.alkitab.android.activities

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.alkitab.android.R
import com.alkitab.android.activities.base.BaseActivity
import com.alkitab.android.compose.components.common.AppBar
import com.alkitab.android.compose.components.player.SpotlightVideoPreview
import com.alkitab.android.compose.theme.AlKitabTheme
import com.alkitab.android.compose.utils.LocalAppLocale
import com.alkitab.android.compose.utils.ThemeUtils
import java.text.NumberFormat
import com.alkitab.android.db.DatabaseProvider
import com.alkitab.android.utils.Log
import com.alkitab.android.utils.share.SpotlightExportFailure
import com.alkitab.android.utils.share.SpotlightVideoExporter
import com.alkitab.android.utils.share.SpotlightVideoQuality
import com.alkitab.android.utils.share.SpotlightVideoOrientation
import com.alkitab.android.utils.univ.Keys
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class ActivityShareAsSpotlightVideo : BaseActivity() {
    override fun onCreateContent(savedInstanceState: Bundle?) {
        val chapterNo = intent.getIntExtra(Keys.READER_KEY_CHAPTER_NO, 1)
        val verseNo = intent.getIntExtra(Keys.READER_KEY_VERSE_NO, 1)
        setContent {
            AlKitabTheme { SpotlightExportScreen(chapterNo, verseNo) }
        }
    }

    companion object {
        fun open(context: Context, chapterNo: Int, verseNo: Int) {
            context.startActivity(Intent(context, ActivityShareAsSpotlightVideo::class.java).apply {
                putExtra(Keys.READER_KEY_CHAPTER_NO, chapterNo)
                putExtra(Keys.READER_KEY_VERSE_NO, verseNo)
            })
        }
    }
}

@Composable
private fun SpotlightExportScreen(chapterNo: Int, verseNo: Int) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val colors = ThemeUtils.observeColorScheme(context, isDarkTheme = true)
    val chapter by produceState<com.alkitab.android.db.relations.SurahWithLocalizations?>(null, chapterNo) {
        value = DatabaseProvider.getQuranRepository(context).getSurahWithLocalizations(chapterNo)
    }

    var first by rememberSaveable(chapterNo) { mutableStateOf(verseNo) }
    var last by rememberSaveable(chapterNo) { mutableStateOf(verseNo) }
    var quality by rememberSaveable { mutableStateOf(SpotlightVideoQuality.HD) }
    var wordTracking by rememberSaveable { mutableStateOf(true) }
    var orientation by rememberSaveable { mutableStateOf(SpotlightVideoOrientation.PORTRAIT) }
    var previewReady by remember(first, last, orientation, quality) { mutableStateOf(false) }
    var export by remember { mutableStateOf<Job?>(null) }
    var error by rememberSaveable { mutableStateOf<Int?>(null) }
    val exporting = export != null
    val chapterLength = chapter?.surah?.ayahCount ?: 0
    val valid = first in 1..chapterLength && last in first..chapterLength
    val exportTitle = stringResource(R.string.spotlight_export_title)

    Scaffold(
        topBar = { AppBar(title = exportTitle) },
        bottomBar = {
            Surface(shadowElevation = 4.dp) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
                    if (exporting) {
                        Text(stringResource(R.string.spotlight_export_working))
                        TextButton(onClick = { export?.cancel() }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.strLabelCancel))
                        }
                    } else {
                        Button(
                            onClick = {
                                val range = first..last
                                error = null
                                focusManager.clearFocus()
                                export = scope.launch {
                                    try {
                                        val video = SpotlightVideoExporter.export(context, chapterNo, range, quality, colors, wordTracking, orientation)
                                        shareVideo(context, video.file, exportTitle, video.attribution)
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (failure: SpotlightExportFailure) {
                                        error = failure.messageRes
                                    } catch (failure: Exception) {
                                        Log.saveError(failure, "SpotlightVideoExport")
                                        error = R.string.spotlight_export_failed
                                    } finally {
                                        export = null
                                    }
                                }
                            },
                            enabled = valid && previewReady,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.create))
                        }
                    }
                }
            }
        },
    ) { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (valid) {
                SpotlightVideoPreview(
                    chapterNo, first..last, orientation, quality, wordTracking, colors, exporting,
                    onReady = { previewReady = it },
                )
            }
            chapter?.getCurrentName()?.let {
                Text(it, style = MaterialTheme.typography.titleMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                VerseDropdown(
                    label = stringResource(R.string.spotlight_export_first),
                    selected = first,
                    options = 1..chapterLength,
                    enabled = !exporting,
                    modifier = Modifier.weight(1f),
                    onSelect = {
                        first = it
                        last = maxOf(last, it)
                    },
                )
                VerseDropdown(
                    label = stringResource(R.string.spotlight_export_last),
                    selected = last,
                    options = first..chapterLength,
                    enabled = !exporting,
                    modifier = Modifier.weight(1f),
                    onSelect = { last = it },
                )
            }
            Text(stringResource(R.string.spotlight_export_quality), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpotlightVideoQuality.entries.forEach { option ->
                    FilterChip(
                        selected = quality == option, onClick = { quality = option }, enabled = !exporting,
                        label = { Text("${option.width}p") },
                    )
                }
            }
            Text(stringResource(R.string.spotlight_export_orientation), style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpotlightVideoOrientation.entries.forEach { option ->
                    val label = if (option == SpotlightVideoOrientation.PORTRAIT) {
                        R.string.spotlight_export_vertical
                    } else {
                        R.string.spotlight_export_horizontal
                    }
                    FilterChip(
                        selected = orientation == option,
                        onClick = { orientation = option },
                        enabled = !exporting,
                        label = { Text(stringResource(label)) },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.spotlight_export_word_tracking), Modifier.weight(1f))
                Switch(checked = wordTracking, onCheckedChange = { wordTracking = it }, enabled = !exporting)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VerseDropdown(
    label: String,
    selected: Int,
    options: IntRange,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val canSelect = enabled && !options.isEmpty()
    val locale = LocalAppLocale.current.platformLocale
    val numberFormat = remember(locale) { NumberFormat.getIntegerInstance(locale) }

    ExposedDropdownMenuBox(
        expanded = expanded && canSelect,
        onExpandedChange = { expanded = canSelect && it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = if (selected in options) numberFormat.format(selected) else "",
            onValueChange = {},
            readOnly = true,
            enabled = canSelect,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded && canSelect) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, canSelect),
        )
        ExposedDropdownMenu(
            expanded = expanded && canSelect,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 320.dp),
        ) {
            for (verse in options) {
                DropdownMenuItem(
                    text = { Text(numberFormat.format(verse)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_verse_end), contentDescription = null) },
                    onClick = {
                        onSelect(verse)
                        expanded = false
                    },
                )
            }
        }
    }
}

private fun shareVideo(context: Context, file: File, title: String, attribution: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "video/mp4"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, attribution)
        clipData = ClipData.newUri(context.contentResolver, title, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, title))
}
