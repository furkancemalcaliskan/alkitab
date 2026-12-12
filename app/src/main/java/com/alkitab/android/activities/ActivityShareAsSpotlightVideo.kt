package com.alkitab.android.activities

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.alkitab.android.R
import com.alkitab.android.activities.base.BaseActivity
import com.alkitab.android.compose.components.common.AppBar
import com.alkitab.android.compose.theme.AlKitabTheme
import com.alkitab.android.compose.utils.ThemeUtils
import com.alkitab.android.db.DatabaseProvider
import com.alkitab.android.utils.Log
import com.alkitab.android.utils.share.SpotlightExportFailure
import com.alkitab.android.utils.share.SpotlightVideoExporter
import com.alkitab.android.utils.share.SpotlightVideoQuality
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

    var first by rememberSaveable { mutableStateOf(verseNo.toString()) }
    var last by rememberSaveable { mutableStateOf(verseNo.toString()) }
    var quality by rememberSaveable { mutableStateOf(SpotlightVideoQuality.HD) }
    var export by remember { mutableStateOf<Job?>(null) }
    var error by rememberSaveable { mutableStateOf<Int?>(null) }
    val exporting = export != null
    val from = first.toIntOrNull()
    val to = last.toIntOrNull()
    val chapterLength = chapter?.surah?.ayahCount ?: 0
    val valid = from != null && to != null && from in 1..chapterLength && to in from..chapterLength
    val exportTitle = stringResource(R.string.spotlight_export_title)

    Scaffold(topBar = { AppBar(title = exportTitle) }) { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            chapter?.getCurrentName()?.let {
                Text(it, style = MaterialTheme.typography.titleMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = first, onValueChange = { first = it }, enabled = !exporting,
                    label = { Text(stringResource(R.string.spotlight_export_first)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = last, onValueChange = { last = it }, enabled = !exporting,
                    label = { Text(stringResource(R.string.spotlight_export_last)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f),
                )
            }
            if (chapter != null && !valid) Text(stringResource(R.string.strMsgEnterValidRange))
            Text(stringResource(R.string.spotlight_export_quality), style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpotlightVideoQuality.entries.forEach { option ->
                    FilterChip(
                        selected = quality == option, onClick = { quality = option }, enabled = !exporting,
                        label = { Text("${option.width}p") },
                    )
                }
            }
            error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            if (exporting) {
                CircularProgressIndicator()
                Text(stringResource(R.string.spotlight_export_working))
                TextButton(onClick = { export?.cancel() }) { Text(stringResource(R.string.strLabelCancel)) }
            } else {
                Button(
                    onClick = {
                        val start = from ?: return@Button
                        val end = to ?: return@Button
                        error = null
                        focusManager.clearFocus()
                        export = scope.launch {
                            try {
                                val file = SpotlightVideoExporter.export(context, chapterNo, start..end, quality, colors)
                                shareVideo(context, file, exportTitle)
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
                    enabled = valid,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.create))
                }
            }
        }
    }
}

private fun shareVideo(context: Context, file: File, title: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "video/mp4"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newUri(context.contentResolver, title, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, title))
}
