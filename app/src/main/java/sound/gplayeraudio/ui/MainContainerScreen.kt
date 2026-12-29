package sound.gplayeraudio.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import androidx.media3.session.MediaController
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import sound.gplayeraudio.MusicFolderInfo
import sound.gplayeraudio.R
import sound.gplayeraudio.audio.PlaybackManager
import sound.gplayeraudio.data.AppSettings
import sound.gplayeraudio.data.SettingsRepository
import sound.gplayeraudio.model.*
import sound.gplayeraudio.ui.components.AppNavigationDrawerSheet
import sound.gplayeraudio.ui.components.ClassicBottomNavBar
import sound.gplayeraudio.ui.components.FloatingBottomIsland
import sound.gplayeraudio.ui.components.MiniPlayerBar
import sound.gplayeraudio.ui.screens.library.MediaLibraryScreen
import sound.gplayeraudio.ui.screens.playlist.PlaylistsScreen
import sound.gplayeraudio.ui.screens.settings.*
import sound.gplayeraudio.ui.theme.appString
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
private enum class SettingsSubScreen {
    THEME,
    LANGUAGE,
    ABOUT,
    SUPPORT,
    LIBRARY_APPEARANCE,
    PLAYLISTS_APPEARANCE,
    PLAYER_APPEARANCE,
    MINI_PLAYER_APPEARANCE,
    NAVIGATION_APPEARANCE,
    APP_ICON,
    FILES_LIBRARY,
    EQUALIZER,
    HEADSET_BLUETOOTH,
    NOTIFICATIONS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainContainerScreen(
    settings: AppSettings,
    selectedTab: MainTab,
    hasPermission: Boolean = true,
    onRequestPermissionAgain: () -> Unit = {},
    onTabSelected: (MainTab) -> Unit,
    tracks: List<AudioTrack>,
    allTracks: List<AudioTrack> = tracks,
    listState: LazyListState,
    gridState: LazyGridState,
    onTrackSelected: (AudioTrack) -> Unit,
    onPlayPlaylistTracks: (List<AudioTrack>, Int) -> Unit,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    isRefreshing: Boolean,
    onRefreshLibrary: () -> Unit,
    onSortOrderChanged: (TrackSortOrder) -> Unit,
    activeTrack: AudioTrack?,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    onExpandPlayer: () -> Unit,
    onDismissPlayer: () -> Unit,
    onNextTrack: () -> Unit,
    onPreviousTrack: () -> Unit,
    mediaController: MediaController?,
    availableFolders: List<MusicFolderInfo> = emptyList(),
) {
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var subScreenStack by rememberSaveable { mutableStateOf(emptyList<SettingsSubScreen>()) }
    val currentSubScreen = subScreenStack.lastOrNull()
    val isAnySubScreenOpen = subScreenStack.isNotEmpty()

    val openSubScreen: (SettingsSubScreen) -> Unit = { screen ->
        if (currentSubScreen != screen) {
            subScreenStack = subScreenStack + screen
        }
    }
    val closeTopSubScreen: () -> Unit = {
        if (subScreenStack.isNotEmpty()) {
            subScreenStack = subScreenStack.dropLast(1)
        }
    }


    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()

    LaunchedEffect(settings.navigationStyle, isAnySubScreenOpen) {
        if ((settings.navigationStyle != NavigationStyle.DRAWER || isAnySubScreenOpen) && drawerState.isOpen) {
            drawerState.close()
        }
    }

    BackHandler(enabled = drawerState.isOpen || isAnySubScreenOpen) {
        if (drawerState.isOpen) {
            drawerScope.launch { drawerState.close() }
        } else {
            closeTopSubScreen()
        }
    }



    LaunchedEffect(settings.showSearchButton, settings.showNavSearchButton) {
        if (!settings.showSearchButton && !settings.showNavSearchButton && isSearchActive) {
            isSearchActive = false
            onSearchQueryChanged("")
        }
    }

    val settingsScrollState = rememberScrollState()
    var isScrollingDown by remember { mutableStateOf(false) }
    var isPlaylistsScrollingDown by remember { mutableStateOf(false) }
    var isAtTop by remember { mutableStateOf(true) }
    var miniProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, activeTrack?.id, settings.showMiniProgress, mediaController) {
        if (!settings.showMiniProgress || activeTrack == null) {
            miniProgress = 0f
            return@LaunchedEffect
        }
        while (true) {
            mediaController?.let { controller ->
                runCatching {
                    val dur = controller.duration.takeIf { it > 0 } ?: activeTrack.duration
                    if (dur > 0) {
                        miniProgress = (controller.currentPosition.toFloat() / dur).coerceIn(0f, 1f)
                    }
                }
            }
            if (!isPlaying) break
            delay(300.milliseconds)
        }
    }


