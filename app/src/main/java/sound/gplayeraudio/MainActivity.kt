package sound.gplayeraudio

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import sound.gplayeraudio.audio.AudioEqualizerManager
import sound.gplayeraudio.audio.PlaybackManager
import sound.gplayeraudio.data.PlaylistsRepository
import sound.gplayeraudio.data.SettingsRepository
import sound.gplayeraudio.model.MainTab
import sound.gplayeraudio.ui.MainContainerScreen
import sound.gplayeraudio.ui.screens.player.AudioPlayerScreen
import sound.gplayeraudio.ui.theme.LocalAppResources
import sound.gplayeraudio.ui.theme.MonochromePlayerTheme
import sound.gplayeraudio.ui.theme.appString
import java.util.Locale
import android.app.Activity
import android.app.ActivityManager
import android.graphics.BitmapFactory
import sound.gplayeraudio.model.AppIconType

class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        val appCtx = applicationContext
        SettingsRepository.init(appCtx)

        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        lifecycleScope.launch(Dispatchers.IO) {
            PlaylistsRepository.init(appCtx)
            AudioEqualizerManager.init(appCtx)
            withContext(Dispatchers.Main) {
                PlaybackManager.connect(appCtx)
            }
        }

        setContent {
            val context = LocalContext.current
            val appContext = context.applicationContext

            val settings by SettingsRepository.settings.collectAsStateWithLifecycle()
            val playbackState by PlaybackManager.state.collectAsStateWithLifecycle()

            val configuration = LocalConfiguration.current
            val appLocale = remember(settings.appLanguage) {
                Locale.forLanguageTag(settings.appLanguage.code)
            }
            val localizedResources = remember(context, configuration, appLocale) {
                val config = Configuration(configuration)
                config.setLocale(appLocale)
                context.createConfigurationContext(config).resources
            }

            LaunchedEffect(appLocale) {
                Locale.setDefault(appLocale)
            }

            LaunchedEffect(settings.appIconType) {
                val activity = context as? Activity ?: return@LaunchedEffect
                val iconRes = when (settings.appIconType) {
                    AppIconType.LIGHT -> R.mipmap.ic_launcher_light
                    AppIconType.DARK -> R.mipmap.ic_launcher
                }
                val iconBitmap = withContext(Dispatchers.Default) {
                    val drawable = ContextCompat.getDrawable(activity, iconRes) ?: return@withContext null
                    val size = (48 * activity.resources.displayMetrics.density).toInt().coerceAtLeast(96)
                    val bitmap = android.graphics.Bitmap.createBitmap(
                        size,
                        size,
                        android.graphics.Bitmap.Config.ARGB_8888
                    )
                    val canvas = android.graphics.Canvas(bitmap)
                    drawable.setBounds(0, 0, canvas.width, canvas.height)
                    drawable.draw(canvas)
                    bitmap
                }
                if (iconBitmap != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        activity.setTaskDescription(
                            ActivityManager.TaskDescription.Builder()
                                .setLabel(activity.getString(R.string.app_name))
                                .setIcon(iconRes)
                                .build()
                        )
                    }
                    @Suppress("DEPRECATION")
                    activity.setTaskDescription(
                        ActivityManager.TaskDescription(
                            activity.getString(R.string.app_name),
                            iconBitmap
                        )
                    )
                }
            }


            CompositionLocalProvider(LocalAppResources provides localizedResources) {
                MonochromePlayerTheme(
                    themeMode = settings.themeMode,
                    useDynamicColors = settings.useDynamicColors,
                    accentPalette = settings.accentPalette
                ) {
                    val viewModel = viewModel<AudioViewModel>()
                    val tracksList by viewModel.tracks.collectAsStateWithLifecycle()
                    val allTracksList by viewModel.allTracks.collectAsStateWithLifecycle()
                    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

                    LaunchedEffect(allTracksList) {
                        PlaybackManager.updateAllTracksCache(allTracksList)
                    }

                    var selectedTab by rememberSaveable { mutableStateOf(MainTab.LIBRARY) }
                    var searchQuery by rememberSaveable { mutableStateOf("") }

                    val audioPermission = remember {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Manifest.permission.READ_MEDIA_AUDIO
                        } else {
                            Manifest.permission.READ_EXTERNAL_STORAGE
                        }
                    }
                    val availableFolders by viewModel.availableFolders.collectAsStateWithLifecycle()

                    LaunchedEffect(
                        settings.minTrackDuration,
                        settings.folderFilterMode,
                        settings.selectedFolderPaths
                    ) {
                        viewModel.updateFileFilters(
                            minDurationSeconds = settings.minTrackDuration.seconds,
                            folderFilterMode = settings.folderFilterMode,
                            selectedFolders = settings.selectedFolderPaths
                        )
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
                    LaunchedEffect(
                        hasPermission,
                        settings.autoRefreshLibrary,
                        settings.trackSortOrder
                    ) {
                        if (hasPermission) {
                            viewModel.setSortOrder(settings.trackSortOrder)
                            viewModel.setAutoRefreshEnabled(appContext, settings.autoRefreshLibrary)
                        }
                    }
                    val isFullPlayerVisible =
                        playbackState.isPlayerExpanded && playbackState.activeTrack != null
                    BackHandler(enabled = isFullPlayerVisible) {
                        PlaybackManager.setPlayerExpanded(false)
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
                                settings = settings,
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
                                availableFolders = availableFolders,
                                onTrackSelected = { track ->
                                    val index = tracksList.indexOfFirst { it.id == track.id }
                                        .coerceAtLeast(0)
                                    PlaybackManager.handleTrackClick(
                                        queue = tracksList,
                                        index = index,
                                        activeClickAction = settings.activeTrackClickAction
                                    )
                                },
                                onPlayPlaylistTracks = { playlistTracks, startIndex ->
                                    PlaybackManager.handleTrackClick(
                                        queue = playlistTracks,
                                        index = startIndex,
                                        activeClickAction = settings.playlistActiveTrackClickAction
                                    )
                                },
                                searchQuery = searchQuery,
                                onSearchQueryChanged = { query ->
                                    searchQuery = query
                                    viewModel.setSearchQuery(query)
                                },
                                isRefreshing = isRefreshing,
                                onRefreshLibrary = {
                                    viewModel.loadTracks(appContext, isManualRefresh = true)
                                },
                                onSortOrderChanged = { newOrder ->
                                    SettingsRepository.setTrackSortOrder(newOrder)
                                    viewModel.setSortOrder(newOrder)
                                },
                                activeTrack = playbackState.activeTrack,
                                isPlaying = playbackState.isPlaying,
                                onTogglePlayPause = PlaybackManager::togglePlayPause,
                                onExpandPlayer = { PlaybackManager.setPlayerExpanded(true) },
                                onDismissPlayer = PlaybackManager::dismissPlayer,
                                onNextTrack = PlaybackManager::nextTrack,
                                onPreviousTrack = PlaybackManager::previousTrack,
                                mediaController = playbackState.controller
                            )
                            AnimatedVisibility(
                                visible = isFullPlayerVisible,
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
                                val effectiveQueue =
                                    playbackState.queueTracks.ifEmpty { allTracksList }
                                playbackState.activeTrack?.let { currentTrack ->
                                    AudioPlayerScreen(
                                        activeTrack = currentTrack,
                                        queueTracks = effectiveQueue,
                                        isPlaying = playbackState.isPlaying,
                                        coverShape = settings.coverShape,
                                        rotateCover = settings.rotatePlayerCover,
                                        useMarquee = settings.playerMarquee,
                                        showLyricsButton = settings.showPlayerLyricsButton,
                                        showQueueButton = settings.showPlayerQueueButton,
                                        framedControls = settings.framedPlayerControls,
                                        framedGrayFill = settings.framedPlayerGrayFill,
                                        showCover = settings.showTrackCovers,
                                        sliderStyle = settings.playerSliderStyle,
                                        mediaController = playbackState.controller,
                                        onSelectQueueTrack = { index ->
                                            PlaybackManager.playQueueAt(effectiveQueue, index)
                                        },
                                        onTrackUpdated = { updatedTrack ->
                                            viewModel.updateSingleTrack(updatedTrack)
                                            PlaybackManager.onTrackMetadataUpdated(updatedTrack)
                                        },
                                        onBackToLibrary = { PlaybackManager.setPlayerExpanded(false) }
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