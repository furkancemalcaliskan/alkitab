package com.furkancemalcaliskan.alkitab.compose.components.importing

import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.furkancemalcaliskan.alkitab.R
import com.furkancemalcaliskan.alkitab.compose.components.common.AlertCard
import com.furkancemalcaliskan.alkitab.compose.components.common.AlertType
import com.furkancemalcaliskan.alkitab.utils.reader.importing.ImportFieldId
import com.furkancemalcaliskan.alkitab.utils.reader.translation.importLanguages
import com.furkancemalcaliskan.alkitab.utils.reader.translation.isCustomImportSlug
import com.furkancemalcaliskan.alkitab.utils.reader.translation.translationSlug
import java.text.Collator
import java.util.Locale

@Composable
fun translationImportFields() = listOf(
    ImportField(ImportFieldId.BOOK, stringResource(R.string.content_import_book_title), required = true),
    ImportField(ImportFieldId.AUTHOR, stringResource(R.string.content_import_author), required = true),
    ImportField(ImportFieldId.DISPLAY_NAME, stringResource(R.string.content_import_short_name), required = true),
    languageImportField(),
)

@Composable
fun tafsirImportFields() = listOf(
    ImportField(ImportFieldId.BOOK, stringResource(R.string.content_import_book_title), required = true),
    ImportField(ImportFieldId.AUTHOR, stringResource(R.string.content_import_author), required = true),
    languageImportField(),
)

@Composable
private fun languageImportField(): ImportField {
    val locale = LocalConfiguration.current.locales[0]
    val choices = remember(locale) {
        val collator = Collator.getInstance(locale)
        importLanguages().map { language ->
            val label = Locale.forLanguageTag(language.code).getDisplayLanguage(locale)
                .takeUnless { it.isBlank() || it.equals(language.code, ignoreCase = true) }
                ?: language.name

            ImportChoice(language.code, label, language.name)
        }.sortedWith { first, second -> collator.compare(first.label, second.label) }
    }

    return ImportField(
        id = ImportFieldId.LANG_CODE,
        label = stringResource(R.string.content_import_language),
        required = true,
        choices = choices,
    )
}

@Composable
fun TranslationImportDetails(
    values: Map<ImportFieldId, String>,
    existingSlugs: Set<String>,
) {
    val slug = translationSlug(
        values[ImportFieldId.LANG_CODE].orEmpty(),
        values[ImportFieldId.BOOK].orEmpty(),
    ) ?: return

    if (slug !in existingSlugs) return

    AlertCard(type = AlertType.Warning) {
        Text(
            text = stringResource(R.string.content_import_replace_translation),
            style = typography.bodyMedium,
        )
    }
}

@Composable
fun TafsirImportDetails(
    values: Map<ImportFieldId, String>,
    existingKeys: Set<String>,
) {
    val slug = translationSlug(
        values[ImportFieldId.LANG_CODE].orEmpty(),
        values[ImportFieldId.BOOK].orEmpty(),
    ) ?: return
    
    if (slug !in existingKeys || !isCustomImportSlug(slug)) return

    AlertCard(type = AlertType.Warning) {
        Text(
            text = stringResource(R.string.content_import_replace_tafsir),
            style = typography.bodyMedium,
        )
    }
}