    LaunchedEffect(selectedTab, settings.isGridView, gridState, listState, settingsScrollState) {
        var prevIndex = 0
        var prevOffset = 0
        var isFirstEmission = true

        isScrollingDown = false
        isPlaylistsScrollingDown = false
        if (selectedTab != MainTab.LIBRARY && isSearchActive) {
            isSearchActive = false
            onSearchQueryChanged("")
        }

        if (selectedTab == MainTab.PLAYLISTS) {
            isAtTop = false
            return@LaunchedEffect
        }

        snapshotFlow {
            when (selectedTab) {
                MainTab.LIBRARY -> {
                    if (settings.isGridView) {
                        gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset
                    } else {
                        listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
                    }
                }
                MainTab.SETTINGS -> 0 to settingsScrollState.value
                MainTab.PLAYLISTS -> 0 to 0
            }
        }
            .distinctUntilChanged()
            .collect { [currentIndex, currentOffset] ->
                isAtTop = currentIndex == 0 && currentOffset == 0
                if (isFirstEmission) {
                    isFirstEmission = false
                    prevIndex = currentIndex
                    prevOffset = currentOffset
                    return@collect
                }
                if (currentIndex != prevIndex) {
                    isScrollingDown = currentIndex > prevIndex
                } else if (abs(currentOffset - prevOffset) > 10) {
                    isScrollingDown = currentOffset > prevOffset
                }
                prevIndex = currentIndex
                prevOffset = currentOffset
            }
    }
    val effectiveScrollingDown = if (selectedTab == MainTab.PLAYLISTS) {
        isPlaylistsScrollingDown
    } else {
        isScrollingDown && !isAtTop
    }
    val shouldHideNav = isAnySubScreenOpen ||
            settings.navigationStyle == NavigationStyle.DRAWER ||
            (settings.hideNavOnScroll && effectiveScrollingDown)
    val shouldHidePlayer = isAnySubScreenOpen || (settings.hidePlayerOnScroll && effectiveScrollingDown)
    val openDrawerCallback: (() -> Unit)? = if (settings.navigationStyle == NavigationStyle.DRAWER) {
        { drawerScope.launch { drawerState.open() } }
    } else {
        null
    }
    val handleTabSwitch: (MainTab) -> Unit = { targetTab ->
        if (targetTab != MainTab.LIBRARY && isSearchActive) {
            isSearchActive = false
            onSearchQueryChanged("")
        }
        onTabSelected(targetTab)
    }
    val handleNavSearchToggle: () -> Unit = {
        if (selectedTab != MainTab.LIBRARY) {
            onTabSelected(MainTab.LIBRARY)
            isSearchActive = true
        } else {
            val nextState = !isSearchActive
            isSearchActive = nextState
            if (!nextState) onSearchQueryChanged("")
        }
    }
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = settings.navigationStyle == NavigationStyle.DRAWER && !isAnySubScreenOpen,
        drawerContent = {
            if (settings.navigationStyle == NavigationStyle.DRAWER) {
                AppNavigationDrawerSheet(
                    selectedTab = selectedTab,
                    onTabSelected = { targetTab ->
                        drawerScope.launch { drawerState.close() }
                        handleTabSwitch(targetTab)
                    },
                    showSearchItem = settings.showNavSearchButton,
                    isSearchActive = isSearchActive && selectedTab == MainTab.LIBRARY,
                    onSearchClick = {
                        drawerScope.launch { drawerState.close() }
                        handleNavSearchToggle()
                    }
                )
            }
        }
    ) {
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
                            useShapedPlaceholders = settings.useShapedPlaceholders,
                            gridState = gridState,
                            isGridView = settings.isGridView,
                            showTrackCovers = settings.showTrackCovers,
                            showSearchButton = settings.showSearchButton,
                            isSearchActive = isSearchActive,
                            onSearchActiveChanged = { isSearchActive = it },
                            searchQuery = searchQuery,
                            onSearchQueryChanged = onSearchQueryChanged,
                            showRefreshButton = settings.showRefreshButton,
                            isRefreshing = isRefreshing,
                            onRefreshClick = onRefreshLibrary,
                            currentSortOrder = settings.trackSortOrder,
                            onSortOrderChanged = onSortOrderChanged,
                            onViewTypeChanged = SettingsRepository::setIsGridView,
                            onTrackSelected = onTrackSelected,
                            onRequestPermissionAgain = onRequestPermissionAgain,
                            onOpenDrawer = openDrawerCallback
                        )
                    }
                    MainTab.PLAYLISTS -> {
                        PlaylistsScreen(
                            allTracks = allTracks,
                            activeTrack = activeTrack,
                            showTrackCovers = settings.showTrackCovers,
                            useShapedPlaceholders = settings.usePlaylistShapedPlaceholders,
                            hasMiniPlayer = activeTrack != null && !shouldHidePlayer,
                            appLanguage = settings.appLanguage,
                            isGridView = settings.isPlaylistsGridView,
                            hideAutoPlaylists = settings.hideAutoPlaylists,
                            onViewTypeChanged = SettingsRepository::setIsPlaylistsGridView,
                            addPlaylistButtonInHeader = settings.addPlaylistButtonInHeader,
                            onPlayTracksList = onPlayPlaylistTracks,
                            onScrollDirectionChanged = { scrollingDown ->
                                isPlaylistsScrollingDown = scrollingDown
                            },
                            onOpenDrawer = openDrawerCallback
                        )
                    }
                    MainTab.SETTINGS -> {
                        SettingsScreen(
                            currentTheme = settings.themeMode,
                            currentLanguage = settings.appLanguage,
                            onOpenThemeSettings = { openSubScreen(SettingsSubScreen.THEME) },
                            onOpenLanguageSettings = { openSubScreen(SettingsSubScreen.LANGUAGE) },
                            onOpenPlayerAppearance = { openSubScreen(SettingsSubScreen.PLAYER_APPEARANCE) },
                            onOpenNavigationAppearance = { openSubScreen(SettingsSubScreen.NAVIGATION_APPEARANCE) },
                            onOpenEqualizer = { openSubScreen(SettingsSubScreen.EQUALIZER) },
                            onOpenHeadsetBluetooth = { openSubScreen(SettingsSubScreen.HEADSET_BLUETOOTH) },
                            onOpenMiniPlayerAppearance = { openSubScreen(SettingsSubScreen.MINI_PLAYER_APPEARANCE) },
                            onOpenLibraryAppearance = { openSubScreen(SettingsSubScreen.LIBRARY_APPEARANCE) },
                            onOpenAbout = { openSubScreen(SettingsSubScreen.ABOUT) },
                            scrollState = settingsScrollState,
                            onOpenNotifications = { openSubScreen(SettingsSubScreen.NOTIFICATIONS) },
                            currentAppIcon = settings.appIconType,
                            onOpenFilesLibrary = { openSubScreen(SettingsSubScreen.FILES_LIBRARY) },
                            onOpenAppIconSettings = { openSubScreen(SettingsSubScreen.APP_ICON) },
                            onOpenPlaylistsAppearance = { openSubScreen(SettingsSubScreen.PLAYLISTS_APPEARANCE) },
                            onOpenDrawer = openDrawerCallback
                        )
                    }
                }
            }
            when (settings.navigationStyle) {
                NavigationStyle.CAPSULE -> {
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
                                    showProgress = settings.showMiniProgress,
                                    useMarquee = settings.miniMarquee,
                                    animateTrackChange = settings.miniTrackAnim,
                                    showSkipButtons = settings.showMiniSkipButtons,
                                    scale = settings.miniPlayerScale,
                                    showCover = settings.showTrackCovers,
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
                                onTabSelected = handleTabSwitch,
                                scale = settings.navScale,
                                showLabels = settings.showNavLabels,
                                springBounce = settings.navSpringBounce,
                                showSearchButton = settings.showNavSearchButton,
                                isSearchActive = isSearchActive && selectedTab == MainTab.LIBRARY,
                                onSearchClick = handleNavSearchToggle,
                            )
                        }
                    }
                }
                NavigationStyle.BOTTOM_BAR -> {
                    val isMiniPlayerVisible = activeTrack != null && !shouldHidePlayer
                    val isSearchButtonVisible = !shouldHideNav && settings.showNavSearchButton
                    Column(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (isMiniPlayerVisible || isSearchButtonVisible) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                                    .then(if (shouldHideNav) Modifier.navigationBarsPadding() else Modifier),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = isMiniPlayerVisible,
                                        enter = slideInVertically(animationSpec = tween(250)) { it * 2 } + fadeIn(tween(200)),
                                        exit = slideOutVertically(animationSpec = tween(250)) { it * 2 } + fadeOut(tween(200))
                                    ) {
                                        if (activeTrack != null) {
                                            MiniPlayerBar(
                                                track = activeTrack,
                                                isPlaying = isPlaying,
                                                progress = miniProgress,
                                                showProgress = settings.showMiniProgress,
                                                useMarquee = settings.miniMarquee,
                                                animateTrackChange = settings.miniTrackAnim,
                                                showSkipButtons = settings.showMiniSkipButtons,
                                                scale = settings.miniPlayerScale,
                                                showCover = settings.showTrackCovers,
                                                onTogglePlayPause = onTogglePlayPause,
                                                onClick = onExpandPlayer,
                                                onDismiss = onDismissPlayer,
                                                onNext = onNextTrack,
                                                onPrevious = onPreviousTrack
                                            )
                                        }
                                    }
                                }
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = isSearchButtonVisible,
                                    enter = slideInVertically(animationSpec = tween(250)) { it * 2 } + fadeIn(tween(200)),
                                    exit = slideOutVertically(animationSpec = tween(250)) { it * 2 } + fadeOut(tween(200))
                                ) {
                                    val isSearchHighlighted = isSearchActive && selectedTab == MainTab.LIBRARY
                                    val searchBg = if (isSearchHighlighted) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                    val searchTint = if (isSearchHighlighted) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Box(
                                        modifier = Modifier
                                            .padding(end = 20.dp)
                                            .size(62.dp)
                                            .shadow(
                                                elevation = 8.dp,
                                                shape = RoundedCornerShape(18.dp)
                                            )
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(searchBg)
                                            .border(
                                                1.dp,
                                                MaterialTheme.colorScheme.surfaceVariant,
                                                RoundedCornerShape(18.dp)
                                            )
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = handleNavSearchToggle
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = appString(R.string.search_tracks),
                                            tint = searchTint,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }
                        }
                        AnimatedVisibility(
                            visible = !shouldHideNav,
                            enter = slideInVertically(animationSpec = tween(250)) { it } + fadeIn(tween(200)),
                            exit = slideOutVertically(animationSpec = tween(250)) { it } + fadeOut(tween(200))
                        ) {
                            ClassicBottomNavBar(
                                selectedTab = selectedTab,
                                onTabSelected = handleTabSwitch,
                                showLabels = settings.showNavLabels
                            )
                        }
                    }
                }
                NavigationStyle.DRAWER -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 20.dp)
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
                                    showProgress = settings.showMiniProgress,
                                    useMarquee = settings.miniMarquee,
                                    animateTrackChange = settings.miniTrackAnim,
                                    showSkipButtons = settings.showMiniSkipButtons,
                                    scale = settings.miniPlayerScale,
                                    showCover = settings.showTrackCovers,
                                    onTogglePlayPause = onTogglePlayPause,
                                    onClick = onExpandPlayer,
                                    onDismiss = onDismissPlayer,
                                    onNext = onNextTrack,
                                    onPrevious = onPreviousTrack
                                )
                            }
                        }
                    }
                }
            }
            SettingsSubScreen.entries.forEach { screen ->
                AnimatedVisibility(
                    visible = screen in subScreenStack,
                    enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)),
                    exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    when (screen) {
                        SettingsSubScreen.THEME -> ThemeSelectionScreen(
                            currentTheme = settings.themeMode,
                            onThemeSelected = SettingsRepository::setThemeMode,
                            useDynamicColors = settings.useDynamicColors,
                            onUseDynamicColorsChanged = SettingsRepository::setUseDynamicColors,
                            accentPalette = settings.accentPalette,
                            onAccentPaletteSelected = SettingsRepository::setAccentPalette,
                            onBack = closeTopSubScreen
                        )
                        SettingsSubScreen.LIBRARY_APPEARANCE -> LibraryAppearanceScreen(
                            showTrackCovers = settings.showTrackCovers,
                            onShowTrackCoversChanged = SettingsRepository::setShowTrackCovers,
                            showSearchButton = settings.showSearchButton,
                            onShowSearchButtonChanged = SettingsRepository::setShowSearchButton,
                            showRefreshButton = settings.showRefreshButton,
                            onShowRefreshButtonChanged = SettingsRepository::setShowRefreshButton,
                            autoRefreshLibrary = settings.autoRefreshLibrary,
                            onAutoRefreshLibraryChanged = SettingsRepository::setAutoRefreshLibrary,
                            activeTrackClickAction = settings.activeTrackClickAction,
                            onActiveTrackClickActionChanged = SettingsRepository::setActiveTrackClickAction,
                            useShapedPlaceholders = settings.useShapedPlaceholders,
                            onUseShapedPlaceholdersChanged = SettingsRepository::setUseShapedPlaceholders,
                            onBack = closeTopSubScreen
                        )
                        SettingsSubScreen.PLAYLISTS_APPEARANCE -> PlaylistsAppearanceScreen(
                            addPlaylistButtonInHeader = settings.addPlaylistButtonInHeader,
                            onAddPlaylistButtonInHeaderChanged = SettingsRepository::setAddPlaylistButtonInHeader,
                            hideAutoPlaylists = settings.hideAutoPlaylists,
                            useShapedPlaceholders = settings.usePlaylistShapedPlaceholders,
                            onUseShapedPlaceholdersChanged = SettingsRepository::setUsePlaylistShapedPlaceholders,
                            onHideAutoPlaylistsChanged = SettingsRepository::setHideAutoPlaylists,
                            activeTrackClickAction = settings.playlistActiveTrackClickAction,
                            onActiveTrackClickActionChanged = SettingsRepository::setPlaylistActiveTrackClickAction,
                            onBack = closeTopSubScreen
                        )
                        SettingsSubScreen.MINI_PLAYER_APPEARANCE -> MiniPlayerAppearanceScreen(
                            hidePlayerOnScroll = settings.hidePlayerOnScroll,
                            onHidePlayerOnScrollChanged = SettingsRepository::setHidePlayerOnScroll,
                            showProgress = settings.showMiniProgress,
                            onShowProgressChanged = SettingsRepository::setShowMiniProgress,
                            useMarquee = settings.miniMarquee,
                            onUseMarqueeChanged = SettingsRepository::setMiniMarquee,
                            animateTrackChange = settings.miniTrackAnim,
                            onAnimateTrackChangeChanged = SettingsRepository::setMiniTrackAnim,
                            showSkipButtons = settings.showMiniSkipButtons,
                            onShowSkipButtonsChanged = SettingsRepository::setShowMiniSkipButtons,
                            scale = settings.miniPlayerScale,
                            onScaleChanged = SettingsRepository::setMiniPlayerScale,
                            onBack = closeTopSubScreen
                        )
                        SettingsSubScreen.PLAYER_APPEARANCE -> PlayerAppearanceScreen(
                            currentStyle = settings.playerSliderStyle,
                            onStyleSelected = SettingsRepository::setPlayerSliderStyle,
                            currentShape = settings.coverShape,
                            onShapeSelected = SettingsRepository::setCoverShape,
                            rotateCover = settings.rotatePlayerCover,
                            onRotateCoverChanged = SettingsRepository::setRotatePlayerCover,
                            useMarquee = settings.playerMarquee,
                            onUseMarqueeChanged = SettingsRepository::setPlayerMarquee,
                            showLyricsButton = settings.showPlayerLyricsButton,
                            onShowLyricsButtonChanged = SettingsRepository::setShowPlayerLyricsButton,
                            showQueueButton = settings.showPlayerQueueButton,
                            onShowQueueButtonChanged = SettingsRepository::setShowPlayerQueueButton,
                            framedControls = settings.framedPlayerControls,
                            onFramedControlsChanged = SettingsRepository::setFramedPlayerControls,
                            framedGrayFill = settings.framedPlayerGrayFill,
                            onFramedGrayFillChanged = SettingsRepository::setFramedPlayerGrayFill,
                            onBack = closeTopSubScreen
                        )
                        SettingsSubScreen.NAVIGATION_APPEARANCE -> NavigationAppearanceScreen(
                            navigationStyle = settings.navigationStyle,
                            onNavigationStyleChanged = SettingsRepository::setNavigationStyle,
                            hideNavOnScroll = settings.hideNavOnScroll,
                            onHideNavOnScrollChanged = SettingsRepository::setHideNavOnScroll,
                            navScale = settings.navScale,
                            onNavScaleChanged = SettingsRepository::setNavScale,
                            showNavLabels = settings.showNavLabels,
                            onShowNavLabelsChanged = SettingsRepository::setShowNavLabels,
                            springBounce = settings.navSpringBounce,
                            onSpringBounceChanged = SettingsRepository::setNavSpringBounce,
                            showNavSearchButton = settings.showNavSearchButton,
                            onShowNavSearchButtonChanged = SettingsRepository::setShowNavSearchButton,
                            appLanguage = settings.appLanguage,
                            onBack = closeTopSubScreen
                        )
                        SettingsSubScreen.APP_ICON -> AppIconSelectionScreen(
                            currentIcon = settings.appIconType,
                            onIconSelected = SettingsRepository::setAppIconType,
                            onBack = closeTopSubScreen
                        )
                        SettingsSubScreen.EQUALIZER -> EqualizerScreen(
                            appLanguage = settings.appLanguage,
                            onBack = closeTopSubScreen
                        )
                        SettingsSubScreen.HEADSET_BLUETOOTH -> HeadsetBluetoothScreen(
                            pauseOnDisconnect = settings.pauseOnHeadsetDisconnect,
                            onPauseOnDisconnectChanged = SettingsRepository::setPauseOnHeadsetDisconnect,
                            resumeOnConnect = settings.resumeOnHeadsetConnect,
                            onResumeOnConnectChanged = SettingsRepository::setResumeOnHeadsetConnect,
                            onBack = closeTopSubScreen
                        )
                        SettingsSubScreen.NOTIFICATIONS -> NotificationSettingsScreen(
                            showRepeatButton = settings.showNotifRepeatButton,
                            onShowRepeatButtonChanged = SettingsRepository::setShowNotifRepeatButton,
                            showShuffleButton = settings.showNotifShuffleButton,
                            onShowShuffleButtonChanged = SettingsRepository::setShowNotifShuffleButton,
                            showCloseButton = settings.showNotifCloseButton,
                            onShowCloseButtonChanged = SettingsRepository::setShowNotifCloseButton,
                            showArtwork = settings.showNotificationArtwork,
                            onShowArtworkChanged = { show ->
                                SettingsRepository.setShowNotificationArtwork(show)
                                PlaybackManager.refreshMediaItemsArtwork(show)
                            },
                            hideOnPause = settings.hideNotificationOnPause,
                            onHideOnPauseChanged = SettingsRepository::setHideNotificationOnPause,
                            onBack = closeTopSubScreen
                        )
                        SettingsSubScreen.FILES_LIBRARY -> FilesLibraryScreen(
                            minTrackDuration = settings.minTrackDuration,
                            onMinTrackDurationChanged = SettingsRepository::setMinTrackDuration,
                            folderFilterMode = settings.folderFilterMode,
                            onFolderFilterModeChanged = SettingsRepository::setFolderFilterMode,
                            availableFolders = availableFolders,
                            selectedFolderPaths = settings.selectedFolderPaths,
                            onToggleFolderPath = SettingsRepository::toggleFolderPath,
                            onBack = closeTopSubScreen
                        )
                        SettingsSubScreen.LANGUAGE -> LanguageSelectionScreen(
                            currentLanguage = settings.appLanguage,
                            onLanguageSelected = SettingsRepository::setAppLanguage,
                            onBack = closeTopSubScreen
                        )
                        SettingsSubScreen.ABOUT -> AboutAppScreen(
                            currentLanguage = settings.appLanguage,
                            onBack = closeTopSubScreen,
                            onOpenSupport = { openSubScreen(SettingsSubScreen.SUPPORT) }
                        )
                        SettingsSubScreen.SUPPORT -> SupportScreen(
                            onBack = closeTopSubScreen
                        )
                    }
                }
            }
        }
    }
}
