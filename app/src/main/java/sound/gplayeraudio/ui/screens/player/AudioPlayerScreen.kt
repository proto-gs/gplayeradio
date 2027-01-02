package sound.gplayeraudio.ui.screens.player

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.BedtimeOff
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import kotlinx.coroutines.delay
import sound.gplayeraudio.R
import sound.gplayeraudio.audio.SleepTimerManager
import sound.gplayeraudio.data.PlaylistsRepository
import sound.gplayeraudio.model.AudioTrack
import sound.gplayeraudio.model.CoverShape
import sound.gplayeraudio.model.PlayerSliderStyle
import sound.gplayeraudio.ui.components.MaterialCoverShape
import sound.gplayeraudio.ui.components.PlayerProgressSlider
import sound.gplayeraudio.ui.components.SideArchShape
import sound.gplayeraudio.ui.components.TrackCoverImage
import sound.gplayeraudio.ui.theme.appString
import sound.gplayeraudio.util.formatTime
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.ui.platform.LocalLocale


private enum class PlayerMenuPage {
    MAIN,
    SLEEP_TIMER,
    SPEED
}

@SuppressLint("NonObservableLocale")
@androidx.annotation.OptIn(UnstableApi::class)
@ExperimentalMaterial3Api
@Composable
fun AudioPlayerScreen(
    coverShape: CoverShape = CoverShape.ROUNDED,
    rotateCover: Boolean = false,
    useMarquee: Boolean = false,
    showLyricsButton: Boolean = true,
    showQueueButton: Boolean = true,
    framedControls: Boolean = false,
    framedGrayFill: Boolean = false,
    activeTrack: AudioTrack,
    queueTracks: List<AudioTrack> = emptyList(),
    isPlaying: Boolean,
    showCover: Boolean = true,
    mediaController: MediaController?,
    sliderStyle: PlayerSliderStyle = PlayerSliderStyle.WAVY,
    onTrackUpdated: (AudioTrack) -> Unit = {},
    onSelectQueueTrack: (Int) -> Unit = {},
    onBackToLibrary: () -> Unit
) {
    val playlistsState by PlaylistsRepository.state.collectAsStateWithLifecycle()
    val isFavorite = playlistsState.favoriteTrackIds.contains(activeTrack.id)

    var playbackPosition by remember(activeTrack.id) {
        mutableLongStateOf(mediaController?.currentPosition ?: 0L)
    }
    var duration by remember(activeTrack.id) {
        mutableLongStateOf(
            mediaController?.duration?.takeIf { it > 0L } ?: activeTrack.duration
        )
    }
    var scrubPosition by remember(activeTrack.id) { mutableStateOf<Long?>(null) }





    var shuffleModeEnabled by remember {
        mutableStateOf(mediaController?.shuffleModeEnabled ?: false)
    }
    var repeatMode by remember {
        mutableIntStateOf(mediaController?.repeatMode ?: Player.REPEAT_MODE_OFF)
    }
    val speedOptions = remember { listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f) }
    var playbackSpeed by remember {
        mutableFloatStateOf(mediaController?.playbackParameters?.speed ?: 1.0f)
    }
    var isMoreMenuExpanded by remember { mutableStateOf(false) }
    var activeMenuPage by remember { mutableStateOf(PlayerMenuPage.MAIN) }
    var isEditDialogOpen by remember { mutableStateOf(false) }
    var isAddToPlaylistOpen by remember { mutableStateOf(false) }
    val sleepRemainingMillis by SleepTimerManager.remainingMillis.collectAsStateWithLifecycle()
    val isSleepTimerActive = sleepRemainingMillis > 0L
    val sleepPresetMinutes = remember { listOf(10, 15, 30, 45, 60) }
    val context = LocalContext.current
    val currentMediaController by rememberUpdatedState(mediaController)
    val currentOnBackToLibrary by rememberUpdatedState(onBackToLibrary)

    BackHandler(enabled = true) {
        currentOnBackToLibrary()
    }

    var currentRotation by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, rotateCover) {
        if (isPlaying && rotateCover) {
            var lastFrameTime = withFrameNanos { it }
            while (true) {
                val frameTime = withFrameNanos { it }
                val deltaSeconds = (frameTime - lastFrameTime) / 1_000_000_000f
                lastFrameTime = frameTime
                currentRotation = (currentRotation + 18f * deltaSeconds) % 360f
            }
        }
    }

    LaunchedEffect(isPlaying, activeTrack.id, mediaController) {
        while (true) {
            mediaController?.let {
                playbackPosition = it.currentPosition.coerceAtLeast(0L)
                if (it.duration > 0L) {
                    duration = it.duration
                }
                shuffleModeEnabled = it.shuffleModeEnabled
                repeatMode = it.repeatMode
                playbackSpeed = it.playbackParameters.speed
            }
            if (!isPlaying) break
            delay(500.milliseconds)
        }
    }

    val coverScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.85f,
        animationSpec = tween(durationMillis = 400),
        label = "CoverScaleAnimation"
    )

    val buttonCornerPercent by animateDpAsState(
        targetValue = if (isPlaying) 24.dp else 50.dp,
        animationSpec = tween(durationMillis = 300),
        label = "ButtonShapeAnimation"
    )
    val sleepTimerCanceledMsg = appString(R.string.sleep_timer_canceled)
    val sleepTimerStartedTemplate = appString(R.string.sleep_timer_started)

    val density = LocalDensity.current
    val dismissDistanceThreshold = remember(density) { with(density) { 75.dp.toPx() } }
    val dismissVelocityThreshold = 650f

    val hasBottomButtons = showLyricsButton || showQueueButton
    var isBottomSheetExpanded by remember { mutableStateOf(false) }

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var isDraggingVertically by remember { mutableStateOf(false) }
    val animatedDragY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = if (isDraggingVertically) {
            spring(stiffness = Spring.StiffnessHigh)
        } else {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
        },
        label = "PlayerSwipeDownAnimation"
    )



    if (isEditDialogOpen) {
        TrackEditDialog(
            track = activeTrack,
            showCover = showCover,
            onDismiss = { isEditDialogOpen = false },
            onTrackUpdated = onTrackUpdated,
        )
    }

    if (isAddToPlaylistOpen) {
        AddToPlaylistBottomSheet(
            track = activeTrack,
            onDismiss = { isAddToPlaylistOpen = false }
        )
    }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(x = 0, y = animatedDragY.roundToInt().coerceAtLeast(0)) }
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .pointerInput(hasBottomButtons) {
                val velocityTracker = VelocityTracker()
                val bottomPeekPx = if (hasBottomButtons) 80.dp.toPx() else 0f
                var ignoreGesture = false

                detectDragGestures(
                    onDragStart = { startOffset ->

                        ignoreGesture = isBottomSheetExpanded || (startOffset.y > size.height - bottomPeekPx)
                        if (!ignoreGesture) {
                            isDraggingVertically = true
                            velocityTracker.resetTracking()
                        }
                    },
                    onDragEnd = {
                        if (ignoreGesture) {
                            ignoreGesture = false
                            return@detectDragGestures
                        }
                        isDraggingVertically = false
                        val velocityY = velocityTracker.calculateVelocity().y
                        if (dragOffsetY > dismissDistanceThreshold || velocityY > dismissVelocityThreshold) {
                            currentOnBackToLibrary()
                        }
                        dragOffsetY = 0f
                    },
                    onDragCancel = {
                        ignoreGesture = false
                        isDraggingVertically = false
                        dragOffsetY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        if (ignoreGesture) return@detectDragGestures
                        if (dragAmount.y > 0f || dragOffsetY > 0f) {
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            dragOffsetY = (dragOffsetY + dragAmount.y).coerceAtLeast(0f)
                        }
                    }
                )
            }

    ) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight
        val isTablet = screenWidth >= 600.dp
        val isWideLandscape = screenWidth > screenHeight && screenWidth >= 600.dp
        val isCompactHeight = screenHeight < 640.dp
        val horizontalPadding = when {
            screenWidth >= 840.dp -> 48.dp
            screenWidth >= 600.dp -> 32.dp
            screenWidth < 360.dp -> 16.dp
            else -> 24.dp
        }
        val coverSection: @Composable (Dp) -> Unit = { coverSize ->
            val resolvedCoverShape = remember(coverShape) { MaterialCoverShape(coverShape) }
            val effectiveTracks = queueTracks.ifEmpty { listOf(activeTrack) }
            val controllerIndex = mediaController?.currentMediaItemIndex ?: -1
            val currentIndex = remember(effectiveTracks, activeTrack.id, controllerIndex) {
                if (controllerIndex in effectiveTracks.indices && effectiveTracks[controllerIndex].id == activeTrack.id) {
                    controllerIndex
                } else {
                    effectiveTracks.indexOfFirst { it.id == activeTrack.id }.coerceAtLeast(0)
                }
            }


            val pagerState = rememberPagerState(
                initialPage = currentIndex,
                pageCount = { effectiveTracks.size }
            )
            var isProgrammaticScroll by remember { mutableStateOf(false) }

            LaunchedEffect(currentIndex, effectiveTracks.size) {
                if (pagerState.currentPage != currentIndex && !pagerState.isScrollInProgress) {
                    isProgrammaticScroll = true
                    try {
                        pagerState.animateScrollToPage(currentIndex)
                    } finally {
                        isProgrammaticScroll = false
                    }
                }
            }

            LaunchedEffect(pagerState.settledPage) {
                if (!isProgrammaticScroll &&
                    pagerState.settledPage != currentIndex &&
                    pagerState.settledPage in effectiveTracks.indices
                ) {
                    onSelectQueueTrack(pagerState.settledPage)
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(0.dp),
                pageSpacing = 24.dp,
                beyondViewportPageCount = 1
            ) { pageIndex ->
                val pageTrack = effectiveTracks.getOrNull(pageIndex) ?: activeTrack
                val isPageActive = pageTrack.id == activeTrack.id

                val baseModifier = Modifier
                    .size(coverSize)
                    .scale(if (isPageActive) coverScale else 0.92f)
                    .graphicsLayer {
                        rotationZ = if (rotateCover && isPageActive) currentRotation else 0f
                    }

                val coverWrapperModifier = if (framedControls) {
                    if (framedGrayFill) {
                        baseModifier
                            .clip(resolvedCoverShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(12.dp)
                    } else {
                        baseModifier
                            .clip(resolvedCoverShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                width = 2.dp,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = resolvedCoverShape
                            )
                            .padding(12.dp)
                    }
                } else {
                    baseModifier
                }

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = coverWrapperModifier,
                        contentAlignment = Alignment.Center
                    ) {
                        TrackCoverImage(
                            albumId = pageTrack.albumId,
                            trackUri = pageTrack.uri,
                            customCoverUri = pageTrack.customCoverUri,
                            showCover = showCover,
                            maxDecodeSize = 800,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(resolvedCoverShape),
                            iconSize = coverSize * 0.55f
                        )
                    }
                }
            }
        }



        val controlsSection: @Composable (Modifier) -> Unit = { sectionModifier ->
            val playButtonSize = if (isCompactHeight && !isWideLandscape) 68.dp else 80.dp
            val playIconSize = if (isCompactHeight && !isWideLandscape) 34.dp else 40.dp
            val titleFontSize = if (isCompactHeight && !isWideLandscape) 20.sp else 24.sp
            val archWidth = if (isCompactHeight && !isWideLandscape) 56.dp else 64.dp
            val titleAndArtistModifier = if (useMarquee) {
                Modifier.basicMarquee()
            } else {
                Modifier
            }
            Column(
                modifier = sectionModifier,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = activeTrack.title,
                        fontSize = titleFontSize,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = if (useMarquee) TextOverflow.Clip else TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = titleAndArtistModifier
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = activeTrack.artist,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = if (useMarquee) TextOverflow.Clip else TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = titleAndArtistModifier
                    )
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 20.dp else 36.dp))

                val displayPosition = scrubPosition ?: playbackPosition
                Column(modifier = Modifier.fillMaxWidth()) {
                    PlayerProgressSlider(
                        value = if (duration > 0) displayPosition.toFloat() / duration else 0f,
                        onValueChange = { percent ->
                            scrubPosition = (percent * duration).toLong()
                        },
                        onValueChangeFinished = {
                            val target = scrubPosition
                            if (target != null) {
                                currentMediaController?.seekTo(target)
                                playbackPosition = target
                            }
                            scrubPosition = null
                        },
                        style = sliderStyle,
                        isPlaying = isPlaying
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = 4.dp,
                                vertical = if (framedControls) 4.dp else 0.dp
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerTimeBadge(
                            timeText = formatTime(displayPosition),
                            framed = framedControls,
                            grayFill = framedGrayFill
                        )
                        PlayerTimeBadge(
                            timeText = formatTime(duration),
                            framed = framedControls,
                            grayFill = framedGrayFill
                        )
                    }
                }


                Spacer(modifier = Modifier.height(if (isCompactHeight) 14.dp else 24.dp))
                val shuffleTint = if (shuffleModeEnabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                }
                val repeatIcon = if (repeatMode == Player.REPEAT_MODE_ONE) {
                    Icons.Default.RepeatOne
                } else {
                    Icons.Default.Repeat
                }
                val repeatTint = if (repeatMode != Player.REPEAT_MODE_OFF) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                }

                val playInteraction = remember { MutableInteractionSource() }
                val isPlayPressed by playInteraction.collectIsPressedAsState()
                val playPressScale by animateFloatAsState(
                    targetValue = if (isPlayPressed) 0.90f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "PlayPressScale"
                )
                val playButtonShape = RoundedCornerShape(buttonCornerPercent)
                val playButtonModifier = if (framedControls && !framedGrayFill) {
                    Modifier
                        .size(playButtonSize)
                        .clip(playButtonShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, playButtonShape)
                } else {
                    Modifier
                        .size(playButtonSize)
                        .clip(playButtonShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                }
                val playIconTint = if (framedControls && !framedGrayFill) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }

                if (isTablet) {

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SpringCircleButton(
                            icon = Icons.Default.Shuffle,
                            tint = shuffleTint,
                            size = 44.dp,
                            iconSize = 22.dp,
                            framed = framedControls,
                            grayFill = framedGrayFill,
                            onClick = {
                                val nextShuffle = !shuffleModeEnabled
                                shuffleModeEnabled = nextShuffle
                                currentMediaController?.shuffleModeEnabled = nextShuffle
                            }
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            SpringArchButton(
                                icon = Icons.Default.FastRewind,
                                tint = MaterialTheme.colorScheme.primary,
                                isLeft = true,
                                framed = framedControls,
                                grayFill = framedGrayFill,
                                archWidth = archWidth,
                                archHeight = playButtonSize,
                                onClick = { currentMediaController?.seekToPreviousMediaItem() }
                            )
                            Box(
                                modifier = Modifier
                                    .graphicsLayer {
                                        scaleX = playPressScale
                                        scaleY = playPressScale
                                    }
                                    .then(playButtonModifier)
                                    .clickable(
                                        interactionSource = playInteraction,
                                        indication = ripple(),
                                        onClick = {
                                            currentMediaController?.let {
                                                if (it.isPlaying) it.pause() else it.play()
                                            }
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = playIconTint,
                                    modifier = Modifier.size(playIconSize)
                                )
                            }
                            SpringArchButton(
                                icon = Icons.Default.FastForward,
                                tint = MaterialTheme.colorScheme.primary,
                                isLeft = false,
                                framed = framedControls,
                                grayFill = framedGrayFill,
                                archWidth = archWidth,
                                archHeight = playButtonSize,
                                onClick = { currentMediaController?.seekToNextMediaItem() }
                            )
                        }
                        SpringCircleButton(
                            icon = repeatIcon,
                            tint = repeatTint,
                            size = 44.dp,
                            iconSize = 22.dp,
                            framed = framedControls,
                            grayFill = framedGrayFill,
                            onClick = {
                                val nextMode = when (repeatMode) {
                                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                    else -> Player.REPEAT_MODE_OFF
                                }
                                repeatMode = nextMode
                                currentMediaController?.repeatMode = nextMode
                            }
                        )
                    }
                } else {

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SpringCircleButton(
                            icon = Icons.Default.Shuffle,
                            tint = shuffleTint,
                            size = 44.dp,
                            iconSize = 22.dp,
                            framed = framedControls,
                            grayFill = framedGrayFill,
                            onClick = {
                                val nextShuffle = !shuffleModeEnabled
                                shuffleModeEnabled = nextShuffle
                                currentMediaController?.shuffleModeEnabled = nextShuffle
                            }
                        )
                        SpringArchButton(
                            icon = Icons.Default.FastRewind,
                            tint = MaterialTheme.colorScheme.primary,
                            isLeft = true,
                            framed = framedControls,
                            grayFill = framedGrayFill,
                            archWidth = archWidth,
                            archHeight = playButtonSize,
                            onClick = { currentMediaController?.seekToPreviousMediaItem() }
                        )
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = playPressScale
                                    scaleY = playPressScale
                                }
                                .then(playButtonModifier)
                                .clickable(
                                    interactionSource = playInteraction,
                                    indication = ripple(),
                                    onClick = {
                                        currentMediaController?.let {
                                            if (it.isPlaying) it.pause() else it.play()
                                        }
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = playIconTint,
                                modifier = Modifier.size(playIconSize)
                            )
                        }
                        SpringArchButton(
                            icon = Icons.Default.FastForward,
                            tint = MaterialTheme.colorScheme.primary,
                            isLeft = false,
                            framed = framedControls,
                            grayFill = framedGrayFill,
                            archWidth = archWidth,
                            archHeight = playButtonSize,
                            onClick = { currentMediaController?.seekToNextMediaItem() }
                        )
                        SpringCircleButton(
                            icon = repeatIcon,
                            tint = repeatTint,
                            size = 44.dp,
                            iconSize = 22.dp,
                            framed = framedControls,
                            grayFill = framedGrayFill,
                            onClick = {
                                val nextMode = when (repeatMode) {
                                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                    else -> Player.REPEAT_MODE_OFF
                                }
                                repeatMode = nextMode
                                currentMediaController?.repeatMode = nextMode
                            }
                        )
                    }
                }


            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPadding, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                SpringCircleButton(
                    icon = Icons.Default.KeyboardArrowDown,
                    tint = MaterialTheme.colorScheme.onBackground,
                    size = 42.dp,
                    iconSize = 28.dp,
                    framed = framedControls,
                    grayFill = framedGrayFill,
                    onClick = currentOnBackToLibrary
                )


                Box {
                    val hasActiveModifier = isSleepTimerActive || playbackSpeed != 1.0f
                    SpringCircleButton(
                        icon = Icons.Default.MoreVert,
                        tint = if (hasActiveModifier) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        },
                        size = 42.dp,
                        iconSize = 24.dp,
                        framed = framedControls,
                        grayFill = framedGrayFill,
                        onClick = {
                            activeMenuPage = PlayerMenuPage.MAIN
                            isMoreMenuExpanded = true
                        }
                    )

                    DropdownMenu(
                        expanded = isMoreMenuExpanded,
                        onDismissRequest = {
                            isMoreMenuExpanded = false
                            activeMenuPage = PlayerMenuPage.MAIN
                        },
                        modifier = Modifier
                            .widthIn(min = 230.dp)
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        when (activeMenuPage) {
                            PlayerMenuPage.MAIN -> {

                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (isFavorite) {
                                                appString(R.string.remove_from_favorites)
                                            } else {
                                                appString(R.string.add_to_favorites)
                                            },
                                            color = if (isFavorite) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            fontWeight = if (isFavorite) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = null,
                                            tint = if (isFavorite) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    onClick = {
                                        PlaylistsRepository.toggleFavorite(activeTrack.id)
                                        isMoreMenuExpanded = false
                                    }
                                )

                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = appString(R.string.add_to_playlist),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    onClick = {
                                        isMoreMenuExpanded = false
                                        isAddToPlaylistOpen = true
                                    }
                                )


                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = appString(R.string.edit_track_title),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    onClick = {
                                        isMoreMenuExpanded = false
                                        isEditDialogOpen = true
                                    }
                                )

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                )

                                // 3. Таймер сна -> открывает подменю внутри этого же DropdownMenu
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = appString(R.string.sleep_timer),
                                                color = if (isSleepTimerActive) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                fontWeight = if (isSleepTimerActive) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                            if (isSleepTimerActive) {
                                                Text(
                                                    text = formatTime(sleepRemainingMillis),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontSize = 12.sp
                                                )
                                            }
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Bedtime,
                                            contentDescription = null,
                                            tint = if (isSleepTimerActive) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = { activeMenuPage = PlayerMenuPage.SLEEP_TIMER }
                                )

                                // 4. Скорость воспроизведения -> открывает подменю внутри этого же DropdownMenu
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = appString(R.string.playback_speed),
                                                color = if (playbackSpeed != 1.0f) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                fontWeight = if (playbackSpeed != 1.0f) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                            if (playbackSpeed != 1.0f) {
                                                Text(
                                                    text = "${playbackSpeed}x",
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontSize = 12.sp
                                                )
                                            }
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.History,
                                            contentDescription = null,
                                            tint = if (playbackSpeed != 1.0f) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = { activeMenuPage = PlayerMenuPage.SPEED }
                                )
                            }
                            PlayerMenuPage.SLEEP_TIMER -> {

                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = appString(R.string.back),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    onClick = { activeMenuPage = PlayerMenuPage.MAIN }
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                )
                                if (isSleepTimerActive) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "${appString(R.string.sleep_timer_off)} (${
                                                    formatTime(
                                                        sleepRemainingMillis
                                                    )
                                                })",
                                                color = MaterialTheme.colorScheme.error,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.BedtimeOff,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            SleepTimerManager.cancelTimer()
                                            Toast.makeText(
                                                context,
                                                sleepTimerCanceledMsg,
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            isMoreMenuExpanded = false
                                            activeMenuPage = PlayerMenuPage.MAIN
                                        }
                                    )
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    )
                                }
                                sleepPresetMinutes.forEach { minutes ->
                                    val label = String.format(
                                        java.util.Locale.getDefault(),
                                        appString(R.string.sleep_timer_minutes),
                                        minutes
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = label,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = {
                                            SleepTimerManager.startTimer(context, minutes)
                                            Toast.makeText(
                                                context,
                                                String.format(
                                                    java.util.Locale.getDefault(),
                                                    sleepTimerStartedTemplate,
                                                    minutes
                                                ),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            isMoreMenuExpanded = false
                                            activeMenuPage = PlayerMenuPage.MAIN
                                        }
                                    )
                                }
                            }
                            PlayerMenuPage.SPEED -> {

                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = appString(R.string.back),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    onClick = { activeMenuPage = PlayerMenuPage.MAIN }
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                )
                                speedOptions.forEach { speed ->
                                    val isSelected = abs(playbackSpeed - speed) < 0.05f
                                    val label = when (speed) {
                                        1.0f -> appString(R.string.speed_normal)
                                        else -> "${speed}x"
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = label,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        trailingIcon = {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        },
                                        onClick = {
                                            playbackSpeed = speed
                                            currentMediaController?.setPlaybackSpeed(speed)
                                            isMoreMenuExpanded = false
                                            activeMenuPage = PlayerMenuPage.MAIN
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }


            if (isWideLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(36.dp)
                ) {
                    val landscapeCoverSize = minOf(screenHeight * 0.72f, screenWidth * 0.45f, 460.dp)
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        coverSection(landscapeCoverSize)
                    }
                    controlsSection(
                        Modifier
                            .weight(1f)
                            .widthIn(max = 520.dp)
                    )
                }
            } else {
                val extraBottomSpace = if (hasBottomButtons) 84.dp else 0.dp
                val availableHeightForCover = screenHeight - 335.dp - extraBottomSpace
                val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val bottomPeekSpace = if (hasBottomButtons) 92.dp + navBarBottom else 24.dp + navBarBottom
                val containerMaxWidth = if (isTablet) 640.dp else 500.dp
                val maxCoverWidth = minOf(screenWidth - (horizontalPadding * 2), containerMaxWidth)

                val portraitCoverSize = if (isTablet) {
                    minOf(
                        availableHeightForCover.coerceAtLeast(220.dp),
                        maxCoverWidth * 0.92f
                    )
                } else {
                    minOf(
                        availableHeightForCover.coerceAtLeast(130.dp),
                        maxCoverWidth,
                        350.dp
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = containerMaxWidth)
                        .align(Alignment.CenterHorizontally),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.weight(0.75f))
                    coverSection(portraitCoverSize)
                    Spacer(modifier = Modifier.weight(1.15f))
                    controlsSection(Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(bottomPeekSpace))
                }

            }


        }
        PlayerBottomTabsSheet(
            tracks = queueTracks,
            activeTrack = activeTrack,
            showCover = showCover,
            showQueueTab = showQueueButton,
            showLyricsTab = showLyricsButton,
            onExpandedStateChanged = { expanded ->
                isBottomSheetExpanded = expanded
            },
            onTrackClick = { index ->
                onSelectQueueTrack(index)
            }
        )

    }
}
@Composable
private fun neutralGrayFill(): Color = MaterialTheme.colorScheme.surfaceVariant
@Composable
private fun PlayerTimeBadge(
    timeText: String,
    framed: Boolean,
    grayFill: Boolean
) {
    val modifier = if (framed) {
        val bg = if (grayFill) neutralGrayFill() else MaterialTheme.colorScheme.surface
        val base = Modifier
            .clip(CircleShape)
            .background(bg)
        if (grayFill) {
            base.padding(horizontal = 10.dp, vertical = 4.dp)
        } else {
            base
                .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        }
    } else {
        Modifier
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(
            text = timeText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
@Composable
private fun SpringCircleButton(
    icon: ImageVector,
    tint: Color,
    size: Dp,
    iconSize: Dp,
    framed: Boolean,
    grayFill: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "CircleButtonScale"
    )
    val containerModifier = if (framed) {
        val bg = if (grayFill) neutralGrayFill() else MaterialTheme.colorScheme.surface
        if (grayFill) {
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(bg)
        } else {
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(bg)
                .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, CircleShape)
        }
    } else {
        Modifier
            .size(size)
            .clip(CircleShape)
    }
    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(containerModifier)
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}
@Composable
private fun SpringArchButton(
    icon: ImageVector,
    tint: Color,
    isLeft: Boolean,
    framed: Boolean,
    grayFill: Boolean,
    archWidth: Dp,
    archHeight: Dp,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "ArchButtonScale"
    )
    val archShape = SideArchShape(flatOnLeft = !isLeft)
    val bgColor = when {
        framed && grayFill -> neutralGrayFill()
        framed -> MaterialTheme.colorScheme.surface
        else -> neutralGrayFill()
    }
    val containerModifier = if (framed && !grayFill) {
        Modifier
            .size(width = archWidth, height = archHeight)
            .clip(archShape)
            .background(bgColor)
            .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, archShape)
    } else {
        Modifier
            .size(width = archWidth, height = archHeight)
            .clip(archShape)
            .background(bgColor)
    }
    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(containerModifier)
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(28.dp)
        )
    }
}



