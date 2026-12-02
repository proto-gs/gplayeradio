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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import sound.gplayeraudio.model.*
import sound.gplayeraudio.ui.MainContainerScreen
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
            val sharedPrefs = remember(appContext) {
                appContext.getSharedPreferences("player_settings", Context.MODE_PRIVATE)
            }

            var themeMode by remember {
                val savedName = sharedPrefs.getString("theme_mode", AppThemeMode.DARK.name)
                val initialMode = try {
                    AppThemeMode.valueOf(savedName ?: AppThemeMode.DARK.name)
                } catch (_: Exception) {
                    AppThemeMode.DARK
                }
                mutableStateOf(initialMode)
            }
            var playerSliderStyle by remember {
                val savedSlider =
                    sharedPrefs.getString("player_slider_style", PlayerSliderStyle.WAVY.name)
                val initialSlider = try {
                    PlayerSliderStyle.valueOf(savedSlider ?: PlayerSliderStyle.WAVY.name)
                } catch (_: Exception) {
                    PlayerSliderStyle.WAVY
                }
                mutableStateOf(initialSlider)
            }
            var coverShape by remember {
                val savedShape = sharedPrefs.getString("cover_shape", CoverShape.ROUNDED.name)
                val initialShape = try {
                    CoverShape.valueOf(savedShape ?: CoverShape.ROUNDED.name)
                } catch (_: Exception) {
                    CoverShape.ROUNDED
                }
                mutableStateOf(initialShape)
            }
            var rotatePlayerCover by remember {
                mutableStateOf(sharedPrefs.getBoolean("rotate_player_cover", false))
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
                Locale.setDefault(locale)
                val config = Configuration(configuration)
                config.setLocale(locale)
                context.createConfigurationContext(config).resources
            }

            CompositionLocalProvider(LocalAppResources provides localizedResources) {
                MonochromePlayerTheme(themeMode = themeMode) {
                    val viewModel = viewModel<AudioViewModel>()
                    val tracksList by viewModel.tracks.collectAsStateWithLifecycle()
                    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
                    val currentTracksList by rememberUpdatedState(tracksList)

                    var activeTrack by remember { mutableStateOf<AudioTrack?>(null) }
                    var isPlayerExpanded by remember { mutableStateOf(false) }
                    var isPlaying by remember { mutableStateOf(false) }
                    var mediaController by remember { mutableStateOf<MediaController?>(null) }

                    fun syncTrackFromMediaItem(mediaItem: MediaItem?) {
                        val id = mediaItem?.mediaId?.toLongOrNull() ?: return
                        val found = currentTracksList.find { it.id == id }
                        if (found != null) {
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
                                        syncTrackFromMediaItem(mediaItem)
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

                    LaunchedEffect(tracksList, mediaController) {
                        if (activeTrack == null && tracksList.isNotEmpty()) {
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
                        } catch (_: Exception) {
                            TrackSortOrder.DATE_ADDED
                        }
                        mutableStateOf(initialSort)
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
                                listState = listState,
                                gridState = gridState,
                                isGridView = isGridView,
                                onViewTypeChanged = { newValue ->
                                    isGridView = newValue
                                    sharedPrefs.edit().putBoolean("is_grid_view", newValue).apply()
                                },
                                onTrackSelected = { track ->
                                    activeTrack = track
                                    isPlayerExpanded = true
                                    mediaController?.let { controller ->
                                        val index = tracksList.indexOf(track).coerceAtLeast(0)
                                        val mediaItems = tracksList.map { item ->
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
                                showSearchButton = showSearchButton,
                                onShowSearchButtonChanged = { newValue ->
                                    showSearchButton = newValue
                                    sharedPrefs.edit().putBoolean("show_search_button", newValue).apply()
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
                                }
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
                                activeTrack?.let { currentTrack ->
                                    AudioPlayerScreen(
                                        activeTrack = currentTrack,
                                        isPlaying = isPlaying,
                                        coverShape = coverShape,
                                        rotateCover = rotatePlayerCover,
                                        showCover = showTrackCovers,
                                        sliderStyle = playerSliderStyle,
                                        mediaController = mediaController,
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