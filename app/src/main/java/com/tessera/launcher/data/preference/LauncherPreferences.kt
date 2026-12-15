package com.tessera.launcher.data.preference

import android.content.Context
import android.content.SharedPreferences
import com.tessera.launcher.data.model.CustomRssSource
import com.tessera.launcher.data.model.LicenseInfo
import org.json.JSONArray
import org.json.JSONObject

enum class WidgetType(val displayName: String) {
    NOW_AND_NEXT("Now & Next (Smart Glance)"),
    BATTERY("Bateria & Sinais"),
    CALENDAR("Data & Calendário"),
    MEDIA("Player de Mídia"),
    WEATHER("Clima & Temperatura"),
    SCREEN_TIME("Tempo de Tela (Bem-Estar)")
}

class LauncherPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("tessera_launcher_prefs", Context.MODE_PRIVATE)
    val secureVault: SecureVaultPreferences = SecureVaultPreferences(context)

    init {
        migrateLegacySecretsIfNeeded()
    }

    companion object {
        private const val KEY_ENABLED_WIDGETS = "enabled_widgets"
        private const val KEY_DEFAULT_MUSIC_PKG = "default_music_package"
        private const val KEY_DEFAULT_CALENDAR_PKG = "default_calendar_package"
        private const val KEY_HOSTED_WIDGET_IDS = "hosted_widget_ids"
        private const val KEY_HOSTED_WIDGET_HEIGHTS = "hosted_widget_heights"
        private const val KEY_AMOLED_MODE = "amoled_mode"
        private const val KEY_PHOTO_WIDGET_URI = "photo_widget_uri"
        private const val KEY_PHOTO_WIDGET_ENABLED = "photo_widget_enabled"
        private const val KEY_PHOTO_STANDBY_ON_CHARGE = "photo_standby_on_charge"
        private const val KEY_STANDBY_VIEW_MODE = "standby_view_mode"
        private const val KEY_STANDBY_CLOCK_STYLE = "standby_clock_style"
        private const val KEY_STANDBY_COLOR_PRESET = "standby_color_preset"
        private const val KEY_STANDBY_NOTIF_PRIVACY = "standby_notif_privacy"
        private const val KEY_LIQUID_GLASS_MODE = "liquid_glass_mode"
        private const val KEY_AUTO_OPEN_KEYBOARD = "auto_open_keyboard"
        private const val KEY_AUTO_LAUNCH_APP = "auto_launch_app"
        private const val KEY_COLLAPSE_DOCK = "collapse_dock"
        private const val KEY_EXACT_APP_SEARCH = "exact_app_search"
        private const val KEY_SHOW_APP_SHORTCUTS = "show_app_shortcuts"
        private const val KEY_WEB_SEARCH_ENABLED = "web_search_enabled"
        private const val KEY_SEARCH_SETTINGS_SHORTCUTS = "search_settings_shortcuts"
        private const val KEY_SEARCH_CONTACTS = "search_contacts"
        private const val KEY_CALCULATOR_CARD = "calculator_card"
        private const val KEY_WIDGET_DINO = "widget_dino"
        private const val KEY_WIDGET_NOTES = "widget_notes"
        private const val KEY_SWITCH_ON_MUSIC_PLAY = "switch_on_music_play"
        private const val KEY_DEFAULT_WIDGET_CARD_INDEX = "default_widget_card_index"
        private const val KEY_SHOW_STATUS_BAR = "show_status_bar"

        // Modo Zen / Foco
        private const val KEY_ZEN_MODE_ACTIVE = "zen_mode_active"
        private const val KEY_ZEN_MODE_END_TIME = "zen_mode_end_time"
        private const val KEY_ZEN_MODE_ALLOWED_APPS = "zen_mode_allowed_apps"

        // Gestos
        private const val KEY_GESTURE_DOUBLE_TAP_ENABLED = "gesture_double_tap_enabled"
        private const val KEY_GESTURE_DOUBLE_TAP_ACTION = "gesture_double_tap_action"
        private const val KEY_GESTURE_HOLD_ENABLED = "gesture_hold_enabled"
        private const val KEY_GESTURE_HOLD_ACTION = "gesture_hold_action"
        private const val KEY_GESTURE_SWIPE_DOWN_ENABLED = "gesture_swipe_down_enabled"
        private const val KEY_GESTURE_SWIPE_DOWN_ACTION = "gesture_swipe_down_action"
        private const val KEY_GESTURE_SWIPE_UP_ENABLED = "gesture_swipe_up_enabled"
        private const val KEY_GESTURE_SWIPE_UP_ACTION = "gesture_swipe_up_action"
        private const val KEY_GESTURE_SWIPE_LEFT_ENABLED = "gesture_swipe_left_enabled"
        private const val KEY_GESTURE_SWIPE_LEFT_ACTION = "gesture_swipe_left_action"
        private const val KEY_GESTURE_SWIPE_RIGHT_ENABLED = "gesture_swipe_right_enabled"
        private const val KEY_GESTURE_SWIPE_RIGHT_ACTION = "gesture_swipe_right_action"
        private const val KEY_GESTURE_SWIPE_DOWN_TWO_FINGERS_ENABLED = "gesture_swipe_down_two_fingers_enabled"
        private const val KEY_GESTURE_SWIPE_DOWN_TWO_FINGERS_ACTION = "gesture_swipe_down_two_fingers_action"
        private const val KEY_GESTURE_SWIPE_UP_TWO_FINGERS_ENABLED = "gesture_swipe_up_two_fingers_enabled"
        private const val KEY_GESTURE_SWIPE_UP_TWO_FINGERS_ACTION = "gesture_swipe_up_two_fingers_action"
        private const val KEY_GESTURE_PINCH_IN_ENABLED = "gesture_pinch_in_enabled"
        private const val KEY_GESTURE_PINCH_IN_ACTION = "gesture_pinch_in_action"
        private const val KEY_GESTURE_PINCH_OUT_ENABLED = "gesture_pinch_out_enabled"
        private const val KEY_GESTURE_PINCH_OUT_ACTION = "gesture_pinch_out_action"
        private const val KEY_GESTURE_DOUBLE_FINGER_TAP_ENABLED = "gesture_double_finger_tap_enabled"
        private const val KEY_GESTURE_DOUBLE_FINGER_TAP_ACTION = "gesture_double_finger_tap_action"
        private const val KEY_GEMINI_GLOW_ENABLED = "gemini_glow_enabled"

        // Busca em Apps & Arquivos
        private const val KEY_IN_APP_SEARCH_PACKAGES = "in_app_search_packages"
        private const val KEY_SEARCH_FILES = "search_files"

        // Apps Ocultos & PIN
        private const val KEY_HIDDEN_APPS_PIN = "hidden_apps_pin"
        private const val KEY_HIDDEN_APPS_PACKAGES = "hidden_apps_packages"

        // Ícones Customizados Individuais
        private const val KEY_CUSTOM_APP_ICONS = "custom_app_icons"

        // Customização Avançada
        private const val KEY_SEARCH_BAR_STYLE = "search_bar_style"
        private const val KEY_SEARCH_BAR_TEXT_TYPE = "search_bar_text_type"
        private const val KEY_SEARCH_BAR_CUSTOM_TEXT = "search_bar_custom_text"
        private const val KEY_FONT_FAMILY_TYPE = "font_family_type"
        private const val KEY_CUSTOM_FONT_PATH = "custom_font_path"
        private const val KEY_SYSTEM_WALLPAPER_ENABLED = "system_wallpaper_enabled"
        private const val KEY_CUSTOM_WALLPAPER_PATH = "custom_wallpaper_path"
        private const val KEY_SOLID_WALLPAPER_COLOR = "solid_wallpaper_color"
        private const val KEY_SOLID_WALLPAPER_TARGET = "solid_wallpaper_target"
        private const val KEY_THEMED_ICONS_ENABLED = "themed_icons_enabled"
        private const val KEY_HIDE_APP_LABELS_ENABLED = "hide_app_labels_enabled"
        private const val KEY_SELECTED_LANGUAGE = "selected_language"

        // Configurações de Widgets
        private const val KEY_BATTERY_WIDGET_STYLE = "battery_widget_style"
        private const val KEY_MEDIA_WIDGET_STYLE = "media_widget_style"
        private const val KEY_NOTES_WIDGET_FILTER = "notes_widget_filter"
        private const val KEY_CALENDAR_HOW_FAR_AHEAD = "calendar_how_far_ahead"
        private const val KEY_CALENDAR_HIDE_FINISHED = "calendar_hide_finished"
        private const val KEY_CALENDAR_IS_24H = "calendar_is_24h"
        private const val KEY_WEATHER_IS_CELSIUS = "weather_is_celsius"
        private const val KEY_WEATHER_IS_AUTO_LOCATION = "weather_is_auto_location"
        private const val KEY_WEATHER_CUSTOM_CITY = "weather_custom_city"
        private const val KEY_WEATHER_CUSTOM_LAT = "weather_custom_lat"
        private const val KEY_WEATHER_CUSTOM_LON = "weather_custom_lon"
        private const val KEY_CACHED_WEATHER_JSON = "cached_weather_json"
        private const val KEY_HOME_WALLPAPER_BLUR = "home_wallpaper_blur"
        private const val KEY_HOME_WALLPAPER_DIMMING = "home_wallpaper_dimming"
        private const val KEY_DRAWER_GLASS_ENABLED = "drawer_glass_enabled"
        private const val KEY_DRAWER_GLASS_OPACITY = "drawer_glass_opacity"
        private const val KEY_SEARCH_BAR_OPACITY = "search_bar_opacity"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_GREETING_USER_NAME = "greeting_user_name"

        // Tela Lateral (-1): Feed Social ou Desativado
        private const val KEY_LEFT_SCREEN_MODE = "left_screen_mode"
        private const val KEY_FEED_ENABLED = "feed_enabled"
        private const val KEY_FEED_SUBREDDITS = "feed_subreddits"
        private const val KEY_FEED_BLUESKY_HANDLES = "feed_bluesky_handles"
        private const val KEY_FEED_SOURCES_ENABLED = "feed_sources_enabled"
        private const val KEY_CUSTOM_RSS_SOURCES = "custom_rss_sources"
        private const val KEY_FEED_CACHED_JSON = "feed_cached_json"
        private const val KEY_FEED_AI_SUMMARIES = "feed_ai_summaries"

        // Smart Dock (Previsão Contextual)
        private const val KEY_SMART_DOCK_ENABLED = "smart_dock_enabled"
        private const val KEY_SMART_DOCK_APP_COUNT = "smart_dock_app_count"
        private const val KEY_APP_LAUNCH_HISTORY_JSON = "app_launch_history_json"

        // Smart Glance (Now & Next)
        private const val KEY_SMART_GLANCE_ENABLED = "smart_glance_enabled"

        // Categorias de Apps na Gaveta
        private const val KEY_APP_CATEGORIES_ENABLED = "app_categories_enabled"

        // Prompt Bar na Lupa (Gemini AI)
        private const val KEY_AI_SEARCH_ENABLED = "ai_search_enabled"
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"

        // Fase 1: Relógio da Home, Accent Color e Biometria
        private const val KEY_HOME_CLOCK_STYLE = "home_clock_style"
        private const val KEY_ACCENT_COLOR = "accent_color"
        private const val KEY_BIOMETRIC_UNLOCK_ENABLED = "biometric_unlock_enabled"

        // Fase 3: Smart Stacks e Tempo de Tela
        private const val KEY_SMART_STACK_ROTATE_ENABLED = "smart_stack_rotate_enabled"
        private const val KEY_SCREEN_TIME_WIDGET_ENABLED = "screen_time_widget_enabled"

        // Onboarding & Coachmark
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_FIRST_GESTURE_HINT_DISMISSED = "first_gesture_hint_dismissed"

        // Planos & Licença Online (Mercado Pago + Cloudflare Workers)
        private const val KEY_PRO_ACTIVE = "pro_active"
        private const val KEY_PRO_PLAN_ID = "pro_plan_id"
        private const val KEY_PRO_EMAIL = "pro_email"
        private const val KEY_PRO_LICENSE_TOKEN = "pro_license_token"
        private const val KEY_PRO_ACTIVATED_AT = "pro_activated_at"
        private const val KEY_PRO_EXPIRES_AT = "pro_expires_at"

        // Conta Google conectada (Credential Manager)
        private const val KEY_GOOGLE_SUB = "google_account_sub"
        private const val KEY_GOOGLE_EMAIL = "google_account_email"
        private const val KEY_GOOGLE_NAME = "google_account_name"

        // Backup Automático no Google Drive (appDataFolder)
        private const val KEY_AUTO_DRIVE_BACKUP_ENABLED = "auto_drive_backup_enabled"
        private const val KEY_LAST_DRIVE_BACKUP_AT = "last_drive_backup_at"
        private const val KEY_LAST_DRIVE_BACKUP_ERROR = "last_drive_backup_error"
        private const val KEY_DRIVE_BACKUP_ACCOUNT_EMAIL = "drive_backup_account_email"

        // Assistente de Voz Tessera (Exclusivo Master)
        private const val KEY_VOICE_ASSISTANT_ENABLED = "voice_assistant_enabled"
        private const val KEY_VOICE_WAKE_WORD_ENABLED = "voice_wake_word_enabled"
        private const val KEY_VOICE_TTS_ENABLED = "voice_tts_enabled"
        private const val KEY_VOICE_OFFLINE_ONLY = "voice_offline_only"

        private val BACKUP_EXCLUDED_KEYS = setOf(
            "groq_api_key",
            KEY_GEMINI_API_KEY,
            KEY_HIDDEN_APPS_PIN,
            KEY_FEED_CACHED_JSON,
            KEY_CACHED_WEATHER_JSON,
            KEY_APP_LAUNCH_HISTORY_JSON,
            KEY_ONBOARDING_COMPLETED,
            KEY_HOSTED_WIDGET_IDS,
            KEY_HOSTED_WIDGET_HEIGHTS,
            KEY_CUSTOM_WALLPAPER_PATH,
            KEY_CUSTOM_FONT_PATH,
            KEY_PRO_LICENSE_TOKEN,
            KEY_GOOGLE_SUB,
            KEY_AUTO_DRIVE_BACKUP_ENABLED,
            KEY_LAST_DRIVE_BACKUP_AT,
            KEY_LAST_DRIVE_BACKUP_ERROR,
            KEY_DRIVE_BACKUP_ACCOUNT_EMAIL
        )

    }

    fun getPhotoWidgetUri(): String? {
        return prefs.getString(KEY_PHOTO_WIDGET_URI, null)
    }

    fun setPhotoWidgetUri(uri: String?) {
        prefs.edit().putString(KEY_PHOTO_WIDGET_URI, uri).apply()
    }

    fun isPhotoWidgetEnabled(): Boolean {
        return prefs.getBoolean(KEY_PHOTO_WIDGET_ENABLED, false)
    }

    fun setPhotoWidgetEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PHOTO_WIDGET_ENABLED, enabled).apply()
    }

    fun isPhotoStandByOnChargeEnabled(): Boolean {
        return prefs.getBoolean(KEY_PHOTO_STANDBY_ON_CHARGE, false)
    }

    fun setPhotoStandByOnChargeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PHOTO_STANDBY_ON_CHARGE, enabled).apply()
    }

    fun getStandByViewMode(): String {
        return prefs.getString(KEY_STANDBY_VIEW_MODE, "CLOCK_TALL") ?: "CLOCK_TALL"
    }

    fun setStandByViewMode(mode: String) {
        prefs.edit().putString(KEY_STANDBY_VIEW_MODE, mode).apply()
    }

    fun getStandByClockStyle(): String {
        return prefs.getString(KEY_STANDBY_CLOCK_STYLE, "FLIP") ?: "FLIP"
    }

    fun setStandByClockStyle(style: String) {
        prefs.edit().putString(KEY_STANDBY_CLOCK_STYLE, style).apply()
    }

    fun getStandByColorPreset(): String {
        return prefs.getString(KEY_STANDBY_COLOR_PRESET, "WHITE") ?: "WHITE"
    }

    fun setStandByColorPreset(preset: String) {
        prefs.edit().putString(KEY_STANDBY_COLOR_PRESET, preset).apply()
    }

    fun isStandByNotificationPrivacyEnabled(): Boolean {
        return prefs.getBoolean(KEY_STANDBY_NOTIF_PRIVACY, false)
    }

    fun setStandByNotificationPrivacyEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_STANDBY_NOTIF_PRIVACY, enabled).apply()
    }

    fun getEnabledWidgets(): List<WidgetType> {
        val saved = prefs.getString(KEY_ENABLED_WIDGETS, null)
        if (saved.isNullOrBlank()) {
            return listOf(WidgetType.CALENDAR, WidgetType.BATTERY, WidgetType.MEDIA)
        }
        return saved.split(",")
            .mapNotNull { name -> runCatching { WidgetType.valueOf(name) }.getOrNull() }
            .ifEmpty { listOf(WidgetType.CALENDAR, WidgetType.BATTERY, WidgetType.MEDIA) }
    }

    fun setEnabledWidgets(widgets: List<WidgetType>) {
        prefs.edit()
            .putString(KEY_ENABLED_WIDGETS, widgets.joinToString(",") { it.name })
            .apply()
    }

    fun getDefaultMusicPackage(): String? {
        return prefs.getString(KEY_DEFAULT_MUSIC_PKG, null)
    }

    fun setDefaultMusicPackage(pkg: String?) {
        prefs.edit().putString(KEY_DEFAULT_MUSIC_PKG, pkg).apply()
    }

    fun getDefaultCalendarPackage(): String? {
        return prefs.getString(KEY_DEFAULT_CALENDAR_PKG, null)
    }

    fun setDefaultCalendarPackage(pkg: String?) {
        prefs.edit().putString(KEY_DEFAULT_CALENDAR_PKG, pkg).apply()
    }

    fun getHostedWidgetIds(): List<Int> {
        val saved = prefs.getString(KEY_HOSTED_WIDGET_IDS, null) ?: return emptyList()
        return saved.split(",").mapNotNull { it.toIntOrNull() }
    }

    fun addHostedWidgetId(id: Int) {
        val current = getHostedWidgetIds().toMutableList()
        if (!current.contains(id)) {
            current.add(id)
            prefs.edit().putString(KEY_HOSTED_WIDGET_IDS, current.joinToString(",")).apply()
        }
    }

    fun removeHostedWidgetId(id: Int) {
        val current = getHostedWidgetIds().toMutableList()
        if (current.remove(id)) {
            prefs.edit().putString(KEY_HOSTED_WIDGET_IDS, current.joinToString(",")).apply()
        }
        removeHostedWidgetHeight(id)
    }

    fun getHostedWidgetHeights(): Map<Int, Int> {
        val saved = prefs.getString(KEY_HOSTED_WIDGET_HEIGHTS, null) ?: return emptyMap()
        return saved.split(",")
            .mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) {
                    val id = parts[0].toIntOrNull()
                    val height = parts[1].toIntOrNull()
                    if (id != null && height != null) id to height else null
                } else null
            }
            .toMap()
    }

    fun setHostedWidgetHeight(id: Int, heightDp: Int) {
        val clamped = heightDp.coerceIn(80, 680)
        val current = getHostedWidgetHeights().toMutableMap()
        current[id] = clamped
        val serialized = current.entries.joinToString(",") { "${it.key}:${it.value}" }
        prefs.edit().putString(KEY_HOSTED_WIDGET_HEIGHTS, serialized).apply()
    }

    fun removeHostedWidgetHeight(id: Int) {
        val current = getHostedWidgetHeights().toMutableMap()
        if (current.remove(id) != null) {
            val serialized = current.entries.joinToString(",") { "${it.key}:${it.value}" }
            prefs.edit().putString(KEY_HOSTED_WIDGET_HEIGHTS, serialized).apply()
        }
    }

    fun isAmoledMode(): Boolean {
        return prefs.getBoolean(KEY_AMOLED_MODE, true)
    }

    fun setAmoledMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AMOLED_MODE, enabled).apply()
    }

    fun isLiquidGlassEnabled(): Boolean {
        return prefs.getBoolean(KEY_LIQUID_GLASS_MODE, true)
    }

    fun setLiquidGlassEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LIQUID_GLASS_MODE, enabled).apply()
    }

    fun isAutoOpenKeyboard(): Boolean = prefs.getBoolean(KEY_AUTO_OPEN_KEYBOARD, true)
    fun setAutoOpenKeyboard(enabled: Boolean) = prefs.edit().putBoolean(KEY_AUTO_OPEN_KEYBOARD, enabled).apply()

    fun isAutoLaunchEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_LAUNCH_APP, true)
    fun setAutoLaunchEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_AUTO_LAUNCH_APP, enabled).apply()

    fun isCollapseDockEnabled(): Boolean = prefs.getBoolean(KEY_COLLAPSE_DOCK, true)
    fun setCollapseDockEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_COLLAPSE_DOCK, enabled).apply()

    fun isExactSearchEnabled(): Boolean = prefs.getBoolean(KEY_EXACT_APP_SEARCH, false)
    fun setExactSearchEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_EXACT_APP_SEARCH, enabled).apply()

    fun isAppShortcutsEnabled(): Boolean = prefs.getBoolean(KEY_SHOW_APP_SHORTCUTS, true)
    fun setAppShortcutsEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_SHOW_APP_SHORTCUTS, enabled).apply()

    fun isWebSearchEnabled(): Boolean = prefs.getBoolean(KEY_WEB_SEARCH_ENABLED, true)
    fun setWebSearchEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_WEB_SEARCH_ENABLED, enabled).apply()

    fun isSettingsSearchEnabled(): Boolean = prefs.getBoolean(KEY_SEARCH_SETTINGS_SHORTCUTS, true)
    fun setSettingsSearchEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_SEARCH_SETTINGS_SHORTCUTS, enabled).apply()

    fun isContactsSearchEnabled(): Boolean = prefs.getBoolean(KEY_SEARCH_CONTACTS, false)
    fun setContactsSearchEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_SEARCH_CONTACTS, enabled).apply()

    fun isCalculatorCardEnabled(): Boolean = prefs.getBoolean(KEY_CALCULATOR_CARD, true)
    fun setCalculatorCardEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_CALCULATOR_CARD, enabled).apply()

    fun isDinoWidgetEnabled(): Boolean = prefs.getBoolean(KEY_WIDGET_DINO, false)
    fun setDinoWidgetEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_WIDGET_DINO, enabled).apply()

    fun isNotesWidgetEnabled(): Boolean = prefs.getBoolean(KEY_WIDGET_NOTES, false)
    fun setNotesWidgetEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_WIDGET_NOTES, enabled).apply()

    fun isSwitchOnMusicPlayEnabled(): Boolean = prefs.getBoolean(KEY_SWITCH_ON_MUSIC_PLAY, true)
    fun setSwitchOnMusicPlayEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_SWITCH_ON_MUSIC_PLAY, enabled).apply()

    fun getDefaultWidgetCardIndex(): Int = prefs.getInt(KEY_DEFAULT_WIDGET_CARD_INDEX, 0)
    fun setDefaultWidgetCardIndex(index: Int) = prefs.edit().putInt(KEY_DEFAULT_WIDGET_CARD_INDEX, index).apply()

    fun getNotesRaw(): String = prefs.getString("notes_data", "Comprar café:::false|||Planejar projeto:::true") ?: ""
    fun setNotesRaw(raw: String) = prefs.edit().putString("notes_data", raw).apply()

    fun getIconShape(): String = prefs.getString("icon_shape", "DEFAULT") ?: "DEFAULT"
    fun setIconShape(shape: String) = prefs.edit().putString("icon_shape", shape).apply()

    fun getSelectedIconPack(): String? = prefs.getString("selected_icon_pack", null)
    fun setSelectedIconPack(pkg: String?) = prefs.edit().putString("selected_icon_pack", pkg).apply()

    fun isShowStatusBarEnabled(): Boolean = prefs.getBoolean(KEY_SHOW_STATUS_BAR, true)
    fun setShowStatusBarEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_SHOW_STATUS_BAR, enabled).apply()

    fun getCommandActivationSymbol(): String = prefs.getString("command_symbol", "@") ?: "@"
    fun setCommandActivationSymbol(symbol: String) = prefs.edit().putString("command_symbol", symbol).apply()

    fun getFoldersRaw(): String = prefs.getString("folders_data", "") ?: ""
    fun setFoldersRaw(raw: String) = prefs.edit().putString("folders_data", raw).apply()

    fun getCommandsRaw(): String = prefs.getString("commands_data", "") ?: ""
    fun setCommandsRaw(raw: String) = prefs.edit().putString("commands_data", raw).apply()

    fun isDrawerRightAligned(): Boolean = prefs.getBoolean("drawer_right_aligned", false)
    fun setDrawerRightAligned(aligned: Boolean) = prefs.edit().putBoolean("drawer_right_aligned", aligned).apply()

    // Gestos
    fun isDoubleTapEnabled(): Boolean = prefs.getBoolean(KEY_GESTURE_DOUBLE_TAP_ENABLED, true)
    fun setDoubleTapEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_GESTURE_DOUBLE_TAP_ENABLED, enabled).apply()

    fun getDoubleTapAction(): String = prefs.getString(KEY_GESTURE_DOUBLE_TAP_ACTION, "lock_screen") ?: "lock_screen"
    fun setDoubleTapAction(action: String) = prefs.edit().putString(KEY_GESTURE_DOUBLE_TAP_ACTION, action).apply()

    fun isHoldEnabled(): Boolean = prefs.getBoolean(KEY_GESTURE_HOLD_ENABLED, false)
    fun setHoldEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_GESTURE_HOLD_ENABLED, enabled).apply()

    fun getHoldAction(): String = prefs.getString(KEY_GESTURE_HOLD_ACTION, "launcher_settings") ?: "launcher_settings"
    fun setHoldAction(action: String) = prefs.edit().putString(KEY_GESTURE_HOLD_ACTION, action).apply()

    fun isSwipeDownEnabled(): Boolean = prefs.getBoolean(KEY_GESTURE_SWIPE_DOWN_ENABLED, true)
    fun setSwipeDownEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_GESTURE_SWIPE_DOWN_ENABLED, enabled).apply()

    fun getSwipeDownAction(): String = prefs.getString(KEY_GESTURE_SWIPE_DOWN_ACTION, "open_keyboard") ?: "open_keyboard"
    fun setSwipeDownAction(action: String) = prefs.edit().putString(KEY_GESTURE_SWIPE_DOWN_ACTION, action).apply()

    fun isSwipeUpEnabled(): Boolean = prefs.getBoolean(KEY_GESTURE_SWIPE_UP_ENABLED, true)
    fun setSwipeUpEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_GESTURE_SWIPE_UP_ENABLED, enabled).apply()

    fun getSwipeUpAction(): String = prefs.getString(KEY_GESTURE_SWIPE_UP_ACTION, "open_keyboard") ?: "open_keyboard"
    fun setSwipeUpAction(action: String) = prefs.edit().putString(KEY_GESTURE_SWIPE_UP_ACTION, action).apply()

    fun isSwipeLeftEnabled(): Boolean = prefs.getBoolean(KEY_GESTURE_SWIPE_LEFT_ENABLED, false)
    fun setSwipeLeftEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_GESTURE_SWIPE_LEFT_ENABLED, enabled).apply()

    fun getSwipeLeftAction(): String = prefs.getString(KEY_GESTURE_SWIPE_LEFT_ACTION, "launcher_settings") ?: "launcher_settings"
    fun setSwipeLeftAction(action: String) = prefs.edit().putString(KEY_GESTURE_SWIPE_LEFT_ACTION, action).apply()

    fun isSwipeRightEnabled(): Boolean = prefs.getBoolean(KEY_GESTURE_SWIPE_RIGHT_ENABLED, false)
    fun setSwipeRightEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_GESTURE_SWIPE_RIGHT_ENABLED, enabled).apply()

    fun getSwipeRightAction(): String = prefs.getString(KEY_GESTURE_SWIPE_RIGHT_ACTION, "system_settings") ?: "system_settings"
    fun setSwipeRightAction(action: String) = prefs.edit().putString(KEY_GESTURE_SWIPE_RIGHT_ACTION, action).apply()

    // Gestos com Dois Dedos
    fun isSwipeDownTwoFingersEnabled(): Boolean = prefs.getBoolean(KEY_GESTURE_SWIPE_DOWN_TWO_FINGERS_ENABLED, true)
    fun setSwipeDownTwoFingersEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_GESTURE_SWIPE_DOWN_TWO_FINGERS_ENABLED, enabled).apply()

    fun getSwipeDownTwoFingersAction(): String = prefs.getString(KEY_GESTURE_SWIPE_DOWN_TWO_FINGERS_ACTION, "standby_mode") ?: "standby_mode"
    fun setSwipeDownTwoFingersAction(action: String) = prefs.edit().putString(KEY_GESTURE_SWIPE_DOWN_TWO_FINGERS_ACTION, action).apply()

    fun isSwipeUpTwoFingersEnabled(): Boolean = prefs.getBoolean(KEY_GESTURE_SWIPE_UP_TWO_FINGERS_ENABLED, true)
    fun setSwipeUpTwoFingersEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_GESTURE_SWIPE_UP_TWO_FINGERS_ENABLED, enabled).apply()

    fun getSwipeUpTwoFingersAction(): String = prefs.getString(KEY_GESTURE_SWIPE_UP_TWO_FINGERS_ACTION, "toggle_torch") ?: "toggle_torch"
    fun setSwipeUpTwoFingersAction(action: String) = prefs.edit().putString(KEY_GESTURE_SWIPE_UP_TWO_FINGERS_ACTION, action).apply()

    fun isPinchInEnabled(): Boolean = prefs.getBoolean(KEY_GESTURE_PINCH_IN_ENABLED, true)
    fun setPinchInEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_GESTURE_PINCH_IN_ENABLED, enabled).apply()

    fun getPinchInAction(): String = prefs.getString(KEY_GESTURE_PINCH_IN_ACTION, "launcher_settings") ?: "launcher_settings"
    fun setPinchInAction(action: String) = prefs.edit().putString(KEY_GESTURE_PINCH_IN_ACTION, action).apply()

    fun isPinchOutEnabled(): Boolean = prefs.getBoolean(KEY_GESTURE_PINCH_OUT_ENABLED, true)
    fun setPinchOutEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_GESTURE_PINCH_OUT_ENABLED, enabled).apply()

    fun getPinchOutAction(): String = prefs.getString(KEY_GESTURE_PINCH_OUT_ACTION, "open_keyboard") ?: "open_keyboard"
    fun setPinchOutAction(action: String) = prefs.edit().putString(KEY_GESTURE_PINCH_OUT_ACTION, action).apply()

    fun isDoubleFingerTapEnabled(): Boolean = prefs.getBoolean(KEY_GESTURE_DOUBLE_FINGER_TAP_ENABLED, true)
    fun setDoubleFingerTapEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_GESTURE_DOUBLE_FINGER_TAP_ENABLED, enabled).apply()

    fun getDoubleFingerTapAction(): String = prefs.getString(KEY_GESTURE_DOUBLE_FINGER_TAP_ACTION, "open_widgets") ?: "open_widgets"
    fun setDoubleFingerTapAction(action: String) = prefs.edit().putString(KEY_GESTURE_DOUBLE_FINGER_TAP_ACTION, action).apply()

    // Efeito de Expansão Estilo Gemini na Barra
    fun isGeminiGlowEnabled(): Boolean = prefs.getBoolean(KEY_GEMINI_GLOW_ENABLED, true)
    fun setGeminiGlowEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_GEMINI_GLOW_ENABLED, enabled).apply()

    // Busca em Apps & Arquivos
    fun getInAppSearchPackages(): Set<String> {
        val defaultSet = setOf("com.google.android.youtube", "com.android.vending", "com.spotify.music", "com.google.android.apps.maps")
        return prefs.getStringSet(KEY_IN_APP_SEARCH_PACKAGES, defaultSet) ?: defaultSet
    }
    fun setInAppSearchPackages(pkgs: Set<String>) = prefs.edit().putStringSet(KEY_IN_APP_SEARCH_PACKAGES, pkgs).apply()

    fun isFilesSearchEnabled(): Boolean = prefs.getBoolean(KEY_SEARCH_FILES, true)
    fun setFilesSearchEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_SEARCH_FILES, enabled).apply()

    // Apps Ocultos & PIN (PBKDF2-HMAC-SHA256 + Backoff Exponencial)
    fun hasHiddenAppsPin(): Boolean = secureVault.hasPinConfigured()

    /**
     * Nunca retorna o PIN em texto puro; retorna marcador mascarado apenas para compatibilidade
     * de checagens booleanas de existência, enquanto a verificação real ocorre via [verifyHiddenAppsPin].
     */
    fun getHiddenAppsPin(): String = if (secureVault.hasPinConfigured()) "••••" else ""

    fun setHiddenAppsPin(pin: String) {
        secureVault.setPin(pin)
        prefs.edit().remove(KEY_HIDDEN_APPS_PIN).apply()
    }

    fun verifyHiddenAppsPin(candidate: String, recordFailureOnMismatch: Boolean = true): Boolean {
        return secureVault.verifyPin(candidate, recordFailureOnMismatch = recordFailureOnMismatch)
    }

    fun getPinLockoutRemainingMs(): Long = secureVault.getPinLockoutRemainingMs()

    fun getHiddenAppsPackages(): Set<String> = prefs.getStringSet(KEY_HIDDEN_APPS_PACKAGES, emptySet()) ?: emptySet()
    fun setHiddenAppsPackages(pkgs: Set<String>) = prefs.edit().putStringSet(KEY_HIDDEN_APPS_PACKAGES, pkgs).apply()

    // Ícones Customizados Individuais
    fun getCustomAppIconsRaw(): String = prefs.getString(KEY_CUSTOM_APP_ICONS, "") ?: ""
    fun setCustomAppIconsRaw(raw: String) = prefs.edit().putString(KEY_CUSTOM_APP_ICONS, raw).apply()

    // Customização Avançada
    fun getSearchBarStyle(): String = prefs.getString(KEY_SEARCH_BAR_STYLE, "split_pill") ?: "split_pill"
    fun setSearchBarStyle(style: String) = prefs.edit().putString(KEY_SEARCH_BAR_STYLE, style).apply()

    fun getSearchBarTextType(): String = prefs.getString(KEY_SEARCH_BAR_TEXT_TYPE, "app_name") ?: "app_name"
    fun setSearchBarTextType(type: String) = prefs.edit().putString(KEY_SEARCH_BAR_TEXT_TYPE, type).apply()

    fun getSearchBarCustomText(): String = prefs.getString(KEY_SEARCH_BAR_CUSTOM_TEXT, "Tessera...") ?: "Tessera..."
    fun setSearchBarCustomText(text: String) = prefs.edit().putString(KEY_SEARCH_BAR_CUSTOM_TEXT, text).apply()

    fun getFontFamilyType(): String = prefs.getString(KEY_FONT_FAMILY_TYPE, "tessera") ?: "tessera"
    fun setFontFamilyType(type: String) = prefs.edit().putString(KEY_FONT_FAMILY_TYPE, type).apply()

    fun getCustomFontPath(): String = prefs.getString(KEY_CUSTOM_FONT_PATH, "") ?: ""
    fun setCustomFontPath(path: String) = prefs.edit().putString(KEY_CUSTOM_FONT_PATH, path).apply()

    fun isSystemWallpaperEnabled(): Boolean = prefs.getBoolean(KEY_SYSTEM_WALLPAPER_ENABLED, false)
    fun setSystemWallpaperEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_SYSTEM_WALLPAPER_ENABLED, enabled).apply()

    fun getCustomWallpaperPath(): String? = prefs.getString(KEY_CUSTOM_WALLPAPER_PATH, null)
    fun setCustomWallpaperPath(path: String?) = prefs.edit().putString(KEY_CUSTOM_WALLPAPER_PATH, path).apply()

    fun getSolidWallpaperColor(): String = prefs.getString(KEY_SOLID_WALLPAPER_COLOR, "#000000") ?: "#000000"
    fun setSolidWallpaperColor(hex: String) = prefs.edit().putString(KEY_SOLID_WALLPAPER_COLOR, hex).apply()

    fun getSolidWallpaperTarget(): String = prefs.getString(KEY_SOLID_WALLPAPER_TARGET, "both") ?: "both"
    fun setSolidWallpaperTarget(target: String) = prefs.edit().putString(KEY_SOLID_WALLPAPER_TARGET, target).apply()

    fun isThemedIconsEnabled(): Boolean = prefs.getBoolean(KEY_THEMED_ICONS_ENABLED, false)
    fun setThemedIconsEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_THEMED_ICONS_ENABLED, enabled).apply()

    fun isHideAppLabelsEnabled(): Boolean = prefs.getBoolean(KEY_HIDE_APP_LABELS_ENABLED, false)
    fun setHideAppLabelsEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_HIDE_APP_LABELS_ENABLED, enabled).apply()

    fun getSelectedLanguage(): String = prefs.getString(KEY_SELECTED_LANGUAGE, "PT") ?: "PT"
    fun setSelectedLanguage(lang: String) = prefs.edit().putString(KEY_SELECTED_LANGUAGE, lang).apply()

    fun getBatteryWidgetStyle(): String = prefs.getString(KEY_BATTERY_WIDGET_STYLE, "cards_3") ?: "cards_3"
    fun setBatteryWidgetStyle(style: String) = prefs.edit().putString(KEY_BATTERY_WIDGET_STYLE, style).apply()

    fun getMediaWidgetStyle(): String = prefs.getString(KEY_MEDIA_WIDGET_STYLE, "classic") ?: "classic"
    fun setMediaWidgetStyle(style: String) = prefs.edit().putString(KEY_MEDIA_WIDGET_STYLE, style).apply()

    fun getNotesWidgetFilter(): String = prefs.getString(KEY_NOTES_WIDGET_FILTER, "all") ?: "all"
    fun setNotesWidgetFilter(filter: String) = prefs.edit().putString(KEY_NOTES_WIDGET_FILTER, filter).apply()

    fun getCalendarHowFarAhead(): Int = prefs.getInt(KEY_CALENDAR_HOW_FAR_AHEAD, 7)
    fun setCalendarHowFarAhead(days: Int) = prefs.edit().putInt(KEY_CALENDAR_HOW_FAR_AHEAD, days).apply()

    fun isCalendarHideFinished(): Boolean = prefs.getBoolean(KEY_CALENDAR_HIDE_FINISHED, true)
    fun setCalendarHideFinished(hide: Boolean) = prefs.edit().putBoolean(KEY_CALENDAR_HIDE_FINISHED, hide).apply()

    fun isCalendar24hFormat(): Boolean = prefs.getBoolean(KEY_CALENDAR_IS_24H, true)
    fun setCalendar24hFormat(is24h: Boolean) = prefs.edit().putBoolean(KEY_CALENDAR_IS_24H, is24h).apply()

    fun isWeatherCelsius(): Boolean = prefs.getBoolean(KEY_WEATHER_IS_CELSIUS, true)
    fun setWeatherCelsius(isCelsius: Boolean) = prefs.edit().putBoolean(KEY_WEATHER_IS_CELSIUS, isCelsius).apply()

    fun isWeatherAutoLocation(): Boolean = prefs.getBoolean(KEY_WEATHER_IS_AUTO_LOCATION, true)
    fun setWeatherAutoLocation(auto: Boolean) = prefs.edit().putBoolean(KEY_WEATHER_IS_AUTO_LOCATION, auto).apply()

    fun getCustomWeatherCity(): String? = prefs.getString(KEY_WEATHER_CUSTOM_CITY, null)
    fun getCustomWeatherLat(): Double = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_WEATHER_CUSTOM_LAT, java.lang.Double.doubleToLongBits(0.0)))
    fun getCustomWeatherLon(): Double = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_WEATHER_CUSTOM_LON, java.lang.Double.doubleToLongBits(0.0)))
    fun setCustomWeatherLocation(city: String?, lat: Double, lon: Double) {
        prefs.edit()
            .putString(KEY_WEATHER_CUSTOM_CITY, city)
            .putLong(KEY_WEATHER_CUSTOM_LAT, java.lang.Double.doubleToLongBits(lat))
            .putLong(KEY_WEATHER_CUSTOM_LON, java.lang.Double.doubleToLongBits(lon))
            .apply()
    }

    fun getCachedWeatherJson(): String? = prefs.getString(KEY_CACHED_WEATHER_JSON, null)
    fun setCachedWeatherJson(json: String?) = prefs.edit().putString(KEY_CACHED_WEATHER_JSON, json).apply()

    fun getHomeWallpaperBlur(): Int {
        if (prefs.contains(KEY_HOME_WALLPAPER_BLUR)) {
            return prefs.getInt(KEY_HOME_WALLPAPER_BLUR, 20)
        }
        return prefs.getInt(KEY_HOME_WALLPAPER_DIMMING, 20)
    }
    fun setHomeWallpaperBlur(percent: Int) {
        prefs.edit()
            .putInt(KEY_HOME_WALLPAPER_BLUR, percent)
            .putInt(KEY_HOME_WALLPAPER_DIMMING, percent)
            .apply()
    }

    fun getHomeWallpaperDimming(): Int = getHomeWallpaperBlur()
    fun setHomeWallpaperDimming(percent: Int) = setHomeWallpaperBlur(percent)

    fun isDrawerGlassEnabled(): Boolean = prefs.getBoolean(KEY_DRAWER_GLASS_ENABLED, true)
    fun setDrawerGlassEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_DRAWER_GLASS_ENABLED, enabled).apply()

    fun getDrawerGlassOpacity(): Int = prefs.getInt(KEY_DRAWER_GLASS_OPACITY, 20)
    fun setDrawerGlassOpacity(percent: Int) = prefs.edit().putInt(KEY_DRAWER_GLASS_OPACITY, percent).apply()

    fun getSearchBarOpacity(): Int = prefs.getInt(KEY_SEARCH_BAR_OPACITY, 100)
    fun setSearchBarOpacity(percent: Int) = prefs.edit().putInt(KEY_SEARCH_BAR_OPACITY, percent).apply()

    fun getThemeMode(): String = prefs.getString(KEY_THEME_MODE, "AMOLED") ?: "AMOLED"
    fun setThemeMode(mode: String) = prefs.edit().putString(KEY_THEME_MODE, mode).apply()

    // Tela Lateral (-1): Widgets, Feed Social ou Desativado
    fun getLeftScreenMode(): String = prefs.getString(KEY_LEFT_SCREEN_MODE, "widgets") ?: "widgets"
    fun setLeftScreenMode(mode: String) = prefs.edit().putString(KEY_LEFT_SCREEN_MODE, mode).apply()

    // Feed Social
    fun isFeedEnabled(): Boolean = prefs.getBoolean(KEY_FEED_ENABLED, true)
    fun setFeedEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_FEED_ENABLED, enabled).apply()

    fun getCustomRssSources(): List<CustomRssSource> {
        val json = prefs.getString(KEY_CUSTOM_RSS_SOURCES, null) ?: return emptyList()
        return try {
            val array = JSONArray(json)
            val list = mutableListOf<CustomRssSource>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    CustomRssSource(
                        id = obj.optString("id", java.util.UUID.randomUUID().toString()),
                        name = obj.optString("name", "RSS"),
                        url = obj.optString("url", ""),
                        isEnabled = obj.optBoolean("isEnabled", true)
                    )
                )
            }
            list.filter { it.url.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveCustomRssSources(sources: List<CustomRssSource>) {
        val array = JSONArray()
        for (source in sources) {
            val obj = JSONObject().apply {
                put("id", source.id)
                put("name", source.name)
                put("url", source.url)
                put("isEnabled", source.isEnabled)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_CUSTOM_RSS_SOURCES, array.toString()).apply()
    }

    fun addCustomRssSource(source: CustomRssSource) {
        val current = getCustomRssSources().toMutableList()
        current.removeAll { it.url.trim().equals(source.url.trim(), ignoreCase = true) }
        current.add(source)
        saveCustomRssSources(current)
    }

    fun removeCustomRssSource(id: String) {
        val current = getCustomRssSources().toMutableList()
        current.removeAll { it.id == id }
        saveCustomRssSources(current)
    }

    fun toggleCustomRssSource(id: String) {
        val current = getCustomRssSources().map {
            if (it.id == id) it.copy(isEnabled = !it.isEnabled) else it
        }
        saveCustomRssSources(current)
    }

    fun getFeedSubreddits(): List<String> {
        val defaultSubs = if (java.util.Locale.getDefault().language == "pt") "tecnologia,brasil,gamesEcultura" else "technology,androiddev,worldnews"
        val raw = prefs.getString(KEY_FEED_SUBREDDITS, defaultSubs) ?: defaultSubs
        return raw.split(",").map { it.trim() }.filter { it.isNotBlank() }
    }
    fun setFeedSubreddits(subs: List<String>) =
        prefs.edit().putString(KEY_FEED_SUBREDDITS, subs.joinToString(",")).apply()

    fun getFeedBlueskyHandles(): List<String> {
        val defaultHandles = if (java.util.Locale.getDefault().language == "pt") "g1.globo.com,tecmundo.com.br,canaltech.com.br" else "theverge.com,techcrunch.com,bsky.app"
        val raw = prefs.getString(KEY_FEED_BLUESKY_HANDLES, defaultHandles) ?: defaultHandles
        return raw.split(",").map { it.trim() }.filter { it.isNotBlank() }
    }
    fun setFeedBlueskyHandles(handles: List<String>) =
        prefs.edit().putString(KEY_FEED_BLUESKY_HANDLES, handles.joinToString(",")).apply()

    fun getFeedEnabledSources(): Set<String> {
        val raw = prefs.getString(KEY_FEED_SOURCES_ENABLED, "NEWS") ?: "NEWS"
        return raw.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
    }
    fun setFeedEnabledSources(sources: Set<String>) =
        prefs.edit().putString(KEY_FEED_SOURCES_ENABLED, sources.joinToString(",")).apply()

    fun getFeedCachedJson(): String? = prefs.getString(KEY_FEED_CACHED_JSON, null)
    fun setFeedCachedJson(json: String?) = prefs.edit().putString(KEY_FEED_CACHED_JSON, json).apply()

    fun isFeedAiSummariesEnabled(): Boolean = prefs.getBoolean(KEY_FEED_AI_SUMMARIES, false)
    fun setFeedAiSummariesEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_FEED_AI_SUMMARIES, enabled).apply()

    // Smart Dock (Previsão Contextual)
    fun isSmartDockEnabled(): Boolean = prefs.getBoolean(KEY_SMART_DOCK_ENABLED, true)
    fun setSmartDockEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_SMART_DOCK_ENABLED, enabled).apply()

    fun getSmartDockAppCount(): Int = prefs.getInt(KEY_SMART_DOCK_APP_COUNT, 4)
    fun setSmartDockAppCount(count: Int) = prefs.edit().putInt(KEY_SMART_DOCK_APP_COUNT, count.coerceIn(3, 5)).apply()

    fun getAppLaunchHistoryJson(): String? = prefs.getString(KEY_APP_LAUNCH_HISTORY_JSON, null)
    fun setAppLaunchHistoryJson(json: String?) = prefs.edit().putString(KEY_APP_LAUNCH_HISTORY_JSON, json).apply()

    // Smart Glance (Now & Next)
    fun isSmartGlanceEnabled(): Boolean = prefs.getBoolean(KEY_SMART_GLANCE_ENABLED, true)
    fun setSmartGlanceEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_SMART_GLANCE_ENABLED, enabled).apply()

    // Categorias de Apps na Gaveta
    fun isAppCategoriesEnabled(): Boolean = prefs.getBoolean(KEY_APP_CATEGORIES_ENABLED, true)
    fun setAppCategoriesEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_APP_CATEGORIES_ENABLED, enabled).apply()

    // Prompt Bar na Lupa (AI Engine: Groq / Gemini)
    fun isAiSearchEnabled(): Boolean = prefs.getBoolean(KEY_AI_SEARCH_ENABLED, true)
    fun setAiSearchEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_AI_SEARCH_ENABLED, enabled).apply()

    fun getAiProvider(): String = prefs.getString("ai_provider", "GROQ") ?: "GROQ"
    fun setAiProvider(provider: String) = prefs.edit().putString("ai_provider", provider).apply()

    fun getGroqApiKey(): String = secureVault.getEncryptedString("groq_api_key") ?: ""
    fun setGroqApiKey(key: String) {
        val clean = key.trim().removeSurrounding("\"").removeSurrounding("'")
        secureVault.putEncryptedString("groq_api_key", clean)
        prefs.edit().remove("groq_api_key").apply()
    }

    fun getGeminiApiKey(): String = secureVault.getEncryptedString(KEY_GEMINI_API_KEY) ?: ""
    fun setGeminiApiKey(key: String) {
        val clean = key.trim().removeSurrounding("\"").removeSurrounding("'")
        secureVault.putEncryptedString(KEY_GEMINI_API_KEY, clean)
        prefs.edit().remove(KEY_GEMINI_API_KEY).apply()
    }

    private fun migrateLegacySecretsIfNeeded() {
        val editor = prefs.edit()
        var dirty = false

        val legacyPin = prefs.getString(KEY_HIDDEN_APPS_PIN, null)
        if (!legacyPin.isNullOrBlank()) {
            if (!secureVault.hasPinConfigured()) {
                secureVault.setPin(legacyPin)
            }
            editor.remove(KEY_HIDDEN_APPS_PIN)
            dirty = true
        }

        val legacyGroq = prefs.getString("groq_api_key", null)
        if (!legacyGroq.isNullOrBlank()) {
            if (secureVault.getEncryptedString("groq_api_key").isNullOrBlank()) {
                secureVault.putEncryptedString("groq_api_key", legacyGroq)
            }
            editor.remove("groq_api_key")
            dirty = true
        }

        val legacyGemini = prefs.getString(KEY_GEMINI_API_KEY, null)
        if (!legacyGemini.isNullOrBlank()) {
            if (secureVault.getEncryptedString(KEY_GEMINI_API_KEY).isNullOrBlank()) {
                secureVault.putEncryptedString(KEY_GEMINI_API_KEY, legacyGemini)
            }
            editor.remove(KEY_GEMINI_API_KEY)
            dirty = true
        }

        if (prefs.contains(KEY_PRO_ACTIVE) || prefs.contains(KEY_PRO_LICENSE_TOKEN)) {
            val legacyToken = prefs.getString(KEY_PRO_LICENSE_TOKEN, null)
            if (!legacyToken.isNullOrBlank() && secureVault.getEncryptedString(KEY_PRO_LICENSE_TOKEN).isNullOrBlank()) {
                secureVault.putBoolean(KEY_PRO_ACTIVE, prefs.getBoolean(KEY_PRO_ACTIVE, false))
                secureVault.putEncryptedString(KEY_PRO_PLAN_ID, prefs.getString(KEY_PRO_PLAN_ID, null))
                secureVault.putEncryptedString(KEY_PRO_EMAIL, prefs.getString(KEY_PRO_EMAIL, null))
                secureVault.putEncryptedString(KEY_PRO_LICENSE_TOKEN, legacyToken)
                secureVault.putLong(KEY_PRO_ACTIVATED_AT, prefs.getLong(KEY_PRO_ACTIVATED_AT, 0L))
                secureVault.putLong(KEY_PRO_EXPIRES_AT, prefs.getLong(KEY_PRO_EXPIRES_AT, 0L))
            }
            editor.remove(KEY_PRO_ACTIVE)
                .remove(KEY_PRO_PLAN_ID)
                .remove(KEY_PRO_EMAIL)
                .remove(KEY_PRO_LICENSE_TOKEN)
                .remove(KEY_PRO_ACTIVATED_AT)
                .remove(KEY_PRO_EXPIRES_AT)
            dirty = true
        }

        if (dirty) {
            editor.apply()
        }
    }

    private fun shouldExcludeFromBackup(key: String): Boolean {
        return key in BACKUP_EXCLUDED_KEYS ||
            key.startsWith("linked_widget_") ||
            key.startsWith("license_") ||
            key.startsWith("vault_")
    }

    // Backup & Restauração
    fun exportBackupJson(): String {
        val root = org.json.JSONObject()
        root.put("version", 1)
        root.put("app", "Tessera Launcher")
        root.put("timestamp", System.currentTimeMillis())

        val preferencesObj = org.json.JSONObject()
        val allEntries = prefs.all
        for ((key, value) in allEntries) {
            if (shouldExcludeFromBackup(key)) continue
            when (value) {
                is Boolean -> preferencesObj.put(key, value)
                is Int -> preferencesObj.put(key, value)
                is Long -> preferencesObj.put(key, value)
                is Float -> preferencesObj.put(key, value.toDouble())
                is String -> preferencesObj.put(key, value)
                is Set<*> -> {
                    val arr = org.json.JSONArray()
                    for (item in value) {
                        arr.put(item.toString())
                    }
                    preferencesObj.put(key, arr)
                }
            }
        }
        root.put("preferences", preferencesObj)
        return root.toString(2)
    }

    fun importBackupJson(jsonStr: String): Boolean {
        return try {
            val root = org.json.JSONObject(jsonStr)
            val preferencesObj = root.optJSONObject("preferences") ?: return false

            val editor = prefs.edit()
            val keys = preferencesObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (shouldExcludeFromBackup(key)) continue
                val value = preferencesObj.get(key)
                when (value) {
                    is Boolean -> editor.putBoolean(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Double -> editor.putFloat(key, value.toFloat())
                    is String -> editor.putString(key, value)
                    is org.json.JSONArray -> {
                        val set = mutableSetOf<String>()
                        for (i in 0 until value.length()) {
                            set.add(value.getString(i))
                        }
                        editor.putStringSet(key, set)
                    }
                }
            }
            editor.apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun getHomeClockStyle(): String {
        return prefs.getString(KEY_HOME_CLOCK_STYLE, "CUPERTINO_MINIMAL") ?: "CUPERTINO_MINIMAL"
    }

    fun setHomeClockStyle(style: String) {
        prefs.edit().putString(KEY_HOME_CLOCK_STYLE, style).apply()
    }

    fun getAccentColor(): String {
        return prefs.getString(KEY_ACCENT_COLOR, "MONOCHROME") ?: "MONOCHROME"
    }

    fun setAccentColor(accentColor: String) {
        prefs.edit().putString(KEY_ACCENT_COLOR, accentColor).apply()
    }

    fun isBiometricUnlockEnabled(): Boolean {
        return prefs.getBoolean(KEY_BIOMETRIC_UNLOCK_ENABLED, true)
    }

    fun setBiometricUnlockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_UNLOCK_ENABLED, enabled).apply()
    }

    fun isOnboardingCompleted(): Boolean = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
    }

    fun isFirstGestureHintDismissed(): Boolean =
        prefs.getBoolean(KEY_FIRST_GESTURE_HINT_DISMISSED, false)

    fun setFirstGestureHintDismissed(dismissed: Boolean) {
        prefs.edit().putBoolean(KEY_FIRST_GESTURE_HINT_DISMISSED, dismissed).apply()
    }

    fun hasAnySavedPreferences(): Boolean = prefs.all.isNotEmpty()

    fun resetAppearanceForSafeMode() {
        val editor = prefs.edit()
            .putString(KEY_FONT_FAMILY_TYPE, "tessera")
            .putString(KEY_CUSTOM_FONT_PATH, "")
            .putBoolean(KEY_SYSTEM_WALLPAPER_ENABLED, false)
            .remove(KEY_CUSTOM_WALLPAPER_PATH)
            .remove("selected_icon_pack")
            .remove(KEY_HOSTED_WIDGET_IDS)
            .remove(KEY_HOSTED_WIDGET_HEIGHTS)
            .putBoolean(KEY_LIQUID_GLASS_MODE, false)
            .putBoolean(KEY_DRAWER_GLASS_ENABLED, false)
            .putInt(KEY_HOME_WALLPAPER_BLUR, 0)
            .putInt(KEY_HOME_WALLPAPER_DIMMING, 0)
            .putString(KEY_THEME_MODE, "AMOLED")
            .putBoolean(KEY_AMOLED_MODE, true)

        for (key in prefs.all.keys) {
            if (key.startsWith("linked_widget_")) {
                editor.remove(key)
            }
        }
        editor.apply()
    }

    // Fase 3: Smart Stacks e Tempo de Tela
    fun isSmartStackRotateEnabled(): Boolean {
        return prefs.getBoolean(KEY_SMART_STACK_ROTATE_ENABLED, true)
    }

    fun setSmartStackRotateEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SMART_STACK_ROTATE_ENABLED, enabled).apply()
    }

    fun isScreenTimeWidgetEnabled(): Boolean {
        return prefs.getBoolean(KEY_SCREEN_TIME_WIDGET_ENABLED, true)
    }

    fun setScreenTimeWidgetEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SCREEN_TIME_WIDGET_ENABLED, enabled).apply()
    }

    fun getGreetingUserName(): String {
        return prefs.getString(KEY_GREETING_USER_NAME, "") ?: ""
    }

    fun setGreetingUserName(name: String) {
        prefs.edit().putString(KEY_GREETING_USER_NAME, name.trim()).apply()
    }

    // Modo Foco Zen / Desintoxicação Digital
    fun isZenModeActive(): Boolean {
        val active = prefs.getBoolean(KEY_ZEN_MODE_ACTIVE, false)
        if (!active) return false
        val endTime = prefs.getLong(KEY_ZEN_MODE_END_TIME, 0L)
        if (endTime > 0 && System.currentTimeMillis() > endTime) {
            setZenMode(false)
            return false
        }
        return true
    }

    fun getZenModeEndTime(): Long = prefs.getLong(KEY_ZEN_MODE_END_TIME, 0L)

    fun setZenMode(active: Boolean, durationMinutes: Int = 30) {
        val endTime = if (active) System.currentTimeMillis() + (durationMinutes * 60 * 1000L) else 0L
        prefs.edit()
            .putBoolean(KEY_ZEN_MODE_ACTIVE, active)
            .putLong(KEY_ZEN_MODE_END_TIME, endTime)
            .apply()
    }

    fun getZenModeAllowedApps(): Set<String> {
        val defaultApps = setOf(
            "com.google.android.dialer",
            "com.android.dialer",
            "com.google.android.calendar",
            "com.google.android.apps.messaging",
            "com.whatsapp"
        )
        return prefs.getStringSet(KEY_ZEN_MODE_ALLOWED_APPS, defaultApps) ?: defaultApps
    }

    fun setZenModeAllowedApps(apps: Set<String>) {
        prefs.edit().putStringSet(KEY_ZEN_MODE_ALLOWED_APPS, apps).apply()
    }

    // Pop-up Widgets vinculados a Apps da Lista
    fun getAppLinkedWidget(packageName: String): Int? {
        val id = prefs.getInt("linked_widget_$packageName", -1)
        return if (id != -1) id else null
    }

    fun setAppLinkedWidget(packageName: String, widgetId: Int) {
        prefs.edit().putInt("linked_widget_$packageName", widgetId).apply()
    }

    fun removeAppLinkedWidget(packageName: String) {
        prefs.edit().remove("linked_widget_$packageName").apply()
    }

    fun getAllLinkedWidgets(installedPackages: List<String>): Map<String, Int> {
        val installedSet = installedPackages.toHashSet()
        val result = mutableMapOf<String, Int>()
        val prefix = "linked_widget_"
        for ((key, value) in prefs.all) {
            if (key.startsWith(prefix) && value is Int && value != -1) {
                val pkg = key.substring(prefix.length)
                if (installedSet.isEmpty() || pkg in installedSet) {
                    result[pkg] = value
                }
            }
        }
        return result
    }

    // Planos & Licença Online (Mercado Pago + Cloudflare Workers — Cofre Cifrado)
    fun getLicenseInfo(): LicenseInfo {
        val raw = LicenseInfo(
            isProActive = secureVault.getBoolean(KEY_PRO_ACTIVE, false),
            activePlanId = secureVault.getEncryptedString(KEY_PRO_PLAN_ID),
            licensedEmail = secureVault.getEncryptedString(KEY_PRO_EMAIL),
            licenseToken = secureVault.getEncryptedString(KEY_PRO_LICENSE_TOKEN),
            activatedAt = secureVault.getLong(KEY_PRO_ACTIVATED_AT, 0L),
            expiresAt = secureVault.getLong(KEY_PRO_EXPIRES_AT, 0L)
        )
        return if (raw.isCurrentlyValid() && !raw.licenseToken.isNullOrBlank()) {
            raw
        } else {
            raw.copy(isProActive = false)
        }
    }

    fun saveLicenseInfo(info: LicenseInfo) {
        secureVault.putBoolean(KEY_PRO_ACTIVE, info.isProActive)
        secureVault.putEncryptedString(KEY_PRO_PLAN_ID, info.activePlanId)
        secureVault.putEncryptedString(KEY_PRO_EMAIL, info.licensedEmail)
        secureVault.putEncryptedString(KEY_PRO_LICENSE_TOKEN, info.licenseToken)
        secureVault.putLong(KEY_PRO_ACTIVATED_AT, info.activatedAt)
        secureVault.putLong(KEY_PRO_EXPIRES_AT, info.expiresAt)
    }

    fun clearLicenseInfo() {
        secureVault.removeKeys(
            KEY_PRO_ACTIVE,
            KEY_PRO_PLAN_ID,
            KEY_PRO_EMAIL,
            KEY_PRO_LICENSE_TOKEN,
            KEY_PRO_ACTIVATED_AT,
            KEY_PRO_EXPIRES_AT
        )
    }

    fun getGoogleAccountSub(): String? = secureVault.getEncryptedString(KEY_GOOGLE_SUB)
    fun getGoogleAccountEmail(): String? = secureVault.getEncryptedString(KEY_GOOGLE_EMAIL)
    fun getGoogleAccountName(): String? = secureVault.getEncryptedString(KEY_GOOGLE_NAME)

    fun saveGoogleAccount(sub: String, email: String, name: String?) {
        secureVault.putEncryptedString(KEY_GOOGLE_SUB, sub)
        secureVault.putEncryptedString(KEY_GOOGLE_EMAIL, email.trim().lowercase())
        secureVault.putEncryptedString(KEY_GOOGLE_NAME, name?.trim()?.takeIf { it.isNotBlank() })
    }

    fun clearGoogleAccount() {
        secureVault.removeKeys(KEY_GOOGLE_SUB, KEY_GOOGLE_EMAIL, KEY_GOOGLE_NAME)
    }

    // Backup Automático no Google Drive
    fun isAutoDriveBackupEnabled(): Boolean {
        return prefs.getBoolean(KEY_AUTO_DRIVE_BACKUP_ENABLED, false)
    }

    fun setAutoDriveBackupEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_DRIVE_BACKUP_ENABLED, enabled).apply()
    }

    fun getLastDriveBackupAt(): Long {
        return prefs.getLong(KEY_LAST_DRIVE_BACKUP_AT, 0L)
    }

    fun setLastDriveBackupAt(timestampMs: Long) {
        prefs.edit().putLong(KEY_LAST_DRIVE_BACKUP_AT, timestampMs).apply()
    }

    fun getLastDriveBackupError(): String? {
        return prefs.getString(KEY_LAST_DRIVE_BACKUP_ERROR, null)?.takeIf { it.isNotBlank() }
    }

    fun setLastDriveBackupError(error: String?) {
        prefs.edit().apply {
            if (error.isNullOrBlank()) remove(KEY_LAST_DRIVE_BACKUP_ERROR)
            else putString(KEY_LAST_DRIVE_BACKUP_ERROR, error)
        }.apply()
    }

    fun getDriveBackupAccountEmail(): String? {
        return prefs.getString(KEY_DRIVE_BACKUP_ACCOUNT_EMAIL, null)?.takeIf { it.isNotBlank() }
    }

    fun setDriveBackupAccountEmail(email: String?) {
        val clean = email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
        prefs.edit().apply {
            if (clean == null) remove(KEY_DRIVE_BACKUP_ACCOUNT_EMAIL)
            else putString(KEY_DRIVE_BACKUP_ACCOUNT_EMAIL, clean)
        }.apply()
    }

    fun isBackupablePreferenceKey(key: String?): Boolean {
        return !key.isNullOrBlank() && !shouldExcludeFromBackup(key)
    }

    fun registerBackupChangeListener(
        listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener
    ) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterBackupChangeListener(
        listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener
    ) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    // Assistente de Voz Tessera (Exclusivo Master)
    fun isVoiceAssistantEnabled(): Boolean {
        return prefs.getBoolean(KEY_VOICE_ASSISTANT_ENABLED, true)
    }

    fun setVoiceAssistantEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VOICE_ASSISTANT_ENABLED, enabled).apply()
    }

    fun isVoiceWakeWordEnabled(): Boolean {
        return prefs.getBoolean(KEY_VOICE_WAKE_WORD_ENABLED, false)
    }

    fun setVoiceWakeWordEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VOICE_WAKE_WORD_ENABLED, enabled).apply()
    }

    fun isVoiceTtsEnabled(): Boolean {
        return prefs.getBoolean(KEY_VOICE_TTS_ENABLED, true)
    }

    fun setVoiceTtsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VOICE_TTS_ENABLED, enabled).apply()
    }

    fun isVoiceOfflineOnly(): Boolean {
        return prefs.getBoolean(KEY_VOICE_OFFLINE_ONLY, false)
    }

    fun setVoiceOfflineOnly(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VOICE_OFFLINE_ONLY, enabled).apply()
    }
}

