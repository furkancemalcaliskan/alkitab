package com.alkitab.android.compose.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alkitab.android.R
import com.alkitab.android.compose.components.common.AppBar
import com.alkitab.android.compose.components.common.Chip
import com.alkitab.android.compose.theme.alpha
import com.alkitab.android.compose.utils.LocalAppLocale
import com.alkitab.android.compose.utils.NumeralSystem
import com.alkitab.android.compose.utils.appLocaleForLanguageChange
import com.alkitab.android.compose.utils.normalizedLanguageTag
import com.alkitab.android.compose.utils.numeralSystemsForLanguage
import com.alkitab.android.compose.utils.readAppLocale
import com.alkitab.android.compose.utils.setAppLocale
import com.alkitab.android.utils.extensions.getStringArray
import com.alkitab.android.utils.sharedPrefs.SPAppConfigs
import java.util.Locale

data class LanguageModel(
    val rawLanguageTag: String,
    val language: String,
    val localizedName: String,
    val nativeName: String,
)

@Composable
fun LanguageSelectionScreen(embedded: Boolean = false) {
    val context = LocalContext.current
    val platformLocale = LocalAppLocale.current.platformLocale
    val availableLocalesValues = context.getStringArray(R.array.availableLocalesValues)
    val availableLocalesNames = context.getStringArray(R.array.availableLocalesNames)

    val languages = remember(platformLocale) {
        availableLocalesValues.mapIndexed { index, rawLanguageTag ->
            val nativeName = availableLocalesNames[index]!!
            val locale = if (rawLanguageTag == "default") {
                null
            } else {
                Locale.forLanguageTag(rawLanguageTag!!.normalizedLanguageTag())
            }

            val localizedName =
                locale?.getDisplayName(platformLocale)?.replaceFirstChar { it.uppercase() }
                    ?: nativeName

            LanguageModel(
                rawLanguageTag,
                locale?.language ?: "",
                localizedName,
                nativeName
            )
        }
    }


    var committed by remember {
        mutableStateOf(
            SPAppConfigs.getLocale(context) to
                    readAppLocale(context).numeralSystem
        )
    }

    var searchQuery by remember { mutableStateOf("") }

    val filteredLanguages by remember(searchQuery, languages) {
        derivedStateOf {
            if (searchQuery.isBlank()) {
                languages
            } else {
                val query = searchQuery.trim().lowercase()
                languages.filter {
                    it.localizedName.lowercase().contains(query) ||
                            it.nativeName.lowercase().contains(query) ||
                            it.rawLanguageTag.lowercase().contains(query)
                }
            }
        }
    }

    fun save(selectedTag: String, selectedNumeral: NumeralSystem?) {
        val applied = appLocaleForLanguageChange(context, selectedTag, selectedNumeral)

        setAppLocale(context, applied)

        committed = applied.rawLanguageTag to applied.numeralSystem
    }

    val selectedTag = committed.first
    val selectedNumeral = committed.second

    Scaffold(
        contentWindowInsets = if (embedded) WindowInsets(0) else ScaffoldDefaults.contentWindowInsets,
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background),
        topBar = {
            AppBar(
                title = if (embedded) null else stringResource(R.string.strTitleAppLanguage),
                showNavigationIcon = !embedded,
                windowInsets = if (embedded) WindowInsets(0) else null,
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
            )
        },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(it),
            contentPadding = PaddingValues(
                top = 8.dp,
                bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (filteredLanguages.isNotEmpty()) {
                items(filteredLanguages, key = { it.rawLanguageTag }) { model ->
                    val isSelected = model.rawLanguageTag == selectedTag
                    val numeralItems = numeralSystemsForLanguage(model.language)

                    Column(Modifier.fillMaxWidth()) {
                        LanguageItem(
                            language = model,
                            isSelected = isSelected,
                            onSelect = {
                                if (!isSelected) {
                                    save(model.rawLanguageTag, numeralItems.firstOrNull()?.first)
                                }
                            },
                        )

                        if (isSelected && numeralItems.isNotEmpty()) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(start = 60.dp, end = 24.dp, bottom = 12.dp),
                            ) {
                                NumeralSystemChipRow(
                                    numeralItems = numeralItems,
                                    selected = selectedNumeral,
                                    onSelect = {
                                        save(selectedTag, it)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageItem(
    language: LanguageModel,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                onClick = onSelect
            )
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        RadioButton(
            selected = isSelected,
            onClick = onSelect,
            colors = RadioButtonDefaults.colors(
                selectedColor = colorScheme.primary,
                unselectedColor = colorScheme.onSurfaceVariant.alpha(0.4f)
            ),
            modifier = Modifier.size(20.dp)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = language.localizedName,
                style = typography.labelLarge,
                color = if (isSelected) colorScheme.primary else colorScheme.onSurface
            )

            if (language.nativeName != language.localizedName) {
                Text(
                    text = language.nativeName,
                    style = typography.bodyMedium,
                    color = (if (isSelected) colorScheme.primary else colorScheme.onSurface)
                        .alpha(0.7f),
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}


@Composable
private fun NumeralSystemChipRow(
    numeralItems: List<Pair<NumeralSystem, String>>,
    selected: NumeralSystem?,
    onSelect: (NumeralSystem) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        numeralItems.forEach { (system, name) ->
            Chip(
                selected = selected == system,
                label = { Text(name) },
                onClick = { onSelect(system) },
            )
        }
    }
}
