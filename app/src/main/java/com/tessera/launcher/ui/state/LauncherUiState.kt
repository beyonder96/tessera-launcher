package com.tessera.launcher.ui.state

import android.graphics.drawable.Drawable
import com.tessera.launcher.data.helper.CalendarEventInfo
import com.tessera.launcher.data.helper.ContactInfo
import com.tessera.launcher.data.helper.RamInfo
import com.tessera.launcher.data.helper.WeatherInfo
import com.tessera.launcher.data.model.AppInfo
import com.tessera.launcher.data.preference.WidgetType
import com.tessera.launcher.data.service.MediaPlaybackInfo
import com.tessera.launcher.ui.components.NoteTask
import com.tessera.launcher.data.model.AppCategory
import com.tessera.launcher.data.model.CheckoutSession
import com.tessera.launcher.data.model.CustomRssSource
import com.tessera.launcher.data.model.DEFAULT_PRO_PLANS
import com.tessera.launcher.data.model.FeedPost
import com.tessera.launcher.data.model.FeedSource
import com.tessera.launcher.data.model.LicenseInfo
import com.tessera.launcher.data.model.PlanOption
import com.tessera.launcher.data.license.LicenseStatus
import com.tessera.launcher.data.license.LicenseTier
import com.tessera.launcher.data.helper.SmartGlanceBriefing
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.tessera.launcher.data.helper.AppUpdateInfo
import com.tessera.launcher.data.helper.OmniResult
import com.tessera.launcher.data.helper.ScreenTimeInfo
import com.tessera.launcher.data.model.AppNotificationItem
import com.tessera.launcher.ui.theme.getAccentColor

@Immutable
sealed interface AppsListState {
    data object Loading : AppsListState
    data class Success(val apps: List<AppInfo>) : AppsListState
    data class Empty(val query: String) : AppsListState
    data class Error(val message: String) : AppsListState
}

@Immutable
sealed interface FeedState {
    data object Loading : FeedState
    data class Success(val posts: List<FeedPost>) : FeedState
    data object Empty : FeedState
    data class Error(val message: String) : FeedState
}

enum class AppUpdateStage {
    IDLE,
    DOWNLOADING,
    VERIFYING,
    PERMISSION_REQUIRED,
    READY_TO_INSTALL,
    ERROR
}

@Immutable
data class AppUpdateProgressState(
    val stage: AppUpdateStage = AppUpdateStage.IDLE,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = -1L,
    val downloadedApkPath: String? = null,
    val errorMessage: String? = null
) {
    val progressFraction: Float?
        get() = if (totalBytes > 0L) (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
}

enum class WidgetConfigType {
    CALENDAR,
    BATTERY,
    MEDIA,
    NOTES,
    WEATHER,
    QUICK_ACTIONS,
    VERSE_FOCUS
}

enum class VoiceAssistantPhase {
    IDLE,
    NEEDS_PERMISSION,
    LISTENING,
    THINKING,
    COUNTDOWN,
    ACTION_DONE,
    CONTACT_PICKER,
    AI_REPLY,
    ERROR
}

@Immutable
data class VoiceAssistantState(
    val isOpen: Boolean = false,
    val phase: VoiceAssistantPhase = VoiceAssistantPhase.IDLE,
    val transcript: String = "",
    val rmsLevel: Float = 0f,
    val statusTitle: String = "",
    val statusSubtitle: String = "",
    val actionLabel: String? = null,
    val actionIconKey: String? = null,
    val countdownTotalMs: Int = 2000,
    val countdownRemainingMs: Int = 2000,
    val pendingActionToken: Long = 0L,
    val contactCandidates: List<ContactInfo> = emptyList(),
    val pendingContactMode: String? = null,
    val pendingContactMessage: String? = null,
    val aiReplyText: String? = null,
    val aiProviderLabel: String? = null,
    val isSpeaking: Boolean = false,
    val errorMessage: String? = null
)

enum class SettingsSubScreen {
    MAIN,
    LICENSE,
    SEARCH,
    WIDGETS_CENTER,
    EXTRAS,
    FOLDERS,
    COMMANDS,
    GESTURES,
    IN_APP_SEARCH,
    HIDDEN_APPS,
    CUSTOMIZATION,
    PERMISSIONS,
    FEED,
    DEVELOPER,
    TRANSPARENCY
}

@Immutable
data class AppFolder(
    val id: Long,
    val name: String,
    val packageNames: List<String> = emptyList()
)

@Immutable
data class CommandItem(
    val id: String,
    val title: String,
    val prefix: String,
    val iconType: String
)

data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val shortLabel: String,
    val longLabel: String? = null,
    val icon: Drawable? = null
)

