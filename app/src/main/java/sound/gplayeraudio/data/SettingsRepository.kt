package sound.gplayeraudio.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import sound.gplayeraudio.App
import sound.gplayeraudio.model.ActiveTrackClickAction
import sound.gplayeraudio.model.AppAccentPalette
import sound.gplayeraudio.model.AppIconType
import sound.gplayeraudio.model.AppLanguage
import sound.gplayeraudio.model.AppThemeMode
import sound.gplayeraudio.model.CoverShape
import sound.gplayeraudio.model.FolderFilterMode
import sound.gplayeraudio.model.MinTrackDurationFilter
import sound.gplayeraudio.model.NavigationStyle
import sound.gplayeraudio.model.PlayerSliderStyle
import sound.gplayeraudio.model.TrackSortOrder
import sound.gplayeraudio.util.AppIconManager
import java.util.Locale

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val useDynamicColors: Boolean = false,
    val accentPalette: AppAccentPalette = AppAccentPalette.MONOCHROME,
    val appIconType: AppIconType = AppIconType.LIGHT,
    val navigationStyle: NavigationStyle = NavigationStyle.CAPSULE,
    val playerSliderStyle: PlayerSliderStyle = PlayerSliderStyle.WAVY,
    val coverShape: CoverShape = CoverShape.ROUNDED,
    val rotatePlayerCover: Boolean = false,
    val playerMarquee: Boolean = false,
    val showNotifRepeatButton: Boolean = true,
    val showNotifShuffleButton: Boolean = false,
    val showNotifCloseButton: Boolean = false,
    val showNotificationArtwork: Boolean = true,
    val hideNotificationOnPause: Boolean = false,
    val usePlaylistShapedPlaceholders: Boolean = false,
    val showPlayerLyricsButton: Boolean = true,
    val pauseOnHeadsetDisconnect: Boolean = true,
    val resumeOnHeadsetConnect: Boolean = false,
    val showPlayerQueueButton: Boolean = true,
    val minTrackDuration: MinTrackDurationFilter = MinTrackDurationFilter.OFF,
    val folderFilterMode: FolderFilterMode = FolderFilterMode.ALL,
    val selectedFolderPaths: Set<String> = emptySet(),
    val framedPlayerControls: Boolean = false,
    val framedPlayerGrayFill: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.RUSSIAN,
    val isGridView: Boolean = false,
    val isPlaylistsGridView: Boolean = false,
    val useShapedPlaceholders: Boolean = false,
    val addPlaylistButtonInHeader: Boolean = false,
    val hideAutoPlaylists: Boolean = false,
    val hideNavOnScroll: Boolean = false,
    val hidePlayerOnScroll: Boolean = false,
    val navScale: Float = 1.0f,
    val showNavLabels: Boolean = true,
    val navSpringBounce: Boolean = true,
    val showNavSearchButton: Boolean = false,
    val showTrackCovers: Boolean = true,
    val showSearchButton: Boolean = true,
    val showRefreshButton: Boolean = true,
    val autoRefreshLibrary: Boolean = true,
    val trackSortOrder: TrackSortOrder = TrackSortOrder.DATE_ADDED,
    val activeTrackClickAction: ActiveTrackClickAction = ActiveTrackClickAction.PAUSE_RESUME,
    val playlistActiveTrackClickAction: ActiveTrackClickAction = ActiveTrackClickAction.PAUSE_RESUME,
    val showMiniProgress: Boolean = true,
    val miniMarquee: Boolean = false,
    val miniTrackAnim: Boolean = true,
    val showMiniSkipButtons: Boolean = false,
    val miniPlayerScale: Float = 1.0f
)

object SettingsRepository {
    private const val PREFS_NAME = "player_settings"
    private var prefs: SharedPreferences? = null
    private var appContext: Context? = null

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (prefs != null) return
        val appCtx = context.applicationContext
        appContext = appCtx
        val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp

        val systemLangCode = Locale.getDefault().language
        val defaultLang = AppLanguage.entries.find { it.code == systemLangCode } ?: AppLanguage.RUSSIAN
        val savedLang = sp.getString("app_language", defaultLang.code)
        val initialLang = AppLanguage.entries.find { it.code == savedLang } ?: defaultLang

