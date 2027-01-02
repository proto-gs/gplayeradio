package sound.gplayeraudio.ui.screens.settings

import android.annotation.SuppressLint
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sound.gplayeraudio.BuildConfig
import sound.gplayeraudio.R
import sound.gplayeraudio.model.AppLanguage
import sound.gplayeraudio.ui.theme.appString
import androidx.compose.material.icons.rounded.Language
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlinx.coroutines.launch
import kotlin.math.abs
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.rounded.CheckCircle
import sound.gplayeraudio.util.PollSender
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

@SuppressLint("FrequentlyChangingValue")
@Composable
fun AboutAppScreen(
    currentLanguage: AppLanguage = AppLanguage.RUSSIAN,
    onBack: () -> Unit,
    onOpenSupport: () -> Unit
) {

    val openLinkError = appString(R.string.error_open_link)

    var showPollSheet by remember { mutableStateOf(false) }

    BackHandler(enabled = !showPollSheet) {
        onBack()
    }

    val scrollState = rememberScrollState()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    val headerBgColor = MaterialTheme.colorScheme.primary
    val headerContentColor = MaterialTheme.colorScheme.onPrimary
    val bottomBgColor = MaterialTheme.colorScheme.background

    val density = LocalDensity.current
    val maxCollapsePx = with(density) { 235.dp.toPx() }
    val collapseOffset by remember {
        derivedStateOf { scrollState.value.toFloat().coerceIn(0f, maxCollapsePx) }
    }
    val scrollProgress = (collapseOffset / maxCollapsePx).coerceIn(0f, 1f)
    val topBarTitleAlpha = ((scrollProgress - 0.6f) / 0.4f).coerceIn(0f, 1f)
    val logoAlpha = (1f - scrollProgress * 1.4f).coerceIn(0f, 1f)


    fun openLink(url: String) {
        try {
            uriHandler.openUri(url)
        } catch (e: Exception) {
            Log.e("AboutAppScreen", "Failed to open url: $url", e)
            Toast.makeText(context, openLinkError, Toast.LENGTH_SHORT).show()
        }
    }


    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bottomBgColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationY = -collapseOffset
                }
                .height(310.dp)
                .background(headerBgColor)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                Spacer(modifier = Modifier.height(64.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 28.dp)
                        .graphicsLayer {
                            alpha = logoAlpha
                            translationY = collapseOffset * 0.4f
                        },

                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(headerContentColor.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = headerContentColor,
                            modifier = Modifier.size(42.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "gplayeraudio",
                        color = headerContentColor,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = String.format(
                            appString(R.string.about_version),
                            BuildConfig.VERSION_NAME
                        ),
                        color = headerContentColor.copy(alpha = 0.75f),
                        fontSize = 14.sp
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .shadow(elevation = 4.dp, shape = RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .padding(20.dp)
                ) {
                    Text(
                        text = appString(R.string.settings_about),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = appString(R.string.about_description),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            AboutActionCard(
                icon = Icons.Default.Payments,
                title = appString(R.string.about_support_title),
                subtitle = appString(R.string.about_support_subtitle),
                onClick = onOpenSupport
            )

            Spacer(modifier = Modifier.height(12.dp))

            val privacyUrl = if (currentLanguage == AppLanguage.RUSSIAN) {
                BuildConfig.PRIVACY_POLICY_URL_RU
            } else {
                BuildConfig.PRIVACY_POLICY_URL_EN
            }

            AboutActionCard(
                icon = Icons.Default.Description,
                title = appString(R.string.about_privacy_title),
                subtitle = appString(R.string.about_privacy_subtitle),
                onClick = { openLink(privacyUrl) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            AboutActionCard(
                icon = Icons.Default.Code,
                title = appString(R.string.about_source_code_title),
                subtitle = appString(R.string.about_source_code_subtitle),
                onClick = { openLink(BuildConfig.SOURCE_CODE_URL) }
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = appString(R.string.about_licenses_section_title),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            AboutActionCard(
                icon = Icons.Default.Layers,
                title = "Jetpack Compose & Material 3",
                subtitle = appString(R.string.license_compose_subtitle),
                onClick = { openLink("https://github.com/android/compose-samples") }
            )

            Spacer(modifier = Modifier.height(12.dp))

            AboutActionCard(
                icon = Icons.Default.PlayCircleOutline,
                title = "AndroidX Media3 (ExoPlayer)",
                subtitle = appString(R.string.license_media3_subtitle),
                onClick = { openLink("https://github.com/androidx/media") }
            )

            Spacer(modifier = Modifier.height(12.dp))

            AboutActionCard(
                icon = Icons.Default.Image,
                title = "Coil",
                subtitle = appString(R.string.license_coil_subtitle),
                onClick = { openLink("https://github.com/coil-kt/coil") }
            )

            Spacer(modifier = Modifier.height(12.dp))

            AboutActionCard(
                icon = Icons.Default.Extension,
                title = "AndroidX Core & Lifecycle",
                subtitle = appString(R.string.license_androidx_subtitle),
                onClick = { openLink("https://github.com/androidx/androidx/") }
            )

            Spacer(modifier = Modifier.height(12.dp))

            AboutActionCard(
                icon = Icons.Default.MusicNote,
                title = "JAudioTagger",
                subtitle = appString(R.string.license_jaudiotagger_subtitle),
                onClick = { openLink("https://github.com/AdrienPoupa/jaudiotagger") }
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = appString(R.string.about_section_extra),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            AboutActionCard(
                icon = Icons.Rounded.Language,
                title = appString(R.string.about_website_title),
                subtitle = appString(R.string.about_website_subtitle),
                onClick = { openLink("https://gplayeraudio.apk.com/") }
            )
            Spacer(modifier = Modifier.height(12.dp))

            AboutActionCard(
                icon = Icons.Rounded.Poll,
                title = appString(R.string.about_poll_title),
                subtitle = appString(R.string.about_poll_subtitle),
                onClick = { showPollSheet = true }
            )


            Spacer(
                modifier = Modifier.height(
                    32.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBgColor)
                .statusBarsPadding()
                .defaultMinSize(minHeight = 56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = appString(R.string.back),
                    tint = headerContentColor
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = appString(R.string.settings_about),
                color = headerContentColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.graphicsLayer { alpha = topBarTitleAlpha }
            )
        }
    }
    if (showPollSheet) {
        PollFullScreenSheet(
            onDismiss = { showPollSheet = false }
        )
    }

}

@Composable
private fun AboutActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}
@Composable
private fun PollFullScreenSheet(
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val context = LocalContext.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val uriHandler = LocalUriHandler.current
    val openLinkError = appString(R.string.error_open_link)
    var currentStep by remember { mutableIntStateOf(0) }
    var q1Answer by remember { mutableStateOf("") }
    var q2Answer by remember { mutableStateOf("") }
    var q3Answer by remember { mutableStateOf("") }
    var q4Answer by remember { mutableStateOf("") }
    var q5Answer by remember { mutableStateOf("") }

    var isSending by remember { mutableStateOf(false) }
    var showExitConfirmDialog by remember { mutableStateOf(false) }

    val sendErrorText = appString(R.string.poll_send_error)
    val sheetFraction = remember { Animatable(0f) }

    val smoothSpec = remember {
        tween<Float>(
            durationMillis = 340,
            easing = FastOutSlowInEasing
        )
    }
    fun openStoreLink(url: String) {
        try {
            uriHandler.openUri(url)
        } catch (_: Exception) {
            Toast.makeText(context, openLinkError, Toast.LENGTH_SHORT).show()
        }
    }
    fun closeSheetImmediately() {
        scope.launch {
            sheetFraction.animateTo(targetValue = 0f, animationSpec = smoothSpec)
            onDismiss()
        }
    }

    fun requestClose() {
        if (currentStep in 1..5 && !isSending) {
            showExitConfirmDialog = true
            scope.launch { sheetFraction.animateTo(1f, smoothSpec) }
        } else if (!isSending) {
            closeSheetImmediately()
        }
    }

    fun submitAllAnswers(finalQ5: String) {
        val hasAnyAnswer = listOf(q1Answer, q2Answer, q3Answer, q4Answer, finalQ5).any { it.isNotBlank() }
        if (!hasAnyAnswer) {
            closeSheetImmediately()
            return
        }


        isSending = true
        scope.launch {
            val errorMessage = PollSender.sendPollAnswers(
                q1 = q1Answer,
                q2 = q2Answer,
                q3 = q3Answer,
                q4 = q4Answer,
                q5 = finalQ5
            )
            isSending = false
            if (errorMessage == null) {
                currentStep = 6
            } else {
                Toast.makeText(context, sendErrorText, Toast.LENGTH_LONG).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        sheetFraction.animateTo(targetValue = 1f, animationSpec = smoothSpec)
    }

    BackHandler(enabled = true) {
        if (isSending) return@BackHandler
        if (showExitConfirmDialog) {
            showExitConfirmDialog = false
        } else if (currentStep in 1..5) {
            currentStep -= 1
        } else {
            closeSheetImmediately()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f * sheetFraction.value))

            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { requestClose() }
            )
    ) {
        val fullHeight = maxHeight
        val currentFraction = sheetFraction.value
        val currentHeight = fullHeight * currentFraction
        val maxDragPx = remember(density, fullHeight) {
            with(density) { fullHeight.toPx().coerceAtLeast(1f) }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(currentHeight)
                .padding(top = statusBarTop + 8.dp)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(MaterialTheme.colorScheme.surface)

                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                )
        ) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(maxDragPx) {
                        val velocityTracker = VelocityTracker()
                        var startY: Float
                        var startFraction: Float
                        var isVerticalDrag: Boolean

                        awaitPointerEventScope {
                            while (true) {
                                val down = awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial
                                )
                                startY = down.position.y
                                startFraction = sheetFraction.value
                                isVerticalDrag = false
                                velocityTracker.resetTracking()
                                velocityTracker.addPosition(down.uptimeMillis, down.position)

                                do {
                                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (change.pressed) {
                                        val dy = change.position.y - startY
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                        if (!isVerticalDrag && abs(dy) > 6.dp.toPx()) {
                                            isVerticalDrag = true
                                        }
                                        if (isVerticalDrag) {
                                            change.consume()
                                            val next = (startFraction - dy / maxDragPx).coerceIn(0f, 1f)
                                            scope.launch { sheetFraction.snapTo(next) }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })

                                if (isVerticalDrag) {
                                    val velocityY = velocityTracker.calculateVelocity().y
                                    val shouldClose = velocityY > 250f || sheetFraction.value < 0.78f
                                    if (shouldClose) {
                                        requestClose()
                                    } else {
                                        scope.launch {
                                            sheetFraction.animateTo(1f, smoothSpec)
                                        }
                                    }
                                }
                            }
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 6.dp)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (currentStep in 2..5) {
                            IconButton(
                                onClick = { currentStep -= 1 },
                                enabled = !isSending
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = appString(R.string.back),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Text(
                            text = when (currentStep) {
                                0, 6 -> appString(R.string.poll_sheet_title)
                                else -> String.format(appString(R.string.poll_step_format), currentStep)
                            },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = if (currentStep in 2..5) 4.dp else 8.dp)
                        )
                    }

                    IconButton(
                        onClick = { requestClose() },
                        enabled = !isSending
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = appString(R.string.back),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )

            Box(modifier = Modifier.weight(1f)) {
                when (currentStep) {
                    0 -> {

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = 24.dp,
                                    end = 24.dp,
                                    top = 24.dp,
                                    bottom = 24.dp + navBarBottom
                                ),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.background)
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(20.dp)
                                    )
                                    .padding(20.dp)
                            ) {
                                Text(
                                    text = appString(R.string.poll_note_title),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = appString(R.string.poll_note_text),
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Button(
                                onClick = { currentStep = 1 },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(
                                    text = appString(R.string.poll_start_button),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    1 -> {

                        val optionYes = appString(R.string.poll_q1_opt_yes)
                        val optionNo = appString(R.string.poll_q1_opt_no)
                        val options = listOf(optionYes, optionNo)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = 24.dp,
                                    end = 24.dp,
                                    top = 24.dp,
                                    bottom = 24.dp + navBarBottom
                                ),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = appString(R.string.poll_q1_title),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 24.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = appString(R.string.poll_q1_desc),
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                options.forEach { optionText ->
                                    val isSelected = q1Answer == optionText
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { q1Answer = optionText }
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = { q1Answer = optionText }
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = optionText,
                                            fontSize = 16.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        q1Answer = ""
                                        currentStep = 2
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text(
                                        text = appString(R.string.poll_skip_button),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Button(
                                    onClick = { currentStep = 2 },
                                    enabled = q1Answer.isNotEmpty(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text(
                                        text = appString(R.string.poll_next_button),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                    2 -> {
                        OpenQuestionStep(
                            title = appString(R.string.poll_q2_title),
                            description = appString(R.string.poll_q2_desc),
                            answer = q2Answer,
                            onAnswerChange = { q2Answer = it },
                            navBarBottom = navBarBottom,
                            onSkip = {
                                q2Answer = ""
                                currentStep = 3
                            },
                            onNext = { currentStep = 3 }
                        )
                    }
                    3 -> {
                        OpenQuestionStep(
                            title = appString(R.string.poll_q3_title),
                            description = appString(R.string.poll_q3_desc),
                            answer = q3Answer,
                            onAnswerChange = { q3Answer = it },
                            navBarBottom = navBarBottom,
                            onSkip = {
                                q3Answer = ""
                                currentStep = 4
                            },
                            onNext = { currentStep = 4 }
                        )
                    }
                    4 -> {
                        OpenQuestionStep(
                            title = appString(R.string.poll_q4_title),
                            description = appString(R.string.poll_q4_desc),
                            answer = q4Answer,
                            onAnswerChange = { q4Answer = it },
                            navBarBottom = navBarBottom,
                            onSkip = {
                                q4Answer = ""
                                currentStep = 5
                            },
                            onNext = { currentStep = 5 }
                        )
                    }
                    5 -> {
                        OpenQuestionStep(
                            title = appString(R.string.poll_q5_title),
                            description = appString(R.string.poll_q5_desc),
                            answer = q5Answer,
                            onAnswerChange = { q5Answer = it },
                            navBarBottom = navBarBottom,
                            isLastStep = true,
                            isSending = isSending,
                            onSkip = {
                                q5Answer = ""
                                submitAllAnswers("")
                            },
                            onNext = {
                                submitAllAnswers(q5Answer)
                            }
                        )
                    }
                    6 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    start = 24.dp,
                                    end = 24.dp,
                                    top = 24.dp,
                                    bottom = 24.dp + navBarBottom
                                ),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Spacer(modifier = Modifier.height(8.dp))

                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(42.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                Text(
                                    text = appString(R.string.poll_thanks_title),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = appString(R.string.poll_thanks_desc),
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(18.dp))


                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            openStoreLink("https://www.rustore.ru/catalog/app/sound.gplayeraudio")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 4.dp)
                                    ) {
                                        Text(
                                            text = "RuStore",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            openStoreLink("https://apkpure.com/p/sound.gplayeraudio")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 4.dp)
                                    ) {
                                        Text(
                                            text = "APKPure",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            openStoreLink("https://ruplay.market/apps/sound.gplayeraudio.ru")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 4.dp)
                                    ) {
                                        Text(
                                            text = "RuMarket",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            Button(
                                onClick = { closeSheetImmediately() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(
                                    text = appString(R.string.poll_close_button),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showExitConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showExitConfirmDialog = false },
                shape = RoundedCornerShape(28.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                title = {
                    Text(
                        text = appString(R.string.poll_exit_dialog_title),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                text = {
                    Text(
                        text = appString(R.string.poll_exit_dialog_message),
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                dismissButton = {
                    TextButton(
                        onClick = { showExitConfirmDialog = false }
                    ) {
                        Text(
                            text = appString(R.string.cancel),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showExitConfirmDialog = false
                            closeSheetImmediately()
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onSurface,
                            contentColor = MaterialTheme.colorScheme.surface
                        ),
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = appString(R.string.poll_exit_confirm),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            )
        }
    }
}
@Composable
private fun OpenQuestionStep(
    title: String,
    description: String,
    answer: String,
    onAnswerChange: (String) -> Unit,
    navBarBottom: androidx.compose.ui.unit.Dp,
    maxChars: Int = 5000,
    isLastStep: Boolean = false,
    isSending: Boolean = false,
    onSkip: () -> Unit,
    onNext: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .imePadding()
            .padding(
                start = 24.dp,
                end = 24.dp,
                top = 24.dp,
                bottom = 24.dp + navBarBottom
            ),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 24.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = description,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        focusRequester.requestFocus()
                        keyboardController?.show()
                    }
            ) {
                OutlinedTextField(
                    value = answer,
                    onValueChange = { newValue ->
                        if (newValue.length <= maxChars) {
                            onAnswerChange(newValue)
                        }
                    },
                    enabled = !isSending,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 300.dp)
                        .focusRequester(focusRequester),
                    placeholder = {
                        Text(
                            text = appString(R.string.poll_input_hint),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.background,
                        unfocusedContainerColor = MaterialTheme.colorScheme.background
                    )
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "${answer.length} / $maxChars",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.End)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onSkip,
                enabled = !isSending,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = appString(R.string.poll_skip_button),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Button(
                onClick = onNext,
                enabled = answer.isNotBlank() && !isSending,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isSending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(
                        text = if (isLastStep) {
                            appString(R.string.poll_submit_button)
                        } else {
                            appString(R.string.poll_next_button)
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
