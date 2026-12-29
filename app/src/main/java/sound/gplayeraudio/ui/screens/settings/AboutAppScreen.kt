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
@SuppressLint("FrequentlyChangingValue")
@Composable
fun AboutAppScreen(
    currentLanguage: AppLanguage = AppLanguage.RUSSIAN,
    onBack: () -> Unit,
    onOpenSupport: () -> Unit
) {
    BackHandler(enabled = true) {
        onBack()
    }
    val openLinkError = appString(R.string.error_open_link)


    val scrollState = rememberScrollState()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    val headerBgColor = MaterialTheme.colorScheme.primary
    val headerContentColor = MaterialTheme.colorScheme.onPrimary
    val bottomBgColor = MaterialTheme.colorScheme.background

    val scrollProgress by remember {
        derivedStateOf { (scrollState.value / 400f).coerceIn(0f, 1f) }
    }

    val topBarTitleAlpha = ((scrollProgress - 0.55f) / 0.45f).coerceIn(0f, 1f)
    val logoAlpha = (1f - scrollProgress * 1.3f).coerceIn(0f, 1f)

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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp)
                        .background(headerBgColor)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    Spacer(modifier = Modifier.height(56.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 28.dp)
                            .graphicsLayer {
                                alpha = logoAlpha
                                translationY = -scrollState.value * 0.25f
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

            Spacer(
                modifier = Modifier.height(
                    32.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBgColor.copy(alpha = scrollProgress))
                .statusBarsPadding()
                .height(56.dp)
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