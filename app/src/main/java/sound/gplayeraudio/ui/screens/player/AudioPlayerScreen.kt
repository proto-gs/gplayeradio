package sound.gplayeraudio.ui.screens.player

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import kotlinx.coroutines.delay
import sound.gplayeraudio.R
import sound.gplayeraudio.model.AudioTrack
import sound.gplayeraudio.model.CoverShape
import sound.gplayeraudio.model.PlayerSliderStyle
import sound.gplayeraudio.ui.components.MaterialCoverShape
import sound.gplayeraudio.ui.components.PlayerProgressSlider
import sound.gplayeraudio.ui.components.TrackCoverImage
import sound.gplayeraudio.ui.theme.appString
import sound.gplayeraudio.util.formatTime
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
@Composable
fun AudioPlayerScreen(
    coverShape: CoverShape = CoverShape.ROUNDED,
    rotateCover: Boolean = false,
    activeTrack: AudioTrack,
    isPlaying: Boolean,
    showCover: Boolean = true,
    mediaController: MediaController?,
    sliderStyle: PlayerSliderStyle = PlayerSliderStyle.WAVY,
    onBackToLibrary: () -> Unit
) {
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

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val animatedDragY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = tween(durationMillis = 150),
        label = "PlayerSwipeDownAnimation"
    )

    var coverDragX by remember { mutableFloatStateOf(0f) }
    val animatedCoverDragX by animateFloatAsState(
        targetValue = coverDragX,
        animationSpec = tween(durationMillis = 150),
        label = "CoverSwipeTrackAnimation"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(x = 0, y = animatedDragY.roundToInt().coerceAtLeast(0)) }
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { dragOffsetY = 0f },
                    onDragEnd = {
                        if (dragOffsetY > 120f) {
                            currentOnBackToLibrary()
                        }
                        dragOffsetY = 0f
                    },
                    onDragCancel = { dragOffsetY = 0f },
                    onDrag = { change, dragAmount ->
                        if (dragAmount.y > 0f || dragOffsetY > 0f) {
                            change.consume()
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

        val horizontalPadding = when {
            screenWidth >= 840.dp -> 48.dp
            screenWidth >= 600.dp -> 32.dp
            screenWidth < 360.dp -> 16.dp
            else -> 24.dp
        }

        val coverSection: @Composable (Dp) -> Unit = { coverSize ->
            Box(
                modifier = Modifier
                    .offset { IntOffset(x = (animatedCoverDragX * 0.4f).roundToInt(), y = 0) }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { coverDragX = 0f },
                            onDragEnd = {
                                val threshold = 70f
                                if (coverDragX < -threshold) {
                                    currentMediaController?.seekToNextMediaItem()
                                } else if (coverDragX > threshold) {
                                    currentMediaController?.seekToPreviousMediaItem()
                                }
                                coverDragX = 0f
                            },
                            onDragCancel = { coverDragX = 0f },
                            onDrag = { change, dragAmount ->
                                if (abs(dragAmount.x) > abs(dragAmount.y)) {
                                    change.consume()
                                    coverDragX += dragAmount.x
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                TrackCoverImage(
                    albumId = activeTrack.albumId,
                    trackUri = activeTrack.uri,
                    showCover = showCover,
                    modifier = Modifier
                        .size(coverSize)
                        .scale(coverScale)
                        .graphicsLayer {
                            rotationZ = if (rotateCover) currentRotation else 0f
                        }
                        .clip(MaterialCoverShape(coverShape)),
                    iconSize = coverSize * 0.36f
                )
            }
        }

        val controlsSection: @Composable (Modifier) -> Unit = { sectionModifier ->
            val playButtonSize = if (isCompactHeight && !isWideLandscape) 68.dp else 80.dp
            val playIconSize = if (isCompactHeight && !isWideLandscape) 34.dp else 40.dp
            val titleFontSize = if (isCompactHeight && !isWideLandscape) 20.sp else 24.sp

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
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = activeTrack.artist,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(if (isCompactHeight) 20.dp else 36.dp))
                Column(modifier = Modifier.fillMaxWidth()) {
                    PlayerProgressSlider(
                        value = if (duration > 0) playbackPosition.toFloat() / duration else 0f,
                        onValueChange = { percent ->
                            val targetPosition = (percent * duration).toLong()
                            mediaController?.seekTo(targetPosition)
                            playbackPosition = targetPosition
                        },
                        style = sliderStyle,
                        isPlaying = isPlaying
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatTime(playbackPosition),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                        Text(
                            text = formatTime(duration),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(if (isCompactHeight) 12.dp else 20.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = {
                            val nextShuffle = !shuffleModeEnabled
                            shuffleModeEnabled = nextShuffle
                            mediaController?.shuffleModeEnabled = nextShuffle
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        val shuffleTint = if (shuffleModeEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        }
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = null,
                            tint = shuffleTint,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(
                        onClick = { mediaController?.seekToPreviousMediaItem() },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastRewind,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(playButtonSize)
                            .clip(RoundedCornerShape(buttonCornerPercent))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable {
                                mediaController?.let {
                                    if (it.isPlaying) it.pause() else it.play()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(playIconSize)
                        )
                    }
                    IconButton(
                        onClick = { mediaController?.seekToNextMediaItem() },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            val nextMode = when (repeatMode) {
                                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                else -> Player.REPEAT_MODE_OFF
                            }
                            repeatMode = nextMode
                            mediaController?.repeatMode = nextMode
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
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
                        Icon(
                            imageVector = repeatIcon,
                            contentDescription = null,
                            tint = repeatTint,
                            modifier = Modifier.size(24.dp)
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
                IconButton(onClick = currentOnBackToLibrary) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Box {
                    IconButton(onClick = { isSpeedMenuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = if (playbackSpeed != 1.0f) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onBackground
                            }
                        )
                    }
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
                                    mediaController?.setPlaybackSpeed(speed)
                                    isSpeedMenuExpanded = false
                                }
                            )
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
                val availableHeightForCover = screenHeight - 310.dp
                val maxCoverWidth = screenWidth - (horizontalPadding * 2)
                val portraitCoverSize = minOf(
                    availableHeightForCover.coerceAtLeast(140.dp),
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
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}