package com.furkancemalcaliskan.alkitab.compose.screens.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.furkancemalcaliskan.alkitab.compose.screens.settings.TafsirPickerContent
import com.furkancemalcaliskan.alkitab.viewModels.TafsirViewModel

@Composable
fun OnboardingTafsirPage(modifier: Modifier = Modifier) {
    val viewModel = viewModel<TafsirViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    TafsirPickerContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        modifier = modifier,
    )
}
