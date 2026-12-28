package com.alkitab.android.compose.screens.reader

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import com.alkitab.android.compose.theme.ReaderContentTheme
import com.alkitab.android.compose.theme.ReaderPalette
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.core.layout.WindowSizeClass
import com.alkitab.android.R
import com.alkitab.android.activities.ActivityTafsirForReader
import com.alkitab.android.components.reader.ChapterVersePair
import com.alkitab.android.compose.components.dialogs.SimpleTooltip
import com.alkitab.android.compose.components.dialogs.SimpleTooltipPosition
import com.alkitab.android.compose.components.player.MINI_PLAYER_HEIGHT
import com.alkitab.android.compose.components.player.MiniPlayerVisibility
import com.alkitab.android.compose.components.player.RecitationPlayerSheet
import com.alkitab.android.compose.components.player.RecitationPlayerVisibilityState
import com.alkitab.android.compose.components.player.rememberMiniPlayerVisibilityState
import com.alkitab.android.compose.components.reader.ReaderLayout
import com.alkitab.android.compose.components.reader.ReaderMode
import com.alkitab.android.compose.components.reader.ReadingLayout
import com.alkitab.android.compose.components.reader.ReaderProvider
import com.alkitab.android.compose.components.reader.dialogs.AutoScrollSheet
import com.alkitab.android.compose.components.reader.navigator.FullscreenReaderHeader
import com.alkitab.android.compose.components.reader.navigator.ReaderAppBar
import com.alkitab.android.compose.components.reader.navigator.ReaderNavigator
import com.alkitab.android.compose.components.reader.navigator.rememberAppBarDimensions
import com.alkitab.android.compose.theme.alpha
import com.alkitab.android.compose.utils.ThemeUtils
import com.alkitab.android.compose.utils.formattedStringResource
import com.alkitab.android.compose.utils.preferences.ReaderPreferences
import com.alkitab.android.utils.reader.ComposeUiConfig
import com.alkitab.android.utils.reader.LocalVerseActions
import com.alkitab.android.utils.reader.QuranScriptUtils
import com.alkitab.android.utils.reader.ReaderLaunchParams
import com.alkitab.android.utils.reader.factory.ReaderFactory
import com.alkitab.android.utils.univ.Keys
import com.alkitab.android.viewModels.ReaderViewModel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

private enum class ReaderFullscreenMode {
    Off,
    WithHeader,
    WithoutHeader;

    fun next(): ReaderFullscreenMode = when (this) {
        Off -> WithHeader
        WithHeader -> WithoutHeader
        WithoutHeader -> Off
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    params: ReaderLaunchParams,
    launchRequestKey: Any? = params.toInitSignature(),
) {
    val readerVm = viewModel<ReaderViewModel>()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val textMeasurer = rememberTextMeasurer()
    val readerPalette = ReaderPreferences.observeReaderPalette()
    val colors by rememberUpdatedState(readerPalette.colors ?: colorScheme)
    val type by rememberUpdatedState(MaterialTheme.typography)
    val density = LocalDensity.current

    val isAppDark = ThemeUtils.observeDarkTheme()
    val shouldKeepScreenOn = ReaderPreferences.observeKeepScreenOn()

    val scope = rememberCoroutineScope()

    var playerVerseSyncPref by readerVm.playerVerseSync
    var isSyncing by rememberSaveable { mutableStateOf(false) }
    val syncIndicatorLocked = playerVerseSyncPref && isSyncing

    val readerMode by readerVm.readerMode.collectAsStateWithLifecycle()
    val hasAvailableTranslation by readerVm.hasAvailableTranslation.collectAsStateWithLifecycle()
    LaunchedEffect(readerMode, hasAvailableTranslation) {
        if (readerMode == ReaderMode.Translation && hasAvailableTranslation == false) {
            readerVm.leaveUnavailableTranslationMode()
        }
    }
    val readingLayout = ReaderPreferences.observeReadingLayout()
    val usesFlowingPages = readerMode == ReaderMode.Translation ||
            (readerMode == ReaderMode.Reading && readingLayout == ReadingLayout.Flow)

    var fullscreenMode by rememberSaveable { mutableStateOf(ReaderFullscreenMode.Off) }
    val isFullscreen = fullscreenMode != ReaderFullscreenMode.Off
    var tajweedBarVisible by rememberSaveable { mutableStateOf(false) }

    val playerVisibilityState = rememberMiniPlayerVisibilityState(
        visibility = if (isFullscreen || tajweedBarVisible) {
            MiniPlayerVisibility.HIDDEN
        } else {
            MiniPlayerVisibility.HIDDEN_BY_DEFAULT
        }
    )

    val miniPlayerHeight = if (playerVisibilityState.isVisible) MINI_PLAYER_HEIGHT else 0.dp

    val showTwoPane = currentWindowAdaptiveInfoV2().windowSizeClass.isAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND,
        WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND,
    )