val DEFAULT_COMMANDS_LIST = listOf(
    CommandItem("ai", "IA Assistente", "@ai", "ai"),
    CommandItem("groq", "Groq IA", "@groq", "groq"),
    CommandItem("gasto", "Registrar Gasto", "@gasto", "finance"),
    CommandItem("mercado", "Lista de Mercado", "@mercado", "market"),
    CommandItem("ponto", "Ponto CLT", "@ponto", "timeclock"),
    CommandItem("agua", "Registrar Água", "@agua", "health"),
    CommandItem("calc", "Calculadora", "@calc", "calculator"),
    CommandItem("tasks", "Tarefas", "@t", "tasks"),
    CommandItem("notes", "Notas", "@n", "notes"),
    CommandItem("quick_actions", "Ações rápidas", "@s", "quick_actions"),
    CommandItem("send_message", "Enviar mensagem", "@msg", "send_message"),
    CommandItem("keep", "Google Keep", "@kp", "keep"),
    CommandItem("whatsapp", "Mensagens do WhatsApp", "@wa", "whatsapp"),
    CommandItem("telegram", "Mensagens do Telegram", "@tg", "telegram"),
    CommandItem("notifications", "Notificações", "@ntf", "notifications"),
    CommandItem("contacts", "Contatos", "@con", "contacts"),
    CommandItem("activity", "Sua atividade", "@fd", "activity"),
    CommandItem("obsidian", "Obsidian", "@ob", "obsidian")
)

