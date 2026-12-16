package sound.gplayeraudio

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.launch
import sound.gplayeraudio.audio.AudioEqualizerManager
import sound.gplayeraudio.data.PlaylistsRepository
import sound.gplayeraudio.data.clearLocalTrackOverride
import sound.gplayeraudio.model.*
import sound.gplayeraudio.ui.MainContainerScreen
import sound.gplayeraudio.ui.components.invalidateTrackCoverCache
import sound.gplayeraudio.ui.screens.player.AudioPlayerScreen
import sound.gplayeraudio.ui.theme.LocalAppResources
import sound.gplayeraudio.ui.theme.MonochromePlayerTheme
import sound.gplayeraudio.ui.theme.appString
import java.util.Locale

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val context = LocalContext.current
            val appContext = context.applicationContext
            LaunchedEffect(appContext) {
                AudioEqualizerManager.init(appContext)
                PlaylistsRepository.init(appContext)
            }
            val sharedPrefs = remember(appContext) {
                appContext.getSharedPreferences("player_settings", Context.MODE_PRIVATE)
            }

            var themeMode by remember {
                val savedName = sharedPrefs.getString("theme_mode", AppThemeMode.DARK.name)
                val initialMode = try {
                    AppThemeMode.valueOf(savedName ?: AppThemeMode.DARK.name)
                } catch (e: Exception) {
                    AppThemeMode.DARK
                }
                mutableStateOf(initialMode)
            }
            var playerSliderStyle by remember {
                val savedSlider =
                    sharedPrefs.getString("player_slider_style", PlayerSliderStyle.WAVY.name)
                val initialSlider = try {
                    PlayerSliderStyle.valueOf(savedSlider ?: PlayerSliderStyle.WAVY.name)
                } catch (e: Exception) {
                    PlayerSliderStyle.WAVY
                }
                mutableStateOf(initialSlider)
            }
            var coverShape by remember {
                val savedShape = sharedPrefs.getString("cover_shape", CoverShape.ROUNDED.name)
                val initialShape = try {
                    CoverShape.valueOf(savedShape ?: CoverShape.ROUNDED.name)
                } catch (e: Exception) {
                    CoverShape.ROUNDED
                }
                mutableStateOf(initialShape)
            }
            var rotatePlayerCover by remember {
                mutableStateOf(sharedPrefs.getBoolean("rotate_player_cover", false))
            }
            var playerMarquee by remember {
                mutableStateOf(sharedPrefs.getBoolean("player_marquee", false))
            }
            var showPlayerLyricsButton by remember {
                mutableStateOf(sharedPrefs.getBoolean("show_player_lyrics_button", true))
            }
            var showPlayerQueueButton by remember {
                mutableStateOf(sharedPrefs.getBoolean("show_player_queue_button", true))
            }
            var framedPlayerControls by remember {
                mutableStateOf(sharedPrefs.getBoolean("framed_player_controls", false))
            }
            var framedPlayerGrayFill by remember {
                mutableStateOf(sharedPrefs.getBoolean("framed_player_gray_fill", false))
            }

            var appLanguage by remember {
                val savedLang = sharedPrefs.getString("app_language", AppLanguage.RUSSIAN.code)
                val initialLang =
                    AppLanguage.entries.find { it.code == savedLang } ?: AppLanguage.RUSSIAN
                mutableStateOf(initialLang)
            }
            val configuration = LocalConfiguration.current
            val localizedResources = remember(context, configuration, appLanguage) {
                val locale = Locale(appLanguage.code)
                val config = Configuration(configuration)
                config.setLocale(locale)
                context.createConfigurationContext(config).resources
            }
            LaunchedEffect(appLanguage) {
                Locale.setDefault(Locale(appLanguage.code))
            }

            CompositionLocalProvider(LocalAppResources provides localizedResources) {
                MonochromePlayerTheme(themeMode = themeMode) {
                    val viewModel = viewModel<AudioViewModel>()
                    val tracksList by viewModel.tracks.collectAsStateWithLifecycle()
                    val allTracksList by viewModel.allTracks.collectAsStateWithLifecycle()
                    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
                    val currentAllTracksList by rememberUpdatedState(allTracksList)

                    var activeTrack by remember { mutableStateOf<AudioTrack?>(null) }
                    var currentQueueTracks by remember { mutableStateOf<List<AudioTrack>>(emptyList()) }
                    var isPlayerExpanded by remember { mutableStateOf(false) }
                    var isPlaying by remember { mutableStateOf(false) }
                    var mediaController by remember { mutableStateOf<MediaController?>(null) }

                    fun syncTrackFromMediaItem(mediaItem: MediaItem?, countPlay: Boolean = false) {
                        val id = mediaItem?.mediaId?.toLongOrNull() ?: return
                        val found = currentQueueTracks.find { it.id == id }
                            ?: currentAllTracksList.find { it.id == id }
                        if (found != null) {
                            if (countPlay && activeTrack?.id != found.id) {
                                PlaylistsRepository.incrementPlayCount(found.id)
                            }
                            activeTrack = found
                        }
                    }

                    DisposableEffect(appContext) {
                        val sessionToken = SessionToken(
                            appContext,
                            ComponentName(appContext, PlaybackService::class.java)
                        )
                        val controllerFuture =
                            MediaController.Builder(appContext, sessionToken).buildAsync()

                        controllerFuture.addListener({
                            try {
                                val controller = controllerFuture.get()
                                mediaController = controller
                                isPlaying = controller.isPlaying
                                syncTrackFromMediaItem(controller.currentMediaItem)

                                controller.addListener(object : Player.Listener {
                                    override fun onIsPlayingChanged(isPlayingChanged: Boolean) {
                                        isPlaying = isPlayingChanged
                                    }

                                    override fun onMediaItemTransition(
                                        mediaItem: MediaItem?,
                                        reason: Int
                                    ) {
                                        val shouldCount =
                                            reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                                                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK
                                        syncTrackFromMediaItem(mediaItem, countPlay = shouldCount)
                                    }
                                })
                            } catch (e: Exception) {
                                Log.e("MainActivity", "Failed to connect MediaController", e)
                            }
                        }, MoreExecutors.directExecutor())

                        onDispose {
                            MediaController.releaseFuture(controllerFuture)
                            mediaController = null
                        }
                    }
                    LaunchedEffect(allTracksList, mediaController) {
                        if (activeTrack == null && allTracksList.isNotEmpty()) {
                            syncTrackFromMediaItem(mediaController?.currentMediaItem)
                        }
                    }
                    var selectedTab by remember { mutableStateOf(MainTab.LIBRARY) }
                    val audioPermission = remember {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Manifest.permission.READ_MEDIA_AUDIO
                        } else {
                            Manifest.permission.READ_EXTERNAL_STORAGE
                        }
                    }
                    val permissionsToRequest = remember {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            arrayOf(
                                Manifest.permission.READ_MEDIA_AUDIO,
                                Manifest.permission.POST_NOTIFICATIONS
                            )
                        } else {
                            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                        }
                    }
                    var hasPermission by remember {
                        mutableStateOf(
                            ContextCompat.checkSelfPermission(
                                appContext,
                                audioPermission
                            ) == PackageManager.PERMISSION_GRANTED
                        )
                    }
                    var isGridView by remember {
                        mutableStateOf(sharedPrefs.getBoolean("is_grid_view", false))
                    }
                    var isPlaylistsGridView by remember {
                        mutableStateOf(sharedPrefs.getBoolean("is_playlists_grid_view", false))
                    }
                    var addPlaylistButtonInHeader by remember {
                        mutableStateOf(sharedPrefs.getBoolean("add_playlist_button_in_header", false))
                    }
                    var hideAutoPlaylists by remember {
                        mutableStateOf(sharedPrefs.getBoolean("hide_auto_playlists", false))
                    }
                    var hideNavOnScroll by remember {
                        mutableStateOf(sharedPrefs.getBoolean("hide_nav_on_scroll", false))
                    }
                    var hidePlayerOnScroll by remember {
                        mutableStateOf(sharedPrefs.getBoolean("hide_player_on_scroll", false))
                    }
                    var navScale by remember {
                        mutableFloatStateOf(sharedPrefs.getFloat("nav_scale", 1.0f))
                    }
                    var showNavLabels by remember {
                        mutableStateOf(sharedPrefs.getBoolean("show_nav_labels", true))
                    }
                    var navSpringBounce by remember {
                        mutableStateOf(sharedPrefs.getBoolean("nav_spring_bounce", true))
                    }
                    var showNavSearchButton by remember {
                        mutableStateOf(sharedPrefs.getBoolean("show_nav_search_button", false))
                    }
                    var showTrackCovers by remember {
                        mutableStateOf(sharedPrefs.getBoolean("show_track_covers", true))
                    }
                    var showSearchButton by remember {
                        mutableStateOf(sharedPrefs.getBoolean("show_search_button", true))
                    }
                    var searchQuery by remember { mutableStateOf("") }
                    var showRefreshButton by remember {
                        mutableStateOf(sharedPrefs.getBoolean("show_refresh_button", true))
                    }
                    var autoRefreshLibrary by remember {
                        mutableStateOf(sharedPrefs.getBoolean("auto_refresh_library", true))
                    }
                    var currentSortOrder by remember {
                        val savedSort = sharedPrefs.getString(
                            "track_sort_order",
                            TrackSortOrder.DATE_ADDED.name
                        )
                        val initialSort = try {
                            TrackSortOrder.valueOf(savedSort ?: TrackSortOrder.DATE_ADDED.name)
                        } catch (e: Exception) {
                            TrackSortOrder.DATE_ADDED
                        }
                        mutableStateOf(initialSort)
                    }
                    var activeTrackClickAction by remember {
                        val savedAction = sharedPrefs.getString(
                            "active_track_click_action",
                            ActiveTrackClickAction.PAUSE_RESUME.name
                        )
                        val initialAction = try {
                            ActiveTrackClickAction.valueOf(
                                savedAction ?: ActiveTrackClickAction.PAUSE_RESUME.name
                            )
                        } catch (e: Exception) {
                            ActiveTrackClickAction.PAUSE_RESUME
                        }
                        mutableStateOf(initialAction)
                    }
                    var playlistActiveTrackClickAction by remember {
                        val savedAction = sharedPrefs.getString(
                            "playlist_active_track_click_action",
                            ActiveTrackClickAction.PAUSE_RESUME.name
                        )
                        val initialAction = try {
                            ActiveTrackClickAction.valueOf(
                                savedAction ?: ActiveTrackClickAction.PAUSE_RESUME.name
                            )
                        } catch (e: Exception) {
                            ActiveTrackClickAction.PAUSE_RESUME
                        }
                        mutableStateOf(initialAction)
                    }
                    var showMiniProgress by remember {
                        mutableStateOf(sharedPrefs.getBoolean("show_mini_progress", true))
                    }
                    var miniMarquee by remember {
                        mutableStateOf(sharedPrefs.getBoolean("mini_marquee", false))
                    }
                    var miniTrackAnim by remember {
                        mutableStateOf(sharedPrefs.getBoolean("mini_track_anim", true))
                    }
                    var showMiniSkipButtons by remember {
                        mutableStateOf(sharedPrefs.getBoolean("show_mini_skip_buttons", false))
                    }
                    var miniPlayerScale by remember {
                        mutableFloatStateOf(sharedPrefs.getFloat("mini_player_scale", 1.0f))
                    }
                    val listState = rememberLazyListState()
                    val gridState = rememberLazyGridState()
                    val permissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestMultiplePermissions()
                    ) { permissionsMap ->
                        hasPermission = permissionsMap[audioPermission] == true ||
                                ContextCompat.checkSelfPermission(
                                    appContext,
                                    audioPermission
                                ) == PackageManager.PERMISSION_GRANTED
                    }
                    LaunchedEffect(Unit) {
                        if (!hasPermission) {
                            permissionLauncher.launch(permissionsToRequest)
                        }
                    }
                    LaunchedEffect(hasPermission) {
                        if (hasPermission) {
                            viewModel.loadTracks(appContext)
                        }
                    }
                    LaunchedEffect(hasPermission, autoRefreshLibrary) {
                        if (hasPermission) {
                            viewModel.setSortOrder(currentSortOrder)
                            viewModel.setAutoRefreshEnabled(appContext, autoRefreshLibrary)
                        }
                    }
                    fun playQueueAt(queue: List<AudioTrack>, index: Int) {
                        val track = queue.getOrNull(index) ?: return
                        currentQueueTracks = queue
                        if (activeTrack?.id != track.id) {
                            PlaylistsRepository.incrementPlayCount(track.id)
                        }
                        activeTrack = track
                        mediaController?.let { controller ->
                            val mediaItems = queue.map { item ->
                                MediaItem.Builder()
                                    .setMediaId(item.id.toString())
                                    .setUri(item.uri)
                                    .setMediaMetadata(
                                        MediaMetadata.Builder()
                                            .setTitle(item.title)
                                            .setArtist(item.artist)
                                            .build()
                                    )
                                    .build()
                            }
                            controller.setMediaItems(mediaItems)
                            controller.seekTo(index, 0L)
                            controller.prepare()
                            controller.play()
                        }
                    }
                    if (!hasPermission) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = appString(R.string.permission_required),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(16.dp)
                                )
                                Button(onClick = { permissionLauncher.launch(permissionsToRequest) }) {
                                    Text(text = appString(R.string.grant_permission))
                                }
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            MainContainerScreen(
                                selectedTab = selectedTab,
                                hasPermission = hasPermission,
                                onRequestPermissionAgain = {
                                    permissionLauncher.launch(permissionsToRequest)
                                },
                                onTabSelected = { selectedTab = it },
                                tracks = tracksList,
                                allTracks = allTracksList,
                                listState = listState,
                                gridState = gridState,
                                isGridView = isGridView,
                                onViewTypeChanged = { newValue ->
                                    isGridView = newValue
                                    sharedPrefs.edit().putBoolean("is_grid_view", newValue).apply()
                                },
                                onTrackSelected = { track ->
                                    if (activeTrack?.id == track.id) {
                                        when (activeTrackClickAction) {
                                            ActiveTrackClickAction.PAUSE_RESUME -> {
                                                mediaController?.let {
                                                    if (it.isPlaying) it.pause() else it.play()
                                                }
                                            }
                                            ActiveTrackClickAction.OPEN_PLAYER -> {
                                                isPlayerExpanded = true
                                            }
                                            ActiveTrackClickAction.RESTART -> {
                                                mediaController?.let {
                                                    it.seekTo(0L)
                                                    if (!it.isPlaying) it.play()
                                                }
                                            }
                                            ActiveTrackClickAction.DO_NOTHING -> Unit
                                        }
                                    } else {
                                        isPlayerExpanded = true
                                        val index = tracksList.indexOf(track).coerceAtLeast(0)
                                        playQueueAt(tracksList, index)
                                    }
                                },
                                onPlayPlaylistTracks = { playlistTracks, startIndex ->
                                    val track = playlistTracks.getOrNull(startIndex)
                                    if (track != null) {
                                        if (activeTrack?.id == track.id) {
                                            when (playlistActiveTrackClickAction) {
                                                ActiveTrackClickAction.PAUSE_RESUME -> {
                                                    mediaController?.let {
                                                        if (it.isPlaying) it.pause() else it.play()
                                                    }
                                                }
                                                ActiveTrackClickAction.OPEN_PLAYER -> {
                                                    isPlayerExpanded = true
                                                }
                                                ActiveTrackClickAction.RESTART -> {
                                                    mediaController?.let {
                                                        it.seekTo(0L)
                                                        if (!it.isPlaying) it.play()
                                                    }
                                                }
                                                ActiveTrackClickAction.DO_NOTHING -> Unit
                                            }
                                        } else {
                                            isPlayerExpanded = true
                                            playQueueAt(playlistTracks, startIndex)
                                        }
                                    }
                                },
                                themeMode = themeMode,
                                onThemeModeChanged = { newMode ->
                                    themeMode = newMode
                                    sharedPrefs.edit().putString("theme_mode", newMode.name).apply()
                                },
                                activeTrack = activeTrack,
                                isPlaying = isPlaying,
                                onTogglePlayPause = {
                                    mediaController?.let {
                                        if (it.isPlaying) it.pause() else it.play()
                                    }
                                },
                                onExpandPlayer = { isPlayerExpanded = true },
                                onDismissPlayer = {
                                    mediaController?.stop()
                                    mediaController?.clearMediaItems()
                                    currentQueueTracks = emptyList()
                                    activeTrack = null
                                },
                                onNextTrack = { mediaController?.seekToNextMediaItem() },
                                onPreviousTrack = { mediaController?.seekToPreviousMediaItem() },
                                hideNavOnScroll = hideNavOnScroll,
                                onHideNavOnScrollChanged = { newValue ->
                                    hideNavOnScroll = newValue
                                    sharedPrefs.edit().putBoolean("hide_nav_on_scroll", newValue).apply()
                                },
                                hidePlayerOnScroll = hidePlayerOnScroll,
                                onHidePlayerOnScrollChanged = { newValue ->
                                    hidePlayerOnScroll = newValue
                                    sharedPrefs.edit().putBoolean("hide_player_on_scroll", newValue).apply()
                                },
                                navScale = navScale,
                                onNavScaleChanged = { newValue ->
                                    navScale = newValue
                                    sharedPrefs.edit().putFloat("nav_scale", newValue).apply()
                                },
                                showNavLabels = showNavLabels,
                                onShowNavLabelsChanged = { newValue ->
                                    showNavLabels = newValue
                                    sharedPrefs.edit().putBoolean("show_nav_labels", newValue).apply()
                                },
                                navSpringBounce = navSpringBounce,
                                onNavSpringBounceChanged = { newValue ->
                                    navSpringBounce = newValue
                                    sharedPrefs.edit().putBoolean("nav_spring_bounce", newValue).apply()
                                },
                                showNavSearchButton = showNavSearchButton,
                                onShowNavSearchButtonChanged = { newValue ->
                                    showNavSearchButton = newValue
                                    val editor = sharedPrefs.edit().putBoolean("show_nav_search_button", newValue)
                                    if (newValue && showSearchButton) {
                                        showSearchButton = false
                                        editor.putBoolean("show_search_button", false)
                                    }
                                    editor.apply()
                                },
                                mediaController = mediaController,
                                showMiniProgress = showMiniProgress,
                                onShowMiniProgressChanged = { newValue ->
                                    showMiniProgress = newValue
                                    sharedPrefs.edit().putBoolean("show_mini_progress", newValue).apply()
                                },
                                miniMarquee = miniMarquee,
                                onMiniMarqueeChanged = { newValue ->
                                    miniMarquee = newValue
                                    sharedPrefs.edit().putBoolean("mini_marquee", newValue).apply()
                                },
                                miniTrackAnim = miniTrackAnim,
                                onMiniTrackAnimChanged = { newValue ->
                                    miniTrackAnim = newValue
                                    sharedPrefs.edit().putBoolean("mini_track_anim", newValue).apply()
                                },
                                showMiniSkipButtons = showMiniSkipButtons,
                                onShowMiniSkipButtonsChanged = { newValue ->
                                    showMiniSkipButtons = newValue
                                    sharedPrefs.edit().putBoolean("show_mini_skip_buttons", newValue).apply()
                                },
                                miniPlayerScale = miniPlayerScale,
                                onMiniPlayerScaleChanged = { newValue ->
                                    miniPlayerScale = newValue
                                    sharedPrefs.edit().putFloat("mini_player_scale", newValue).apply()
                                },
                                showTrackCovers = showTrackCovers,
                                onShowTrackCoversChanged = { newValue ->
                                    showTrackCovers = newValue
                                    sharedPrefs.edit().putBoolean("show_track_covers", newValue).apply()
                                },
                                playerSliderStyle = playerSliderStyle,
                                onPlayerSliderStyleChanged = { newStyle ->
                                    playerSliderStyle = newStyle
                                    sharedPrefs.edit().putString("player_slider_style", newStyle.name).apply()
                                },
                                appLanguage = appLanguage,
                                onAppLanguageChanged = { newLang ->
                                    appLanguage = newLang
                                    sharedPrefs.edit().putString("app_language", newLang.code).apply()
                                },
                                coverShape = coverShape,
                                onCoverShapeChanged = { newShape ->
                                    coverShape = newShape
                                    sharedPrefs.edit().putString("cover_shape", newShape.name).apply()
                                },
                                rotatePlayerCover = rotatePlayerCover,
                                onRotatePlayerCoverChanged = { newValue ->
                                    rotatePlayerCover = newValue
                                    sharedPrefs.edit().putBoolean("rotate_player_cover", newValue).apply()
                                },
                                playerMarquee = playerMarquee,
                                onPlayerMarqueeChanged = { newValue ->
                                    playerMarquee = newValue
                                    sharedPrefs.edit().putBoolean("player_marquee", newValue).apply()
                                },
                                showPlayerLyricsButton = showPlayerLyricsButton,
                                onShowPlayerLyricsButtonChanged = { newValue ->
                                    showPlayerLyricsButton = newValue
                                    sharedPrefs.edit().putBoolean("show_player_lyrics_button", newValue).apply()
                                },
                                showPlayerQueueButton = showPlayerQueueButton,
                                onShowPlayerQueueButtonChanged = { newValue ->
                                    showPlayerQueueButton = newValue
                                    sharedPrefs.edit().putBoolean("show_player_queue_button", newValue).apply()
                                },
                                framedPlayerControls = framedPlayerControls,
                                onFramedPlayerControlsChanged = { newValue ->
                                    framedPlayerControls = newValue
                                    sharedPrefs.edit().putBoolean("framed_player_controls", newValue).apply()
                                },
                                framedPlayerGrayFill = framedPlayerGrayFill,
                                onFramedPlayerGrayFillChanged = { newValue ->
                                    framedPlayerGrayFill = newValue
                                    sharedPrefs.edit().putBoolean("framed_player_gray_fill", newValue).apply()
                                },
                                showSearchButton = showSearchButton,
                                onShowSearchButtonChanged = { newValue ->
                                    showSearchButton = newValue
                                    val editor = sharedPrefs.edit().putBoolean("show_search_button", newValue)
                                    if (newValue && showNavSearchButton) {
                                        showNavSearchButton = false
                                        editor.putBoolean("show_nav_search_button", false)
                                    }
                                    editor.apply()
                                },
                                searchQuery = searchQuery,
                                onSearchQueryChanged = { query ->
                                    searchQuery = query
                                    viewModel.setSearchQuery(query)
                                },
                                showRefreshButton = showRefreshButton,
                                onShowRefreshButtonChanged = { newValue ->
                                    showRefreshButton = newValue
                                    sharedPrefs.edit().putBoolean("show_refresh_button", newValue).apply()
                                },
                                autoRefreshLibrary = autoRefreshLibrary,
                                onAutoRefreshLibraryChanged = { newValue ->
                                    autoRefreshLibrary = newValue
                                    sharedPrefs.edit().putBoolean("auto_refresh_library", newValue).apply()
                                },
                                isRefreshing = isRefreshing,
                                onRefreshLibrary = {
                                    viewModel.loadTracks(appContext, isManualRefresh = true)
                                },
                                currentSortOrder = currentSortOrder,
                                onSortOrderChanged = { newOrder ->
                                    currentSortOrder = newOrder
                                    viewModel.setSortOrder(newOrder)
                                    sharedPrefs.edit().putString("track_sort_order", newOrder.name).apply()
                                },
                                activeTrackClickAction = activeTrackClickAction,
                                onActiveTrackClickActionChanged = { newAction ->
                                    activeTrackClickAction = newAction
                                    sharedPrefs.edit().putString("active_track_click_action", newAction.name).apply()
                                },
                                isPlaylistsGridView = isPlaylistsGridView,
                                onPlaylistsViewTypeChanged = { newValue ->
                                    isPlaylistsGridView = newValue
                                    sharedPrefs.edit().putBoolean("is_playlists_grid_view", newValue).apply()
                                },
                                addPlaylistButtonInHeader = addPlaylistButtonInHeader,
                                onAddPlaylistButtonInHeaderChanged = { newValue ->
                                    addPlaylistButtonInHeader = newValue
                                    sharedPrefs.edit().putBoolean("add_playlist_button_in_header", newValue).apply()
                                },
                                playlistActiveTrackClickAction = playlistActiveTrackClickAction,
                                onPlaylistActiveTrackClickActionChanged = { newAction ->
                                    playlistActiveTrackClickAction = newAction
                                    sharedPrefs.edit().putString("playlist_active_track_click_action", newAction.name).apply()
                                },
                                hideAutoPlaylists = hideAutoPlaylists,
                                onHideAutoPlaylistsChanged = { newValue ->
                                    hideAutoPlaylists = newValue
                                    sharedPrefs.edit().putBoolean("hide_auto_playlists", newValue).apply()
                                },
                            )
                            AnimatedVisibility(
                                visible = isPlayerExpanded && activeTrack != null,
                                enter = slideInVertically(
                                    initialOffsetY = { fullHeight -> fullHeight },
                                    animationSpec = tween(durationMillis = 350)
                                ),
                                exit = slideOutVertically(
                                    targetOffsetY = { fullHeight -> fullHeight },
                                    animationSpec = tween(durationMillis = 300)
                                ),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                val effectiveQueue = currentQueueTracks.ifEmpty { allTracksList }
                                activeTrack?.let { currentTrack ->
                                    AudioPlayerScreen(
                                        activeTrack = currentTrack,
                                        queueTracks = effectiveQueue,
                                        isPlaying = isPlaying,
                                        coverShape = coverShape,
                                        rotateCover = rotatePlayerCover,
                                        useMarquee = playerMarquee,
                                        showLyricsButton = showPlayerLyricsButton,
                                        showQueueButton = showPlayerQueueButton,
                                        framedControls = framedPlayerControls,
                                        framedGrayFill = framedPlayerGrayFill,
                                        showCover = showTrackCovers,
                                        sliderStyle = playerSliderStyle,
                                        mediaController = mediaController,
                                        onSelectQueueTrack = { index ->
                                            playQueueAt(effectiveQueue, index)
                                        },
                                        onTrackUpdated = { updatedTrack ->
                                            activeTrack = updatedTrack
                                            currentQueueTracks = currentQueueTracks.map {
                                                if (it.id == updatedTrack.id) updatedTrack else it
                                            }
                                            viewModel.updateSingleTrack(updatedTrack)
                                            mediaController?.let { controller ->
                                                val currentIndex = controller.currentMediaItemIndex
                                                if (currentIndex >= 0) {
                                                    val savedPosition = controller.currentPosition.coerceAtLeast(0L)
                                                    val wasPlaying = controller.isPlaying
                                                    val newItem = MediaItem.Builder()
                                                        .setMediaId(updatedTrack.id.toString())
                                                        .setUri(updatedTrack.uri)
                                                        .setMediaMetadata(
                                                            MediaMetadata.Builder()
                                                                .setTitle(updatedTrack.title)
                                                                .setArtist(updatedTrack.artist)
                                                                .build()
                                                        )
                                                        .build()
                                                    controller.replaceMediaItem(currentIndex, newItem)
                                                    controller.seekTo(currentIndex, savedPosition)
                                                    if (wasPlaying) {
                                                        controller.play()
                                                    }
                                                }
                                            }
                                        },
                                        onResetLocalOverride = {
                                            lifecycleScope.launch {
                                                clearLocalTrackOverride(appContext, currentTrack.id)
                                                invalidateTrackCoverCache(
                                                    currentTrack.uri,
                                                    currentTrack.albumId,
                                                    currentTrack.customCoverUri
                                                )
                                                viewModel.loadTracks(appContext, isManualRefresh = true)
                                            }
                                        },
                                        onBackToLibrary = { isPlayerExpanded = false }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}