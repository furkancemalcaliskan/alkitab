package com.furkancemalcaliskan.alkitab.compose.screens.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.furkancemalcaliskan.alkitab.R
import com.furkancemalcaliskan.alkitab.compose.components.common.IconButton
import com.furkancemalcaliskan.alkitab.compose.components.common.SearchTextField
import com.furkancemalcaliskan.alkitab.compose.screens.settings.TranslationPickerContent
import com.furkancemalcaliskan.alkitab.viewModels.TranslationDownloadEvent
import com.furkancemalcaliskan.alkitab.viewModels.TranslationDownloadViewModel
import com.furkancemalcaliskan.alkitab.viewModels.TranslationEvent
import com.furkancemalcaliskan.alkitab.viewModels.TranslationViewModel

@Composable
fun OnboardingTranslationsPage(modifier: Modifier = Modifier) {
    val selectionVm = viewModel<TranslationViewModel>()
    val downloadVm = viewModel<TranslationDownloadViewModel>()
    val download by downloadVm.uiState.collectAsState()

    Column(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchTextField(
                value = download.searchQuery,
                onValueChange = { downloadVm.onEvent(TranslationDownloadEvent.Search(it)) },
                modifier = Modifier.weight(1f),
                placeholder = stringResource(R.string.strHintSearch),
                singleLine = true,
            )
            IconButton(painterResource(R.drawable.dr_icon_refresh)) {
                selectionVm.onEvent(TranslationEvent.Refresh)
                downloadVm.onEvent(TranslationDownloadEvent.Refresh)
            }
        }
        TranslationPickerContent(selectionVm, downloadVm, Modifier.weight(1f))
    }
}