@Immutable
data class LauncherUiState(
    val appsState: AppsListState = AppsListState.Loading,
    val searchQuery: String = "",
    val filteredApps: List<AppInfo> = emptyList(),
    val letterIndexMap: Map<Char, Int> = emptyMap(),
    val availableLetters: List<Char> = emptyList(),
    val isDrawerOpen: Boolean = false,
    val isWidgetExpanded: Boolean = false,
    val isSearchExpanded: Boolean = false,
    val batteryPercentage: Int = 100,
    val isCharging: Boolean = false,
    val ramInfo: RamInfo = RamInfo(),
    val formattedTime: String = "--:--",
    val formattedDate: String = "---",
    val mediaPlayback: MediaPlaybackInfo = MediaPlaybackInfo(),
    val hasNotificationAccess: Boolean = false,
    val hasCalendarPermission: Boolean = false,
    val nextCalendarEvent: CalendarEventInfo? = null,
    val upcomingCalendarEvents: List<CalendarEventInfo> = emptyList(),
    val enabledWidgets: List<WidgetType> = listOf(WidgetType.NOW_AND_NEXT, WidgetType.CALENDAR, WidgetType.BATTERY, WidgetType.MEDIA),
    val defaultMusicApp: String? = null,
    val defaultCalendarApp: String? = null,
    val photoWidgetUri: String? = null,
    val isPhotoWidgetEnabled: Boolean = false,
    val isPhotoStandByOpen: Boolean = false,
    val isPhotoStandByOnChargeEnabled: Boolean = false,
    val standByViewMode: String = "CLOCK_TALL",
    val standByClockStyle: String = "FLIP",
    val standByColorPreset: String = "WHITE",
    val isStandByNotificationPrivacyEnabled: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val isAmoledMode: Boolean = true,
    val isLiquidGlassEnabled: Boolean = true,
    val currentSettingsScreen: SettingsSubScreen = SettingsSubScreen.MAIN,
    val isAutoOpenKeyboard: Boolean = true,
    val isAutoLaunchEnabled: Boolean = true,
    val isCollapseDockEnabled: Boolean = true,
    val isExactSearchEnabled: Boolean = false,
    val isAppShortcutsEnabled: Boolean = true,
    val isWebSearchEnabled: Boolean = true,
    val isSettingsSearchEnabled: Boolean = true,
    val isContactsSearchEnabled: Boolean = false,
    val isCalculatorCardEnabled: Boolean = true,
    val isDinoWidgetEnabled: Boolean = false,
    val isNotesWidgetEnabled: Boolean = false,
    val isSwitchOnMusicPlayEnabled: Boolean = true,
    val defaultWidgetCardIndex: Int = 0,
    val isTorchOn: Boolean = false,
    val ringerMode: Int = 2,
    val isWifiActive: Boolean = true,
    val isBluetoothActive: Boolean = false,
    val greetingUserName: String = "",
    val notesTasks: List<NoteTask> = emptyList(),
    val hasContactsPermission: Boolean = false,
    val matchingContacts: List<ContactInfo> = emptyList(),
    val calculatorResult: String? = null,
    val iconShape: String = "DEFAULT",
    val selectedIconPack: String? = null,
    val isShowStatusBarEnabled: Boolean = true,
    val commandActivationSymbol: String = "@",
    val commandsList: List<CommandItem> = DEFAULT_COMMANDS_LIST,
    val appFolders: List<AppFolder> = emptyList(),

    // Gestos
    val isDoubleTapEnabled: Boolean = true,
    val doubleTapAction: String = "lock_screen",
    val isHoldEnabled: Boolean = false,
    val holdAction: String = "launcher_settings",
    val isSwipeDownEnabled: Boolean = true,
    val swipeDownAction: String = "open_keyboard",
    val isSwipeUpEnabled: Boolean = true,
    val swipeUpAction: String = "open_keyboard",
    val isSwipeLeftEnabled: Boolean = false,
    val swipeLeftAction: String = "launcher_settings",
    val isSwipeRightEnabled: Boolean = false,
    val swipeRightAction: String = "system_settings",

    // Gestos com Dois Dedos
    val isSwipeDownTwoFingersEnabled: Boolean = true,
    val swipeDownTwoFingersAction: String = "standby_mode",
    val isSwipeUpTwoFingersEnabled: Boolean = true,
    val swipeUpTwoFingersAction: String = "toggle_torch",
    val isPinchInEnabled: Boolean = true,
    val pinchInAction: String = "launcher_settings",
    val isPinchOutEnabled: Boolean = true,
    val pinchOutAction: String = "open_keyboard",
    val isDoubleFingerTapEnabled: Boolean = true,
    val doubleFingerTapAction: String = "open_widgets",

    // Efeito de Expansão Estilo Gemini na Barra (Master-only em runtime)
    val isGeminiGlowEnabled: Boolean = true,

    // Busca em Apps
    val inAppSearchPackages: Set<String> = emptySet(),

    // Apps Ocultos & PIN
    val allInstalledApps: List<AppInfo> = emptyList(),
    val hiddenAppsPin: String = "",
    val hiddenAppsPackages: Set<String> = emptySet(),
    val isPinUnlocked: Boolean = false,

    // Ícones Customizados
    val customAppIcons: Map<String, String> = emptyMap(),

    // Customização Avançada
    val isDrawerRightAligned: Boolean = false,
    val searchBarStyle: String = "split_pill",
    val searchBarTextType: String = "app_name",
    val searchBarCustomText: String = "Tessera...",
    val fontFamilyType: String = "tessera",
    val customFontPath: String = "",
    val isSystemWallpaperEnabled: Boolean = false,
    val customWallpaperPath: String? = null,
    val solidWallpaperColor: String = "#000000",
    val solidWallpaperTarget: String = "both",
    val isThemedIconsEnabled: Boolean = false,
    val isHideAppLabelsEnabled: Boolean = false,

    // Idioma
    val selectedLanguage: String = "PT",
    val isLanguageModalOpen: Boolean = false,

    // Permissões
    val isDefaultLauncher: Boolean = false,
    val hasMusicPermission: Boolean = false,
    val hasMediaImagesPermission: Boolean = false,
    val hasUsageAccessPermission: Boolean = false,

    // Clima & Localização
    val weatherInfo: WeatherInfo? = null,
    val hasLocationPermission: Boolean = false,
    val isWeatherCelsius: Boolean = true,
    val isWeatherLoading: Boolean = false,
    val weatherError: String? = null,
    val isWeatherAutoLocation: Boolean = true,
    val customWeatherCity: String? = null,
    val weatherCitySearchResults: List<com.tessera.launcher.data.helper.CitySearchResult> = emptyList(),
    val isSearchingCities: Boolean = false,

    // Customização Visual Avançada
    val homeWallpaperBlur: Int = 20,
    val homeWallpaperDimming: Int = 20,
    val isDrawerGlassEnabled: Boolean = true,
    val drawerGlassOpacity: Int = 20,
    val searchBarOpacity: Int = 100,
    val themeMode: String = "AMOLED",

    // Configurações & Estilos dos Widgets
    val batteryWidgetStyle: String = "cards_3",
    val mediaWidgetStyle: String = "classic",
    val notesWidgetFilter: String = "all",
    val calendarHowFarAhead: Int = 7,
    val calendarHideFinished: Boolean = true,
    val calendarIs24hFormat: Boolean = true,

    // Modal de Configuração por Toque Longo
    val activeWidgetConfigModal: WidgetConfigType? = null,

    // Tela Lateral (-1): Widgets, Feed Social ou Desativado
    val leftScreenMode: String = "widgets", // "disabled", "widgets", "feed", "both"
    val lateralPanelTab: Int = 0, // 0 = Central de Widgets, 1 = Feed Social
    val isFeedEnabled: Boolean = true,
    val isFeedOpen: Boolean = false,
    val feedState: FeedState = FeedState.Loading,
    val feedSubreddits: List<String> = emptyList(),
    val feedBlueskyHandles: List<String> = emptyList(),
    val feedEnabledSources: Set<FeedSource> = setOf(FeedSource.NEWS),
    val customRssSources: List<CustomRssSource> = emptyList(),
    val hostedWidgetIds: List<Int> = emptyList(),
    val hostedWidgetHeights: Map<Int, Int> = emptyMap(),
    val isZenModeActive: Boolean = false,
    val zenModeEndTime: Long = 0L,
    val zenModeAllowedApps: Set<String> = emptySet(),
    val linkedAppWidgets: Map<String, Int> = emptyMap(),
    val isFeedAiSummariesEnabled: Boolean = false,
    val homeResetTick: Long = 0L,

    // Smart Dock (Previsão Contextual)
    val isSmartDockEnabled: Boolean = true,
    val smartDockAppCount: Int = 4,
    val predictedApps: List<AppInfo> = emptyList(),

    // Smart Glance (Now & Next)
    val isSmartGlanceEnabled: Boolean = true,
    val smartGlanceBriefing: SmartGlanceBriefing? = null,

    // Categorias de Apps na Gaveta
    val isAppCategoriesEnabled: Boolean = true,
    val selectedAppCategory: AppCategory = AppCategory.ALL,

    // Prompt Bar na Lupa (AI Engine: Groq / Gemini — Master-only)
    val isAiSearchEnabled: Boolean = true,
    val aiProvider: String = "GROQ",
    val groqApiKey: String = "",
    val geminiApiKey: String = "",
    val aiSearchResponse: String? = null,
    val isAiSearchLoading: Boolean = false,
    val aiSearchError: String? = null,

    // Fase 1: Relógio da Home, Accent Color e Biometria
    val homeClockStyle: String = "CUPERTINO_MINIMAL",
    val accentColorName: String = "MONOCHROME",
    val isBiometricUnlockEnabled: Boolean = true,

    // Omni-Search
    val omniSearchResult: OmniResult? = null,

    // Fase 3: Smart Stacks & Tempo de Tela
    val isSmartStackRotateEnabled: Boolean = true,
    val isScreenTimeWidgetEnabled: Boolean = true,
    val screenTimeInfo: ScreenTimeInfo? = null,

    // Notificações Comuns & Hub
    val notificationCounts: Map<String, Int> = emptyMap(),
    val recentNotifications: List<AppNotificationItem> = emptyList(),
    val isNotificationsHubOpen: Boolean = false,
    val isWidgetPickerOpen: Boolean = false,
    val widgetPickerFilterPackage: String? = null,

    // Atualizações do Launcher via GitHub Releases
    val appUpdateInfo: AppUpdateInfo? = null,
    val isCheckingAppUpdate: Boolean = false,
    val isAppUpdateDialogOpen: Boolean = false,
    val appUpdateState: AppUpdateProgressState = AppUpdateProgressState(),

    // Licenciamento Comercial, Checkout Mercado Pago, Onboarding e Safe Mode
    val licenseStatus: LicenseStatus = LicenseStatus(),
    val proUpgradeFeatureName: String? = null,
    val licenseInfo: LicenseInfo = LicenseInfo(),
    val isCheckoutModalOpen: Boolean = false,
    val preferredCheckoutPlanId: String = "pro_lifetime",
    val availablePlans: List<PlanOption> = DEFAULT_PRO_PLANS,
    val activeCheckoutSession: CheckoutSession? = null,
    val isCreatingCheckout: Boolean = false,
    val isRestoringPurchase: Boolean = false,
    val isRestoreOtpSent: Boolean = false,
    val checkoutMessage: String? = null,
    val isCheckoutMessageError: Boolean = false,
    val restoreMessage: String? = null,
    val isRestoreMessageError: Boolean = false,
    val isOnboardingCompleted: Boolean = true,
    val isReplayingOnboarding: Boolean = false,
    val isReinstallDetected: Boolean = false,
    val isAutoValidatingSubscription: Boolean = false,
    val autoValidationFeedback: String? = null,
    val isAutoNightNow: Boolean = false,
    val isSafeModeRecoveryOpen: Boolean = false,
    val lastCrashSummary: String? = null,
    val isFirstGestureHintDismissed: Boolean = false,
    val hasDeviceAdminLock: Boolean = false,
    val isLockGestureSetupDialogOpen: Boolean = false,
    val notificationGesturePromptAction: String? = null,
    val googleAccountEmail: String? = null,
    val googleAccountName: String? = null,
    val isGoogleAuthLoading: Boolean = false,
    val googleAuthFeedback: String? = null,
    val isAutoDriveBackupEnabled: Boolean = false,
    val lastDriveBackupAt: Long = 0L,
    val driveBackupAccountEmail: String? = null,
    val isDriveBackupSyncing: Boolean = false,
    val isDriveRestoring: Boolean = false,
    val driveBackupMessage: String? = null,
    val driveBackupError: String? = null,
    val hasRecordAudioPermission: Boolean = false,
    val isVoiceAssistantEnabled: Boolean = true,
    val isVoiceWakeWordEnabled: Boolean = false,
    val isVoiceTtsEnabled: Boolean = true,
    val isVoiceOfflineOnly: Boolean = false,
    val isWakeWordListeningActive: Boolean = false,
    val voiceAssistantState: VoiceAssistantState = VoiceAssistantState(),
    val matchingSettings: List<com.tessera.launcher.ui.components.SettingIndexItem> = emptyList()
) {
    val effectiveThemeMode: String
        get() = if (themeMode.equals("AUTO", ignoreCase = true)) {
            if (isAutoNightNow) "AMOLED" else "LIGHT"
        } else {
            themeMode
        }

    val isLightMode: Boolean get() = effectiveThemeMode.equals("LIGHT", ignoreCase = true)
    val activeAccentColor: Color get() = getAccentColor(accentColorName, isLightMode)
    val hasProAccess: Boolean get() = licenseStatus.hasProAccess
    val isMasterAccess: Boolean get() = licenseStatus.isMasterAccess
    val isSubscribedPro: Boolean get() = licenseStatus.isSubscribedPro
    val isPermanentPro: Boolean get() = licenseStatus.isPermanentPro
    val shouldShowOnboarding: Boolean get() = !isOnboardingCompleted || isReplayingOnboarding
    val subscriptionTagLabel: String?
        get() = when {
            licenseStatus.tier == LicenseTier.TRIAL -> "TESTE"
            !licenseStatus.hasProAccess -> "PRO"
            else -> null
        }
}
