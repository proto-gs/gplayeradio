package sound.gplayeraudio.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import sound.gplayeraudio.R
import sound.gplayeraudio.audio.AudioEqualizerManager
import sound.gplayeraudio.model.AppLanguage
import sound.gplayeraudio.ui.theme.appString
import java.util.Locale
import kotlin.math.roundToInt

@ExperimentalMaterial3Api
@Composable
fun EqualizerScreen(
    appLanguage: AppLanguage,
    onBack: () -> Unit
) {
    BackHandler(enabled = true) {
        onBack()
    }

    val context = LocalContext.current
    LaunchedEffect(Unit) {
        AudioEqualizerManager.init(context)
    }

    val eqState by AudioEqualizerManager.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = appString(R.string.settings_equalizer),
                        fontWeight = FontWeight.Normal,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = appString(R.string.back),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { AudioEqualizerManager.resetAllBands() },
                        enabled = eqState.isEnabled
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = appString(R.string.reset),
                            tint = if (eqState.isEnabled) {
                                MaterialTheme.colorScheme.onBackground
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val toggleBg = if (eqState.isEnabled) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(toggleBg)
                    .clickable { AudioEqualizerManager.setEnabled(!eqState.isEnabled) }
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (eqState.isEnabled) {
                            appString(R.string.equalizer_enabled_title)
                        } else {
                            appString(R.string.equalizer_disabled_title)
                        },
                        color = if (eqState.isEnabled) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = appString(R.string.equalizer_subtitle),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                }

                Switch(
                    checked = eqState.isEnabled,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }

            val contentAlpha by animateFloatAsState(
                targetValue = if (eqState.isEnabled) 1f else 0.45f,
                label = "EqContentAlpha"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .alpha(contentAlpha)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 20.dp)
            ) {
                EqualizerCurvePreview(
                    bandLevels = eqState.bandLevels,
                    minLevel = eqState.minLevelMb,
                    maxLevel = eqState.maxLevelMb,
                    isEnabled = eqState.isEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                )
            }

            if (eqState.presets.isNotEmpty()) {
                Column(modifier = Modifier.alpha(contentAlpha)) {
                    Text(
                        text = appString(R.string.presets),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 24.dp, bottom = 8.dp)
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            val isCustomSelected = eqState.selectedPresetIndex == -1
                            PresetPillChip(
                                label = appString(R.string.preset_custom),
                                selected = isCustomSelected,
                                enabled = eqState.isEnabled,
                                onClick = { }
                            )
                        }

                        itemsIndexed(eqState.presets) { index, presetName ->
                            val isSelected = eqState.selectedPresetIndex == index
                            PresetPillChip(
                                label = translatePresetName(presetName),
                                selected = isSelected,
                                enabled = eqState.isEnabled,
                                onClick = { AudioEqualizerManager.selectPreset(index) }
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .alpha(contentAlpha)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    eqState.bandLevels.forEachIndexed { index, levelMb ->
                        val freqHz = eqState.centerFreqsHz.getOrElse(index) { 0 }
                        EqualizerBandColumn(
                            freqLabel = formatFrequency(freqHz),
                            levelMb = levelMb,
                            minLevelMb = eqState.minLevelMb,
                            maxLevelMb = eqState.maxLevelMb,
                            enabled = eqState.isEnabled,
                            onLevelChanged = { newLevel ->
                                AudioEqualizerManager.setBandLevel(index, newLevel)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            if (!eqState.isAvailable) {
                Text(
                    text = appString(R.string.equalizer_unavailable_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                )
            }
        }
    }
}
@Composable
private fun EqualizerCurvePreview(
    bandLevels: List<Int>,
    minLevel: Int,
    maxLevel: Int,
    isEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val lineColor = if (isEnabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val gridColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    val animatedNormalizedLevels = bandLevels.map { level ->
        val rawNorm = if (maxLevel > minLevel) {
            ((level - minLevel).toFloat() / (maxLevel - minLevel)).coerceIn(0f, 1f)
        } else {
            0.5f
        }
        animateFloatAsState(
            targetValue = rawNorm,
            animationSpec = spring(stiffness = 400f),
            label = "BandCurvePoint"
        ).value
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val paddingVertical = 10.dp.toPx()
        val usableHeight = h - paddingVertical * 2
        listOf(0f, 0.5f, 1f).forEach { ratio ->
            val y = paddingVertical + usableHeight * ratio
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx()
            )
        }
        if (animatedNormalizedLevels.size < 2) return@Canvas
        val stepX = w / (animatedNormalizedLevels.size - 1)
        val points = animatedNormalizedLevels.mapIndexed { idx, norm ->
            val x = idx * stepX
            val y = paddingVertical + usableHeight * (1f - norm)
            Offset(x, y)
        }
        val curvePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.size - 1) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val midX = (p0.x + p1.x) / 2f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }
        val fillPath = Path().apply {
            addPath(curvePath)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    lineColor.copy(alpha = 0.22f),
                    Color.Transparent
                )
            )
        )
        drawPath(
            path = curvePath,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        points.forEach { pt ->
            drawCircle(
                color = lineColor,
                radius = 4.5.dp.toPx(),
                center = pt
            )
        }
    }
}
@Composable
private fun EqualizerBandColumn(
    freqLabel: String,
    levelMb: Int,
    minLevelMb: Int,
    maxLevelMb: Int,
    enabled: Boolean,
    onLevelChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val dbValue = levelMb / 100f
    val dbText = when {
        levelMb > 0 -> String.format(Locale.US, "+%.0f", dbValue)
        levelMb < 0 -> String.format(Locale.US, "%.0f", dbValue)
        else -> "0"
    }
    val normalized = if (maxLevelMb > minLevelMb) {
        ((levelMb - minLevelMb).toFloat() / (maxLevelMb - minLevelMb)).coerceIn(0f, 1f)
    } else {
        0.5f
    }
    val trackBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    val activeFill = MaterialTheme.colorScheme.primary
    val thumbColor = MaterialTheme.colorScheme.onPrimary
    val currentOnLevelChanged by rememberUpdatedState(onLevelChanged)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "${dbText}dB",
            color = if (levelMb != 0 && enabled) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(190.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(trackBg)
                .then(
                    if (enabled) {
                        Modifier
                            .pointerInput(minLevelMb, maxLevelMb) {
                                detectTapGestures { offset ->
                                    if (size.height > 0) {
                                        val ratio = (1f - (offset.y / size.height)).coerceIn(0f, 1f)
                                        val newMb = (minLevelMb + ratio * (maxLevelMb - minLevelMb)).roundToInt()
                                        currentOnLevelChanged(newMb)
                                    }
                                }
                            }
                            .pointerInput(minLevelMb, maxLevelMb) {
                                detectVerticalDragGestures(
                                    onDragStart = { offset ->
                                        if (size.height > 0) {
                                            val ratio = (1f - (offset.y / size.height)).coerceIn(0f, 1f)
                                            val newMb = (minLevelMb + ratio * (maxLevelMb - minLevelMb)).roundToInt()
                                            currentOnLevelChanged(newMb)
                                        }
                                    },
                                    onVerticalDrag = { change, _ ->
                                        change.consume()
                                        if (size.height > 0) {
                                            val ratio = (1f - (change.position.y / size.height)).coerceIn(0f, 1f)
                                            val newMb = (minLevelMb + ratio * (maxLevelMb - minLevelMb)).roundToInt()
                                            currentOnLevelChanged(newMb)
                                        }
                                    }
                                )
                            }
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(normalized.coerceAtLeast(0.08f))
                    .clip(RoundedCornerShape(17.dp))
                    .background(activeFill),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(thumbColor)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = freqLabel,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}
@Composable
private fun PresetPillChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surface
    }
    val textColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val borderMod = if (!selected) {
        Modifier.border(1.dp, MaterialTheme.colorScheme.surfaceVariant, CircleShape)
    } else {
        Modifier
    }
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bgColor)
            .then(borderMod)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
private fun formatFrequency(hz: Int): String {
    return if (hz >= 1000) {
        val khz = hz / 1000f
        if (khz % 1f == 0f) "${khz.toInt()}k" else String.format(Locale.US, "%.1fk", khz)
    } else {
        "${hz}Hz"
    }
}
@Composable
private fun translatePresetName(name: String): String {
    return when (name.lowercase(Locale.US)) {
        "normal" -> appString(R.string.preset_normal)
        "classical" -> appString(R.string.preset_classical)
        "dance" -> appString(R.string.preset_dance)
        "flat" -> appString(R.string.preset_flat)
        "folk" -> appString(R.string.preset_folk)
        "heavy metal" -> appString(R.string.preset_heavy_metal)
        "hip hop" -> appString(R.string.preset_hip_hop)
        "jazz" -> appString(R.string.preset_jazz)
        "pop" -> appString(R.string.preset_pop)
        "rock" -> appString(R.string.preset_rock)
        else -> name
    }
}