    var navigatorOpen by rememberSaveable(launchRequestKey) { mutableStateOf(false) }
    val wideNavigatorOpen = showTwoPane && !isFullscreen && navigatorOpen

    BackHandler(enabled = isFullscreen || wideNavigatorOpen) {
        if (wideNavigatorOpen) navigatorOpen = false else fullscreenMode = ReaderFullscreenMode.Off
    }

    var tafsirReturnVerse by rememberSaveable { mutableStateOf<ChapterVersePair?>(null) }
    val tafsirLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            val chapterNo = data.getIntExtra(Keys.READER_KEY_CHAPTER_NO, -1)
            val verseNo = data.getIntExtra(Keys.READER_KEY_VERSE_NO, -1)
            tafsirReturnVerse = ChapterVersePair(chapterNo, verseNo).takeIf { it.isValid }
        }
    }

    LaunchedEffect(launchRequestKey) {
        isSyncing = false
        readerVm.initReaderIfNeeded(params)
        snapshotFlow { tafsirReturnVerse }.filterNotNull().collect { verse ->
            readerVm.navigateToVerse(verse)
            if (tafsirReturnVerse == verse) tafsirReturnVerse = null
        }
    }

    ReaderProvider(
        onOpenTafsir = { chapterNo, verseNo ->
            tafsirLauncher.launch(
                ReaderFactory.prepareTafsirIntent(chapterNo, verseNo)
                    .setClass(context, ActivityTafsirForReader::class.java)
            )
        },
    ) {
        val verseActions = LocalVerseActions.current

        LaunchedEffect(lifecycleOwner, colors, type, density) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                readerVm.observeChanges(
                    uiConfig = ComposeUiConfig(
                        context = context,
                        colors = colors,
                        type = type,
                        textMeasurer = textMeasurer,
                        density = density,
                    ),
                    verseActions
                )
            }
        }

        val appBarDims = rememberAppBarDimensions()
        val density = LocalDensity.current

        val readerTopBarState = rememberTopAppBarState(
            initialHeightOffsetLimit = with(density) { -appBarDims.collapsibleHeight.toPx() },
        )
        val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(readerTopBarState)

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (shouldKeepScreenOn) Modifier.keepScreenOn() else Modifier)
                    .then(
                        if (!isFullscreen && !wideNavigatorOpen) Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                        else Modifier
                    ),
                topBar = {
                    if (!isFullscreen) {
                        ReaderAppBar(
                            readerVm = readerVm,
                            hasTranslation = hasAvailableTranslation == true,
                            isWideScreen = showTwoPane,
                            navigatorOpen = navigatorOpen,
                            onNavigatorOpenChange = { navigatorOpen = it },
                            scrollBehavior = scrollBehavior,
                        )
                    }
                },
                containerColor = if (isAppDark || usesFlowingPages) colorScheme.background
                else colorScheme.surface,
                contentWindowInsets = WindowInsets.systemBars.only(
                    WindowInsetsSides.Horizontal + WindowInsetsSides.Top
                ),
            ) { padding ->
                val chromeCollapsedFraction = scrollBehavior.state.collapsedFraction
                val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues()
                    .calculateBottomPadding()

                val bottomInset = readerBottomInset(
                    navBarBottomInset,
                    miniPlayerHeight,
                    chromeCollapsedFraction,
                )
                Box(Modifier.padding(padding).fillMaxSize()) {
                    ReaderContentColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = bottomInset)
                            .then(
                                if (wideNavigatorOpen) Modifier.semantics { hideFromAccessibility() }
                                else Modifier
                            ),
                        fullscreenMode = fullscreenMode,
                        readerPalette = readerPalette,
                        readerMode = readerMode,
                        readerVm = readerVm,
                        scrollBehavior = scrollBehavior,
                        onSyncStateChanged = { isSyncing = it },
                    )

                    if (wideNavigatorOpen) {
                        ReaderWideSidebar(readerVm, navBarBottomInset) { navigatorOpen = false }
                    }
                }
            }


            if (!wideNavigatorOpen) {
                ReaderCollapsedChrome(
                    readerVm = readerVm,
                    scrollBehavior = scrollBehavior,
                    miniPlayerHeight = miniPlayerHeight,
                    fullscreenMode = fullscreenMode,
                    onCycleFullscreen = { fullscreenMode = fullscreenMode.next() },
                    tajweedBarVisible = tajweedBarVisible,
                    onChangeTajweedBarVisible = { tajweedBarVisible = it },
                    playerVisibilityState = playerVisibilityState,
                    isSyncing = syncIndicatorLocked,
                    onSyncRequest = { forceJump ->
                        val willSync = !playerVerseSyncPref
                        playerVerseSyncPref = willSync

                        if (willSync || forceJump) {
                            scope.launch { readerVm.syncToPlayingVerse() }
                        }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderContentColumn(
    modifier: Modifier,
    fullscreenMode: ReaderFullscreenMode,
    readerPalette: ReaderPalette,
    readerMode: ReaderMode?,
    readerVm: ReaderViewModel,
    scrollBehavior: TopAppBarScrollBehavior,
    onSyncStateChanged: (Boolean) -> Unit,
) {
    Column(modifier = modifier) {
        if (fullscreenMode == ReaderFullscreenMode.WithHeader) {
            when (readerMode) {
                ReaderMode.Reading, ReaderMode.Translation -> FullscreenReaderHeader(readerVm = readerVm)
                ReaderMode.VerseByVerse, null -> {
                    val verse = readerVm.lastKnownVerse
                    Text(
                        text = verse?.let {
                            formattedStringResource(R.string.strLabelVerseWithChapNo, it.chapterNo, it.verseNo)
                        }.orEmpty(),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            HorizontalDivider(
                color = colorScheme.outlineVariant.copy(alpha = 0.4f),
            )
        }

        ReaderContentTheme(readerPalette) {
            val backgroundModifier = if (readerPalette.colors != null) {
                Modifier.background(colorScheme.background)
            } else {
                Modifier
            }
            Box(modifier = Modifier.fillMaxSize().then(backgroundModifier)) {
                ReaderLayout(
                    readerVm = readerVm,
                    nestedScrollConnection = scrollBehavior.nestedScrollConnection
                        .takeIf { fullscreenMode == ReaderFullscreenMode.Off },
                    onSyncStateChanged = onSyncStateChanged,
                )
            }
        }
    }
}

@Composable
private fun BoxScope.ReaderWideSidebar(
    readerVm: ReaderViewModel,
    bottomInset: Dp,
    onClose: () -> Unit,
) {
    Box(
        Modifier
            .align(Alignment.CenterEnd)
            .fillMaxHeight()
            .fillMaxWidth(0.5f)
            .background(colorScheme.scrim.alpha(0.5f))
            .clickable(
                onClickLabel = stringResource(R.string.strLabelClose),
                onClick = onClose,
            ),
    )

    Box(
        Modifier
            .align(Alignment.CenterStart)
            .fillMaxHeight()
            .fillMaxWidth(0.5f)
            .background(colorScheme.surfaceContainerLow)
            .padding(bottom = bottomInset),
    ) {
        ReaderNavigator(
            readerVm = readerVm,
            isInModal = false,
            onClose = onClose,
        )
    }
}

private fun readerBottomInset(
    navBarBottomInset: Dp,
    miniPlayerHeight: Dp,
    collapsedFraction: Float,
): Dp {
    return if (miniPlayerHeight > 0.dp) {
        (navBarBottomInset + miniPlayerHeight) * (1f - collapsedFraction)
    } else {
        navBarBottomInset
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BoxScope.ReaderCollapsedChrome(
    readerVm: ReaderViewModel,
    scrollBehavior: TopAppBarScrollBehavior,
    miniPlayerHeight: Dp,
    fullscreenMode: ReaderFullscreenMode,
    onCycleFullscreen: () -> Unit,
    tajweedBarVisible: Boolean,
    onChangeTajweedBarVisible: (Boolean) -> Unit,
    playerVisibilityState: RecitationPlayerVisibilityState,
    isSyncing: Boolean,
    onSyncRequest: (Boolean) -> Unit,
) {
    val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues()
        .calculateBottomPadding()
    val chromeCollapsedFraction = scrollBehavior.state.collapsedFraction

    FloatingBar(
        readerVm = readerVm,
        fullscreenMode = fullscreenMode,
        onCycleFullscreen = onCycleFullscreen,
        tajweedBarVisible = tajweedBarVisible,
        onChangeTajweedBarVisible = onChangeTajweedBarVisible,
        chromeCollapsedFraction = chromeCollapsedFraction,
        totalBottomOffset = readerBottomInset(
            navBarBottomInset,
            miniPlayerHeight,
            chromeCollapsedFraction,
        ),
    )

    RecitationPlayerSheet(
        collapsedBottomInset = navBarBottomInset,
        barsCollapsedFraction = chromeCollapsedFraction,
        playerVisibilityState = playerVisibilityState,
        isSyncing = isSyncing,
        onSyncRequest = onSyncRequest,
    )
}

@Composable
private fun BoxScope.FloatingBar(
    readerVm: ReaderViewModel,
    fullscreenMode: ReaderFullscreenMode,
    onCycleFullscreen: () -> Unit,
    tajweedBarVisible: Boolean,
    onChangeTajweedBarVisible: (Boolean) -> Unit,
    chromeCollapsedFraction: Float,
    totalBottomOffset: Dp
) {
    val readerMode by readerVm.readerMode.collectAsStateWithLifecycle()
    val readingLayout = ReaderPreferences.observeReadingLayout()
    var autoScrollSheetOpen by rememberSaveable { mutableStateOf(false) }
    var autoScrollSpeed by readerVm.autoScrollSpeed

    val isFullscreen = fullscreenMode != ReaderFullscreenMode.Off
    val hideControls = isFullscreen && autoScrollSpeed != null
    val floatingButtonsAlpha = if (isFullscreen) {
        if (tajweedBarVisible) 1f else 0.65f
    } else {
        (1f - chromeCollapsedFraction).coerceIn(0f, 1f)
    }

    val supportsAutoScroll = readerMode == ReaderMode.VerseByVerse ||
        readerMode == ReaderMode.Translation ||
        (readerMode == ReaderMode.Reading && readingLayout == ReadingLayout.Flow)

    LaunchedEffect(supportsAutoScroll) {
        if (!supportsAutoScroll) {
            autoScrollSpeed = null
            autoScrollSheetOpen = false
        }
    }

    val tajweedSupported = readerMode != ReaderMode.Translation &&
        ReaderPreferences.observeQuranScript() == QuranScriptUtils.SCRIPT_KFQPC_V4

    LaunchedEffect(tajweedSupported) {
        if (!tajweedSupported) {
            onChangeTajweedBarVisible(false)
        }
    }

    val rulesMap = remember {
        mapOf(
            Color(0xFF999999) to R.string.tajweed_silent_letter,
            Color(0xFFffc1e0) to R.string.tajweed_normal_madd,
            Color(0xFFff8e3b) to R.string.tajweed_separated_madd,
            Color(0xFFff5e8e) to R.string.tajweed_connected_madd,
            Color(0xFFe30000) to R.string.tajweed_necessary_madd,
            Color(0xFF26b55d) to R.string.tajweed_ghunna,
            Color(0xFF00deff) to R.string.tajweed_qalqala,
            Color(0xFF3c84d5) to R.string.tajweed_tafkhim,
        )
    }

    Column(
        Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = totalBottomOffset)
            .padding(
                horizontal = 12.dp,
                vertical = 6.dp
            ),
    ) {
        if (isFullscreen || floatingButtonsAlpha > 0.01f) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(floatingButtonsAlpha),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.weight(1f)) {
                    if (tajweedSupported && !hideControls) {
                        FloatingPillButton(
                            tooltip = stringResource(R.string.tajweedColors),
                            onClick = {
                                onChangeTajweedBarVisible(!tajweedBarVisible)
                            },
                        ) {
                            Text(stringResource(R.string.tajweedColors))
                            Icon(
                                painterResource(R.drawable.dr_icon_chevron_down),
                                contentDescription = null,
                                modifier = Modifier
                                    .rotate(if (tajweedBarVisible) 0f else 180f)
                                    .size(16.dp),
                            )
                        }
                    }
                }

                if (supportsAutoScroll && !hideControls) {
                    FloatingPillButton(
                        tooltip = stringResource(R.string.autoScroll),
                        onClick = { autoScrollSheetOpen = true },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.icon_scroll_down),
                            contentDescription = stringResource(R.string.autoScroll),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                val fullscreenLabel = stringResource(
                    when (fullscreenMode) {
                        ReaderFullscreenMode.Off -> R.string.enterFullscreen
                        ReaderFullscreenMode.WithHeader -> R.string.fullscreenHideReaderHeader
                        ReaderFullscreenMode.WithoutHeader -> R.string.exitFullscreen
                    }
                )
                FloatingPillButton(
                    tooltip = fullscreenLabel,
                    onClick = onCycleFullscreen,
                ) {
                    Icon(
                        painter = painterResource(
                            if (fullscreenMode == ReaderFullscreenMode.WithoutHeader) R.drawable.ic_shrink
                            else R.drawable.ic_expand
                        ),
                        contentDescription = fullscreenLabel,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        AnimatedVisibility(tajweedSupported && tajweedBarVisible) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (hideControls) 0.dp else 8.dp)
                    .shadow(4.dp, shape = shapes.large)
                    .background(
                        colorScheme.surfaceContainer,
                        shape = shapes.large
                    )
                    .border(
                        BorderStroke(1.dp, colorScheme.outlineVariant),
                        shape = shapes.large
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                rulesMap.forEach { (color, label) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            Modifier
                                .size(12.dp)
                                .background(color, shape = shapes.small)
                        )
                        Text(
                            stringResource(label),
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    AutoScrollSheet(
        readerVm = readerVm,
        isOpen = autoScrollSheetOpen,
    ) {
        autoScrollSheetOpen = false
    }
}

@Composable
private fun FloatingPillButton(
    tooltip: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    SimpleTooltip(
        text = tooltip,
        position = SimpleTooltipPosition.Above,
    ) {
        TextButton(
            onClick = onClick,
            modifier = modifier.height(32.dp),
            shape = shapes.extraLarge,
            colors = ButtonDefaults.textButtonColors(
                containerColor = colorScheme.surfaceContainer,
                contentColor = colorScheme.onSurface
            ),
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 2.dp
            ),
            contentPadding = PaddingValues(vertical = 0.dp, horizontal = 16.dp)
        ) {
            content()
        }
    }
}