        _settings.value = AppSettings(
            themeMode = sp.getEnum("theme_mode", AppThemeMode.DARK),
            useDynamicColors = sp.getBoolean("use_dynamic_colors", false),
            accentPalette = sp.getEnum("accent_palette", AppAccentPalette.MONOCHROME),
            appIconType = sp.getEnum("app_icon_type", AppIconType.LIGHT),
            useShapedPlaceholders = sp.getBoolean("use_shaped_placeholders", false),
            usePlaylistShapedPlaceholders = sp.getBoolean("use_playlist_shaped_placeholders", false),
            navigationStyle = sp.getEnum("navigation_style", NavigationStyle.CAPSULE),
            minTrackDuration = sp.getEnum("min_track_duration", MinTrackDurationFilter.OFF),
            folderFilterMode = sp.getEnum("folder_filter_mode", FolderFilterMode.ALL),
            selectedFolderPaths = sp.getStringSet("selected_folder_paths", emptySet())?.toSet() ?: emptySet(),
            playerSliderStyle = sp.getEnum("player_slider_style", PlayerSliderStyle.WAVY),
            coverShape = sp.getEnum("cover_shape", CoverShape.ROUNDED),
            rotatePlayerCover = sp.getBoolean("rotate_player_cover", false),
            playerMarquee = sp.getBoolean("player_marquee", false),
            pauseOnHeadsetDisconnect = sp.getBoolean("pause_on_headset_disconnect", true),
            resumeOnHeadsetConnect = sp.getBoolean("resume_on_headset_connect", false),
            showPlayerLyricsButton = sp.getBoolean("show_player_lyrics_button", true),
            showPlayerQueueButton = sp.getBoolean("show_player_queue_button", true),
            framedPlayerControls = sp.getBoolean("framed_player_controls", false),
            framedPlayerGrayFill = sp.getBoolean("framed_player_gray_fill", false),
            appLanguage = initialLang,
            showNotifRepeatButton = sp.getBoolean("show_notif_repeat_button", true),
            showNotifShuffleButton = sp.getBoolean("show_notif_shuffle_button", false),
            showNotifCloseButton = sp.getBoolean("show_notif_close_button", false),
            showNotificationArtwork = sp.getBoolean("show_notification_artwork", true),
            hideNotificationOnPause = sp.getBoolean("hide_notification_on_pause", false),
            isGridView = sp.getBoolean("is_grid_view", false),
            isPlaylistsGridView = sp.getBoolean("is_playlists_grid_view", false),
            addPlaylistButtonInHeader = sp.getBoolean("add_playlist_button_in_header", false),
            hideAutoPlaylists = sp.getBoolean("hide_auto_playlists", false),
            hideNavOnScroll = sp.getBoolean("hide_nav_on_scroll", false),
            hidePlayerOnScroll = sp.getBoolean("hide_player_on_scroll", false),
            navScale = sp.getFloat("nav_scale", 1.0f),
            showNavLabels = sp.getBoolean("show_nav_labels", true),
            navSpringBounce = sp.getBoolean("nav_spring_bounce", true),
            showNavSearchButton = sp.getBoolean("show_nav_search_button", false),
            showTrackCovers = sp.getBoolean("show_track_covers", true),
            showSearchButton = sp.getBoolean("show_search_button", true),
            showRefreshButton = sp.getBoolean("show_refresh_button", true),
            autoRefreshLibrary = sp.getBoolean("auto_refresh_library", true),
            trackSortOrder = sp.getEnum("track_sort_order", TrackSortOrder.DATE_ADDED),
            activeTrackClickAction = sp.getEnum("active_track_click_action", ActiveTrackClickAction.PAUSE_RESUME),
            playlistActiveTrackClickAction = sp.getEnum("playlist_active_track_click_action", ActiveTrackClickAction.PAUSE_RESUME),
            showMiniProgress = sp.getBoolean("show_mini_progress", true),
            miniMarquee = sp.getBoolean("mini_marquee", false),
            miniTrackAnim = sp.getBoolean("mini_track_anim", true),
            showMiniSkipButtons = sp.getBoolean("show_mini_skip_buttons", false),
            miniPlayerScale = sp.getFloat("mini_player_scale", 1.0f)
        )
    }

    fun update(
        transform: (AppSettings) -> AppSettings,
        persist: SharedPreferences.Editor.(AppSettings) -> Unit
    ) {
        var updatedState: AppSettings? = null
        _settings.update { current ->
            transform(current).also { updatedState = it }
        }
        val finalState = updatedState ?: return
        prefs?.edit {
            persist(finalState)
        }
    }

    fun setPauseOnHeadsetDisconnect(enabled: Boolean) =
        update({ it.copy(pauseOnHeadsetDisconnect = enabled) }) {
            putBoolean("pause_on_headset_disconnect", enabled)
        }

    fun setResumeOnHeadsetConnect(enabled: Boolean) =
        update({ it.copy(resumeOnHeadsetConnect = enabled) }) {
            putBoolean("resume_on_headset_connect", enabled)
        }

    fun setMinTrackDuration(filter: MinTrackDurationFilter) =
        update({ it.copy(minTrackDuration = filter) }) { putString("min_track_duration", filter.name) }

    fun setFolderFilterMode(mode: FolderFilterMode) =
        update({ it.copy(folderFilterMode = mode) }) { putString("folder_filter_mode", mode.name) }

    fun toggleFolderPath(path: String) {
        update({ current ->
            val updated = if (path in current.selectedFolderPaths) {
                current.selectedFolderPaths - path
            } else {
                current.selectedFolderPaths + path
            }
            current.copy(selectedFolderPaths = updated)
        }) { state ->
            putStringSet("selected_folder_paths", state.selectedFolderPaths)
        }
    }
    fun setShowNotifRepeatButton(show: Boolean) =
        update({ it.copy(showNotifRepeatButton = show) }) {
            putBoolean("show_notif_repeat_button", show)
        }
    fun setShowNotifShuffleButton(show: Boolean) =
        update({ it.copy(showNotifShuffleButton = show) }) {
            putBoolean("show_notif_shuffle_button", show)
        }
    fun setUsePlaylistShapedPlaceholders(enabled: Boolean) =
        update({ it.copy(usePlaylistShapedPlaceholders = enabled) }) {
            putBoolean("use_playlist_shaped_placeholders", enabled)
        }
    fun setShowNotifCloseButton(show: Boolean) =
        update({ it.copy(showNotifCloseButton = show) }) {
            putBoolean("show_notif_close_button", show)
        }
    fun setShowNotificationArtwork(show: Boolean) =
        update({ it.copy(showNotificationArtwork = show) }) {
            putBoolean("show_notification_artwork", show)
        }
    fun setHideNotificationOnPause(hide: Boolean) =
        update({ it.copy(hideNotificationOnPause = hide) }) {
            putBoolean("hide_notification_on_pause", hide)
        }
    fun setThemeMode(mode: AppThemeMode) {
        update({ it.copy(themeMode = mode) }) { putString("theme_mode", mode.name) }
        appContext?.let { App.applyAppNightMode(it, mode) }
    }

    fun setUseDynamicColors(enabled: Boolean) =
        update({ it.copy(useDynamicColors = enabled) }) { putBoolean("use_dynamic_colors", enabled) }
    fun setAccentPalette(palette: AppAccentPalette) =
        update({ it.copy(accentPalette = palette) }) { putString("accent_palette", palette.name) }
    fun setAppIconType(icon: AppIconType) {
        if (_settings.value.appIconType == icon) return
        update({ it.copy(appIconType = icon) }) { putString("app_icon_type", icon.name) }
        appContext?.let { AppIconManager.applyIcon(it, icon) }
    }
    fun setUseShapedPlaceholders(enabled: Boolean) =
        update({ it.copy(useShapedPlaceholders = enabled) }) { putBoolean("use_shaped_placeholders", enabled) }
    fun setNavigationStyle(style: NavigationStyle) =
        update({ it.copy(navigationStyle = style) }) { putString("navigation_style", style.name) }
    fun setPlayerSliderStyle(style: PlayerSliderStyle) =
        update({ it.copy(playerSliderStyle = style) }) { putString("player_slider_style", style.name) }
    fun setCoverShape(shape: CoverShape) =
        update({ it.copy(coverShape = shape) }) { putString("cover_shape", shape.name) }
    fun setRotatePlayerCover(enabled: Boolean) =
        update({ it.copy(rotatePlayerCover = enabled) }) { putBoolean("rotate_player_cover", enabled) }
    fun setPlayerMarquee(enabled: Boolean) =
        update({ it.copy(playerMarquee = enabled) }) { putBoolean("player_marquee", enabled) }
    fun setShowPlayerLyricsButton(enabled: Boolean) =
        update({ it.copy(showPlayerLyricsButton = enabled) }) { putBoolean("show_player_lyrics_button", enabled) }
    fun setShowPlayerQueueButton(enabled: Boolean) =
        update({ it.copy(showPlayerQueueButton = enabled) }) { putBoolean("show_player_queue_button", enabled) }
    fun setFramedPlayerControls(enabled: Boolean) =
        update({ it.copy(framedPlayerControls = enabled) }) { putBoolean("framed_player_controls", enabled) }
    fun setFramedPlayerGrayFill(enabled: Boolean) =
        update({ it.copy(framedPlayerGrayFill = enabled) }) { putBoolean("framed_player_gray_fill", enabled) }
    fun setAppLanguage(language: AppLanguage) =
        update({ it.copy(appLanguage = language) }) { putString("app_language", language.code) }
    fun setIsGridView(isGrid: Boolean) =
        update({ it.copy(isGridView = isGrid) }) { putBoolean("is_grid_view", isGrid) }
    fun setIsPlaylistsGridView(isGrid: Boolean) =
        update({ it.copy(isPlaylistsGridView = isGrid) }) { putBoolean("is_playlists_grid_view", isGrid) }
    fun setAddPlaylistButtonInHeader(inHeader: Boolean) =
        update({ it.copy(addPlaylistButtonInHeader = inHeader) }) { putBoolean("add_playlist_button_in_header", inHeader) }
    fun setHideAutoPlaylists(hide: Boolean) =
        update({ it.copy(hideAutoPlaylists = hide) }) { putBoolean("hide_auto_playlists", hide) }
    fun setHideNavOnScroll(hide: Boolean) =
        update({ it.copy(hideNavOnScroll = hide) }) { putBoolean("hide_nav_on_scroll", hide) }
    fun setHidePlayerOnScroll(hide: Boolean) =
        update({ it.copy(hidePlayerOnScroll = hide) }) { putBoolean("hide_player_on_scroll", hide) }
    fun setNavScale(scale: Float) =
        update({ it.copy(navScale = scale) }) { putFloat("nav_scale", scale) }
    fun setShowNavLabels(show: Boolean) =
        update({ it.copy(showNavLabels = show) }) { putBoolean("show_nav_labels", show) }
    fun setNavSpringBounce(bounce: Boolean) =
        update({ it.copy(navSpringBounce = bounce) }) { putBoolean("nav_spring_bounce", bounce) }
    fun setShowNavSearchButton(show: Boolean) {
        update({ current ->
            current.copy(
                showNavSearchButton = show,
                showSearchButton = !show && current.showSearchButton
            )
        }) {
            putBoolean("show_nav_search_button", show)
            if (show) putBoolean("show_search_button", false)
        }
    }
    fun setShowSearchButton(show: Boolean) {
        update({ current ->
            current.copy(
                showSearchButton = show,
                showNavSearchButton = !show && current.showNavSearchButton
            )
        }) {
            putBoolean("show_search_button", show)
            if (show) putBoolean("show_nav_search_button", false)
        }
    }
    fun setShowTrackCovers(show: Boolean) =
        update({ it.copy(showTrackCovers = show) }) { putBoolean("show_track_covers", show) }
    fun setShowRefreshButton(show: Boolean) =
        update({ it.copy(showRefreshButton = show) }) { putBoolean("show_refresh_button", show) }
    fun setAutoRefreshLibrary(enabled: Boolean) =
        update({ it.copy(autoRefreshLibrary = enabled) }) { putBoolean("auto_refresh_library", enabled) }
    fun setTrackSortOrder(order: TrackSortOrder) =
        update({ it.copy(trackSortOrder = order) }) { putString("track_sort_order", order.name) }
    fun setActiveTrackClickAction(action: ActiveTrackClickAction) =
        update({ it.copy(activeTrackClickAction = action) }) { putString("active_track_click_action", action.name) }
    fun setPlaylistActiveTrackClickAction(action: ActiveTrackClickAction) =
        update({ it.copy(playlistActiveTrackClickAction = action) }) { putString("playlist_active_track_click_action", action.name) }
    fun setShowMiniProgress(show: Boolean) =
        update({ it.copy(showMiniProgress = show) }) { putBoolean("show_mini_progress", show) }
    fun setMiniMarquee(enabled: Boolean) =
        update({ it.copy(miniMarquee = enabled) }) { putBoolean("mini_marquee", enabled) }
    fun setMiniTrackAnim(enabled: Boolean) =
        update({ it.copy(miniTrackAnim = enabled) }) { putBoolean("mini_track_anim", enabled) }
    fun setShowMiniSkipButtons(show: Boolean) =
        update({ it.copy(showMiniSkipButtons = show) }) { putBoolean("show_mini_skip_buttons", show) }
    fun setMiniPlayerScale(scale: Float) =
        update({ it.copy(miniPlayerScale = scale) }) { putFloat("mini_player_scale", scale) }
    private inline fun <reified T : Enum<T>> SharedPreferences.getEnum(key: String, default: T): T {
        val name = getString(key, default.name) ?: return default
        return enumValues<T>().firstOrNull { it.name == name } ?: default
    }

}