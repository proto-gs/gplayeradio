package sound.gplayeraudio.ui.screens.settings

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sound.gplayeraudio.R
import sound.gplayeraudio.ui.theme.appString

@ExperimentalMaterial3Api
@Composable
fun NotificationSettingsScreen(
    showRepeatButton: Boolean,
    onShowRepeatButtonChanged: (Boolean) -> Unit,
    showShuffleButton: Boolean,
    onShowShuffleButtonChanged: (Boolean) -> Unit,
    showCloseButton: Boolean,
    onShowCloseButtonChanged: (Boolean) -> Unit,
    showArtwork: Boolean,
    onShowArtworkChanged: (Boolean) -> Unit,
    hideOnPause: Boolean,
    onHideOnPauseChanged: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(enabled = true) {
        onBack()
    }

    val context = LocalContext.current
    val windowInfo = LocalWindowInfo.current

    var isPermissionGranted by remember { mutableStateOf(context.areAppNotificationsEnabled()) }


    LaunchedEffect(windowInfo.isWindowFocused) {
        if (windowInfo.isWindowFocused) {
            isPermissionGranted = context.areAppNotificationsEnabled()
        }
    }

    val activeButtonsCount = listOf(
        showRepeatButton,
        showShuffleButton,
        showCloseButton
    ).count { it }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = appString(R.string.settings_notifications),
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
                .padding(top = paddingValues.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .padding(
                    top = 8.dp,
                    bottom = 32.dp + paddingValues.calculateBottomPadding()
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                        } else {
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = android.net.Uri.fromParts("package", context.packageName, null)
                            }
                        }
                        runCatching { context.startActivity(intent) }
                    }
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 16.dp)
                ) {
                    Text(
                        text = appString(R.string.notif_system_permission_title),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isPermissionGranted) {
                            appString(R.string.notif_permission_allowed)
                        } else {
                            appString(R.string.notif_permission_denied)
                        },
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }


            AnimatedVisibility(
                visible = isPermissionGranted,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    SettingsSwitchRow(
                        title = appString(R.string.notif_btn_repeat_title),
                        subtitle = appString(R.string.notif_btn_repeat_subtitle),
                        checked = showRepeatButton,
                        enabled = showRepeatButton || activeButtonsCount < 2,
                        onCheckedChange = onShowRepeatButtonChanged
                    )


                    SettingsSwitchRow(
                        title = appString(R.string.notif_btn_shuffle_title),
                        subtitle = appString(R.string.notif_btn_shuffle_subtitle),
                        checked = showShuffleButton,
                        enabled = showShuffleButton || activeButtonsCount < 2,
                        onCheckedChange = onShowShuffleButtonChanged
                    )


                    SettingsSwitchRow(
                        title = appString(R.string.notif_btn_close_title),
                        subtitle = appString(R.string.notif_btn_close_subtitle),
                        checked = showCloseButton,
                        enabled = showCloseButton || activeButtonsCount < 2,
                        onCheckedChange = onShowCloseButtonChanged
                    )


                    SettingsSwitchRow(
                        title = appString(R.string.notif_show_artwork_title),
                        subtitle = appString(R.string.notif_show_artwork_subtitle),
                        checked = showArtwork,
                        onCheckedChange = onShowArtworkChanged
                    )


                    SettingsSwitchRow(
                        title = appString(R.string.notif_hide_on_pause_title),
                        subtitle = appString(R.string.notif_hide_on_pause_subtitle),
                        checked = hideOnPause,
                        onCheckedChange = onHideOnPauseChanged
                    )
                }
            }
        }
    }
}
