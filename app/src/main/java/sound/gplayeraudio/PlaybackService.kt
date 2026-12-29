package sound.gplayeraudio

import android.app.PendingIntent
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import sound.gplayeraudio.audio.AudioEqualizerManager
import sound.gplayeraudio.audio.PlaybackManager
import sound.gplayeraudio.data.PlaylistsRepository
import sound.gplayeraudio.data.SettingsRepository
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    companion object {
        private const val ACTION_TOGGLE_REPEAT = "sound.gplayeraudio.ACTION_TOGGLE_REPEAT"
        private const val ACTION_TOGGLE_SHUFFLE = "sound.gplayeraudio.ACTION_TOGGLE_SHUFFLE"
        private const val ACTION_CLOSE_PLAYER = "sound.gplayeraudio.ACTION_CLOSE_PLAYER"
    }
    private var mediaSession: MediaSession? = null
    private var player: ExoPlayer? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var settingsJob: Job? = null
    private var audioManager: AudioManager? = null
    private var audioDeviceCallback: AudioDeviceCallback? = null
    private val knownExternalDeviceIds = mutableSetOf<Int>()
    private fun isExternalHeadsetDevice(device: AudioDeviceInfo): Boolean {
        return when (device.type) {
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_HEARING_AID,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER -> true
            else -> false
        }
    }
    override fun onCreate() {
        super.onCreate()
        AudioEqualizerManager.init(this)
        SettingsRepository.init(this)
        PlaylistsRepository.init(this)
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()
        val exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(false)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_OFF
                addListener(object : Player.Listener {
                    override fun onAudioSessionIdChanged(audioSessionId: Int) {
                        AudioEqualizerManager.attachToAudioSession(this@PlaybackService, audioSessionId)
                    }

                    override fun onRepeatModeChanged(repeatMode: Int) {
                        updateCustomLayout()
                    }

                    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                        updateCustomLayout()
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        if (!isPlaying &&
                            playbackState != Player.STATE_BUFFERING &&
                            SettingsRepository.settings.value.hideNotificationOnPause
                        ) {
                            stopForeground(STOP_FOREGROUND_REMOVE)
                        }
                    }
                })
            }
        if (exoPlayer.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
            AudioEqualizerManager.attachToAudioSession(this, exoPlayer.audioSessionId)
        }
        player = exoPlayer
        val am = getSystemService(AUDIO_SERVICE) as AudioManager
        audioManager = am
        am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .filter { isExternalHeadsetDevice(it) }
            .forEach { knownExternalDeviceIds.add(it.id) }
        val deviceCallback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                val newHeadsets = addedDevices.filter {
                    isExternalHeadsetDevice(it) && knownExternalDeviceIds.add(it.id)
                }
                if (newHeadsets.isNotEmpty() && SettingsRepository.settings.value.resumeOnHeadsetConnect) {
                    player?.let { p ->
                        if (!p.isPlaying && p.mediaItemCount > 0) {
                            if (p.playbackState == Player.STATE_IDLE) {
                                p.prepare()
                            }
                            p.play()
                        }
                    }
                }
            }
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                val disconnectedHeadsets = removedDevices.filter {
                    isExternalHeadsetDevice(it) && knownExternalDeviceIds.remove(it.id)
                }
                if (disconnectedHeadsets.isNotEmpty() && SettingsRepository.settings.value.pauseOnHeadsetDisconnect) {
                    player?.let { p ->
                        if (p.isPlaying) {
                            p.pause()
                        }
                    }
                }
            }
        }
        audioDeviceCallback = deviceCallback
        am.registerAudioDeviceCallback(deviceCallback, Handler(Looper.getMainLooper()))
        val sessionActivityIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionPendingIntent = PendingIntent.getActivity(
            this,
            0,
            sessionActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setSessionActivity(sessionPendingIntent)
            .setCallback(object : MediaSession.Callback {
                override fun onConnect(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo
                ): MediaSession.ConnectionResult {
                    val isTrustedController = controller.packageName == packageName ||
                            controller.packageName == "com.android.systemui" ||
                            session.isMediaNotificationController(controller)

                    val commandsBuilder = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                    if (isTrustedController) {
                        commandsBuilder
                            .add(SessionCommand(ACTION_TOGGLE_REPEAT, Bundle.EMPTY))
                            .add(SessionCommand(ACTION_TOGGLE_SHUFFLE, Bundle.EMPTY))
                            .add(SessionCommand(ACTION_CLOSE_PLAYER, Bundle.EMPTY))
                    }
                    return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                        .setAvailableSessionCommands(commandsBuilder.build())
                        .build()
                }
                override fun onCustomCommand(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle
                ): ListenableFuture<SessionResult> {
                    val isTrustedController = controller.packageName == packageName ||
                            controller.packageName == "com.android.systemui" ||
                            session.isMediaNotificationController(controller)
                    if (!isTrustedController) {
                        return Futures.immediateFuture(
                            SessionResult(SessionError.ERROR_PERMISSION_DENIED)
                        )
                    }
                    val p = player ?: return Futures.immediateFuture(
                        SessionResult(SessionError.ERROR_INVALID_STATE)
                    )
                    when (customCommand.customAction) {
                        ACTION_TOGGLE_REPEAT -> {
                            p.repeatMode = when (p.repeatMode) {
                                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                else -> Player.REPEAT_MODE_OFF
                            }
                            updateCustomLayout()
                        }
                        ACTION_TOGGLE_SHUFFLE -> {
                            p.shuffleModeEnabled = !p.shuffleModeEnabled
                            updateCustomLayout()
                        }
                        ACTION_CLOSE_PLAYER -> {
                            PlaybackManager.dismissPlayer()
                            p.stop()
                            p.clearMediaItems()
                            stopForeground(STOP_FOREGROUND_REMOVE)
                            stopSelf()
                        }
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            })
            .build()
        updateCustomLayout()
        settingsJob = serviceScope.launch {
            SettingsRepository.settings
                .map {
                    listOf(
                        it.showNotifRepeatButton,
                        it.showNotifShuffleButton,
                        it.showNotifCloseButton,
                        it.hideNotificationOnPause
                    )
                }
                .distinctUntilChanged()
                .collect { [_, _, _, hideOnPause] ->
                    updateCustomLayout()
                    if (hideOnPause &&
                        player?.isPlaying == false &&
                        player?.playbackState != Player.STATE_BUFFERING
                    ) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                    }
                }
        }
    }
    private fun updateCustomLayout() {
        val session = mediaSession ?: return
        val p = player ?: return
        val currentSettings = SettingsRepository.settings.value
        val buttons = buildList {
            if (currentSettings.showNotifRepeatButton) {
                val iconRes = if (p.repeatMode == Player.REPEAT_MODE_ONE) {
                    R.drawable.ic_notif_repeat_one
                } else {
                    R.drawable.ic_notif_repeat_off
                }
                add(
                    CommandButton.Builder()
                        .setDisplayName(getString(R.string.repeat))
                        .setIconResId(iconRes)
                        .setSessionCommand(SessionCommand(ACTION_TOGGLE_REPEAT, Bundle.EMPTY))
                        .build()
                )
            }
            if (currentSettings.showNotifShuffleButton) {
                val iconRes = if (p.shuffleModeEnabled) {
                    R.drawable.ic_notif_shuffle_on
                } else {
                    R.drawable.ic_notif_shuffle_off
                }
                add(
                    CommandButton.Builder()
                        .setDisplayName(getString(R.string.shuffle))
                        .setIconResId(iconRes)
                        .setSessionCommand(SessionCommand(ACTION_TOGGLE_SHUFFLE, Bundle.EMPTY))
                        .build()
                )
            }
            if (currentSettings.showNotifCloseButton) {
                add(
                    CommandButton.Builder()
                        .setDisplayName(getString(R.string.notif_btn_close_title))
                        .setIconResId(R.drawable.ic_notif_close)
                        .setSessionCommand(SessionCommand(ACTION_CLOSE_PLAYER, Bundle.EMPTY))
                        .build()
                )
            }
        }.take(2)
        session.setCustomLayout(buttons)
    }
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }
    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        if (!startInForegroundRequired &&
            SettingsRepository.settings.value.hideNotificationOnPause &&
            player?.isPlaying == false &&
            player?.playbackState != Player.STATE_BUFFERING
        ) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            return
        }
        super.onUpdateNotification(session, startInForegroundRequired)
    }
    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = mediaSession?.player
        if (currentPlayer == null || !currentPlayer.playWhenReady || currentPlayer.mediaItemCount == 0) {
            stopSelf()
        }
    }
    override fun onDestroy() {
        audioDeviceCallback?.let { audioManager?.unregisterAudioDeviceCallback(it) }
        audioDeviceCallback = null
        audioManager = null
        knownExternalDeviceIds.clear()
        settingsJob?.cancel()
        serviceScope.cancel()
        AudioEqualizerManager.release()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        player = null
        super.onDestroy()
    }
}