package sound.gplayeraudio.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.media3.session.MediaController
import kotlinx.coroutines.delay
import sound.gplayeraudio.model.*
import sound.gplayeraudio.ui.components.FloatingBottomIsland
import sound.gplayeraudio.ui.components.MiniPlayerBar
import sound.gplayeraudio.ui.screens.library.MediaLibraryScreen
import sound.gplayeraudio.ui.screens.playlists.PlaylistsScreen
import sound.gplayeraudio.ui.screens.settings.*
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainContainerScreen(
    selectedTab: MainTab,
    hasPermission: Boolean = true,
    onRequestPermissionAgain: () -> Unit = {},
    coverShape: CoverShape,
    onCoverShapeChanged: (CoverShape) -> Unit,
    rotatePlayerCover: Boolean,
    onRotatePlayerCoverChanged: (Boolean) -> Unit,
    playerMarquee: Boolean,
    onPlayerMarqueeChanged: (Boolean) -> Unit,
    showPlayerLyricsButton: Boolean,
    onShowPlayerLyricsButtonChanged: (Boolean) -> Unit,
    showPlayerQueueButton: Boolean,
    onShowPlayerQueueButtonChanged: (Boolean) -> Unit,
    framedPlayerControls: Boolean,
    onFramedPlayerControlsChanged: (Boolean) -> Unit,
    framedPlayerGrayFill: Boolean,
    onFramedPlayerGrayFillChanged: (Boolean) -> Unit,
    playerSliderStyle: PlayerSliderStyle,
    onPlayerSliderStyleChanged: (PlayerSliderStyle) -> Unit,
    onTabSelected: (MainTab) -> Unit,
    tracks: List<AudioTrack>,
    allTracks: List<AudioTrack> = tracks,
    listState: LazyListState,
    gridState: LazyGridState,
    isGridView: Boolean,
    onViewTypeChanged: (Boolean) -> Unit,
    onTrackSelected: (AudioTrack) -> Unit,
    onPlayPlaylistTracks: (List<AudioTrack>, Int) -> Unit,
    appLanguage: AppLanguage,
    onAppLanguageChanged: (AppLanguage) -> Unit,
    themeMode: AppThemeMode,
    onThemeModeChanged: (AppThemeMode) -> Unit,
    hideNavOnScroll: Boolean,
    onHideNavOnScrollChanged: (Boolean) -> Unit,
    hidePlayerOnScroll: Boolean,
    onHidePlayerOnScrollChanged: (Boolean) -> Unit,
    navScale: Float,
    onNavScaleChanged: (Float) -> Unit,
    showNavLabels: Boolean,
    onShowNavLabelsChanged: (Boolean) -> Unit,
    navSpringBounce: Boolean,
    onNavSpringBounceChanged: (Boolean) -> Unit,
    showNavSearchButton: Boolean,
    onShowNavSearchButtonChanged: (Boolean) -> Unit,
    showTrackCovers: Boolean,
    onShowTrackCoversChanged: (Boolean) -> Unit,
    showSearchButton: Boolean,
    onShowSearchButtonChanged: (Boolean) -> Unit,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    showRefreshButton: Boolean,
    onShowRefreshButtonChanged: (Boolean) -> Unit,
    autoRefreshLibrary: Boolean,
    onAutoRefreshLibraryChanged: (Boolean) -> Unit,
    isRefreshing: Boolean,
    onRefreshLibrary: () -> Unit,
    currentSortOrder: TrackSortOrder,
    onSortOrderChanged: (TrackSortOrder) -> Unit,
    activeTrackClickAction: ActiveTrackClickAction,
    onActiveTrackClickActionChanged: (ActiveTrackClickAction) -> Unit,
    activeTrack: AudioTrack?,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    onExpandPlayer: () -> Unit,
    onDismissPlayer: () -> Unit,
    onNextTrack: () -> Unit,
    onPreviousTrack: () -> Unit,
    mediaController: MediaController?,
    showMiniProgress: Boolean,
    onShowMiniProgressChanged: (Boolean) -> Unit,
    miniMarquee: Boolean,
    onMiniMarqueeChanged: (Boolean) -> Unit,
    miniTrackAnim: Boolean,
    onMiniTrackAnimChanged: (Boolean) -> Unit,
    showMiniSkipButtons: Boolean,
    onShowMiniSkipButtonsChanged: (Boolean) -> Unit,
    miniPlayerScale: Float,
    onMiniPlayerScaleChanged: (Float) -> Unit,
    isPlaylistsGridView: Boolean = false,
    onPlaylistsViewTypeChanged: (Boolean) -> Unit = {},
    addPlaylistButtonInHeader: Boolean = false,
    onAddPlaylistButtonInHeaderChanged: (Boolean) -> Unit = {},
    playlistActiveTrackClickAction: ActiveTrackClickAction = ActiveTrackClickAction.PAUSE_RESUME,
    onPlaylistActiveTrackClickActionChanged: (ActiveTrackClickAction) -> Unit = {},
    hideAutoPlaylists: Boolean = false,
    onHideAutoPlaylistsChanged: (Boolean) -> Unit = {},
) {

    var isThemeScreenOpen by remember { mutableStateOf(false) }
    var isLanguageScreenOpen by remember { mutableStateOf(false) }
    var isAboutScreenOpen by remember { mutableStateOf(false) }
    var isSupportScreenOpen by remember { mutableStateOf(false) }
    var isLibraryAppearanceOpen by remember { mutableStateOf(false) }
    var isPlaylistsAppearanceOpen by remember { mutableStateOf(false) }
    var isPlayerAppearanceOpen by remember { mutableStateOf(false) }
    var isMiniPlayerAppearanceOpen by remember { mutableStateOf(false) }
    var isNavigationAppearanceOpen by remember { mutableStateOf(false) }
    var isEqualizerScreenOpen by remember { mutableStateOf(false) }
    var isSearchActive by remember { mutableStateOf(false) }

    val isAnySubScreenOpen = isThemeScreenOpen ||
            isLanguageScreenOpen ||
            isAboutScreenOpen ||
            isSupportScreenOpen ||
            isLibraryAppearanceOpen ||
            isPlaylistsAppearanceOpen ||
            isPlayerAppearanceOpen ||
            isMiniPlayerAppearanceOpen ||
            isNavigationAppearanceOpen ||
            isEqualizerScreenOpen

    LaunchedEffect(showSearchButton, showNavSearchButton) {
        if (!showSearchButton && !showNavSearchButton && isSearchActive) {
            isSearchActive = false
            onSearchQueryChanged("")
        }
    }

    val settingsScrollState = rememberScrollState()
    var isScrollingDown by remember { mutableStateOf(false) }
    var isPlaylistsScrollingDown by remember { mutableStateOf(false) }

    val scrollPosition by remember(selectedTab, isGridView, gridState, listState, settingsScrollState) {
        derivedStateOf {
            when (selectedTab) {
                MainTab.LIBRARY -> {
                    if (isGridView) {
                        gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset
                    } else {
                        listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
                    }
                }
                MainTab.PLAYLISTS -> 0 to 0
                MainTab.SETTINGS -> {
                    0 to settingsScrollState.value
                }
            }
        }
    }
    val (currentIndex, currentOffset) = scrollPosition

    var prevTab by remember { mutableStateOf(selectedTab) }
    var prevIndex by remember { mutableIntStateOf(currentIndex) }
    var prevOffset by remember { mutableIntStateOf(currentOffset) }
    var miniProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, activeTrack?.id, showMiniProgress, mediaController) {
        if (!showMiniProgress || activeTrack == null) {
            miniProgress = 0f
            return@LaunchedEffect
        }
        while (true) {
            mediaController?.let { controller ->
                val dur = controller.duration.takeIf { it > 0 } ?: activeTrack.duration
                if (dur > 0) {
                    miniProgress = (controller.currentPosition.toFloat() / dur).coerceIn(0f, 1f)
                }
            }
            if (!isPlaying) break
            delay(300)
        }
    }

    LaunchedEffect(currentIndex, currentOffset, selectedTab) {
        if (selectedTab != prevTab) {
            isScrollingDown = false
            isPlaylistsScrollingDown = false
            if (selectedTab != MainTab.LIBRARY && isSearchActive) {
                isSearchActive = false
                onSearchQueryChanged("")
            }
            prevTab = selectedTab
            prevIndex = currentIndex
            prevOffset = currentOffset
            return@LaunchedEffect
        }
        if (selectedTab == MainTab.PLAYLISTS) return@LaunchedEffect

        if (currentIndex != prevIndex) {
            isScrollingDown = currentIndex > prevIndex
        } else if (currentOffset != prevOffset) {
            if (abs(currentOffset - prevOffset) > 10) {
                isScrollingDown = currentOffset > prevOffset
            }
        }
        prevIndex = currentIndex
        prevOffset = currentOffset
    }

    val isAtTop = selectedTab != MainTab.PLAYLISTS && currentIndex == 0 && currentOffset == 0
    val effectiveScrollingDown = if (selectedTab == MainTab.PLAYLISTS) {
        isPlaylistsScrollingDown
    } else {
        isScrollingDown && !isAtTop
    }
    val shouldHideNav = isAnySubScreenOpen || (hideNavOnScroll && effectiveScrollingDown)
    val shouldHidePlayer = isAnySubScreenOpen || (hidePlayerOnScroll && effectiveScrollingDown)


    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                if (targetState.ordinal > initialState.ordinal) {
                    (slideInHorizontally(animationSpec = tween(250)) { width -> width / 3 } + fadeIn(tween(250)))
                        .togetherWith(slideOutHorizontally(animationSpec = tween(250)) { width -> -width / 3 } + fadeOut(tween(200)))
                } else {
                    (slideInHorizontally(animationSpec = tween(250)) { width -> -width / 3 } + fadeIn(tween(250)))
                        .togetherWith(slideOutHorizontally(animationSpec = tween(250)) { width -> width / 3 } + fadeOut(tween(200)))
                }
            },
            label = "TabTransitionAnimation"
        ) { currentTab ->
            when (currentTab) {
                MainTab.LIBRARY -> {
                    MediaLibraryScreen(
                        tracks = tracks,
                        activeTrack = activeTrack,
                        hasPermission = hasPermission,
                        listState = listState,
                        gridState = gridState,
                        isGridView = isGridView,
                        showTrackCovers = showTrackCovers,
                        showSearchButton = showSearchButton,
                        isSearchActive = isSearchActive,
                        onSearchActiveChanged = { isSearchActive = it },
                        searchQuery = searchQuery,
                        onSearchQueryChanged = onSearchQueryChanged,
                        showRefreshButton = showRefreshButton,
                        isRefreshing = isRefreshing,
                        onRefreshClick = onRefreshLibrary,
                        currentSortOrder = currentSortOrder,
                        onSortOrderChanged = onSortOrderChanged,
                        onViewTypeChanged = onViewTypeChanged,
                        onTrackSelected = onTrackSelected,
                        onRequestPermissionAgain = onRequestPermissionAgain
                    )
                }
                MainTab.PLAYLISTS -> {
                    PlaylistsScreen(
                        allTracks = allTracks,
                        activeTrack = activeTrack,
                        showTrackCovers = showTrackCovers,
                        hasMiniPlayer = activeTrack != null && !shouldHidePlayer,
                        appLanguage = appLanguage,
                        isGridView = isPlaylistsGridView,
                        hideAutoPlaylists = hideAutoPlaylists,
                        onViewTypeChanged = onPlaylistsViewTypeChanged,
                        addPlaylistButtonInHeader = addPlaylistButtonInHeader,
                        onPlayTracksList = onPlayPlaylistTracks,
                        onScrollDirectionChanged = { scrollingDown ->
                            isPlaylistsScrollingDown = scrollingDown
                        }
                    )
                }

                MainTab.SETTINGS -> {
                    SettingsScreen(
                        currentTheme = themeMode,
                        currentLanguage = appLanguage,
                        onOpenThemeSettings = { isThemeScreenOpen = true },
                        onOpenLanguageSettings = { isLanguageScreenOpen = true },
                        onOpenPlayerAppearance = { isPlayerAppearanceOpen = true },
                        onOpenNavigationAppearance = { isNavigationAppearanceOpen = true },
                        onOpenEqualizer = { isEqualizerScreenOpen = true },
                        onOpenMiniPlayerAppearance = { isMiniPlayerAppearanceOpen = true },
                        onOpenLibraryAppearance = { isLibraryAppearanceOpen = true },
                        onOpenAbout = { isAboutScreenOpen = true },
                        scrollState = settingsScrollState,
                        onOpenPlaylistsAppearance = { isPlaylistsAppearanceOpen = true },
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedVisibility(
                visible = activeTrack != null && !shouldHidePlayer,
                enter = slideInVertically(animationSpec = tween(250)) { it * 2 } + fadeIn(tween(200)),
                exit = slideOutVertically(animationSpec = tween(250)) { it * 2 } + fadeOut(tween(200))
            ) {
                if (activeTrack != null) {
                    MiniPlayerBar(
                        track = activeTrack,
                        isPlaying = isPlaying,
                        progress = miniProgress,
                        showProgress = showMiniProgress,
                        useMarquee = miniMarquee,
                        animateTrackChange = miniTrackAnim,
                        showSkipButtons = showMiniSkipButtons,
                        scale = miniPlayerScale,
                        showCover = showTrackCovers,
                        onTogglePlayPause = onTogglePlayPause,
                        onClick = onExpandPlayer,
                        onDismiss = onDismissPlayer,
                        onNext = onNextTrack,
                        onPrevious = onPreviousTrack
                    )
                }
            }
            AnimatedVisibility(
                visible = !shouldHideNav,
                enter = slideInVertically(animationSpec = tween(250)) { it * 2 } + fadeIn(tween(200)),
                exit = slideOutVertically(animationSpec = tween(250)) { it * 2 } + fadeOut(tween(200))
            ) {
                FloatingBottomIsland(
                    selectedTab = selectedTab,
                    onTabSelected = { targetTab ->
                        if (targetTab != MainTab.LIBRARY && isSearchActive) {
                            isSearchActive = false
                            onSearchQueryChanged("")
                        }
                        onTabSelected(targetTab)
                    },
                    scale = navScale,
                    showLabels = showNavLabels,
                    springBounce = navSpringBounce,
                    showSearchButton = showNavSearchButton,
                    isSearchActive = isSearchActive && selectedTab == MainTab.LIBRARY,
                    onSearchClick = {
                        if (selectedTab != MainTab.LIBRARY) {
                            onTabSelected(MainTab.LIBRARY)
                            isSearchActive = true
                        } else {
                            val nextState = !isSearchActive
                            isSearchActive = nextState
                            if (!nextState) onSearchQueryChanged("")
                        }
                    }
                )
            }
        }
        AnimatedVisibility(
            visible = isThemeScreenOpen,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)),
            modifier = Modifier.fillMaxSize()
        ) {
            ThemeSelectionScreen(
                currentTheme = themeMode,
                onThemeSelected = { onThemeModeChanged(it) },
                onBack = { isThemeScreenOpen = false }
            )
        }
        AnimatedVisibility(
            visible = isLibraryAppearanceOpen,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)),
            modifier = Modifier.fillMaxSize()
        ) {
            LibraryAppearanceScreen(
                showTrackCovers = showTrackCovers,
                onShowTrackCoversChanged = onShowTrackCoversChanged,
                showSearchButton = showSearchButton,
                onShowSearchButtonChanged = onShowSearchButtonChanged,
                showRefreshButton = showRefreshButton,
                onShowRefreshButtonChanged = onShowRefreshButtonChanged,
                autoRefreshLibrary = autoRefreshLibrary,
                onAutoRefreshLibraryChanged = onAutoRefreshLibraryChanged,
                activeTrackClickAction = activeTrackClickAction,
                onActiveTrackClickActionChanged = onActiveTrackClickActionChanged,
                appLanguage = appLanguage,
                onBack = { isLibraryAppearanceOpen = false }
            )
        }
        AnimatedVisibility(
            visible = isPlaylistsAppearanceOpen,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)),
            modifier = Modifier.fillMaxSize()
        ) {
            PlaylistsAppearanceScreen(
                addPlaylistButtonInHeader = addPlaylistButtonInHeader,
                onAddPlaylistButtonInHeaderChanged = onAddPlaylistButtonInHeaderChanged,
                hideAutoPlaylists = hideAutoPlaylists,
                onHideAutoPlaylistsChanged = onHideAutoPlaylistsChanged,
                activeTrackClickAction = playlistActiveTrackClickAction,
                onActiveTrackClickActionChanged = onPlaylistActiveTrackClickActionChanged,
                onBack = { isPlaylistsAppearanceOpen = false }
            )
        }
        AnimatedVisibility(
            visible = isMiniPlayerAppearanceOpen,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)),
            modifier = Modifier.fillMaxSize()
        ) {
            MiniPlayerAppearanceScreen(
                hidePlayerOnScroll = hidePlayerOnScroll,
                onHidePlayerOnScrollChanged = onHidePlayerOnScrollChanged,
                showProgress = showMiniProgress,
                onShowProgressChanged = onShowMiniProgressChanged,
                useMarquee = miniMarquee,
                onUseMarqueeChanged = onMiniMarqueeChanged,
                animateTrackChange = miniTrackAnim,
                onAnimateTrackChangeChanged = onMiniTrackAnimChanged,
                showSkipButtons = showMiniSkipButtons,
                onShowSkipButtonsChanged = onShowMiniSkipButtonsChanged,
                scale = miniPlayerScale,
                onScaleChanged = onMiniPlayerScaleChanged,
                onBack = { isMiniPlayerAppearanceOpen = false }
            )
        }
        AnimatedVisibility(
            visible = isPlayerAppearanceOpen,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)),
            modifier = Modifier.fillMaxSize()
        ) {
            PlayerAppearanceScreen(
                currentStyle = playerSliderStyle,
                onStyleSelected = onPlayerSliderStyleChanged,
                currentShape = coverShape,
                onShapeSelected = onCoverShapeChanged,
                rotateCover = rotatePlayerCover,
                onRotateCoverChanged = onRotatePlayerCoverChanged,
                useMarquee = playerMarquee,
                onUseMarqueeChanged = onPlayerMarqueeChanged,
                showLyricsButton = showPlayerLyricsButton,
                onShowLyricsButtonChanged = onShowPlayerLyricsButtonChanged,
                showQueueButton = showPlayerQueueButton,
                onShowQueueButtonChanged = onShowPlayerQueueButtonChanged,
                framedControls = framedPlayerControls,
                onFramedControlsChanged = onFramedPlayerControlsChanged,
                framedGrayFill = framedPlayerGrayFill,
                onFramedGrayFillChanged = onFramedPlayerGrayFillChanged,
                appLanguage = appLanguage,
                onBack = { isPlayerAppearanceOpen = false }
            )
        }
        AnimatedVisibility(
            visible = isNavigationAppearanceOpen,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)),
            modifier = Modifier.fillMaxSize()
        ) {
            NavigationAppearanceScreen(
                hideNavOnScroll = hideNavOnScroll,
                onHideNavOnScrollChanged = onHideNavOnScrollChanged,
                navScale = navScale,
                onNavScaleChanged = onNavScaleChanged,
                showNavLabels = showNavLabels,
                onShowNavLabelsChanged = onShowNavLabelsChanged,
                springBounce = navSpringBounce,
                onSpringBounceChanged = onNavSpringBounceChanged,
                showNavSearchButton = showNavSearchButton,
                onShowNavSearchButtonChanged = onShowNavSearchButtonChanged,
                appLanguage = appLanguage,
                onBack = { isNavigationAppearanceOpen = false }
            )
        }
        AnimatedVisibility(
            visible = isEqualizerScreenOpen,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)),
            modifier = Modifier.fillMaxSize()
        ) {
            EqualizerScreen(
                appLanguage = appLanguage,
                onBack = { isEqualizerScreenOpen = false }
            )
        }
        AnimatedVisibility(
            visible = isLanguageScreenOpen,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)),
            modifier = Modifier.fillMaxSize()
        ) {
            LanguageSelectionScreen(
                currentLanguage = appLanguage,
                onLanguageSelected = { onAppLanguageChanged(it) },
                onBack = { isLanguageScreenOpen = false }
            )
        }
        AnimatedVisibility(
            visible = isAboutScreenOpen,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)),
            modifier = Modifier.fillMaxSize()
        ) {
            AboutAppScreen(
                currentLanguage = appLanguage,
                onBack = { isAboutScreenOpen = false },
                onOpenSupport = { isSupportScreenOpen = true }
            )
        }
        AnimatedVisibility(
            visible = isSupportScreenOpen,
            enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)),
            exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)),
            modifier = Modifier.fillMaxSize()
        ) {
            SupportScreen(
                onBack = { isSupportScreenOpen = false }
            )
        }
    }
}