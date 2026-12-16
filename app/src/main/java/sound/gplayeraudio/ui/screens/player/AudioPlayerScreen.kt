package sound.gplayeraudio.ui.screens.player

import android.app.Activity
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.Subject
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import kotlinx.coroutines.launch
import sound.gplayeraudio.R
import sound.gplayeraudio.data.FileEditResult
import sound.gplayeraudio.data.PlaylistsRepository
import sound.gplayeraudio.data.getTrackLyrics
import sound.gplayeraudio.data.saveLocalTrackOverride
import sound.gplayeraudio.data.writeMetadataToAudioFile
import sound.gplayeraudio.model.AudioTrack
import sound.gplayeraudio.model.CoverShape
import sound.gplayeraudio.model.PlayerSliderStyle
import sound.gplayeraudio.ui.components.MaterialCoverShape
import sound.gplayeraudio.ui.components.PlayerProgressSlider
import sound.gplayeraudio.ui.components.SideArchShape
import sound.gplayeraudio.ui.components.TrackCoverImage
import sound.gplayeraudio.ui.components.invalidateTrackCoverCache
import sound.gplayeraudio.ui.theme.appString
import sound.gplayeraudio.util.formatTime
import kotlin.math.abs
import kotlin.math.roundToInt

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
    onResetLocalOverride: () -> Unit = {},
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
    var isSpeedMenuExpanded by remember { mutableStateOf(false) }
    var isEditDialogOpen by remember { mutableStateOf(false) }
    var isLyricsSheetOpen by remember { mutableStateOf(false) }
    var isQueueSheetOpen by remember { mutableStateOf(false) }
    var isAddToPlaylistOpen by remember { mutableStateOf(false) }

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
            delay(500)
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

    val density = LocalDensity.current
    val dismissDistanceThreshold = remember(density) { with(density) { 75.dp.toPx() } }
    val horizontalSwipeThreshold = remember(density) { with(density) { 50.dp.toPx() } }
    val dismissVelocityThreshold = 650f
    val horizontalVelocityThreshold = 550f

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

    var coverDragX by remember { mutableFloatStateOf(0f) }
    var isDraggingCoverHorizontally by remember { mutableStateOf(false) }
    val animatedCoverDragX by animateFloatAsState(
        targetValue = coverDragX,
        animationSpec = if (isDraggingCoverHorizontally) {
            spring(stiffness = Spring.StiffnessHigh)
        } else {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
        },
        label = "CoverSwipeTrackAnimation"
    )
    if (isEditDialogOpen) {
        TrackEditDialog(
            track = activeTrack,
            showCover = showCover,
            onDismiss = { isEditDialogOpen = false },
            onTrackUpdated = onTrackUpdated,
            onResetLocalOverride = onResetLocalOverride
        )
    }
    if (isLyricsSheetOpen) {
        LyricsBottomSheet(
            track = activeTrack,
            onDismiss = { isLyricsSheetOpen = false }
        )
    }
    if (isQueueSheetOpen) {
        QueueBottomSheet(
            tracks = queueTracks,
            activeTrack = activeTrack,
            showCover = showCover,
            onTrackClick = { index ->
                onSelectQueueTrack(index)
                isQueueSheetOpen = false
            },
            onDismiss = { isQueueSheetOpen = false }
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
            .systemBarsPadding()
            .pointerInput(Unit) {
                val velocityTracker = VelocityTracker()
                detectDragGestures(
                    onDragStart = {
                        isDraggingVertically = true
                        velocityTracker.resetTracking()
                    },
                    onDragEnd = {
                        isDraggingVertically = false
                        val velocityY = velocityTracker.calculateVelocity().y
                        if (dragOffsetY > dismissDistanceThreshold || velocityY > dismissVelocityThreshold) {
                            currentOnBackToLibrary()
                        }
                        dragOffsetY = 0f
                    },
                    onDragCancel = {
                        isDraggingVertically = false
                        dragOffsetY = 0f
                    },
                    onDrag = { change, dragAmount ->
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
        val isWideLandscape = screenWidth > screenHeight && screenWidth >= 600.dp
        val isCompactHeight = screenHeight < 640.dp
        val hasBottomButtons = showLyricsButton || showQueueButton
        val horizontalPadding = when {
            screenWidth >= 840.dp -> 48.dp
            screenWidth >= 600.dp -> 32.dp
            screenWidth < 360.dp -> 16.dp
            else -> 24.dp
        }
        val coverSection: @Composable (Dp) -> Unit = { coverSize ->
            val resolvedCoverShape = MaterialCoverShape(coverShape)
            val baseRotationModifier = Modifier
                .size(coverSize)
                .scale(coverScale)
                .graphicsLayer {
                    rotationZ = if (rotateCover) currentRotation else 0f
                }
            val coverWrapperModifier = if (framedControls) {
                if (framedGrayFill) {
                    baseRotationModifier
                        .clip(resolvedCoverShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(12.dp)
                } else {
                    baseRotationModifier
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
                baseRotationModifier
            }
            Box(
                modifier = Modifier
                    .offset { IntOffset(x = (animatedCoverDragX * 0.45f).roundToInt(), y = 0) }
                    .pointerInput(Unit) {
                        val velocityTracker = VelocityTracker()
                        var gestureAxisLocked: Int? = null
                        detectDragGestures(
                            onDragStart = {
                                gestureAxisLocked = null
                                velocityTracker.resetTracking()
                            },
                            onDragEnd = {
                                val velocity = velocityTracker.calculateVelocity()
                                if (gestureAxisLocked == 1) {
                                    isDraggingCoverHorizontally = false
                                    if (coverDragX < -horizontalSwipeThreshold || velocity.x < -horizontalVelocityThreshold) {
                                        currentMediaController?.seekToNextMediaItem()
                                    } else if (coverDragX > horizontalSwipeThreshold || velocity.x > horizontalVelocityThreshold) {
                                        currentMediaController?.seekToPreviousMediaItem()
                                    }
                                    coverDragX = 0f
                                } else if (gestureAxisLocked == 2) {
                                    isDraggingVertically = false
                                    if (dragOffsetY > dismissDistanceThreshold || velocity.y > dismissVelocityThreshold) {
                                        currentOnBackToLibrary()
                                    }
                                    dragOffsetY = 0f
                                }
                                gestureAxisLocked = null
                            },
                            onDragCancel = {
                                isDraggingCoverHorizontally = false
                                isDraggingVertically = false
                                coverDragX = 0f
                                dragOffsetY = 0f
                                gestureAxisLocked = null
                            },
                            onDrag = { change, dragAmount ->
                                if (gestureAxisLocked == null) {
                                    gestureAxisLocked = if (abs(dragAmount.x) >= abs(dragAmount.y)) 1 else 2
                                    if (gestureAxisLocked == 1) {
                                        isDraggingCoverHorizontally = true
                                    } else {
                                        isDraggingVertically = true
                                    }
                                }
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                if (gestureAxisLocked == 1) {
                                    coverDragX += dragAmount.x
                                } else if (gestureAxisLocked == 2) {
                                    if (dragAmount.y > 0f || dragOffsetY > 0f) {
                                        dragOffsetY = (dragOffsetY + dragAmount.y).coerceAtLeast(0f)
                                    }
                                }
                            }
                        )
                    }
                    .then(coverWrapperModifier),
                contentAlignment = Alignment.Center
            ) {
                TrackCoverImage(
                    albumId = activeTrack.albumId,
                    trackUri = activeTrack.uri,
                    customCoverUri = activeTrack.customCoverUri,
                    showCover = showCover,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(resolvedCoverShape),
                    iconSize = coverSize * 0.36f
                )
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
                Spacer(modifier = Modifier.height(if (isCompactHeight) 16.dp else 30.dp))
                Column(modifier = Modifier.fillMaxWidth()) {
                    PlayerProgressSlider(
                        value = if (duration > 0) playbackPosition.toFloat() / duration else 0f,
                        onValueChange = { percent ->
                            val targetPosition = (percent * duration).toLong()
                            currentMediaController?.seekTo(targetPosition)
                            playbackPosition = targetPosition
                        },
                        style = sliderStyle,
                        isPlaying = isPlaying
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = if (framedControls) 4.dp else 0.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerTimeBadge(
                            timeText = formatTime(playbackPosition),
                            framed = framedControls,
                            grayFill = framedGrayFill
                        )
                        AddToPlaylistInlineBadge(
                            framed = framedControls,
                            grayFill = framedGrayFill,
                            onClick = { isAddToPlaylistOpen = true }
                        )
                        PlayerTimeBadge(
                            timeText = formatTime(duration),
                            framed = framedControls,
                            grayFill = framedGrayFill
                        )
                    }
                }
                Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 18.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val shuffleTint = if (shuffleModeEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    }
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
                if (hasBottomButtons) {
                    Spacer(modifier = Modifier.height(if (isCompactHeight) 12.dp else 20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showQueueButton) {
                            PlayerBottomSheetButton(
                                icon = Icons.AutoMirrored.Filled.QueueMusic,
                                label = appString(R.string.queue),
                                framed = framedControls,
                                grayFill = framedGrayFill,
                                onClick = { isQueueSheetOpen = true },
                                modifier = if (showLyricsButton) Modifier.weight(1f) else Modifier.widthIn(min = 170.dp)
                            )
                        }
                        if (showLyricsButton) {
                            PlayerBottomSheetButton(
                                icon = Icons.AutoMirrored.Filled.Subject,
                                label = appString(R.string.lyrics),
                                framed = framedControls,
                                grayFill = framedGrayFill,
                                onClick = { isLyricsSheetOpen = true },
                                modifier = if (showQueueButton) Modifier.weight(1f) else Modifier.widthIn(min = 170.dp)
                            )
                        }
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SpringCircleButton(
                        icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        tint = if (isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        },
                        size = 42.dp,
                        iconSize = 21.dp,
                        framed = framedControls,
                        grayFill = framedGrayFill,
                        onClick = { PlaylistsRepository.toggleFavorite(activeTrack.id) }
                    )
                    SpringCircleButton(
                        icon = Icons.Default.Edit,
                        tint = MaterialTheme.colorScheme.onBackground,
                        size = 42.dp,
                        iconSize = 20.dp,
                        framed = framedControls,
                        grayFill = framedGrayFill,
                        onClick = { isEditDialogOpen = true }
                    )
                    Box {
                        SpringCircleButton(
                            icon = Icons.Default.History,
                            tint = if (playbackSpeed != 1.0f) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onBackground
                            },
                            size = 42.dp,
                            iconSize = 24.dp,
                            framed = framedControls,
                            grayFill = framedGrayFill,
                            onClick = { isSpeedMenuExpanded = true }
                        )
                        DropdownMenu(
                            expanded = isSpeedMenuExpanded,
                            onDismissRequest = { isSpeedMenuExpanded = false },
                            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                        ) {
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
                                        isSpeedMenuExpanded = false
                                    }
                                )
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
                    horizontalArrangement = Arrangement.spacedBy(32.dp)
                ) {
                    val landscapeCoverSize = minOf(screenHeight * 0.68f, screenWidth * 0.42f, 380.dp)
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        coverSection(landscapeCoverSize)
                    }
                    controlsSection(
                        Modifier
                            .weight(1f)
                            .widthIn(max = 480.dp)
                    )
                }
            } else {
                val extraBottomSpace = if (hasBottomButtons) 54.dp else 0.dp
                val availableHeightForCover = screenHeight - 310.dp - extraBottomSpace
                val maxCoverWidth = screenWidth - (horizontalPadding * 2)
                val portraitCoverSize = minOf(
                    availableHeightForCover.coerceAtLeast(130.dp),
                    maxCoverWidth,
                    360.dp
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 500.dp)
                        .align(Alignment.CenterHorizontally),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    coverSection(portraitCoverSize)
                    Spacer(modifier = Modifier.weight(1f))
                    controlsSection(Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}
@Composable
private fun neutralGreyFill(): Color = MaterialTheme.colorScheme.surfaceVariant
@Composable
private fun PlayerTimeBadge(
    timeText: String,
    framed: Boolean,
    grayFill: Boolean
) {
    val modifier = if (framed) {
        val bg = if (grayFill) neutralGreyFill() else MaterialTheme.colorScheme.surface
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
private fun AddToPlaylistInlineBadge(
    framed: Boolean,
    grayFill: Boolean,
    onClick: () -> Unit
) {
    val bgColor = when {
        framed && grayFill -> neutralGreyFill()
        framed -> MaterialTheme.colorScheme.surface
        else -> neutralGreyFill()
    }
    val shape = CircleShape
    val modifier = if (framed && !grayFill) {
        Modifier
            .clip(shape)
            .background(bgColor)
            .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, shape)
    } else {
        Modifier
            .clip(shape)
            .background(bgColor)
    }
    Row(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Default.PlaylistAdd,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = appString(R.string.to_playlist),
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
        val bg = if (grayFill) neutralGreyFill() else MaterialTheme.colorScheme.surface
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
        framed && grayFill -> neutralGreyFill()
        framed -> MaterialTheme.colorScheme.surface
        else -> neutralGreyFill()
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
@Composable
private fun PlayerBottomSheetButton(
    icon: ImageVector,
    label: String,
    framed: Boolean,
    grayFill: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    val bgColor = when {
        framed && grayFill -> neutralGreyFill()
        framed -> MaterialTheme.colorScheme.surface
        else -> neutralGreyFill()
    }
    val styleModifier = if (framed && !grayFill) {
        modifier
            .height(42.dp)
            .clip(shape)
            .background(bgColor)
            .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, shape)
    } else {
        modifier
            .height(42.dp)
            .clip(shape)
            .background(bgColor)
    }
    Row(
        modifier = styleModifier
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddToPlaylistBottomSheet(
    track: AudioTrack,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val playlistsState by PlaylistsRepository.state.collectAsStateWithLifecycle()
    val isFavorite = playlistsState.favoriteTrackIds.contains(track.id)
    var isCreateDialogOpen by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = appString(R.string.add_to_playlist),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${track.title} • ${track.artist}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(16.dp)
                    )
                    .clickable { PlaylistsRepository.toggleFavorite(track.id) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = null,
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = appString(R.string.favorites),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Checkbox(
                    checked = isFavorite,
                    onCheckedChange = { PlaylistsRepository.toggleFavorite(track.id) }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(neutralGreyFill())
                    .clickable {
                        newPlaylistName = ""
                        isCreateDialogOpen = true
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = appString(R.string.new_playlist),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(playlistsState.playlists, key = { it.id }) { playlist ->
                    val isInPlaylist = track.id in playlist.trackIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable {
                                PlaylistsRepository.toggleTrackInPlaylist(playlist.id, track.id)
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = playlist.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatLocalizedTracksCount(playlist.trackIds.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Checkbox(
                            checked = isInPlaylist,
                            onCheckedChange = {
                                PlaylistsRepository.toggleTrackInPlaylist(playlist.id, track.id)
                            }
                        )
                    }
                }
            }
        }
    }
    if (isCreateDialogOpen) {
        AlertDialog(
            onDismissRequest = { isCreateDialogOpen = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(appString(R.string.create_playlist)) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    singleLine = true,
                    placeholder = { Text(appString(R.string.playlist_name_hint)) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newPlaylistName.trim().isNotEmpty(),
                    onClick = {
                        PlaylistsRepository.createPlaylist(
                            name = newPlaylistName.trim(),
                            initialTrackId = track.id
                        )
                        isCreateDialogOpen = false
                    }
                ) {
                    Text(appString(R.string.create))
                }
            },
            dismissButton = {
                TextButton(onClick = { isCreateDialogOpen = false }) {
                    Text(appString(R.string.cancel))
                }
            }
        )
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueBottomSheet(
    tracks: List<AudioTrack>,
    activeTrack: AudioTrack,
    showCover: Boolean,
    onTrackClick: (Int) -> Unit,
    onDismiss: () -> Unit
) {


    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val rawHeader = appString(R.string.playback_queue_count)
    val headerText = remember(rawHeader, tracks.size) {
        runCatching { String.format(rawHeader, tracks.size) }.getOrDefault(rawHeader)
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Text(
                text = headerText,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(tracks, key = { index, item -> "${item.id}_$index" }) { index, item ->
                    val isCurrent = item.id == activeTrack.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isCurrent) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            )
                            .then(
                                if (isCurrent) {
                                    Modifier.border(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                        RoundedCornerShape(14.dp)
                                    )
                                } else Modifier
                            )
                            .clickable { onTrackClick(index) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackCoverImage(
                            albumId = item.albumId,
                            trackUri = item.uri,
                            customCoverUri = item.customCoverUri,
                            showCover = showCover,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            iconSize = 20.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isCurrent) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsBottomSheet(
    track: AudioTrack,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val lyricsText by produceState<String?>(
        initialValue = null,
        key1 = track.id,
        key2 = track.uri
    ) {
        value = getTrackLyrics(context, track) ?: ""
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = appString(R.string.lyrics),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${track.title} — ${track.artist}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(16.dp))
            when (val text = lyricsText) {
                null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                "" -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = appString(R.string.lyrics_not_found),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            lineHeight = 26.sp
                        )
                    }
                }
            }
        }
    }
}
@Composable
private fun TrackEditDialog(
    track: AudioTrack,
    showCover: Boolean,
    onDismiss: () -> Unit,
    onTrackUpdated: (AudioTrack) -> Unit,
    onResetLocalOverride: () -> Unit
) {
    val savedMsg = appString(R.string.saved)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember(track.id) { mutableStateOf(track.title) }
    var artist by remember(track.id) { mutableStateOf(track.artist) }
    var selectedCoverUri by remember(track.id) { mutableStateOf<Uri?>(null) }
    var writeToFile by remember(track.id) { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val previewCoverUri = selectedCoverUri ?: track.customCoverUri

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedCoverUri = uri
        }
    }

    val writePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            scope.launch {
                try {
                    val finalTitle = title.trim().ifEmpty { track.title }
                    val finalArtist = artist.trim().ifEmpty { track.artist }
                    val fileResult = writeMetadataToAudioFile(
                        context = context,
                        track = track,
                        newTitle = finalTitle,
                        newArtist = finalArtist,
                        selectedImageUri = selectedCoverUri
                    )
                    if (fileResult is FileEditResult.Error) {
                        Toast.makeText(context, fileResult.message, Toast.LENGTH_SHORT).show()
                    }
                    val updated = saveLocalTrackOverride(
                        context = context,
                        track = track,
                        newTitle = finalTitle,
                        newArtist = finalArtist,
                        selectedImageUri = selectedCoverUri,
                        removeCover = false
                    )
                    invalidateTrackCoverCache(track.uri, track.albumId, track.customCoverUri)
                    onTrackUpdated(updated)
                    Toast.makeText(context, savedMsg, Toast.LENGTH_SHORT).show()
                    onDismiss()
                } finally {
                    isSaving = false
                }
            }
        } else {
            isSaving = false
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = appString(R.string.edit_track_title),
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(124.dp),
                    contentAlignment = Alignment.Center
                ) {
                    TrackCoverImage(
                        albumId = track.albumId,
                        trackUri = track.uri,
                        customCoverUri = previewCoverUri,
                        showCover = showCover,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { imagePicker.launch("image/*") },
                        iconSize = 46.dp
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 4.dp, y = 4.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable { imagePicker.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = appString(R.string.change_cover),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(appString(R.string.track_title_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text(appString(R.string.artist_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = appString(R.string.save_mode_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { writeToFile = false }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = !writeToFile,
                        onClick = { writeToFile = false },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = MaterialTheme.colorScheme.primary,
                            unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appString(R.string.save_in_player_only),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = appString(R.string.save_in_player_only_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { writeToFile = true }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = writeToFile,
                        onClick = { writeToFile = true },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = MaterialTheme.colorScheme.primary,
                            unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appString(R.string.save_to_audio_file),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = appString(R.string.save_to_audio_file_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving && title.trim().isNotEmpty(),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
                onClick = {
                    isSaving = true
                    scope.launch {
                        var waitingForPermission = false
                        try {
                            val finalTitle = title.trim()
                            val finalArtist = artist.trim().ifEmpty { track.artist }
                            if (writeToFile) {
                                when (
                                    val editResult = writeMetadataToAudioFile(
                                        context = context,
                                        track = track,
                                        newTitle = finalTitle,
                                        newArtist = finalArtist,
                                        selectedImageUri = selectedCoverUri
                                    )
                                ) {
                                    is FileEditResult.PermissionRequired -> {
                                        waitingForPermission = true
                                        writePermissionLauncher.launch(
                                            IntentSenderRequest.Builder(editResult.intentSender).build()
                                        )
                                        return@launch
                                    }
                                    is FileEditResult.Error -> {
                                        Toast.makeText(context, editResult.message, Toast.LENGTH_SHORT).show()
                                    }
                                    FileEditResult.Success -> Unit
                                }
                            }
                            val updated = saveLocalTrackOverride(
                                context = context,
                                track = track,
                                newTitle = finalTitle,
                                newArtist = finalArtist,
                                selectedImageUri = selectedCoverUri,
                                removeCover = false
                            )
                            invalidateTrackCoverCache(track.uri, track.albumId, track.customCoverUri)
                            onTrackUpdated(updated)
                            Toast.makeText(context, savedMsg, Toast.LENGTH_SHORT).show()
                            onDismiss()
                        } finally {
                            if (!waitingForPermission) {
                                isSaving = false
                            }
                        }
                    }
                }
            ) {
                Text(
                    text = appString(R.string.save),
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSaving,
                onClick = onDismiss
            ) {
                Text(
                    text = appString(R.string.cancel),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    )
}
@Composable
private fun formatLocalizedTracksCount(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    val resId = when {
        mod100 in 11..14 -> R.string.tracks_count_many
        mod10 == 1 -> R.string.tracks_count_one
        mod10 in 2..4 -> R.string.tracks_count_few
        else -> R.string.tracks_count_many
    }
    val template = appString(resId)
    return runCatching { String.format(template, count) }.getOrDefault("$count")

}
