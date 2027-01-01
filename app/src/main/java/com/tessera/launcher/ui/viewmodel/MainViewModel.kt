package com.tessera.launcher.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.app.WallpaperManager
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tessera.launcher.data.bridge.TesseraCoreBridgeClient
import com.tessera.launcher.data.helper.CalendarHelper
import com.tessera.launcher.data.helper.ContactInfo
import com.tessera.launcher.data.helper.ContactSearchHelper
import com.tessera.launcher.data.helper.QuickSettingsHelper
import com.tessera.launcher.data.helper.SystemInfoHelper
import com.tessera.launcher.data.helper.TesseraCrashHandler
import com.tessera.launcher.data.helper.TesseraVoiceEngine
import com.tessera.launcher.data.helper.VoiceAction
import com.tessera.launcher.data.helper.VoiceIntentRouter
import com.tessera.launcher.data.helper.VoiceRouteResult
import com.tessera.launcher.data.helper.deleteSavedPhotoFiles
import com.tessera.launcher.data.helper.savePhotoToInternalStorage
import com.tessera.launcher.data.license.LicenseActivationResult
import com.tessera.launcher.data.license.LicenseKeyType
import com.tessera.launcher.data.license.LicenseManager
import com.tessera.launcher.data.license.LicenseStatus
import com.tessera.launcher.data.license.LicenseTier
import com.tessera.launcher.data.model.AppInfo
import com.tessera.launcher.data.model.CustomRssSource
import com.tessera.launcher.data.model.FeedSource
import com.tessera.launcher.data.preference.LauncherPreferences
import com.tessera.launcher.data.preference.WidgetType
import com.tessera.launcher.data.repository.AppRepository
import com.tessera.launcher.data.repository.FeedRepository
import com.tessera.launcher.data.repository.FeedResult
import com.tessera.launcher.data.service.TesseraMediaService
import com.tessera.launcher.data.receiver.TesseraDeviceAdminReceiver
import com.tessera.launcher.data.helper.GoogleAuthHelper
import com.tessera.launcher.data.helper.GoogleSignInOutcome
import com.tessera.launcher.data.helper.IconPackInfo
import com.tessera.launcher.data.helper.PaymentServiceClient
import com.tessera.launcher.ui.viewmodel.delegates.GestureFallbackResolver
import com.tessera.launcher.ui.components.MathEvaluator
import com.tessera.launcher.ui.components.NoteTask
import com.tessera.launcher.ui.components.clock.HomeClockCatalog
import com.tessera.launcher.ui.components.search.SearchBarStyleCatalog
import com.tessera.launcher.ui.state.AppFolder
import com.tessera.launcher.ui.state.AppUpdateProgressState
import com.tessera.launcher.ui.state.AppUpdateStage
import com.tessera.launcher.ui.state.AppsListState
import com.tessera.launcher.ui.state.DEFAULT_COMMANDS_LIST
import com.tessera.launcher.ui.state.FeedState
import com.tessera.launcher.ui.state.LauncherUiState
import com.tessera.launcher.ui.state.CommandItem
import com.tessera.launcher.ui.state.SettingsSubScreen
import com.tessera.launcher.ui.state.WidgetConfigType
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Normalizer

@Immutable
data class WindowConfigSlice(
    val effectiveThemeMode: String,
    val activeAccentColor: Color,
    val isShowStatusBarEnabled: Boolean,
    val targetWindowBlur: Int,
    val isSafeModeRecoveryOpen: Boolean
)

private fun parseNotes(raw: String): List<NoteTask> {
    if (raw.isBlank()) return emptyList()
    return raw.split("|||").mapIndexedNotNull { index, item ->
        val parts = item.split(":::")
        if (parts.isNotEmpty() && parts[0].isNotBlank()) {
            val text = parts[0]
            val done = parts.getOrNull(1)?.toBooleanStrictOrNull() ?: false
            NoteTask(id = index.toLong() + 1, text = text, isDone = done)
        } else null
    }
}

private fun serializeNotes(tasks: List<NoteTask>): String {
    return tasks.joinToString("|||") { "${it.text}:::${it.isDone}" }
}

private fun parseFolders(raw: String): List<AppFolder> {
    if (raw.isBlank()) return emptyList()
    return raw.split(";;;").mapIndexedNotNull { idx, item ->
        val parts = item.split(":::")
        if (parts.isNotEmpty() && parts[0].isNotBlank()) {
            val name = parts[0]
            val pkgs = if (parts.size > 1 && parts[1].isNotBlank()) parts[1].split(",") else emptyList()
            AppFolder(id = idx.toLong() + 1, name = name, packageNames = pkgs)
        } else null
    }
}

private fun serializeFolders(folders: List<AppFolder>): String {
    return folders.joinToString(";;;") { "${it.name}:::${it.packageNames.joinToString(",")}" }
}

private fun parseCommands(raw: String): List<CommandItem> {
    if (raw.isBlank()) return DEFAULT_COMMANDS_LIST
    return raw.split(";;;").mapNotNull { item ->
        val parts = item.split(":::")
        if (parts.size >= 4) {
            CommandItem(id = parts[0], title = parts[1], prefix = parts[2], iconType = parts[3])
        } else null
    }.ifEmpty { DEFAULT_COMMANDS_LIST }
}

private fun serializeCommands(items: List<CommandItem>): String {
    return items.joinToString(";;;") { "${it.id}:::${it.title}:::${it.prefix}:::${it.iconType}" }
}

private fun parseCustomIcons(raw: String): Map<String, String> {
    if (raw.isBlank()) return emptyMap()
    return raw.split("|||").mapNotNull { item ->
        val parts = item.split(":::")
        if (parts.size >= 2 && parts[0].isNotBlank()) {
            parts[0] to parts[1]
        } else null
    }.toMap()
}

private fun serializeCustomIcons(map: Map<String, String>): String {
    return map.entries.joinToString("|||") { "${it.key}:::${it.value}" }
}

private fun sanitizeCommandsForTier(
    commands: List<CommandItem>,
    isMaster: Boolean
): List<CommandItem> {
    return commands.filter { cmd ->
        val idLower = cmd.id.lowercase()
        val prefixLower = cmd.prefix.lowercase()
        val isLegacySms = idLower == "messages" || prefixLower == "@sms"
        val isAiCmd = idLower == "ai" || idLower == "groq" ||
            prefixLower == "@ai" || prefixLower == "@groq" || prefixLower == "@gemini"
        !isLegacySms && (isMaster || !isAiCmd)
    }
}

private fun sanitizeGestureAction(action: String, isMaster: Boolean): String {
    return when {
        action == "live_hud" -> "open_widgets"
        (action == "ai_search" || action == "tessera_voice") && !isMaster -> "open_widgets"
        else -> action
    }
}

class MainViewModel(
    private val appRepository: AppRepository,
    private val systemInfoHelper: SystemInfoHelper,
    private val calendarHelper: CalendarHelper,
    private val preferences: LauncherPreferences,
    private val quickSettingsHelper: QuickSettingsHelper,
    private val contactSearchHelper: ContactSearchHelper,
    private val weatherHelper: com.tessera.launcher.data.helper.WeatherHelper,
    private val feedRepository: FeedRepository,
    private val licenseManager: LicenseManager,
    private val appContext: Context
) : ViewModel() {

    private val contextualPredictor = com.tessera.launcher.data.helper.ContextualPredictor(preferences)
    private val smartGlanceEngine = com.tessera.launcher.data.helper.SmartGlanceEngine()
    private val categoryClassifier = com.tessera.launcher.data.helper.AppCategoryClassifier(appContext)
    private val aiEngine = com.tessera.launcher.data.helper.AiEngine()
    private val screenTimeHelper = com.tessera.launcher.data.helper.ScreenTimeHelper(appContext)
    private val voiceEngine = TesseraVoiceEngine(appContext)
    private val paymentClient = PaymentServiceClient()

    private val searchAndDrawerDelegate = com.tessera.launcher.ui.viewmodel.delegates.SearchAndDrawerDelegate()
    private val billingDelegate = com.tessera.launcher.ui.viewmodel.delegates.BillingAndLicenseDelegate(
        licenseManager = licenseManager,
        preferences = preferences,
        paymentClient = paymentClient
    )
    private val telemetryDelegate = com.tessera.launcher.ui.viewmodel.delegates.AmbientTelemetryDelegate(
        systemInfoHelper = systemInfoHelper
    )
    private val safeModeCoordinator = com.tessera.launcher.ui.viewmodel.delegates.SafeModeCoordinator(
        object : com.tessera.launcher.ui.viewmodel.delegates.SafeModeStorage {
            override fun isSafeModePending(): Boolean = TesseraCrashHandler.isSafeModePending(appContext)
            override fun getLastCrashSummary(): String? = TesseraCrashHandler.getLastCrashSummary(appContext)
            override fun resetAppearanceAndWidgets() = preferences.resetAppearanceForSafeMode()
            override fun clearSafeModePending() = TesseraCrashHandler.clearSafeModePending(appContext)
        }
    )

    private val hadExistingVaultBeforeInit = licenseManager.hasExistingVault()
    private val initialReinstallDetected = !hadExistingVaultBeforeInit && preferences.hasAnySavedPreferences()
    private val initialOnboardingCompleted = if (!hadExistingVaultBeforeInit) {
        // Primeira instalação ou reinstalação (mesmo com backup restaurado): exibir introdução e passo a passo de permissões
        false
    } else if (preferences.isOnboardingCompleted()) {
        true
    } else if (preferences.hasAnySavedPreferences()) {
        preferences.setOnboardingCompleted(true)
        true
    } else {
        false
    }
    private val initialLicenseStatus = resolveEffectiveLicenseStatus()
    private val initialSafeModeState = safeModeCoordinator.inspectStartup()
    private val initialSafeModePending = initialSafeModeState.isSafeModeActive
    private val initialCrashSummary = initialSafeModeState.lastCrashSummary
    private val initialAutoNightNow = computeAutoNightNow(appContext)
    private val initialSavedThemeMode = preferences.getThemeMode()

    private val _uiState = MutableStateFlow(
        LauncherUiState(
            enabledWidgets = preferences.getEnabledWidgets(),
            defaultMusicApp = preferences.getDefaultMusicPackage(),
            defaultCalendarApp = preferences.getDefaultCalendarPackage(),
            photoWidgetUri = preferences.getPhotoWidgetUri(),
            isPhotoWidgetEnabled = preferences.isPhotoWidgetEnabled(),
            isPhotoStandByOnChargeEnabled = preferences.isPhotoStandByOnChargeEnabled(),
            standByViewMode = preferences.getStandByViewMode(),
            standByClockStyle = preferences.getStandByClockStyle(),
            standByColorPreset = preferences.getStandByColorPreset(),
            isStandByNotificationPrivacyEnabled = preferences.isStandByNotificationPrivacyEnabled(),
            isAmoledMode = if (initialSavedThemeMode.equals("AUTO", ignoreCase = true)) initialAutoNightNow else preferences.isAmoledMode(),
            isLiquidGlassEnabled = preferences.isLiquidGlassEnabled(),
            isAutoOpenKeyboard = preferences.isAutoOpenKeyboard(),
            isAutoLaunchEnabled = preferences.isAutoLaunchEnabled(),
            isCollapseDockEnabled = preferences.isCollapseDockEnabled(),
            isWidgetExpanded = !preferences.isCollapseDockEnabled(),
            isExactSearchEnabled = preferences.isExactSearchEnabled(),
            isAppShortcutsEnabled = preferences.isAppShortcutsEnabled(),
            isWebSearchEnabled = preferences.isWebSearchEnabled(),
            isSettingsSearchEnabled = preferences.isSettingsSearchEnabled(),
            isContactsSearchEnabled = preferences.isContactsSearchEnabled(),
            isCalculatorCardEnabled = preferences.isCalculatorCardEnabled(),
            isDinoWidgetEnabled = preferences.isDinoWidgetEnabled(),
            isNotesWidgetEnabled = preferences.isNotesWidgetEnabled(),
            isSwitchOnMusicPlayEnabled = preferences.isSwitchOnMusicPlayEnabled(),
            defaultWidgetCardIndex = preferences.getDefaultWidgetCardIndex(),
            isTorchOn = quickSettingsHelper.isTorchOn.value,
            ringerMode = quickSettingsHelper.ringerMode.value,
            hasContactsPermission = contactSearchHelper.hasContactsPermission(),
            notesTasks = parseNotes(preferences.getNotesRaw()),
            iconShape = preferences.getIconShape(),
            selectedIconPack = preferences.getSelectedIconPack(),
            isShowStatusBarEnabled = preferences.isShowStatusBarEnabled(),
            commandActivationSymbol = preferences.getCommandActivationSymbol(),
            commandsList = sanitizeCommandsForTier(
                parseCommands(preferences.getCommandsRaw()),
                initialLicenseStatus.isMasterAccess
            ),
            appFolders = parseFolders(preferences.getFoldersRaw()),

            // Gestos
            isDoubleTapEnabled = preferences.isDoubleTapEnabled(),
            doubleTapAction = sanitizeGestureAction(preferences.getDoubleTapAction(), initialLicenseStatus.isMasterAccess),
            isHoldEnabled = preferences.isHoldEnabled(),
            holdAction = sanitizeGestureAction(preferences.getHoldAction(), initialLicenseStatus.isMasterAccess),
            isSwipeDownEnabled = preferences.isSwipeDownEnabled(),
            swipeDownAction = sanitizeGestureAction(preferences.getSwipeDownAction(), initialLicenseStatus.isMasterAccess),
            isSwipeUpEnabled = preferences.isSwipeUpEnabled(),
            swipeUpAction = sanitizeGestureAction(preferences.getSwipeUpAction(), initialLicenseStatus.isMasterAccess),
            isSwipeLeftEnabled = preferences.isSwipeLeftEnabled(),
            swipeLeftAction = sanitizeGestureAction(preferences.getSwipeLeftAction(), initialLicenseStatus.isMasterAccess),
            isSwipeRightEnabled = preferences.isSwipeRightEnabled(),
            swipeRightAction = sanitizeGestureAction(preferences.getSwipeRightAction(), initialLicenseStatus.isMasterAccess),
            isSwipeDownTwoFingersEnabled = preferences.isSwipeDownTwoFingersEnabled(),
            swipeDownTwoFingersAction = sanitizeGestureAction(preferences.getSwipeDownTwoFingersAction(), initialLicenseStatus.isMasterAccess),
            isSwipeUpTwoFingersEnabled = preferences.isSwipeUpTwoFingersEnabled(),
            swipeUpTwoFingersAction = sanitizeGestureAction(preferences.getSwipeUpTwoFingersAction(), initialLicenseStatus.isMasterAccess),
            isPinchInEnabled = preferences.isPinchInEnabled(),
            pinchInAction = sanitizeGestureAction(preferences.getPinchInAction(), initialLicenseStatus.isMasterAccess),
            isPinchOutEnabled = preferences.isPinchOutEnabled(),
            pinchOutAction = sanitizeGestureAction(preferences.getPinchOutAction(), initialLicenseStatus.isMasterAccess),
            isDoubleFingerTapEnabled = preferences.isDoubleFingerTapEnabled(),
            doubleFingerTapAction = sanitizeGestureAction(preferences.getDoubleFingerTapAction(), initialLicenseStatus.isMasterAccess),
            isGeminiGlowEnabled = preferences.isGeminiGlowEnabled() && initialLicenseStatus.isMasterAccess,

            // Busca em Apps
            inAppSearchPackages = preferences.getInAppSearchPackages(),

            // Apps Ocultos & PIN
            hiddenAppsPin = preferences.getHiddenAppsPin(),
            hiddenAppsPackages = preferences.getHiddenAppsPackages(),

            // Ícones Customizados
            customAppIcons = parseCustomIcons(preferences.getCustomAppIconsRaw()),

            // Customização Avançada
            isDrawerRightAligned = preferences.isDrawerRightAligned(),
            searchBarStyle = preferences.getSearchBarStyle(),
            searchBarTextType = preferences.getSearchBarTextType(),
            searchBarCustomText = preferences.getSearchBarCustomText(),
            fontFamilyType = if (initialSafeModeState.blockCustomAssetsAndWidgets) "tessera" else preferences.getFontFamilyType(),
            customFontPath = if (initialSafeModeState.blockCustomAssetsAndWidgets) "" else preferences.getCustomFontPath(),
            isSystemWallpaperEnabled = if (initialSafeModeState.blockCustomAssetsAndWidgets) false else preferences.isSystemWallpaperEnabled(),
            customWallpaperPath = if (initialSafeModeState.blockCustomAssetsAndWidgets) null else preferences.getCustomWallpaperPath(),
            solidWallpaperColor = preferences.getSolidWallpaperColor(),
            solidWallpaperTarget = preferences.getSolidWallpaperTarget(),
            isThemedIconsEnabled = preferences.isThemedIconsEnabled(),
            isHideAppLabelsEnabled = preferences.isHideAppLabelsEnabled(),
            selectedLanguage = preferences.getSelectedLanguage(),
            leftScreenMode = preferences.getLeftScreenMode(),
            homeWallpaperBlur = preferences.getHomeWallpaperBlur(),
            homeWallpaperDimming = preferences.getHomeWallpaperBlur(),
            isDrawerGlassEnabled = preferences.isDrawerGlassEnabled(),
            drawerGlassOpacity = preferences.getDrawerGlassOpacity(),
            searchBarOpacity = preferences.getSearchBarOpacity(),
            themeMode = preferences.getThemeMode(),

            // Clima & Localização
            hasLocationPermission = weatherHelper.hasLocationPermission(),
            isWeatherCelsius = preferences.isWeatherCelsius(),
            isWeatherAutoLocation = preferences.isWeatherAutoLocation(),
            customWeatherCity = preferences.getCustomWeatherCity(),
            weatherInfo = weatherHelper.fromJson(preferences.getCachedWeatherJson()),

            // Configurações & Estilos dos Widgets
            batteryWidgetStyle = preferences.getBatteryWidgetStyle(),
            mediaWidgetStyle = preferences.getMediaWidgetStyle(),
            notesWidgetFilter = preferences.getNotesWidgetFilter(),
            calendarHowFarAhead = preferences.getCalendarHowFarAhead(),
            calendarHideFinished = preferences.isCalendarHideFinished(),
            calendarIs24hFormat = preferences.isCalendar24hFormat(),

            // Feed RSS
            isFeedEnabled = preferences.isFeedEnabled(),
            customRssSources = preferences.getCustomRssSources(),
            feedEnabledSources = setOf(FeedSource.NEWS),
            hostedWidgetIds = if (initialSafeModeState.blockCustomAssetsAndWidgets) emptyList() else preferences.getHostedWidgetIds(),
            hostedWidgetHeights = if (initialSafeModeState.blockCustomAssetsAndWidgets) emptyMap() else preferences.getHostedWidgetHeights(),
            isFeedAiSummariesEnabled = preferences.isFeedAiSummariesEnabled() && initialLicenseStatus.isMasterAccess,

            // Smart Dock (Previsão Contextual)
            isSmartDockEnabled = preferences.isSmartDockEnabled(),
            smartDockAppCount = preferences.getSmartDockAppCount(),
            predictedApps = emptyList(),

            // Smart Glance (Now & Next)
            isSmartGlanceEnabled = preferences.isSmartGlanceEnabled(),
            smartGlanceBriefing = null,

            // Categorias de Apps na Gaveta
            isAppCategoriesEnabled = preferences.isAppCategoriesEnabled(),
            selectedAppCategory = com.tessera.launcher.data.model.AppCategory.ALL,

            // Prompt Bar na Lupa (Groq / Gemini AI — exclusivo Master)
            isAiSearchEnabled = preferences.isAiSearchEnabled() && initialLicenseStatus.isMasterAccess,
            aiProvider = preferences.getAiProvider(),
            groqApiKey = preferences.getGroqApiKey(),
            geminiApiKey = preferences.getGeminiApiKey(),

            // Fase 1: Relógio da Home, Accent Color e Biometria
            homeClockStyle = preferences.getHomeClockStyle(),
            accentColorName = preferences.getAccentColor(),
            isBiometricUnlockEnabled = preferences.isBiometricUnlockEnabled(),

            // Fase 3: Smart Stacks e Tempo de Tela
            isSmartStackRotateEnabled = preferences.isSmartStackRotateEnabled(),
            isScreenTimeWidgetEnabled = preferences.isScreenTimeWidgetEnabled(),
            hasUsageAccessPermission = screenTimeHelper.hasUsagePermission(),

            greetingUserName = preferences.getGreetingUserName(),
            isWifiActive = quickSettingsHelper.isWifiEnabled(),
            isBluetoothActive = quickSettingsHelper.isBluetoothEnabled(),

            // Modo Foco Zen & Widgets Vinculados
            isZenModeActive = preferences.isZenModeActive(),
            zenModeEndTime = preferences.getZenModeEndTime(),
            zenModeAllowedApps = preferences.getZenModeAllowedApps(),

            // Licenciamento Comercial, Onboarding e Safe Mode
            licenseStatus = initialLicenseStatus,
            licenseInfo = preferences.getLicenseInfo(),
            isOnboardingCompleted = initialOnboardingCompleted,
            isReinstallDetected = initialReinstallDetected,
            isAutoNightNow = initialAutoNightNow,
            isSafeModeRecoveryOpen = initialSafeModePending,
            lastCrashSummary = initialCrashSummary,
            isFirstGestureHintDismissed = preferences.isFirstGestureHintDismissed(),
            hasDeviceAdminLock = TesseraDeviceAdminReceiver.isAdminActive(appContext),
            googleAccountEmail = preferences.getGoogleAccountEmail(),
            googleAccountName = preferences.getGoogleAccountName(),
            isAutoDriveBackupEnabled = preferences.isAutoDriveBackupEnabled(),
            lastDriveBackupAt = preferences.getLastDriveBackupAt(),
            driveBackupAccountEmail = preferences.getDriveBackupAccountEmail() ?: preferences.getGoogleAccountEmail(),
            driveBackupError = preferences.getLastDriveBackupError(),
            hasRecordAudioPermission = voiceEngine.hasRecordAudioPermission(),
            isVoiceAssistantEnabled = preferences.isVoiceAssistantEnabled(),
            isVoiceWakeWordEnabled = preferences.isVoiceWakeWordEnabled(),
            isVoiceTtsEnabled = preferences.isVoiceTtsEnabled(),
            isVoiceOfflineOnly = preferences.isVoiceOfflineOnly()
        )
    )
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    val windowConfigFlow: Flow<WindowConfigSlice> = _uiState
        .map { computeWindowConfigSlice(it) }
        .distinctUntilChanged()

    fun currentWindowConfigSlice(): WindowConfigSlice = computeWindowConfigSlice(_uiState.value)

    private fun computeWindowConfigSlice(state: LauncherUiState): WindowConfigSlice {
        val isAppListOrSearchOpen = state.isDrawerOpen || state.isSearchExpanded || state.searchQuery.isNotEmpty()
        val isOtherScreenOpen = state.isSettingsOpen || state.isFeedOpen
        val targetBlur = when {
            isAppListOrSearchOpen -> {
                val baseBlur = if (state.homeWallpaperBlur > 0) {
                    ((state.homeWallpaperBlur / 100f) * 80f + 30f).toInt()
                } else 60
                val extraBlur = if (state.isDrawerGlassEnabled && state.drawerGlassOpacity > 0) {
                    ((state.drawerGlassOpacity / 100f) * 70f).toInt()
                } else 35
                (baseBlur + extraBlur).coerceIn(40, 160)
            }
            isOtherScreenOpen -> 85
            else -> {
                if (state.homeWallpaperBlur <= 0) 0
                else ((state.homeWallpaperBlur / 100f) * 110f + 10f).toInt().coerceIn(10, 120)
            }
        }
        return WindowConfigSlice(
            effectiveThemeMode = state.effectiveThemeMode,
            activeAccentColor = state.activeAccentColor,
            isShowStatusBarEnabled = state.isShowStatusBarEnabled,
            targetWindowBlur = targetBlur,
            isSafeModeRecoveryOpen = state.isSafeModeRecoveryOpen
        )
    }

    private val _wallpaperBitmap = MutableStateFlow<Bitmap?>(null)
    val wallpaperBitmap: StateFlow<Bitmap?> = _wallpaperBitmap.asStateFlow()

    private var allApps: List<AppInfo> = emptyList()
    private var rawNotificationCounts: Map<String, Int> = emptyMap()
    private var rawRecentNotifications: List<com.tessera.launcher.data.model.AppNotificationItem> = emptyList()
    private var autoLaunchJob: Job? = null
    private var paymentPollingJob: Job? = null
    private var zenExpirationJob: Job? = null
    private var weatherFetchJob: Job? = null
    private var contactsSearchJob: Job? = null
    private var calendarRefreshJob: Job? = null
    private var autoDriveBackupJob: Job? = null
    private var voiceAssistantJob: Job? = null
    private var voiceCountdownJob: Job? = null
    private var pendingSensitiveVoiceAction: VoiceAction? = null
    private var pendingAudioPermissionOpenAssistant: Boolean = false
    private var isHomeResumedForVoice: Boolean = false
    private var lastWeatherFetchTimeMs: Long = 0L

    private enum class PendingDriveAction {
        ENABLE_AUTO_AND_BACKUP,
        BACKUP_NOW,
        RESTORE_NOW
    }
    private var pendingDriveAction: PendingDriveAction? = null

    private val driveBackupPrefListener =
        android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (preferences.isBackupablePreferenceKey(key) &&
                preferences.isAutoDriveBackupEnabled() &&
                resolveEffectiveLicenseStatus().hasProAccess
            ) {
                scheduleDebouncedAutoDriveBackup()
            }
        }

    init {
        observeInstalledApps()
        observeSystemInfo()
        observeMediaService()
        observeQuickSettings()
        refreshCalendarAndPermissions()
        refreshWeather(force = false)
        refreshScreenTime()
        refreshRamOnce()
        if (!initialSafeModeState.blockCustomAssetsAndWidgets) {
            loadWallpaper()
        }
        scheduleZenExpirationTimer()
        observeTesseraEcosystem()
        autoValidateSavedSubscriptionIfNeeded()
        checkUpdatesOnStartup()
        preferences.registerBackupChangeListener(driveBackupPrefListener)
        syncAutoDriveBackupScheduleOnStartup()
    }

    override fun onCleared() {
        preferences.unregisterBackupChangeListener(driveBackupPrefListener)
        voiceAssistantJob?.cancel()
        voiceCountdownJob?.cancel()
        voiceEngine.shutdown()
        super.onCleared()
    }

    fun onLauncherResumed(context: Context) {
        isHomeResumedForVoice = true
        refreshAutoTheme()
        refreshLicenseStatus()
        checkNotificationAccess(context)
        refreshCalendarAndPermissions()
        refreshWeather(force = false)
        refreshPredictedApps()
        refreshScreenTime()
        refreshRamOnce()
        val state = _uiState.value
        if (state.isFeedOpen && (state.leftScreenMode == "widgets" || state.leftScreenMode == "both")) {
            startRamObservation()
        }
        _uiState.update {
            it.copy(
                hasDeviceAdminLock = TesseraDeviceAdminReceiver.isAdminActive(context),
                hasRecordAudioPermission = voiceEngine.hasRecordAudioPermission()
            )
        }
        if (!state.isSafeModeRecoveryOpen &&
            state.customWallpaperPath == null &&
            state.isSystemWallpaperEnabled
        ) {
            loadWallpaper()
        }
        if (preferences.isAutoDriveBackupEnabled() &&
            resolveEffectiveLicenseStatus().hasProAccess &&
            com.tessera.launcher.data.helper.GoogleDriveBackupManager.shouldRunAutoBackup(
                enabled = true,
                lastBackupAtMs = preferences.getLastDriveBackupAt(),
                nowMs = System.currentTimeMillis()
            )
        ) {
            scheduleDebouncedAutoDriveBackup(delayMs = 3_000L)
        }
        syncWakeWordListeningState()
    }

    fun onLauncherPaused() {
        isHomeResumedForVoice = false
        voiceEngine.stopWakeWordLoop()
        if (_uiState.value.isWakeWordListeningActive) {
            _uiState.update { it.copy(isWakeWordListeningActive = false) }
        }
    }

    fun onLauncherStopped() {
        isHomeResumedForVoice = false
        voiceEngine.stopWakeWordLoop()
        if (!_uiState.value.voiceAssistantState.isOpen) {
            voiceEngine.stopListening()
        }
        if (_uiState.value.isWakeWordListeningActive) {
            _uiState.update { it.copy(isWakeWordListeningActive = false) }
        }
        if (_uiState.value.isPinUnlocked) {
            lockHiddenApps()
        }
        stopRamObservation()
    }

    private fun checkUpdatesOnStartup() {
        viewModelScope.launch {
            delay(5_000)
            checkForLauncherUpdates(force = false, userInitiated = false)
        }
    }

    private fun observeTesseraEcosystem() {
        viewModelScope.launch {
            TesseraCoreBridgeClient.snapshot.collect {
                refreshSmartGlance()
            }
        }
    }

    private fun scheduleZenExpirationTimer() {
        zenExpirationJob?.cancel()
        val state = _uiState.value
        if (!state.isZenModeActive || state.zenModeEndTime <= 0L) return
        val remainingMs = state.zenModeEndTime - System.currentTimeMillis()
        if (remainingMs <= 0L) {
            stopZenMode()
            return
        }
        zenExpirationJob = viewModelScope.launch {
            delay(remainingMs + 250L)
            val current = _uiState.value
            if (current.isZenModeActive && current.zenModeEndTime > 0L && System.currentTimeMillis() >= current.zenModeEndTime) {
                stopZenMode()
            }
        }
    }

    private fun startRamObservation() {
        telemetryDelegate.startRamObservation(viewModelScope) { ram ->
            _uiState.update { it.copy(ramInfo = ram) }
        }
    }

    fun refreshRamOnce() {
        telemetryDelegate.refreshRamOnce(viewModelScope) { ram ->
            _uiState.update { it.copy(ramInfo = ram) }
        }
    }

    private fun stopRamObservation() {
        telemetryDelegate.stopRamObservation()
    }

    private var appsObservationJob: Job? = null

    fun observeInstalledApps() {
        appsObservationJob?.cancel()
        appsObservationJob = viewModelScope.launch {
            _uiState.update { it.copy(appsState = AppsListState.Loading) }
            appRepository.observeApps(
                getIconPackPackage = { preferences.getSelectedIconPack() },
                getCustomIcons = { parseCustomIcons(preferences.getCustomAppIconsRaw()) },
                getHiddenPackages = { preferences.getHiddenAppsPackages() }
            )
                .catch { error ->
                    _uiState.update {
                        it.copy(appsState = AppsListState.Error(error.localizedMessage ?: "Erro ao carregar aplicativos"))
                    }
                }
                .collect { apps ->
                    allApps = apps
                    if (preferences.getDefaultMusicPackage() == null) {
                        val hasSpotify = apps.any { it.packageName == "com.spotify.music" }
                        if (hasSpotify) {
                            setDefaultMusicApp("com.spotify.music")
                        }
                    }
                    val linked = withContext(Dispatchers.IO) {
                        preferences.getAllLinkedWidgets(apps.map { it.packageName })
                    }
                    _uiState.update {
                        it.copy(
                            allInstalledApps = apps,
                            linkedAppWidgets = linked,
                            appsState = AppsListState.Success(apps)
                        )
                    }
                    applyFilter(_uiState.value.searchQuery)
                    refreshPredictedApps()
                }
        }
    }

    fun reloadAppsWithIconPack(pack: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(appsState = AppsListState.Loading) }
            val custom = parseCustomIcons(preferences.getCustomAppIconsRaw())
            val apps = try {
                appRepository.loadApps(pack, custom, emptySet())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                allApps
            }
            allApps = apps
            _uiState.update {
                it.copy(
                    allInstalledApps = apps,
                    appsState = AppsListState.Success(apps)
                )
            }
            applyFilter(_uiState.value.searchQuery)
        }
    }

    private fun observeSystemInfo() {
        telemetryDelegate.startTimeAndBattery(
            scope = viewModelScope,
            onTimeUpdated = { time, date ->
                val isNightNow = computeAutoNightNow(appContext)
                _uiState.update { current ->
                    val isAmoled = if (current.themeMode.equals("AUTO", ignoreCase = true)) {
                        isNightNow
                    } else {
                        current.isAmoledMode
                    }
                    current.copy(
                        formattedTime = time,
                        formattedDate = date,
                        isAutoNightNow = isNightNow,
                        isAmoledMode = isAmoled
                    )
                }
            },
            onBatteryUpdated = { percentage, isNowCharging ->
                val wasCharging = _uiState.value.isCharging
                _uiState.update {
                    it.copy(
                        batteryPercentage = percentage,
                        isCharging = isNowCharging
                    )
                }
                if (!wasCharging && isNowCharging) {
                    val state = _uiState.value
                    if (state.isPhotoStandByOnChargeEnabled && state.hasProAccess) {
                        _uiState.update { it.copy(isPhotoStandByOpen = true) }
                    }
                }
            }
        )
    }

    private fun syncFilteredNotifications() {
        val state = _uiState.value
        val hiddenSet = if (state.isPinUnlocked) emptySet() else state.hiddenAppsPackages
        val visibleCounts = if (hiddenSet.isEmpty()) {
            rawNotificationCounts
        } else {
            rawNotificationCounts.filterKeys { it !in hiddenSet }
        }
        val visibleRecent = if (hiddenSet.isEmpty()) {
            rawRecentNotifications
        } else {
            rawRecentNotifications.filter { it.packageName !in hiddenSet }
        }
        _uiState.update {
            it.copy(
                notificationCounts = visibleCounts,
                recentNotifications = visibleRecent
            )
        }
    }

    private fun observeMediaService() {
        viewModelScope.launch {
            TesseraMediaService.mediaState.collect { mediaInfo ->
                _uiState.update { it.copy(mediaPlayback = mediaInfo) }
            }
        }
        viewModelScope.launch {
            TesseraMediaService.notificationCounts.collect { counts ->
                rawNotificationCounts = counts
                syncFilteredNotifications()
            }
        }
        viewModelScope.launch {
            TesseraMediaService.recentNotifications.collect { notifications ->
                rawRecentNotifications = notifications
                syncFilteredNotifications()
            }
        }
    }

    fun refreshQuickSettingsStates() {
        viewModelScope.launch(Dispatchers.IO) {
            val wifi = quickSettingsHelper.isWifiEnabled()
            val bt = quickSettingsHelper.isBluetoothEnabled()
            _uiState.update { it.copy(isWifiActive = wifi, isBluetoothActive = bt) }
        }
    }

    private fun observeQuickSettings() {
        viewModelScope.launch {
            quickSettingsHelper.isTorchOn.collect { on ->
                _uiState.update { it.copy(isTorchOn = on) }
            }
        }
        viewModelScope.launch {
            quickSettingsHelper.ringerMode.collect { mode ->
                _uiState.update { it.copy(ringerMode = mode) }
            }
        }
    }

    fun refreshCalendarAndPermissions() {
        calendarRefreshJob?.cancel()
        calendarRefreshJob = viewModelScope.launch(Dispatchers.IO) {
            val hasCalendar = calendarHelper.hasCalendarPermission()
            val todayEvents = if (hasCalendar) calendarHelper.getUpcomingEvents(limit = 5, daysAhead = 1) else emptyList()
            val upcomingEvents = if (hasCalendar) calendarHelper.getUpcomingEvents(limit = 10, daysAhead = 14) else emptyList()
            val nextEvent = todayEvents.firstOrNull()
            _uiState.update {
                it.copy(
                    hasCalendarPermission = hasCalendar,
                    nextCalendarEvent = nextEvent,
                    upcomingCalendarEvents = upcomingEvents
                )
            }
            refreshSmartGlance()
        }
    }

    fun checkNotificationAccess(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            val hasAccess = TesseraMediaService.isNotificationAccessGranted(context)
            _uiState.update { it.copy(hasNotificationAccess = hasAccess) }
            if (hasAccess) {
                TesseraMediaService.ensureConnectedAndRefresh(context)
            }
        }
    }

    fun expandSearch() {
        _uiState.update {
            it.copy(
                isSearchExpanded = true,
                isWidgetExpanded = true
            )
        }
    }

    fun collapseSearch() {
        autoLaunchJob?.cancel()
        aiSearchJob?.cancel()
        contactsSearchJob?.cancel()
        val wasUnlocked = _uiState.value.isPinUnlocked
        _uiState.update {
            it.copy(
                isSearchExpanded = false,
                isWidgetExpanded = !it.isCollapseDockEnabled,
                isDrawerOpen = false,
                isPinUnlocked = false,
                searchQuery = "",
                calculatorResult = null,
                matchingContacts = emptyList(),
                matchingSettings = emptyList(),
                aiSearchResponse = null,
                aiSearchError = null,
                isAiSearchLoading = false,
                omniSearchResult = null
            )
        }
        if (wasUnlocked) syncFilteredNotifications()
        applyFilter("")
    }

    private var aiSearchJob: Job? = null

    private fun scheduleDebouncedAiSearch(prompt: String) {
        if (!_uiState.value.isMasterAccess) return
        aiSearchJob?.cancel()
        aiSearchJob = viewModelScope.launch {
            delay(600)
            executeAiSearch(prompt)
        }
    }

    fun executeAiSearch(prompt: String = _uiState.value.searchQuery) {
        if (!_uiState.value.isMasterAccess) return
        val symbol = _uiState.value.commandActivationSymbol
        val cleanPrompt = prompt
            .replace("@ai", "", ignoreCase = true)
            .replace("@groq", "", ignoreCase = true)
            .replace("@gemini", "", ignoreCase = true)
            .replace("${symbol}ai", "", ignoreCase = true)
            .replace("${symbol}groq", "", ignoreCase = true)
            .replace("${symbol}gemini", "", ignoreCase = true)
            .trim()

        if (cleanPrompt.isBlank()) return

        aiSearchJob?.cancel()
        aiSearchJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAiSearchLoading = true,
                    aiSearchError = null,
                    aiSearchResponse = null,
                    isDrawerOpen = true,
                    isSearchExpanded = true
                )
            }
            val provider = _uiState.value.aiProvider
            val apiKey = if (provider.equals("GEMINI", ignoreCase = true)) {
                _uiState.value.geminiApiKey
            } else {
                _uiState.value.groqApiKey
            }
            val result = aiEngine.query(cleanPrompt, provider = provider, apiKey = apiKey)
            when (result) {
                is com.tessera.launcher.data.helper.AiAnswerResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isAiSearchLoading = false,
                            aiSearchResponse = result.answer,
                            aiSearchError = null
                        )
                    }
                }
                is com.tessera.launcher.data.helper.AiAnswerResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAiSearchLoading = false,
                            aiSearchResponse = null,
                            aiSearchError = result.message
                        )
                    }
                }
            }
        }
    }

    suspend fun querySettingsAi(prompt: String): String? {
        if (!_uiState.value.isMasterAccess) return null
        val provider = _uiState.value.aiProvider
        val apiKey = if (provider.equals("GEMINI", ignoreCase = true)) {
            _uiState.value.geminiApiKey
        } else {
            _uiState.value.groqApiKey
        }
        val result = aiEngine.query(prompt, provider = provider, apiKey = apiKey)
        return when (result) {
            is com.tessera.launcher.data.helper.AiAnswerResult.Success -> result.answer
            is com.tessera.launcher.data.helper.AiAnswerResult.Error -> null
        }
    }

    fun submitSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return

        val state = _uiState.value
        val matchingApps = state.filteredApps
        // Se houver exatamente 1 app correspondente exato, abre diretamente
        if (matchingApps.size == 1 && matchingApps.first().label.equals(trimmed, ignoreCase = true)) {
            launchApp(matchingApps.first().packageName)
            return
        }

        // IA exclusiva para licença Master
        if (state.isMasterAccess && (matchingApps.isEmpty() || trimmed.endsWith("?") || trimmed.startsWith("@") || state.isAiSearchEnabled)) {
            executeAiSearch(trimmed)
        }
    }

    fun onSearchQueryChange(query: String) {
        val hasQuery = query.isNotBlank()
        val symbol = _uiState.value.commandActivationSymbol
        val trimmed = query.trim()

        // 1. Verificação de PIN criptografado (PBKDF2) para desbloqueio rápido de apps ocultos
        if (trimmed.length in 4..6 && trimmed.all { it.isDigit() } &&
            preferences.hasHiddenAppsPin() &&
            preferences.verifyHiddenAppsPin(trimmed, recordFailureOnMismatch = false)
        ) {
            _uiState.update {
                it.copy(
                    isPinUnlocked = true,
                    searchQuery = ""
                )
            }
            syncFilteredNotifications()
            applyFilter("")
            return
        }

        // 2. IA / Assistente (exclusivo Master): Ativado via @ai / @groq / @gemini
        val isAiCommand = _uiState.value.isMasterAccess && (
            query.contains("@ai", ignoreCase = true) ||
                query.contains("@groq", ignoreCase = true) ||
                query.contains("@gemini", ignoreCase = true) ||
                query.contains("${symbol}ai", ignoreCase = true) ||
                query.contains("${symbol}groq", ignoreCase = true) ||
                query.contains("${symbol}gemini", ignoreCase = true)
        )

        if (isAiCommand) {
            val aiPrompt = query
                .replace("@ai", "", ignoreCase = true)
                .replace("@groq", "", ignoreCase = true)
                .replace("@gemini", "", ignoreCase = true)
                .replace("${symbol}ai", "", ignoreCase = true)
                .replace("${symbol}groq", "", ignoreCase = true)
                .replace("${symbol}gemini", "", ignoreCase = true)
                .trim()

            autoLaunchJob?.cancel()
            _uiState.update {
                it.copy(
                    searchQuery = query,
                    calculatorResult = null,
                    omniSearchResult = null,
                    matchingContacts = emptyList(),
                    matchingSettings = emptyList(),
                    filteredApps = emptyList(),
                    appsState = AppsListState.Success(emptyList()),
                    isDrawerOpen = if (hasQuery) true else it.isDrawerOpen,
                    isSearchExpanded = true,
                    isWidgetExpanded = if (it.isDrawerOpen) false else !hasQuery
                )
            }
            if (aiPrompt.length >= 3 && _uiState.value.isAiSearchEnabled) {
                scheduleDebouncedAiSearch(aiPrompt)
            }
            return
        }

        val isMaster = _uiState.value.isMasterAccess

        // 3. Calculadora por comando (@calc <expressão>) — Exclusivo Master
        val isCalcCommand = isMaster && (
            query.startsWith("@calc", ignoreCase = true) ||
                query.startsWith("${symbol}calc", ignoreCase = true)
        )
        val calcResult = if (isCalcCommand) {
            val expr = query.substringAfter("calc", "").trim()
            if (expr.isNotEmpty()) MathEvaluator.evaluate(expr) else null
        } else {
            null
        }

        // Se for comando @calc, isola 100% a calculadora (sem contatos, sem apps)
        if (isCalcCommand) {
            autoLaunchJob?.cancel()
            _uiState.update {
                it.copy(
                    searchQuery = query,
                    calculatorResult = calcResult,
                    omniSearchResult = null,
                    matchingContacts = emptyList(),
                    matchingSettings = emptyList(),
                    filteredApps = emptyList(),
                    appsState = AppsListState.Success(emptyList()),
                    isDrawerOpen = if (hasQuery) true else it.isDrawerOpen,
                    isSearchExpanded = true,
                    isWidgetExpanded = if (it.isDrawerOpen) false else !hasQuery
                )
            }
            return
        }

        // 4. Comandos (Exclusivo Master): Contatos via @con ou busca geral se habilitado (não buscar se for outro comando)
        val isContactsCommand = isMaster && (
            query.startsWith("@con", ignoreCase = true) ||
                query.startsWith("${symbol}con", ignoreCase = true)
        )
        val isOtherCommand = isMaster && (query.startsWith("@") || query.startsWith(symbol)) && !isContactsCommand
        val contactsQuery = if (isContactsCommand) {
            query.substringAfter("con", "").trim()
        } else {
            query
        }
        val shouldSearchContacts = !isOtherCommand &&
            (isContactsCommand || _uiState.value.isContactsSearchEnabled) &&
            _uiState.value.hasContactsPermission &&
            contactsQuery.isNotBlank()

        val settingsMatches = if (_uiState.value.isSettingsSearchEnabled) {
            searchAndDrawerDelegate.searchSettingsShortcuts(
                query = query,
                includeAi = isMaster,
                isCommandQuery = isOtherCommand || isContactsCommand
            )
        } else emptyList()

        contactsSearchJob?.cancel()
        if (!hasQuery) {
            aiSearchJob?.cancel()
        }
        if (!shouldSearchContacts) {
            _uiState.update {
                it.copy(
                    searchQuery = query,
                    calculatorResult = null,
                    omniSearchResult = if (hasQuery && !isOtherCommand) {
                        com.tessera.launcher.data.helper.OmniSearchEvaluator.evaluate(query, includeCommands = isMaster)
                    } else null,
                    aiSearchResponse = if (hasQuery) it.aiSearchResponse else null,
                    aiSearchError = if (hasQuery) it.aiSearchError else null,
                    isAiSearchLoading = if (hasQuery) it.isAiSearchLoading else false,
                    matchingContacts = emptyList(),
                    matchingSettings = settingsMatches,
                    isDrawerOpen = if (hasQuery) true else it.isDrawerOpen,
                    isSearchExpanded = true,
                    isWidgetExpanded = if (it.isDrawerOpen) false else !hasQuery
                )
            }
        } else {
            val omniResult = if (hasQuery && !isOtherCommand) {
                com.tessera.launcher.data.helper.OmniSearchEvaluator.evaluate(query, includeCommands = isMaster)
            } else null
            _uiState.update {
                it.copy(
                    searchQuery = query,
                    calculatorResult = null,
                    omniSearchResult = omniResult,
                    matchingSettings = settingsMatches,
                    isDrawerOpen = if (hasQuery) true else it.isDrawerOpen,
                    isSearchExpanded = true,
                    isWidgetExpanded = if (it.isDrawerOpen) false else !hasQuery
                )
            }
            contactsSearchJob = viewModelScope.launch(Dispatchers.IO) {
                delay(120)
                val contacts = contactSearchHelper.searchContacts(contactsQuery)
                _uiState.update { current ->
                    if (current.searchQuery == query) current.copy(matchingContacts = contacts) else current
                }
            }
        }

        if (isContactsCommand) {
            autoLaunchJob?.cancel()
            _uiState.update {
                it.copy(
                    filteredApps = emptyList(),
                    matchingSettings = emptyList(),
                    appsState = AppsListState.Success(emptyList())
                )
            }
            return
        }

        applyFilter(query)
    }

    private fun applyFilter(query: String) {
        autoLaunchJob?.cancel()
        val snapshot = _uiState.value
        val normalizedQuery = AppInfo.normalize(query.trim())
        val matchingFoldersCount = if (normalizedQuery.isNotEmpty()) {
            snapshot.appFolders.count { AppInfo.normalize(it.name).contains(normalizedQuery) }
        } else {
            0
        }
        val result = searchAndDrawerDelegate.filterApps(
            allApps = allApps,
            query = query,
            hiddenAppsPackages = snapshot.hiddenAppsPackages,
            isPinUnlocked = snapshot.isPinUnlocked,
            isExactSearch = snapshot.isExactSearchEnabled,
            isZenModeActive = snapshot.isZenModeActive,
            zenModeAllowedApps = snapshot.zenModeAllowedApps,
            isAppCategoriesEnabled = snapshot.isAppCategoriesEnabled,
            selectedCategory = snapshot.selectedAppCategory,
            isAutoLaunchEnabled = snapshot.isAutoLaunchEnabled,
            matchingSettingsCount = snapshot.matchingSettings.size,
            matchingFoldersCount = matchingFoldersCount,
            categoryClassifier = { categoryClassifier.classifyApp(it) }
        )

        _uiState.update {
            it.copy(
                appsState = result.appsState,
                filteredApps = result.filteredApps,
                letterIndexMap = result.letterIndexMap,
                availableLetters = result.availableLetters
            )
        }

        result.autoLaunchCandidate?.let { singleApp ->
            autoLaunchJob = viewModelScope.launch {
                delay(150)
                launchApp(singleApp)
            }
        }
    }

    fun dismissFirstGestureHint() {
        if (_uiState.value.isFirstGestureHintDismissed) return
        preferences.setFirstGestureHintDismissed(true)
        _uiState.update { it.copy(isFirstGestureHintDismissed = true) }
    }

    fun openDrawer() {
        dismissFirstGestureHint()
        _uiState.update {
            it.copy(
                isDrawerOpen = true,
                isSearchExpanded = true,
                isWidgetExpanded = false
            )
        }
    }

    fun closeDrawer() {
        autoLaunchJob?.cancel()
        aiSearchJob?.cancel()
        contactsSearchJob?.cancel()
        val wasUnlocked = _uiState.value.isPinUnlocked
        _uiState.update {
            it.copy(
                isDrawerOpen = false,
                isSearchExpanded = false,
                isPinUnlocked = false,
                isWidgetExpanded = !it.isCollapseDockEnabled,
                searchQuery = "",
                calculatorResult = null,
                omniSearchResult = null,
                aiSearchResponse = null,
                aiSearchError = null,
                isAiSearchLoading = false,
                matchingContacts = emptyList(),
                matchingSettings = emptyList()
            )
        }
        if (wasUnlocked) syncFilteredNotifications()
        applyFilter("")
    }

    fun toggleDrawer() {
        if (_uiState.value.isDrawerOpen) {
            closeDrawer()
        } else {
            openDrawer()
        }
    }

    fun setWidgetsExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isWidgetExpanded = expanded) }
    }

    fun toggleWidgets() {
        val willExpand = !_uiState.value.isWidgetExpanded
        if (willExpand) {
            autoLaunchJob?.cancel()
            aiSearchJob?.cancel()
            contactsSearchJob?.cancel()
        }
        _uiState.update {
            it.copy(
                isWidgetExpanded = willExpand,
                isDrawerOpen = if (willExpand) false else it.isDrawerOpen,
                isSearchExpanded = if (willExpand) false else it.isSearchExpanded,
                searchQuery = if (willExpand) "" else it.searchQuery,
                aiSearchResponse = if (willExpand) null else it.aiSearchResponse,
                aiSearchError = if (willExpand) null else it.aiSearchError,
                isAiSearchLoading = if (willExpand) false else it.isAiSearchLoading
            )
        }
    }

    // Gestão de Widgets da Barra
    fun toggleWidget(type: WidgetType) {
        val current = _uiState.value.enabledWidgets.toMutableList()
        if (current.contains(type)) {
            current.remove(type)
        } else {
            current.add(type)
        }
        preferences.setEnabledWidgets(current)
        _uiState.update { it.copy(enabledWidgets = current) }
    }

    fun moveWidgetUp(type: WidgetType) {
        val current = _uiState.value.enabledWidgets.toMutableList()
        val index = current.indexOf(type)
        if (index > 0) {
            current.removeAt(index)
            current.add(index - 1, type)
            preferences.setEnabledWidgets(current)
            _uiState.update { it.copy(enabledWidgets = current) }
        }
    }

    fun moveWidgetDown(type: WidgetType) {
        val current = _uiState.value.enabledWidgets.toMutableList()
        val index = current.indexOf(type)
        if (index >= 0 && index < current.size - 1) {
            current.removeAt(index)
            current.add(index + 1, type)
            preferences.setEnabledWidgets(current)
            _uiState.update { it.copy(enabledWidgets = current) }
        }
    }

    // Moldura de Foto & Modo Repouso
    fun setPhotoWidgetUri(uriString: String?) {
        preferences.setPhotoWidgetUri(uriString)
        _uiState.update { it.copy(photoWidgetUri = uriString) }
    }

    fun savePhotoWidgetFromUri(uri: Uri, context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            val savedPath = savePhotoToInternalStorage(context, uri) ?: uri.toString()
            preferences.setPhotoWidgetUri(savedPath)
            preferences.setPhotoWidgetEnabled(true)
            _uiState.update { it.copy(photoWidgetUri = savedPath, isPhotoWidgetEnabled = true) }
        }
    }

    fun clearPhotoWidget(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            deleteSavedPhotoFiles(context)
            preferences.setPhotoWidgetUri(null)
            _uiState.update { it.copy(photoWidgetUri = null) }
        }
    }

    fun setPhotoWidgetEnabled(enabled: Boolean) {
        preferences.setPhotoWidgetEnabled(enabled)
        _uiState.update { it.copy(isPhotoWidgetEnabled = enabled) }
    }

    fun openPhotoStandBy() {
        requirePro("Modo StandBy Pro") {
            _uiState.update { it.copy(isPhotoStandByOpen = true) }
            viewModelScope.launch(Dispatchers.IO) {
                refreshCalendarAndPermissions()
            }
        }
    }

    fun closePhotoStandBy() {
        _uiState.update { it.copy(isPhotoStandByOpen = false) }
    }

    fun setPhotoStandByOnChargeEnabled(enabled: Boolean) {
        requirePro("Modo StandBy Pro") {
            preferences.setPhotoStandByOnChargeEnabled(enabled)
            _uiState.update { it.copy(isPhotoStandByOnChargeEnabled = enabled) }
        }
    }

    fun setStandByViewMode(mode: String) {
        preferences.setStandByViewMode(mode)
        _uiState.update { it.copy(standByViewMode = mode) }
    }

    fun setStandByClockStyle(style: String) {
        preferences.setStandByClockStyle(style)
        _uiState.update { it.copy(standByClockStyle = style) }
    }

    fun setStandByColorPreset(preset: String) {
        preferences.setStandByColorPreset(preset)
        _uiState.update { it.copy(standByColorPreset = preset) }
    }

    fun setStandByNotificationPrivacyEnabled(enabled: Boolean) {
        preferences.setStandByNotificationPrivacyEnabled(enabled)
        _uiState.update { it.copy(isStandByNotificationPrivacyEnabled = enabled) }
    }

    // Configurações da Launcher e Subtelas
    fun openSettings() {
        _uiState.update {
            it.copy(
                isSettingsOpen = true,
                currentSettingsScreen = SettingsSubScreen.MAIN
            )
        }
    }

    fun openSettingsAt(screen: SettingsSubScreen) {
        if (screen == SettingsSubScreen.COMMANDS && !_uiState.value.isMasterAccess) return
        contactsSearchJob?.cancel()
        autoLaunchJob?.cancel()
        aiSearchJob?.cancel()
        _uiState.update {
            it.copy(
                isDrawerOpen = false,
                isSearchExpanded = false,
                searchQuery = "",
                aiSearchResponse = null,
                aiSearchError = null,
                isAiSearchLoading = false,
                matchingContacts = emptyList(),
                matchingSettings = emptyList(),
                isSettingsOpen = true,
                currentSettingsScreen = screen
            )
        }
        applyFilter("")
    }

    fun closeSettings() {
        _uiState.update {
            it.copy(
                isSettingsOpen = false,
                currentSettingsScreen = SettingsSubScreen.MAIN
            )
        }
    }

    fun navigateToSettingsSubScreen(screen: SettingsSubScreen) {
        if (screen == SettingsSubScreen.COMMANDS && !_uiState.value.isMasterAccess) return
        _uiState.update { it.copy(currentSettingsScreen = screen) }
    }

    fun navigateBackSettings() {
        _uiState.update {
            when (it.currentSettingsScreen) {
                SettingsSubScreen.FOLDERS -> it.copy(currentSettingsScreen = SettingsSubScreen.MAIN)
                SettingsSubScreen.COMMANDS -> it.copy(currentSettingsScreen = SettingsSubScreen.MAIN)
                SettingsSubScreen.HIDDEN_APPS -> it.copy(currentSettingsScreen = SettingsSubScreen.MAIN)
                SettingsSubScreen.DEVELOPER -> it.copy(currentSettingsScreen = SettingsSubScreen.MAIN)
                SettingsSubScreen.TRANSPARENCY -> it.copy(currentSettingsScreen = SettingsSubScreen.MAIN)
                SettingsSubScreen.EXTRAS -> it.copy(currentSettingsScreen = SettingsSubScreen.MAIN)
                SettingsSubScreen.GESTURES -> it.copy(currentSettingsScreen = SettingsSubScreen.MAIN)
                SettingsSubScreen.CUSTOMIZATION -> it.copy(currentSettingsScreen = SettingsSubScreen.MAIN)
                SettingsSubScreen.PERMISSIONS -> it.copy(currentSettingsScreen = SettingsSubScreen.MAIN)
                SettingsSubScreen.IN_APP_SEARCH -> it.copy(currentSettingsScreen = SettingsSubScreen.SEARCH)
                SettingsSubScreen.WIDGETS_CENTER -> it.copy(currentSettingsScreen = SettingsSubScreen.MAIN)
                SettingsSubScreen.SEARCH -> it.copy(currentSettingsScreen = SettingsSubScreen.MAIN)
                SettingsSubScreen.FEED -> it.copy(currentSettingsScreen = SettingsSubScreen.MAIN)
                SettingsSubScreen.LICENSE -> it.copy(currentSettingsScreen = SettingsSubScreen.MAIN)
                SettingsSubScreen.MAIN -> it.copy(isSettingsOpen = false)
            }
        }
    }

    fun setAutoOpenKeyboard(enabled: Boolean) {
        preferences.setAutoOpenKeyboard(enabled)
        _uiState.update { it.copy(isAutoOpenKeyboard = enabled) }
    }

    fun setAutoLaunchEnabled(enabled: Boolean) {
        preferences.setAutoLaunchEnabled(enabled)
        _uiState.update { it.copy(isAutoLaunchEnabled = enabled) }
    }

    fun setCollapseDockEnabled(enabled: Boolean) {
        preferences.setCollapseDockEnabled(enabled)
        _uiState.update { it.copy(isCollapseDockEnabled = enabled, isWidgetExpanded = if (it.isDrawerOpen) false else !enabled) }
    }

    fun setExactSearchEnabled(enabled: Boolean) {
        preferences.setExactSearchEnabled(enabled)
        _uiState.update { it.copy(isExactSearchEnabled = enabled) }
        applyFilter(_uiState.value.searchQuery)
    }

    fun setAppShortcutsEnabled(enabled: Boolean) {
        preferences.setAppShortcutsEnabled(enabled)
        _uiState.update { it.copy(isAppShortcutsEnabled = enabled) }
    }

    fun setWebSearchEnabled(enabled: Boolean) {
        preferences.setWebSearchEnabled(enabled)
        _uiState.update { it.copy(isWebSearchEnabled = enabled) }
    }

    fun setSettingsSearchEnabled(enabled: Boolean) {
        preferences.setSettingsSearchEnabled(enabled)
        _uiState.update {
            it.copy(
                isSettingsSearchEnabled = enabled,
                matchingSettings = if (enabled) it.matchingSettings else emptyList()
            )
        }
        if (enabled && _uiState.value.searchQuery.isNotBlank()) {
            onSearchQueryChange(_uiState.value.searchQuery)
        } else {
            applyFilter(_uiState.value.searchQuery)
        }
    }

    fun setContactsSearchEnabled(enabled: Boolean) {
        preferences.setContactsSearchEnabled(enabled)
        _uiState.update { it.copy(isContactsSearchEnabled = enabled) }
    }

    fun setCalculatorCardEnabled(enabled: Boolean) {
        preferences.setCalculatorCardEnabled(enabled)
        _uiState.update { it.copy(isCalculatorCardEnabled = enabled) }
    }

    fun setDinoWidgetEnabled(enabled: Boolean) {
        preferences.setDinoWidgetEnabled(enabled)
        _uiState.update { it.copy(isDinoWidgetEnabled = enabled) }
    }

    fun setNotesWidgetEnabled(enabled: Boolean) {
        preferences.setNotesWidgetEnabled(enabled)
        _uiState.update { it.copy(isNotesWidgetEnabled = enabled) }
    }

    fun setSwitchOnMusicPlayEnabled(enabled: Boolean) {
        preferences.setSwitchOnMusicPlayEnabled(enabled)
        _uiState.update { it.copy(isSwitchOnMusicPlayEnabled = enabled) }
    }

    fun setDefaultWidgetCardIndex(index: Int) {
        preferences.setDefaultWidgetCardIndex(index)
        _uiState.update { it.copy(defaultWidgetCardIndex = index) }
    }

    fun setDefaultMusicApp(pkg: String?) {
        preferences.setDefaultMusicPackage(pkg)
        _uiState.update { it.copy(defaultMusicApp = pkg) }
    }

    fun setDefaultCalendarApp(pkg: String?) {
        preferences.setDefaultCalendarPackage(pkg)
        _uiState.update { it.copy(defaultCalendarApp = pkg) }
    }

    fun setAmoledMode(enabled: Boolean) {
        preferences.setAmoledMode(enabled)
        val mode = if (enabled) "AMOLED" else "DARK"
        preferences.setThemeMode(mode)
        _uiState.update { it.copy(isAmoledMode = enabled, themeMode = mode) }
    }

    fun setThemeMode(mode: String) {
        preferences.setThemeMode(mode)
        val isNightNow = computeAutoNightNow(appContext)
        val isAmoled = mode.equals("AMOLED", ignoreCase = true) ||
            (mode.equals("AUTO", ignoreCase = true) && isNightNow)
        preferences.setAmoledMode(isAmoled)
        _uiState.update {
            it.copy(
                themeMode = mode,
                isAutoNightNow = isNightNow,
                isAmoledMode = isAmoled
            )
        }
    }

    fun refreshAutoTheme() {
        val isNightNow = computeAutoNightNow(appContext)
        _uiState.update { current ->
            val isAmoled = if (current.themeMode.equals("AUTO", ignoreCase = true)) {
                isNightNow
            } else {
                current.isAmoledMode
            }
            current.copy(
                isAutoNightNow = isNightNow,
                isAmoledMode = isAmoled
            )
        }
    }

    private fun computeAutoNightNow(context: Context): Boolean {
        val hour = runCatching {
            java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        }.getOrDefault(12)
        val isNightByClock = hour < 6 || hour >= 18
        val nightModeFlags = context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
        val isSystemDark = nightModeFlags == android.content.res.Configuration.UI_MODE_NIGHT_YES
        return isNightByClock || isSystemDark
    }

    fun setHomeWallpaperBlur(percent: Int) {
        preferences.setHomeWallpaperBlur(percent)
        _uiState.update { it.copy(homeWallpaperBlur = percent, homeWallpaperDimming = percent) }
    }

    fun setHomeWallpaperDimming(percent: Int) = setHomeWallpaperBlur(percent)

    fun setLeftScreenMode(mode: String) {
        preferences.setLeftScreenMode(mode)
        if (mode == "feed" && !_uiState.value.isFeedEnabled) {
            preferences.setFeedEnabled(true)
            _uiState.update { it.copy(leftScreenMode = mode, isFeedEnabled = true) }
        } else {
            _uiState.update { it.copy(leftScreenMode = mode) }
        }
    }

    fun setLateralPanelTab(tab: Int) {
        _uiState.update { it.copy(lateralPanelTab = tab.coerceIn(0, 1)) }
    }

    fun setDrawerGlassEnabled(enabled: Boolean) {
        preferences.setDrawerGlassEnabled(enabled)
        _uiState.update { it.copy(isDrawerGlassEnabled = enabled) }
    }

    fun setDrawerGlassOpacity(percent: Int) {
        preferences.setDrawerGlassOpacity(percent)
        _uiState.update { it.copy(drawerGlassOpacity = percent) }
    }

    fun setSearchBarOpacity(percent: Int) {
        preferences.setSearchBarOpacity(percent)
        _uiState.update { it.copy(searchBarOpacity = percent) }
    }

    fun setLiquidGlassEnabled(enabled: Boolean) {
        preferences.setLiquidGlassEnabled(enabled)
        _uiState.update { it.copy(isLiquidGlassEnabled = enabled) }
    }

    // Controles de Mídia Reais
    fun togglePlayPauseMedia() {
        TesseraMediaService.togglePlayPause()
    }

    fun skipNextMedia() {
        TesseraMediaService.skipNext()
    }

    fun skipPreviousMedia() {
        TesseraMediaService.skipPrevious()
    }

    fun seekToMedia(positionMs: Long) {
        TesseraMediaService.seekTo(positionMs)
    }

    fun setGreetingUserName(name: String) {
        preferences.setGreetingUserName(name)
        _uiState.update { it.copy(greetingUserName = name) }
    }

    fun launchDefaultMusicApp() {
        val targetPkg = _uiState.value.defaultMusicApp ?: "com.spotify.music"
        val result = appRepository.launchApp(targetPkg)
        if (result.isFailure) {
            // Se o app padrão não abrir, tenta qualquer app de música disponível
            val musicApp = allApps.firstOrNull {
                TesseraMediaService.KNOWN_MUSIC_PACKAGES.contains(it.packageName)
            }
            if (musicApp != null) {
                appRepository.launchApp(musicApp.packageName)
            }
        }
    }

    fun launchCalendarApp() {
        calendarHelper.openCalendar(_uiState.value.defaultCalendarApp)
    }

    // Notificações Comuns & Hub
    fun dismissNotification(key: String) {
        TesseraMediaService.dismissNotification(key)
    }

    fun dismissAllNotifications() {
        TesseraMediaService.dismissAllNotifications()
    }

    fun openNotificationsHub() {
        _uiState.update { it.copy(isNotificationsHubOpen = true) }
    }

    fun closeNotificationsHub() {
        _uiState.update { it.copy(isNotificationsHubOpen = false) }
    }

    fun openWidgetPicker(filterPackage: String? = null) {
        _uiState.update { it.copy(isWidgetPickerOpen = true, widgetPickerFilterPackage = filterPackage) }
    }

    fun closeWidgetPicker() {
        _uiState.update { it.copy(isWidgetPickerOpen = false, widgetPickerFilterPackage = null) }
    }

    fun handleBackPress(): Boolean {
        val state = _uiState.value
        return when {
            state.voiceAssistantState.isOpen -> {
                closeVoiceAssistant()
                true
            }
            state.isSafeModeRecoveryOpen -> {
                dismissSafeModeRecovery()
                true
            }
            state.proUpgradeFeatureName != null -> {
                dismissProUpgradeDialog()
                true
            }
            state.shouldShowOnboarding -> {
                if (state.isReplayingOnboarding) {
                    completeOnboarding()
                }
                true
            }
            state.isWidgetPickerOpen -> {
                closeWidgetPicker()
                true
            }
            state.isPhotoStandByOpen -> {
                closePhotoStandBy()
                true
            }
            state.isNotificationsHubOpen -> {
                closeNotificationsHub()
                true
            }
            state.isSettingsOpen -> {
                navigateBackSettings()
                true
            }
            state.searchQuery.isNotEmpty() -> {
                onSearchQueryChange("")
                true
            }
            state.isDrawerOpen -> {
                closeDrawer()
                true
            }
            state.isSearchExpanded -> {
                collapseSearch()
                true
            }
            else -> false // Home limpa, consome evento
        }
    }

    fun launchApp(app: AppInfo): Result<Unit> {
        val result = if (app.isShortcut) {
            if (!app.shortcutId.isNullOrBlank()) {
                appRepository.launchShortcut(app.packageName, app.shortcutId, app.userSerialNumber)
            } else if (!app.shortcutIntentUri.isNullOrBlank()) {
                appRepository.launchShortcutIntent(app.shortcutIntentUri)
            } else {
                appRepository.launchApp(app)
            }
        } else {
            appRepository.launchApp(app)
        }
        if (result.isSuccess) {
            collapseSearch()
            viewModelScope.launch(Dispatchers.IO) {
                contextualPredictor.recordAppLaunch(app.packageName, appContext)
                refreshPredictedApps()
            }
        }
        return result
    }

    fun launchApp(packageName: String): Result<Unit> {
        val matchingApp = allApps.firstOrNull { it.packageName == packageName }
        return if (matchingApp != null) {
            launchApp(matchingApp)
        } else {
            val result = appRepository.launchApp(packageName)
            if (result.isSuccess) {
                collapseSearch()
                viewModelScope.launch(Dispatchers.IO) {
                    contextualPredictor.recordAppLaunch(packageName, appContext)
                    refreshPredictedApps()
                }
            }
            result
        }
    }

    fun removePinnedShortcut(app: AppInfo) {
        viewModelScope.launch(Dispatchers.IO) {
            val manager = com.tessera.launcher.data.helper.PinnedShortcutManager.getInstance(appContext)
            manager.removeShortcut(app.packageName, app.shortcutId)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !app.shortcutId.isNullOrBlank()) {
                val launcherApps = appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? android.content.pm.LauncherApps
                if (launcherApps?.hasShortcutHostPermission() == true) {
                    try {
                        val remainingIds = manager.getPinnedShortcuts()
                            .filter { it.packageName == app.packageName }
                            .map { it.id }
                        launcherApps.pinShortcuts(app.packageName, remainingIds, android.os.Process.myUserHandle())
                    } catch (_: Exception) {}
                }
            }
            reloadApps()
        }
    }

    fun reloadApps() {
        observeInstalledApps()
    }

    // Ações Rápidas (Quick Settings)
    fun toggleTorch() {
        quickSettingsHelper.toggleTorch()
    }

    fun openWifiSettings() {
        quickSettingsHelper.openWifiSettings()
    }

    fun openBluetoothSettings() {
        quickSettingsHelper.openBluetoothSettings()
    }

    fun cycleRingerMode() {
        quickSettingsHelper.cycleRingerMode()
    }

    // Busca e Chamada de Contatos
    fun checkContactsPermission() {
        val hasPerm = contactSearchHelper.hasContactsPermission()
        _uiState.update { it.copy(hasContactsPermission = hasPerm) }
    }

    fun setContactsPermissionGranted(granted: Boolean) {
        _uiState.update { it.copy(hasContactsPermission = granted) }
        if (granted && _uiState.value.searchQuery.isNotBlank()) {
            val contacts = contactSearchHelper.searchContacts(_uiState.value.searchQuery)
            _uiState.update { it.copy(matchingContacts = contacts) }
        }
    }

    fun callContact(phoneNumber: String) {
        contactSearchHelper.callContact(phoneNumber)
    }

    // Gestão de Tarefas e Notas
    fun addNoteTask(text: String) {
        val current = _uiState.value.notesTasks.toMutableList()
        val nextId = (current.maxOfOrNull { it.id } ?: 0L) + 1L
        current.add(NoteTask(id = nextId, text = text, isDone = false))
        preferences.setNotesRaw(serializeNotes(current))
        _uiState.update { it.copy(notesTasks = current) }
        refreshSmartGlance()
    }

    fun toggleNoteTask(id: Long) {
        val current = _uiState.value.notesTasks.map { task ->
            if (task.id == id) task.copy(isDone = !task.isDone) else task
        }
        preferences.setNotesRaw(serializeNotes(current))
        _uiState.update { it.copy(notesTasks = current) }
        refreshSmartGlance()
    }

    fun removeNoteTask(id: Long) {
        val current = _uiState.value.notesTasks.filterNot { it.id == id }
        preferences.setNotesRaw(serializeNotes(current))
        _uiState.update { it.copy(notesTasks = current) }
        refreshSmartGlance()
    }

    // Estilo e Pacotes de Ícones
    fun setIconShape(shape: String) {
        preferences.setIconShape(shape)
        _uiState.update { it.copy(iconShape = shape) }
    }

    fun setSelectedIconPack(packageName: String?) {
        preferences.setSelectedIconPack(packageName)
        _uiState.update { it.copy(selectedIconPack = packageName) }
        appRepository.iconPackHelper.invalidateCache()
        reloadAppsWithIconPack(packageName)
    }

    fun getInstalledIconPacks(): List<IconPackInfo> {
        return appRepository.iconPackHelper.getInstalledIconPacks()
    }

    // Barra de Status do Sistema
    fun setShowStatusBarEnabled(enabled: Boolean) {
        preferences.setShowStatusBarEnabled(enabled)
        _uiState.update { it.copy(isShowStatusBarEnabled = enabled) }
    }

    // Gestão de Pastas
    fun createFolder(name: String, appPackages: List<String> = emptyList()) {
        val safeName = name.replace(":::", " ").replace(";;;", " ").trim()
        if (safeName.isEmpty()) return
        val current = _uiState.value.appFolders.toMutableList()
        val nextId = (current.maxOfOrNull { it.id } ?: 0L) + 1L
        current.add(AppFolder(id = nextId, name = safeName, packageNames = appPackages.distinct()))
        preferences.setFoldersRaw(serializeFolders(current))
        _uiState.update { it.copy(appFolders = current) }
    }

    fun updateFolder(id: Long, name: String, appPackages: List<String>) {
        val safeName = name.replace(":::", " ").replace(";;;", " ").trim()
        if (safeName.isEmpty()) return
        val current = _uiState.value.appFolders.toMutableList()
        val index = current.indexOfFirst { it.id == id }
        if (index != -1) {
            current[index] = current[index].copy(name = safeName, packageNames = appPackages.distinct())
            preferences.setFoldersRaw(serializeFolders(current))
            _uiState.update { it.copy(appFolders = current) }
        }
    }

    fun renameFolder(id: Long, newName: String) {
        val folder = _uiState.value.appFolders.find { it.id == id } ?: return
        updateFolder(id = id, name = newName, appPackages = folder.packageNames)
    }

    fun removeFolder(id: Long) {
        val current = _uiState.value.appFolders.filterNot { it.id == id }
        preferences.setFoldersRaw(serializeFolders(current))
        _uiState.update { it.copy(appFolders = current) }
    }

    fun dismissLockGestureSetupDialog() {
        _uiState.update { it.copy(isLockGestureSetupDialogOpen = false) }
    }

    fun dismissNotificationGesturePrompt() {
        _uiState.update { it.copy(notificationGesturePromptAction = null) }
    }

    private fun tryExpandSystemStatusBar(methodName: String, context: Context): Boolean {
        return try {
            val statusBarService = context.getSystemService("statusbar") ?: return false
            val statusBarManager = Class.forName("android.app.StatusBarManager")
            val method = statusBarManager.getMethod(methodName)
            method.invoke(statusBarService)
            // No Android 12+, reflection em StatusBarManager costuma ser ignorada silenciosamente pelo sistema sem lançar Exception
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S
        } catch (_: Exception) {
            false
        }
    }

    fun executeGestureAction(actionKey: String, context: Context) {
        when {
            actionKey == "launcher_settings" -> openSettings()
            actionKey == "system_settings" -> {
                runCatching {
                    context.startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS).apply {
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                }
            }
            actionKey == "toggle_torch" -> toggleTorch()
            actionKey == "standby_mode" -> {
                requirePro("Modo StandBy Pro") { openPhotoStandBy() }
            }
            actionKey == "open_notifications_hub" -> {
                requirePro("Hub de Notificações") { openNotificationsHub() }
            }
            actionKey == "notifications" -> {
                val res = GestureFallbackResolver.resolveSystemShade(
                    tryLegacyStatusBarReflection = { tryExpandSystemStatusBar("expandNotificationsPanel", context) }
                )
                if (res == GestureFallbackResolver.SystemShadeResolution.NEEDS_SETUP) {
                    _uiState.update { it.copy(notificationGesturePromptAction = "notifications") }
                }
            }
            actionKey == "quick_settings" -> {
                val res = GestureFallbackResolver.resolveSystemShade(
                    tryLegacyStatusBarReflection = { tryExpandSystemStatusBar("expandSettingsPanel", context) }
                )
                if (res == GestureFallbackResolver.SystemShadeResolution.NEEDS_SETUP) {
                    _uiState.update { it.copy(notificationGesturePromptAction = "quick_settings") }
                }
            }
            actionKey == "open_keyboard" -> {
                expandSearch()
                openDrawer()
            }
            actionKey == "lock_screen" -> {
                val res = GestureFallbackResolver.resolveLockScreen(
                    tryDeviceAdminLock = { TesseraDeviceAdminReceiver.lockNow(context) }
                )
                if (res == GestureFallbackResolver.LockResolution.NEEDS_SETUP) {
                    _uiState.update { it.copy(isLockGestureSetupDialogOpen = true) }
                }
            }
            actionKey == "open_feed" -> {
                requirePro("Tela Lateral (−1)") {
                    if (_uiState.value.leftScreenMode == "disabled") {
                        setLeftScreenMode("feed")
                    }
                    openFeed(initialTab = 1)
                }
            }
            actionKey == "open_widgets" -> {
                requirePro("Tela Lateral (−1)") {
                    if (_uiState.value.leftScreenMode == "disabled") {
                        setLeftScreenMode("widgets")
                    }
                    openFeed(initialTab = 0)
                }
            }
            actionKey == "ai_search" -> {
                if (_uiState.value.isMasterAccess) {
                    expandSearch()
                    openDrawer()
                    onSearchQueryChange("@ai ")
                } else {
                    expandSearch()
                    openDrawer()
                }
            }
            actionKey == "tessera_voice" -> {
                if (_uiState.value.isMasterAccess && _uiState.value.isVoiceAssistantEnabled) {
                    openVoiceAssistant(context)
                }
            }
            actionKey.startsWith("app:") -> {
                val pkg = actionKey.removePrefix("app:")
                launchApp(pkg)
            }
            actionKey.startsWith("shortcut:") -> {
                val parts = actionKey.removePrefix("shortcut:").split(":::")
                if (parts.size >= 2) {
                    launchShortcut(parts[0], parts[1])
                }
            }
        }
    }

    // Gestão de Comandos (Exclusivo Master)
    fun removeCommand(id: String) {
        if (!_uiState.value.isMasterAccess) return
        val current = _uiState.value.commandsList.filterNot { it.id == id }
        preferences.setCommandsRaw(serializeCommands(current))
        _uiState.update { it.copy(commandsList = current) }
    }

    fun addCommand(title: String, prefix: String, iconType: String = "tasks") {
        if (!_uiState.value.isMasterAccess) return
        val current = _uiState.value.commandsList.toMutableList()
        val cleanPrefix = if (prefix.startsWith("@")) prefix else "@$prefix"
        current.add(
            CommandItem(
                id = "cmd_${System.currentTimeMillis()}",
                title = title,
                prefix = cleanPrefix,
                iconType = iconType
            )
        )
        preferences.setCommandsRaw(serializeCommands(current))
        _uiState.update { it.copy(commandsList = current) }
    }

    fun editCommand(id: String, newTitle: String, newPrefix: String) {
        if (!_uiState.value.isMasterAccess) return
        val symbol = _uiState.value.commandActivationSymbol.ifBlank { "@" }
        val cleanPrefix = if (newPrefix.startsWith(symbol) || newPrefix.startsWith("@") || newPrefix.startsWith("/") || newPrefix.startsWith("#") || newPrefix.startsWith("!")) {
            newPrefix
        } else {
            "$symbol$newPrefix"
        }
        val current = _uiState.value.commandsList.map { cmd ->
            if (cmd.id == id) cmd.copy(title = newTitle, prefix = cleanPrefix) else cmd
        }
        preferences.setCommandsRaw(serializeCommands(current))
        _uiState.update { it.copy(commandsList = current) }
    }

    fun setCommandActivationSymbol(symbol: String) {
        if (!_uiState.value.isMasterAccess) return
        preferences.setCommandActivationSymbol(symbol)
        _uiState.update { it.copy(commandActivationSymbol = symbol) }
    }

    // Gestão de Gestos
    fun setDoubleTapEnabled(enabled: Boolean) {
        preferences.setDoubleTapEnabled(enabled)
        _uiState.update { it.copy(isDoubleTapEnabled = enabled) }
    }
    fun setDoubleTapAction(action: String) {
        preferences.setDoubleTapAction(action)
        _uiState.update { it.copy(doubleTapAction = action) }
    }
    fun setHoldEnabled(enabled: Boolean) {
        preferences.setHoldEnabled(enabled)
        _uiState.update { it.copy(isHoldEnabled = enabled) }
    }
    fun setHoldAction(action: String) {
        preferences.setHoldAction(action)
        _uiState.update { it.copy(holdAction = action) }
    }
    fun setSwipeDownEnabled(enabled: Boolean) {
        preferences.setSwipeDownEnabled(enabled)
        _uiState.update { it.copy(isSwipeDownEnabled = enabled) }
    }
    fun setSwipeDownAction(action: String) {
        preferences.setSwipeDownAction(action)
        _uiState.update { it.copy(swipeDownAction = action) }
    }
    fun setSwipeUpEnabled(enabled: Boolean) {
        preferences.setSwipeUpEnabled(enabled)
        _uiState.update { it.copy(isSwipeUpEnabled = enabled) }
    }
    fun setSwipeUpAction(action: String) {
        preferences.setSwipeUpAction(action)
        _uiState.update { it.copy(swipeUpAction = action) }
    }
    fun setSwipeLeftEnabled(enabled: Boolean) {
        preferences.setSwipeLeftEnabled(enabled)
        _uiState.update { it.copy(isSwipeLeftEnabled = enabled) }
    }
    fun setSwipeLeftAction(action: String) {
        preferences.setSwipeLeftAction(action)
        _uiState.update { it.copy(swipeLeftAction = action) }
    }
    fun setSwipeRightEnabled(enabled: Boolean) {
        preferences.setSwipeRightEnabled(enabled)
        _uiState.update { it.copy(isSwipeRightEnabled = enabled) }
    }
    fun setSwipeRightAction(action: String) {
        preferences.setSwipeRightAction(action)
        _uiState.update { it.copy(swipeRightAction = action) }
    }

    // Gestos com Dois Dedos
    fun setSwipeDownTwoFingersEnabled(enabled: Boolean) {
        preferences.setSwipeDownTwoFingersEnabled(enabled)
        _uiState.update { it.copy(isSwipeDownTwoFingersEnabled = enabled) }
    }
    fun setSwipeDownTwoFingersAction(action: String) {
        preferences.setSwipeDownTwoFingersAction(action)
        _uiState.update { it.copy(swipeDownTwoFingersAction = action) }
    }
    fun setSwipeUpTwoFingersEnabled(enabled: Boolean) {
        preferences.setSwipeUpTwoFingersEnabled(enabled)
        _uiState.update { it.copy(isSwipeUpTwoFingersEnabled = enabled) }
    }
    fun setSwipeUpTwoFingersAction(action: String) {
        preferences.setSwipeUpTwoFingersAction(action)
        _uiState.update { it.copy(swipeUpTwoFingersAction = action) }
    }
    fun setPinchInEnabled(enabled: Boolean) {
        preferences.setPinchInEnabled(enabled)
        _uiState.update { it.copy(isPinchInEnabled = enabled) }
    }
    fun setPinchInAction(action: String) {
        preferences.setPinchInAction(action)
        _uiState.update { it.copy(pinchInAction = action) }
    }
    fun setPinchOutEnabled(enabled: Boolean) {
        preferences.setPinchOutEnabled(enabled)
        _uiState.update { it.copy(isPinchOutEnabled = enabled) }
    }
    fun setPinchOutAction(action: String) {
        preferences.setPinchOutAction(action)
        _uiState.update { it.copy(pinchOutAction = action) }
    }
    fun setDoubleFingerTapEnabled(enabled: Boolean) {
        preferences.setDoubleFingerTapEnabled(enabled)
        _uiState.update { it.copy(isDoubleFingerTapEnabled = enabled) }
    }
    fun setDoubleFingerTapAction(action: String) {
        preferences.setDoubleFingerTapAction(action)
        _uiState.update { it.copy(doubleFingerTapAction = action) }
    }

    // Efeito de Expansão Estilo Gemini
    fun setGeminiGlowEnabled(enabled: Boolean) {
        if (!_uiState.value.isMasterAccess) return
        preferences.setGeminiGlowEnabled(enabled)
        _uiState.update { it.copy(isGeminiGlowEnabled = enabled) }
    }

    // Busca em Apps
    fun toggleInAppSearchPackage(pkg: String) {
        val current = _uiState.value.inAppSearchPackages.toMutableSet()
        if (current.contains(pkg)) current.remove(pkg) else current.add(pkg)
        preferences.setInAppSearchPackages(current)
        _uiState.update { it.copy(inAppSearchPackages = current) }
    }

    // Apps Ocultos & PIN (PBKDF2-HMAC-SHA256 + Backoff Exponencial)
    fun setHiddenAppsPin(pin: String) {
        preferences.setHiddenAppsPin(pin)
        _uiState.update { it.copy(hiddenAppsPin = preferences.getHiddenAppsPin()) }
    }

    fun toggleHiddenApp(pkg: String) {
        val current = _uiState.value.hiddenAppsPackages.toMutableSet()
        val isRemoving = current.contains(pkg)
        if (!isRemoving && !preferences.hasHiddenAppsPin()) {
            return
        }
        if (isRemoving) current.remove(pkg) else current.add(pkg)
        preferences.setHiddenAppsPackages(current)
        _uiState.update { it.copy(hiddenAppsPackages = current) }
        syncFilteredNotifications()
        applyFilter(_uiState.value.searchQuery)
        refreshPredictedApps()
    }

    fun checkHiddenAppsPinSilent(candidate: String): Boolean {
        return preferences.verifyHiddenAppsPin(candidate, recordFailureOnMismatch = false)
    }

    fun getPinLockoutRemainingSeconds(): Int {
        val ms = preferences.getPinLockoutRemainingMs()
        return if (ms <= 0L) 0 else ((ms + 999L) / 1000L).toInt()
    }

    fun unlockHiddenAppsWithPin(pin: String): Boolean {
        if (!preferences.hasHiddenAppsPin() || preferences.verifyHiddenAppsPin(pin, recordFailureOnMismatch = true)) {
            _uiState.update { it.copy(isPinUnlocked = true) }
            syncFilteredNotifications()
            applyFilter(_uiState.value.searchQuery)
            return true
        }
        return false
    }

    fun unlockHiddenAppsWithBiometrics() {
        _uiState.update { it.copy(isPinUnlocked = true) }
        syncFilteredNotifications()
        applyFilter(_uiState.value.searchQuery)
    }

    fun lockHiddenApps() {
        _uiState.update { it.copy(isPinUnlocked = false) }
        syncFilteredNotifications()
        applyFilter(_uiState.value.searchQuery)
    }

    // Ícones Customizados Individuais
    fun setCustomAppIcon(packageName: String, iconPackPackage: String?) {
        val current = _uiState.value.customAppIcons.toMutableMap()
        if (iconPackPackage.isNullOrBlank()) {
            current.remove(packageName)
        } else {
            current[packageName] = iconPackPackage
        }
        preferences.setCustomAppIconsRaw(serializeCustomIcons(current))
        _uiState.update { it.copy(customAppIcons = current) }
        reloadAppsWithIconPack(preferences.getSelectedIconPack())
    }

    fun removeCustomAppIcon(packageName: String) {
        setCustomAppIcon(packageName, null)
    }

    // Atalhos de Aplicativos (com suporte a Work Profile)
    fun getAppShortcuts(packageName: String, userSerialNumber: Long = 0L) =
        appRepository.getAppShortcuts(packageName, userSerialNumber)

    fun launchShortcut(packageName: String, shortcutId: String, userSerialNumber: Long = 0L) =
        appRepository.launchShortcut(packageName, shortcutId, userSerialNumber)

    // Customização Avançada
    fun setSearchBarStyle(style: String) {
        val normalized = SearchBarStyleCatalog.normalize(style)
        val option = SearchBarStyleCatalog.find(normalized)
        val apply = {
            preferences.setSearchBarStyle(normalized)
            _uiState.update { it.copy(searchBarStyle = normalized) }
        }
        if (option?.isPro == true) {
            requirePro("Barra ${option.title}", apply)
        } else {
            apply()
        }
    }

    fun setSearchBarTextType(type: String) {
        preferences.setSearchBarTextType(type)
        _uiState.update { it.copy(searchBarTextType = type) }
    }

    fun setSearchBarCustomText(text: String) {
        preferences.setSearchBarCustomText(text)
        _uiState.update { it.copy(searchBarCustomText = text) }
    }

    fun setFontFamilyType(type: String) {
        preferences.setFontFamilyType(type)
        _uiState.update { it.copy(fontFamilyType = type) }
    }

    fun setCustomFontPath(path: String) {
        preferences.setCustomFontPath(path)
        _uiState.update { it.copy(customFontPath = path) }
    }

    fun setHomeClockStyle(style: String) {
        val normalized = HomeClockCatalog.normalize(style)
        val option = HomeClockCatalog.find(normalized)
        val apply = {
            preferences.setHomeClockStyle(normalized)
            _uiState.update { it.copy(homeClockStyle = normalized) }
        }
        if (option?.isPro == true) {
            requirePro("Relógio ${option.title}", apply)
        } else {
            apply()
        }
    }

    fun setAccentColor(accentColor: String) {
        preferences.setAccentColor(accentColor)
        _uiState.update { it.copy(accentColorName = accentColor) }
    }

    fun setBiometricUnlockEnabled(enabled: Boolean) {
        preferences.setBiometricUnlockEnabled(enabled)
        _uiState.update { it.copy(isBiometricUnlockEnabled = enabled) }
    }

    // Fase 3: Smart Stacks e Tempo de Tela
    fun refreshScreenTime() {
        viewModelScope.launch(Dispatchers.IO) {
            val info = screenTimeHelper.getDailyScreenTime()
            val hasPerm = screenTimeHelper.hasUsagePermission()
            _uiState.update { it.copy(screenTimeInfo = info, hasUsageAccessPermission = hasPerm) }
        }
    }

    fun setSmartStackRotateEnabled(enabled: Boolean) {
        preferences.setSmartStackRotateEnabled(enabled)
        _uiState.update { it.copy(isSmartStackRotateEnabled = enabled) }
    }

    fun setScreenTimeWidgetEnabled(enabled: Boolean) {
        preferences.setScreenTimeWidgetEnabled(enabled)
        _uiState.update { it.copy(isScreenTimeWidgetEnabled = enabled) }
        if (enabled) {
            refreshScreenTime()
        }
    }

    fun setSystemWallpaperEnabled(enabled: Boolean) {
        preferences.setSystemWallpaperEnabled(enabled)
        _uiState.update { it.copy(isSystemWallpaperEnabled = enabled) }
        if (enabled && _wallpaperBitmap.value == null) {
            loadWallpaper()
        }
    }

    fun loadWallpaper() {
        viewModelScope.launch(Dispatchers.IO) {
            val path = preferences.getCustomWallpaperPath()
            if (!path.isNullOrBlank()) {
                val file = File(path)
                if (file.exists() && file.length() > 0) {
                    val bitmap = decodeSampledBitmap(file.absolutePath, appContext)
                    if (bitmap != null) {
                        _wallpaperBitmap.value = bitmap
                        return@launch
                    }
                }
            }
            // Fallback: tenta ler o papel de parede do sistema se o Android permitir
            val systemBitmap = loadSystemWallpaperFallback(appContext)
            _wallpaperBitmap.value = systemBitmap
        }
    }

    private fun loadSystemWallpaperFallback(context: Context): Bitmap? {
        return try {
            val wm = WallpaperManager.getInstance(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val fileBitmap = runCatching {
                    wm.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)?.use { pfd ->
                        BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor)
                    }
                }.getOrNull()
                if (fileBitmap != null) return fileBitmap
            }
            val drawable = wm.drawable ?: wm.peekDrawable() ?: return null
            val w = drawable.intrinsicWidth.coerceAtLeast(1)
            val h = drawable.intrinsicHeight.coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    private fun decodeSampledBitmap(filePath: String, context: Context): Bitmap? {
        return try {
            val metrics = context.resources.displayMetrics
            val reqWidth = metrics.widthPixels.coerceAtLeast(1080)
            val reqHeight = metrics.heightPixels.coerceAtLeast(1920)

            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(filePath, options)

            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
            options.inJustDecodeBounds = false
            options.inPreferredConfig = Bitmap.Config.ARGB_8888

            BitmapFactory.decodeFile(filePath, options)
        } catch (_: Throwable) {
            null
        }
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    fun setCustomWallpaper(uri: Uri, context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val targetFile = File(context.filesDir, "custom_wallpaper.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        input.copyTo(output)
                    }
                }
                preferences.setCustomWallpaperPath(targetFile.absolutePath)
                preferences.setSystemWallpaperEnabled(true)

                val bitmap = decodeSampledBitmap(targetFile.absolutePath, context)
                _wallpaperBitmap.value = bitmap
                _uiState.update {
                    it.copy(
                        customWallpaperPath = targetFile.absolutePath,
                        isSystemWallpaperEnabled = true
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("MainViewModel", "Erro ao salvar papel de parede customizado", e)
            }
        }
    }

    fun clearCustomWallpaper(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val targetFile = File(context.filesDir, "custom_wallpaper.jpg")
                if (targetFile.exists()) {
                    targetFile.delete()
                }
            } catch (_: Exception) {}
            preferences.setCustomWallpaperPath(null)
            val fallback = loadSystemWallpaperFallback(context)
            _wallpaperBitmap.value = fallback
            _uiState.update { it.copy(customWallpaperPath = null) }
        }
    }

    fun applyCustomWallpaperToSystem(context: Context): Boolean {
        return try {
            val bitmap = _wallpaperBitmap.value ?: return false
            val wm = WallpaperManager.getInstance(context)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                wm.setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
            } else {
                wm.setBitmap(bitmap)
            }
            true
        } catch (e: Exception) {
            android.util.Log.e("MainViewModel", "Erro ao aplicar wallpaper ao sistema", e)
            false
        }
    }

    fun setSolidWallpaperColor(hex: String) {
        preferences.setSolidWallpaperColor(hex)
        _uiState.update { it.copy(solidWallpaperColor = hex) }
    }

    fun setSolidWallpaperTarget(target: String) {
        preferences.setSolidWallpaperTarget(target)
        _uiState.update { it.copy(solidWallpaperTarget = target) }
    }

    fun applySolidWallpaper(colorHex: String, target: String, context: Context) {
        setSolidWallpaperColor(colorHex)
        setSolidWallpaperTarget(target)
        try {
            val wallpaperManager = android.app.WallpaperManager.getInstance(context)
            val color = android.graphics.Color.parseColor(colorHex)
            val bitmap = android.graphics.Bitmap.createBitmap(1080, 1920, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            canvas.drawColor(color)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                val flag = when (target) {
                    "home" -> android.app.WallpaperManager.FLAG_SYSTEM
                    "lock" -> android.app.WallpaperManager.FLAG_LOCK
                    else -> android.app.WallpaperManager.FLAG_SYSTEM or android.app.WallpaperManager.FLAG_LOCK
                }
                wallpaperManager.setBitmap(bitmap, null, true, flag)
            } else {
                wallpaperManager.setBitmap(bitmap)
            }
        } catch (_: Exception) {
        }
    }

    fun importCustomFont(uri: android.net.Uri, context: Context) {
        viewModelScope.launch {
            try {
                val fontsDir = java.io.File(context.filesDir, "fonts")
                if (!fontsDir.exists()) fontsDir.mkdirs()
                val destFile = java.io.File(fontsDir, "custom_font_${System.currentTimeMillis()}.ttf")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                if (destFile.exists() && destFile.length() > 0) {
                    setCustomFontPath(destFile.absolutePath)
                    setFontFamilyType("custom")
                }
            } catch (_: Exception) {
            }
        }
    }

    fun setThemedIconsEnabled(enabled: Boolean) {
        preferences.setThemedIconsEnabled(enabled)
        _uiState.update { it.copy(isThemedIconsEnabled = enabled) }
    }

    fun setHideAppLabelsEnabled(enabled: Boolean) {
        preferences.setHideAppLabelsEnabled(enabled)
        _uiState.update { it.copy(isHideAppLabelsEnabled = enabled) }
    }

    fun setSelectedLanguage(lang: String) {
        preferences.setSelectedLanguage(lang)
        _uiState.update { it.copy(selectedLanguage = lang) }
    }

    fun setLanguageModalOpen(open: Boolean) {
        _uiState.update { it.copy(isLanguageModalOpen = open) }
    }

    fun refreshAllPermissions(context: Context) {
        val pm = context.packageManager
        val isDefault = try {
            val intent = android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_HOME)
            val resolve = pm.resolveActivity(intent, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
            resolve?.activityInfo?.packageName == context.packageName
        } catch (_: Exception) { false }

        val hasMusic = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.READ_MEDIA_AUDIO
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        } else {
            androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.READ_EXTERNAL_STORAGE
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        }

        val hasImages = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.READ_MEDIA_IMAGES
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        } else {
            androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.READ_EXTERNAL_STORAGE
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        }

        val hasUsage = screenTimeHelper.hasUsagePermission()
        val hasDeviceAdmin = TesseraDeviceAdminReceiver.isAdminActive(context)

        _uiState.update {
            it.copy(
                isDefaultLauncher = isDefault,
                hasMusicPermission = hasMusic,
                hasMediaImagesPermission = hasImages,
                hasDeviceAdminLock = hasDeviceAdmin,
                hasUsageAccessPermission = hasUsage,
                hasContactsPermission = contactSearchHelper.hasContactsPermission(),
                hasNotificationAccess = TesseraMediaService.isNotificationAccessGranted(context),
                hasLocationPermission = weatherHelper.hasLocationPermission(),
                hasRecordAudioPermission = voiceEngine.hasRecordAudioPermission()
            )
        }
        if (weatherHelper.hasLocationPermission()) {
            refreshWeather()
        }
    }

    fun refreshWeather(force: Boolean = true) {
        val now = System.currentTimeMillis()
        val weatherTtlMs = 15 * 60 * 1000L
        if (!force && _uiState.value.weatherInfo != null && (now - lastWeatherFetchTimeMs) < weatherTtlMs) {
            return
        }
        if (weatherFetchJob?.isActive == true && !force) return
        weatherFetchJob?.cancel()
        weatherFetchJob = viewModelScope.launch(Dispatchers.IO) {
            val hasPerm = weatherHelper.hasLocationPermission()
            _uiState.update { it.copy(hasLocationPermission = hasPerm, isWeatherLoading = true, weatherError = null) }
            val weather = weatherHelper.fetchWeather(isCelsius = _uiState.value.isWeatherCelsius)
            lastWeatherFetchTimeMs = System.currentTimeMillis()
            preferences.setCachedWeatherJson(weatherHelper.toJson(weather))
            _uiState.update { it.copy(weatherInfo = weather, isWeatherLoading = false, weatherError = null) }
            refreshSmartGlance()
        }
    }

    fun updateLocationPermission(hasPermission: Boolean) {
        _uiState.update { it.copy(hasLocationPermission = hasPermission) }
        if (hasPermission) {
            refreshWeather()
        }
    }

    fun setWeatherCelsius(isCelsius: Boolean) {
        preferences.setWeatherCelsius(isCelsius)
        _uiState.update { state ->
            val updatedWeather = state.weatherInfo?.copy(isCelsius = isCelsius)
            state.copy(
                isWeatherCelsius = isCelsius,
                weatherInfo = updatedWeather
            )
        }
    }

    private var citySearchJob: kotlinx.coroutines.Job? = null

    fun searchWeatherCities(query: String) {
        citySearchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(weatherCitySearchResults = emptyList(), isSearchingCities = false) }
            return
        }
        _uiState.update { it.copy(isSearchingCities = true) }
        citySearchJob = viewModelScope.launch {
            kotlinx.coroutines.delay(300)
            val results = weatherHelper.searchCities(query)
            _uiState.update { it.copy(weatherCitySearchResults = results, isSearchingCities = false) }
        }
    }

    fun selectCustomWeatherCity(city: com.tessera.launcher.data.helper.CitySearchResult) {
        preferences.setCustomWeatherLocation(city.displayLabel, city.latitude, city.longitude)
        preferences.setWeatherAutoLocation(false)
        _uiState.update {
            it.copy(
                isWeatherAutoLocation = false,
                customWeatherCity = city.displayLabel,
                weatherCitySearchResults = emptyList()
            )
        }
        refreshWeather()
    }

    fun setWeatherAutoLocation(enabled: Boolean) {
        preferences.setWeatherAutoLocation(enabled)
        _uiState.update { it.copy(isWeatherAutoLocation = enabled) }
        refreshWeather()
    }

    fun openWidgetConfig(type: WidgetConfigType) {
        _uiState.update { it.copy(activeWidgetConfigModal = type) }
    }

    fun closeWidgetConfig() {
        _uiState.update { it.copy(activeWidgetConfigModal = null) }
    }

    fun setBatteryWidgetStyle(style: String) {
        preferences.setBatteryWidgetStyle(style)
        _uiState.update { it.copy(batteryWidgetStyle = style) }
    }

    fun setMediaWidgetStyle(style: String) {
        preferences.setMediaWidgetStyle(style)
        _uiState.update { it.copy(mediaWidgetStyle = style) }
    }

    fun setNotesWidgetFilter(filter: String) {
        preferences.setNotesWidgetFilter(filter)
        _uiState.update { it.copy(notesWidgetFilter = filter) }
    }

    fun setCalendarHowFarAhead(days: Int) {
        preferences.setCalendarHowFarAhead(days)
        _uiState.update { it.copy(calendarHowFarAhead = days) }
    }

    fun setCalendarHideFinished(hide: Boolean) {
        preferences.setCalendarHideFinished(hide)
        _uiState.update { it.copy(calendarHideFinished = hide) }
    }

    fun setCalendarIs24hFormat(is24h: Boolean) {
        preferences.setCalendar24hFormat(is24h)
        _uiState.update { it.copy(calendarIs24hFormat = is24h) }
    }

    private fun normalizeString(text: String): String {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .lowercase()
    }

    // Tela Lateral (-1): Central de Widgets e/ou Feed Social
    fun warmUpLateralPanel() {
        if (!_uiState.value.hasProAccess || _uiState.value.leftScreenMode == "disabled") return
        if (_uiState.value.leftScreenMode == "widgets" || _uiState.value.leftScreenMode == "both") {
            refreshRamOnce()
            refreshPredictedApps()
            refreshWeather()
            refreshScreenTime()
            refreshCalendarAndPermissions()
        }
    }

    fun openFeed(initialTab: Int? = null) {
        if (_uiState.value.leftScreenMode == "disabled") return
        if (!_uiState.value.hasProAccess) {
            requirePro("Tela Lateral (−1)") {}
            return
        }
        dismissFirstGestureHint()
        _uiState.update { state ->
            state.copy(
                isFeedOpen = true,
                lateralPanelTab = initialTab ?: state.lateralPanelTab
            )
        }

        // Se o modo incluir o Feed Social e estiver ativado, carrega o feed
        if ((_uiState.value.leftScreenMode == "feed" || _uiState.value.leftScreenMode == "both") && _uiState.value.isFeedEnabled) {
            loadFeed()
        }

        // Se o modo incluir a Central de Widgets, atualiza os dados em tempo real dos widgets
        if (_uiState.value.leftScreenMode == "widgets" || _uiState.value.leftScreenMode == "both") {
            startRamObservation()
            refreshPredictedApps()
            refreshWeather(force = false)
            refreshScreenTime()
            refreshCalendarAndPermissions()
            refreshQuickSettingsStates()
        }
    }

    fun closeFeed() {
        stopRamObservation()
        _uiState.update { it.copy(isFeedOpen = false) }
    }

    fun loadFeed() {
        viewModelScope.launch {
            _uiState.update { it.copy(feedState = FeedState.Loading) }
            val result = feedRepository.fetchFeed()
            val newState = when (result) {
                is FeedResult.Success -> FeedState.Success(result.posts)
                is FeedResult.Empty -> FeedState.Empty
                is FeedResult.Error -> FeedState.Error(result.message)
            }
            _uiState.update { it.copy(feedState = newState) }
        }
    }

    fun refreshFeed() {
        viewModelScope.launch {
            _uiState.update { it.copy(feedState = FeedState.Loading) }
            val result = feedRepository.fetchFeed(forceRefresh = true)
            val newState = when (result) {
                is FeedResult.Success -> FeedState.Success(result.posts)
                is FeedResult.Empty -> FeedState.Empty
                is FeedResult.Error -> FeedState.Error(result.message)
            }
            _uiState.update { it.copy(feedState = newState) }
        }
    }

    fun setFeedEnabled(enabled: Boolean) {
        preferences.setFeedEnabled(enabled)
        _uiState.update { it.copy(isFeedEnabled = enabled) }
    }

    fun setFeedSubreddits(subs: List<String>) {
        preferences.setFeedSubreddits(subs)
        _uiState.update { it.copy(feedSubreddits = subs) }
    }

    fun setFeedBlueskyHandles(handles: List<String>) {
        preferences.setFeedBlueskyHandles(handles)
        _uiState.update { it.copy(feedBlueskyHandles = handles) }
    }

    fun addCustomRssSource(name: String, url: String) {
        val newSource = CustomRssSource(name = name.trim(), url = url.trim(), isEnabled = true)
        preferences.addCustomRssSource(newSource)
        _uiState.update { it.copy(customRssSources = preferences.getCustomRssSources()) }
        refreshFeed()
    }

    fun removeCustomRssSource(id: String) {
        preferences.removeCustomRssSource(id)
        _uiState.update { it.copy(customRssSources = preferences.getCustomRssSources()) }
        refreshFeed()
    }

    fun toggleCustomRssSource(id: String) {
        preferences.toggleCustomRssSource(id)
        _uiState.update { it.copy(customRssSources = preferences.getCustomRssSources()) }
        refreshFeed()
    }

    fun addHostedWidgetId(id: Int) {
        preferences.addHostedWidgetId(id)
        _uiState.update { it.copy(hostedWidgetIds = preferences.getHostedWidgetIds()) }
    }

    fun removeHostedWidgetId(id: Int) {
        preferences.removeHostedWidgetId(id)
        _uiState.update {
            it.copy(
                hostedWidgetIds = preferences.getHostedWidgetIds(),
                hostedWidgetHeights = preferences.getHostedWidgetHeights()
            )
        }
    }

    fun updateHostedWidgetHeight(widgetId: Int, heightDp: Int) {
        preferences.setHostedWidgetHeight(widgetId, heightDp)
        _uiState.update {
            it.copy(hostedWidgetHeights = preferences.getHostedWidgetHeights())
        }
    }

    fun toggleFeedSource(source: FeedSource) {
        val current = _uiState.value.feedEnabledSources.toMutableSet()
        if (current.contains(source)) {
            if (current.size > 1) current.remove(source)
        } else {
            current.add(source)
        }
        preferences.setFeedEnabledSources(current.map { it.name }.toSet())
        _uiState.update { it.copy(feedEnabledSources = current) }
    }

    fun setFeedEnabledSources(sources: Set<String>) {
        preferences.setFeedEnabledSources(sources)
        val enumSources = sources.mapNotNull {
            try { FeedSource.valueOf(it) } catch (_: Exception) { null }
        }.toSet()
        _uiState.update { it.copy(feedEnabledSources = enumSources) }
    }

    fun setFeedAiSummariesEnabled(enabled: Boolean) {
        if (!_uiState.value.isMasterAccess) return
        preferences.setFeedAiSummariesEnabled(enabled)
        _uiState.update { it.copy(isFeedAiSummariesEnabled = enabled) }
    }

    fun handleFeedBackPress(): Boolean {
        if (_uiState.value.isFeedOpen) {
            closeFeed()
            return true
        }
        return false
    }

    // Smart Dock (Previsão Contextual)
    fun refreshPredictedApps() {
        if (!_uiState.value.isSmartDockEnabled) return
        viewModelScope.launch(Dispatchers.Default) {
            val state = _uiState.value
            val count = state.smartDockAppCount
            val hiddenPkgs = if (state.isPinUnlocked) emptySet() else state.hiddenAppsPackages
            val predicted = contextualPredictor.getPredictedApps(
                allApps = allApps,
                hiddenPackages = hiddenPkgs,
                count = count,
                context = appContext
            )
            _uiState.update { it.copy(predictedApps = predicted) }
        }
    }

    fun setSmartDockEnabled(enabled: Boolean) {
        preferences.setSmartDockEnabled(enabled)
        _uiState.update { it.copy(isSmartDockEnabled = enabled) }
        if (enabled) {
            refreshPredictedApps()
        }
    }

    fun setSmartDockAppCount(count: Int) {
        preferences.setSmartDockAppCount(count)
        _uiState.update { it.copy(smartDockAppCount = count) }
        refreshPredictedApps()
    }

    // Smart Glance ("Now & Next")
    fun refreshSmartGlance() {
        if (!_uiState.value.isSmartGlanceEnabled) return
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value
            val event = state.nextCalendarEvent
            val conflict = if (state.hasCalendarPermission) calendarHelper.detectConflicts() else null
            val weather = state.weatherInfo
            val notes = state.notesTasks
            val ecosystem = TesseraCoreBridgeClient.snapshot.value
            val briefing = smartGlanceEngine.synthesizeBriefing(event, conflict, weather, notes, ecosystem)
            _uiState.update { it.copy(smartGlanceBriefing = briefing) }
        }
    }

    fun setSmartGlanceEnabled(enabled: Boolean) {
        preferences.setSmartGlanceEnabled(enabled)
        _uiState.update { it.copy(isSmartGlanceEnabled = enabled) }
        if (enabled) {
            refreshSmartGlance()
        }
    }

    // Categorias de Apps na Gaveta
    fun selectAppCategory(category: com.tessera.launcher.data.model.AppCategory) {
        _uiState.update { it.copy(selectedAppCategory = category) }
        applyFilter(_uiState.value.searchQuery)
    }

    fun setAppCategoriesEnabled(enabled: Boolean) {
        preferences.setAppCategoriesEnabled(enabled)
        _uiState.update {
            it.copy(
                isAppCategoriesEnabled = enabled,
                selectedAppCategory = com.tessera.launcher.data.model.AppCategory.ALL
            )
        }
        applyFilter(_uiState.value.searchQuery)
    }

    // Prompt Bar na Lupa (Groq / Gemini AI)
    fun setAiSearchEnabled(enabled: Boolean) {
        if (!_uiState.value.isMasterAccess) return
        preferences.setAiSearchEnabled(enabled)
        _uiState.update { it.copy(isAiSearchEnabled = enabled) }
    }

    fun setAiProvider(provider: String) {
        preferences.setAiProvider(provider)
        _uiState.update { it.copy(aiProvider = provider) }
    }

    fun setGroqApiKey(key: String) {
        val cleanKey = key.trim().removeSurrounding("\"").removeSurrounding("'")
        preferences.setGroqApiKey(cleanKey)
        _uiState.update { it.copy(groqApiKey = cleanKey, aiSearchError = null) }
        aiEngine.resetGroqModel()
    }

    fun setGeminiApiKey(key: String) {
        val cleanKey = key.trim().removeSurrounding("\"").removeSurrounding("'")
        preferences.setGeminiApiKey(cleanKey)
        _uiState.update { it.copy(geminiApiKey = cleanKey, aiSearchError = null) }
        aiEngine.resetGroqModel()
    }

    fun setDrawerRightAligned(aligned: Boolean) {
        preferences.setDrawerRightAligned(aligned)
        _uiState.update { it.copy(isDrawerRightAligned = aligned) }
    }

    // Backup & Restauração de Configurações
    fun exportBackup(context: Context, uri: Uri): Boolean {
        return try {
            val json = preferences.exportBackupJson()
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(json.toByteArray(Charsets.UTF_8))
                outputStream.flush()
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun importBackup(context: Context, uri: Uri): Boolean {
        return try {
            val json = context.contentResolver.openInputStream(uri)?.use { inputStream ->
                inputStream.bufferedReader(Charsets.UTF_8).readText()
            } ?: return false

            val success = preferences.importBackupJson(json)
            if (success) {
                reloadAllSettings()
            }
            success
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun reloadAllSettings() {
        val latestLicense = resolveEffectiveLicenseStatus()
        val isMaster = latestLicense.isMasterAccess
        _uiState.update { current ->
            current.copy(
                licenseStatus = latestLicense,
                licenseInfo = preferences.getLicenseInfo(),
                enabledWidgets = preferences.getEnabledWidgets(),
                defaultMusicApp = preferences.getDefaultMusicPackage(),
                defaultCalendarApp = preferences.getDefaultCalendarPackage(),
                photoWidgetUri = preferences.getPhotoWidgetUri(),
                isPhotoWidgetEnabled = preferences.isPhotoWidgetEnabled(),
                isPhotoStandByOnChargeEnabled = preferences.isPhotoStandByOnChargeEnabled(),
                standByViewMode = preferences.getStandByViewMode(),
                standByClockStyle = preferences.getStandByClockStyle(),
                standByColorPreset = preferences.getStandByColorPreset(),
                isStandByNotificationPrivacyEnabled = preferences.isStandByNotificationPrivacyEnabled(),
                isAmoledMode = preferences.isAmoledMode(),
                isLiquidGlassEnabled = preferences.isLiquidGlassEnabled(),
                isAutoOpenKeyboard = preferences.isAutoOpenKeyboard(),
                isAutoLaunchEnabled = preferences.isAutoLaunchEnabled(),
                isCollapseDockEnabled = preferences.isCollapseDockEnabled(),
                isWidgetExpanded = !preferences.isCollapseDockEnabled(),
                isExactSearchEnabled = preferences.isExactSearchEnabled(),
                isAppShortcutsEnabled = preferences.isAppShortcutsEnabled(),
                isWebSearchEnabled = preferences.isWebSearchEnabled(),
                isSettingsSearchEnabled = preferences.isSettingsSearchEnabled(),
                isContactsSearchEnabled = preferences.isContactsSearchEnabled(),
                isCalculatorCardEnabled = preferences.isCalculatorCardEnabled(),
                isDinoWidgetEnabled = preferences.isDinoWidgetEnabled(),
                isNotesWidgetEnabled = preferences.isNotesWidgetEnabled(),
                isSwitchOnMusicPlayEnabled = preferences.isSwitchOnMusicPlayEnabled(),
                defaultWidgetCardIndex = preferences.getDefaultWidgetCardIndex(),
                notesTasks = parseNotes(preferences.getNotesRaw()),
                iconShape = preferences.getIconShape(),
                selectedIconPack = preferences.getSelectedIconPack(),
                isShowStatusBarEnabled = preferences.isShowStatusBarEnabled(),
                commandActivationSymbol = preferences.getCommandActivationSymbol(),
                commandsList = parseCommands(preferences.getCommandsRaw()).let { list ->
                    if (isMaster) list else list.filterNot { it.title.contains("IA", ignoreCase = true) || it.prefix.contains("ai", ignoreCase = true) }
                },
                appFolders = parseFolders(preferences.getFoldersRaw()),

                // Gestos
                isDoubleTapEnabled = preferences.isDoubleTapEnabled(),
                doubleTapAction = sanitizeGestureAction(preferences.getDoubleTapAction(), isMaster),
                isHoldEnabled = preferences.isHoldEnabled(),
                holdAction = sanitizeGestureAction(preferences.getHoldAction(), isMaster),
                isSwipeDownEnabled = preferences.isSwipeDownEnabled(),
                swipeDownAction = sanitizeGestureAction(preferences.getSwipeDownAction(), isMaster),
                isSwipeUpEnabled = preferences.isSwipeUpEnabled(),
                swipeUpAction = sanitizeGestureAction(preferences.getSwipeUpAction(), isMaster),
                isSwipeLeftEnabled = preferences.isSwipeLeftEnabled(),
                swipeLeftAction = sanitizeGestureAction(preferences.getSwipeLeftAction(), isMaster),
                isSwipeRightEnabled = preferences.isSwipeRightEnabled(),
                swipeRightAction = sanitizeGestureAction(preferences.getSwipeRightAction(), isMaster),
                isSwipeDownTwoFingersEnabled = preferences.isSwipeDownTwoFingersEnabled(),
                swipeDownTwoFingersAction = sanitizeGestureAction(preferences.getSwipeDownTwoFingersAction(), isMaster),
                isSwipeUpTwoFingersEnabled = preferences.isSwipeUpTwoFingersEnabled(),
                swipeUpTwoFingersAction = sanitizeGestureAction(preferences.getSwipeUpTwoFingersAction(), isMaster),
                isPinchInEnabled = preferences.isPinchInEnabled(),
                pinchInAction = sanitizeGestureAction(preferences.getPinchInAction(), isMaster),
                isPinchOutEnabled = preferences.isPinchOutEnabled(),
                pinchOutAction = sanitizeGestureAction(preferences.getPinchOutAction(), isMaster),
                isDoubleFingerTapEnabled = preferences.isDoubleFingerTapEnabled(),
                doubleFingerTapAction = sanitizeGestureAction(preferences.getDoubleFingerTapAction(), isMaster),
                isGeminiGlowEnabled = preferences.isGeminiGlowEnabled() && isMaster,
                isVoiceAssistantEnabled = preferences.isVoiceAssistantEnabled(),
                isVoiceWakeWordEnabled = preferences.isVoiceWakeWordEnabled(),
                isVoiceTtsEnabled = preferences.isVoiceTtsEnabled(),
                isVoiceOfflineOnly = preferences.isVoiceOfflineOnly(),

                // Busca em Apps
                inAppSearchPackages = preferences.getInAppSearchPackages(),

                // Apps Ocultos & PIN
                hiddenAppsPin = preferences.getHiddenAppsPin(),
                hiddenAppsPackages = preferences.getHiddenAppsPackages(),

                // Ícones Customizados
                customAppIcons = parseCustomIcons(preferences.getCustomAppIconsRaw()),

                // Customização Avançada
                isDrawerRightAligned = preferences.isDrawerRightAligned(),
                searchBarStyle = preferences.getSearchBarStyle(),
                searchBarTextType = preferences.getSearchBarTextType(),
                searchBarCustomText = preferences.getSearchBarCustomText(),
                fontFamilyType = preferences.getFontFamilyType(),
                customFontPath = preferences.getCustomFontPath(),
                isSystemWallpaperEnabled = preferences.isSystemWallpaperEnabled(),
                customWallpaperPath = preferences.getCustomWallpaperPath(),
                solidWallpaperColor = preferences.getSolidWallpaperColor(),
                solidWallpaperTarget = preferences.getSolidWallpaperTarget(),
                isThemedIconsEnabled = preferences.isThemedIconsEnabled(),
                isHideAppLabelsEnabled = preferences.isHideAppLabelsEnabled(),
                selectedLanguage = preferences.getSelectedLanguage(),
                leftScreenMode = preferences.getLeftScreenMode(),
                homeWallpaperBlur = preferences.getHomeWallpaperBlur(),
                homeWallpaperDimming = preferences.getHomeWallpaperBlur(),
                isDrawerGlassEnabled = preferences.isDrawerGlassEnabled(),
                drawerGlassOpacity = preferences.getDrawerGlassOpacity(),
                searchBarOpacity = preferences.getSearchBarOpacity(),
                themeMode = preferences.getThemeMode(),

                // Clima & Localização
                isWeatherCelsius = preferences.isWeatherCelsius(),
                isWeatherAutoLocation = preferences.isWeatherAutoLocation(),
                customWeatherCity = preferences.getCustomWeatherCity(),

                // Configurações & Estilos dos Widgets
                batteryWidgetStyle = preferences.getBatteryWidgetStyle(),
                mediaWidgetStyle = preferences.getMediaWidgetStyle(),
                notesWidgetFilter = preferences.getNotesWidgetFilter(),
                calendarHowFarAhead = preferences.getCalendarHowFarAhead(),
                calendarHideFinished = preferences.isCalendarHideFinished(),
                calendarIs24hFormat = preferences.isCalendar24hFormat(),

                // Feed RSS
                isFeedEnabled = preferences.isFeedEnabled(),
                customRssSources = preferences.getCustomRssSources(),
                feedEnabledSources = setOf(FeedSource.NEWS),
                hostedWidgetIds = preferences.getHostedWidgetIds(),
                hostedWidgetHeights = preferences.getHostedWidgetHeights(),
                isFeedAiSummariesEnabled = preferences.isFeedAiSummariesEnabled() && isMaster,

                // Smart Dock (Previsão Contextual)
                isSmartDockEnabled = preferences.isSmartDockEnabled(),
                smartDockAppCount = preferences.getSmartDockAppCount(),

                // Smart Glance (Now & Next)
                isSmartGlanceEnabled = preferences.isSmartGlanceEnabled(),

                // Categorias de Apps na Gaveta
                isAppCategoriesEnabled = preferences.isAppCategoriesEnabled(),

                // Prompt Bar na Lupa (Groq / Gemini AI)
                isAiSearchEnabled = preferences.isAiSearchEnabled() && isMaster,
                aiProvider = preferences.getAiProvider(),
                groqApiKey = preferences.getGroqApiKey(),
                geminiApiKey = preferences.getGeminiApiKey(),

                // Fase 1, 2, 3 & 4
                homeClockStyle = preferences.getHomeClockStyle(),
                accentColorName = preferences.getAccentColor(),
                isBiometricUnlockEnabled = preferences.isBiometricUnlockEnabled(),
                isSmartStackRotateEnabled = preferences.isSmartStackRotateEnabled(),
                isScreenTimeWidgetEnabled = preferences.isScreenTimeWidgetEnabled(),
                hasUsageAccessPermission = screenTimeHelper.hasUsagePermission(),
                hasDeviceAdminLock = TesseraDeviceAdminReceiver.isAdminActive(appContext),
                googleAccountEmail = preferences.getGoogleAccountEmail(),
                googleAccountName = preferences.getGoogleAccountName(),
                isFirstGestureHintDismissed = preferences.isFirstGestureHintDismissed()

            )
        }
        reloadAppsWithIconPack(preferences.getSelectedIconPack())
        refreshPredictedApps()
        refreshCalendarAndPermissions()
        refreshWeather()
        refreshScreenTime()
        if (preferences.isSmartGlanceEnabled()) {
            refreshSmartGlance()
        }
    }

    // Modo Foco Zen / Desintoxicação Digital
    fun startZenMode(durationMinutes: Int = 30) {
        preferences.setZenMode(true, durationMinutes)
        _uiState.update {
            it.copy(
                isZenModeActive = true,
                zenModeEndTime = preferences.getZenModeEndTime(),
                zenModeAllowedApps = preferences.getZenModeAllowedApps()
            )
        }
        scheduleZenExpirationTimer()
        applyFilter(_uiState.value.searchQuery)
    }

    fun stopZenMode() {
        zenExpirationJob?.cancel()
        zenExpirationJob = null
        preferences.setZenMode(false)
        _uiState.update {
            it.copy(
                isZenModeActive = false,
                zenModeEndTime = 0L
            )
        }
        applyFilter(_uiState.value.searchQuery)
    }

    fun setZenModeAllowedApps(apps: Set<String>) {
        preferences.setZenModeAllowedApps(apps)
        _uiState.update { it.copy(zenModeAllowedApps = apps) }
        if (_uiState.value.isZenModeActive) {
            applyFilter(_uiState.value.searchQuery)
        }
    }

    // Pop-up Widgets Vinculados a Aplicativos da Gaveta
    fun linkWidgetToApp(packageName: String, widgetId: Int) {
        preferences.setAppLinkedWidget(packageName, widgetId)
        _uiState.update {
            it.copy(linkedAppWidgets = it.linkedAppWidgets + (packageName to widgetId))
        }
    }

    fun unlinkWidgetFromApp(packageName: String) {
        preferences.removeAppLinkedWidget(packageName)
        _uiState.update {
            it.copy(linkedAppWidgets = it.linkedAppWidgets - packageName)
        }
    }

    // Gerenciador de Atualizações do Launcher (GitHub Releases — Download & Instalação In-App)
    private var appUpdateDownloadJob: Job? = null

    fun checkForLauncherUpdates(force: Boolean = true, userInitiated: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingAppUpdate = true) }
            val info = com.tessera.launcher.data.helper.TesseraUpdateManager.checkForUpdates(
                context = appContext,
                forceCheck = force
            )
            _uiState.update {
                it.copy(
                    isCheckingAppUpdate = false,
                    appUpdateInfo = info,
                    isAppUpdateDialogOpen = if (info?.hasUpdate == true && userInitiated) true else it.isAppUpdateDialogOpen
                )
            }
            if (userInitiated) {
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    val currentVersion = try {
                        val pInfo = appContext.packageManager.getPackageInfo(appContext.packageName, 0)
                        pInfo.versionName ?: ""
                    } catch (e: Exception) {
                        ""
                    }
                    if (info == null) {
                        android.widget.Toast.makeText(
                            appContext,
                            "Não foi possível verificar atualizações. Verifique sua conexão.",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    } else if (!info.hasUpdate) {
                        android.widget.Toast.makeText(
                            appContext,
                            "O Tessera Launcher já está na versão mais recente (v$currentVersion)!",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    fun openAppUpdateDialog() {
        _uiState.update { it.copy(isAppUpdateDialogOpen = true) }
    }

    fun dismissAppUpdateDialog() {
        _uiState.update { it.copy(isAppUpdateDialogOpen = false) }
    }

    fun startInAppUpdate(context: Context) {
        val info = _uiState.value.appUpdateInfo ?: return
        val currentStage = _uiState.value.appUpdateState.stage
        if (currentStage == AppUpdateStage.DOWNLOADING || currentStage == AppUpdateStage.VERIFYING) {
            return
        }

        if (!info.hasDirectApk) {
            _uiState.update {
                it.copy(
                    appUpdateState = AppUpdateProgressState(
                        stage = AppUpdateStage.ERROR,
                        errorMessage = "Nenhum arquivo APK foi encontrado nesta release."
                    )
                )
            }
            return
        }

        appUpdateDownloadJob?.cancel()
        appUpdateDownloadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    appUpdateState = AppUpdateProgressState(
                        stage = AppUpdateStage.DOWNLOADING,
                        bytesDownloaded = 0L,
                        totalBytes = -1L
                    )
                )
            }

            val result = com.tessera.launcher.data.helper.TesseraUpdateManager.downloadAndVerifyApk(
                context = appContext,
                updateInfo = info,
                onDownloadProgress = { downloaded, total ->
                    _uiState.update { current ->
                        if (current.appUpdateState.stage != AppUpdateStage.DOWNLOADING) {
                            current
                        } else {
                            current.copy(
                                appUpdateState = current.appUpdateState.copy(
                                    bytesDownloaded = downloaded,
                                    totalBytes = total
                                )
                            )
                        }
                    }
                },
                onVerifying = {
                    _uiState.update { current ->
                        current.copy(
                            appUpdateState = current.appUpdateState.copy(
                                stage = AppUpdateStage.VERIFYING
                            )
                        )
                    }
                }
            )

            result.fold(
                onSuccess = { apkFile ->
                    val hasInstallPerm = com.tessera.launcher.data.helper.TesseraUpdateManager
                        .canRequestPackageInstalls(appContext)
                    if (hasInstallPerm) {
                        _uiState.update {
                            it.copy(
                                appUpdateState = AppUpdateProgressState(
                                    stage = AppUpdateStage.READY_TO_INSTALL,
                                    bytesDownloaded = apkFile.length(),
                                    totalBytes = apkFile.length(),
                                    downloadedApkPath = apkFile.absolutePath
                                )
                            )
                        }
                        com.tessera.launcher.data.helper.TesseraUpdateManager.installApk(context, apkFile)
                    } else {
                        _uiState.update {
                            it.copy(
                                appUpdateState = AppUpdateProgressState(
                                    stage = AppUpdateStage.PERMISSION_REQUIRED,
                                    bytesDownloaded = apkFile.length(),
                                    totalBytes = apkFile.length(),
                                    downloadedApkPath = apkFile.absolutePath
                                )
                            )
                        }
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            appUpdateState = AppUpdateProgressState(
                                stage = AppUpdateStage.ERROR,
                                errorMessage = err.message ?: "Erro ao baixar a atualização."
                            )
                        )
                    }
                }
            )
        }
    }

    fun cancelInAppUpdate() {
        appUpdateDownloadJob?.cancel()
        appUpdateDownloadJob = null
        com.tessera.launcher.data.helper.TesseraUpdateManager.cleanupPartialDownloads(appContext)
        _uiState.update { it.copy(appUpdateState = AppUpdateProgressState()) }
    }

    fun installOrRequestUpdatePermission(context: Context) {
        val state = _uiState.value.appUpdateState
        val apkFile = state.downloadedApkPath?.let { File(it) }?.takeIf { it.exists() }
        if (apkFile == null) {
            startInAppUpdate(context)
            return
        }
        val manager = com.tessera.launcher.data.helper.TesseraUpdateManager
        if (!manager.canRequestPackageInstalls(appContext)) {
            _uiState.update {
                it.copy(
                    appUpdateState = state.copy(stage = AppUpdateStage.PERMISSION_REQUIRED)
                )
            }
            manager.openInstallPermissionSettings(context)
        } else {
            _uiState.update {
                it.copy(
                    appUpdateState = state.copy(stage = AppUpdateStage.READY_TO_INSTALL)
                )
            }
            manager.installApk(context, apkFile)
        }
    }

    fun onResumeAfterInstallPermission(context: Context) {
        val state = _uiState.value.appUpdateState
        if (state.stage != AppUpdateStage.PERMISSION_REQUIRED) return
        val manager = com.tessera.launcher.data.helper.TesseraUpdateManager
        if (!manager.canRequestPackageInstalls(appContext)) return
        val apkFile = state.downloadedApkPath?.let { File(it) }?.takeIf { it.exists() } ?: return
        _uiState.update {
            it.copy(
                appUpdateState = state.copy(stage = AppUpdateStage.READY_TO_INSTALL)
            )
        }
        manager.installApk(context, apkFile)
    }

    fun downloadAndInstallUpdate(context: Context, @Suppress("UNUSED_PARAMETER") downloadUrl: String = "") {
        startInAppUpdate(context)
    }

    // Licenciamento Comercial, Bloqueio Suave Pro, Onboarding e Modo de Segurança
    private fun resolveEffectiveLicenseStatus(): LicenseStatus = billingDelegate.resolveEffectiveLicenseStatus()

    fun refreshLicenseStatus() {
        val status = resolveEffectiveLicenseStatus()
        val online = preferences.getLicenseInfo()
        _uiState.update { current ->
            val isMaster = status.isMasterAccess
            current.copy(
                licenseStatus = status,
                licenseInfo = online,
                commandsList = sanitizeCommandsForTier(
                    parseCommands(preferences.getCommandsRaw()),
                    isMaster
                ),
                doubleTapAction = sanitizeGestureAction(preferences.getDoubleTapAction(), isMaster),
                holdAction = sanitizeGestureAction(preferences.getHoldAction(), isMaster),
                swipeDownAction = sanitizeGestureAction(preferences.getSwipeDownAction(), isMaster),
                swipeUpAction = sanitizeGestureAction(preferences.getSwipeUpAction(), isMaster),
                swipeLeftAction = sanitizeGestureAction(preferences.getSwipeLeftAction(), isMaster),
                swipeRightAction = sanitizeGestureAction(preferences.getSwipeRightAction(), isMaster),
                swipeDownTwoFingersAction = sanitizeGestureAction(preferences.getSwipeDownTwoFingersAction(), isMaster),
                swipeUpTwoFingersAction = sanitizeGestureAction(preferences.getSwipeUpTwoFingersAction(), isMaster),
                pinchInAction = sanitizeGestureAction(preferences.getPinchInAction(), isMaster),
                pinchOutAction = sanitizeGestureAction(preferences.getPinchOutAction(), isMaster),
                doubleFingerTapAction = sanitizeGestureAction(preferences.getDoubleFingerTapAction(), isMaster),
                isGeminiGlowEnabled = preferences.isGeminiGlowEnabled() && isMaster,
                isFeedAiSummariesEnabled = preferences.isFeedAiSummariesEnabled() && isMaster,
                isAiSearchEnabled = preferences.isAiSearchEnabled() && isMaster,
                aiSearchResponse = if (isMaster) current.aiSearchResponse else null,
                isAiSearchLoading = if (isMaster) current.isAiSearchLoading else false,
                aiSearchError = if (isMaster) current.aiSearchError else null
            )
        }
    }

    fun activateLicenseKey(rawKey: String): LicenseActivationResult {
        val result = licenseManager.activateKey(rawKey)
        if (result is LicenseActivationResult.Success) {
            refreshLicenseStatus()
        }
        return result
    }

    fun requirePro(featureName: String, onAllowed: () -> Unit) {
        val latest = resolveEffectiveLicenseStatus()
        if (latest != _uiState.value.licenseStatus) {
            refreshLicenseStatus()
        }
        if (latest.hasProAccess) {
            onAllowed()
        } else {
            _uiState.update { it.copy(proUpgradeFeatureName = featureName) }
        }
    }

    fun dismissProUpgradeDialog() {
        _uiState.update { it.copy(proUpgradeFeatureName = null) }
    }

    fun openLicenseScreenFromDialog() {
        _uiState.update {
            it.copy(
                proUpgradeFeatureName = null,
                isFeedOpen = false,
                isDrawerOpen = false,
                isSettingsOpen = true,
                currentSettingsScreen = SettingsSubScreen.LICENSE
            )
        }
    }

    fun completeOnboarding() {
        preferences.setOnboardingCompleted(true)
        _uiState.update {
            it.copy(
                isOnboardingCompleted = true,
                isReplayingOnboarding = false,
                isDrawerOpen = false,
                isSearchExpanded = false,
                isFeedOpen = false,
                isSettingsOpen = false,
                searchQuery = ""
            )
        }
    }

    fun onSystemHomePressed() {
        val state = _uiState.value
        if (state.shouldShowOnboarding) return
        if (state.isDrawerOpen || state.isSearchExpanded || state.searchQuery.isNotEmpty()) {
            collapseSearch()
        }
        _uiState.update {
            it.copy(
                isFeedOpen = false,
                isSettingsOpen = false,
                currentSettingsScreen = SettingsSubScreen.MAIN,
                isNotificationsHubOpen = false,
                isPhotoStandByOpen = false,
                isWidgetPickerOpen = false,
                proUpgradeFeatureName = null,
                isLockGestureSetupDialogOpen = false,
                notificationGesturePromptAction = null,
                homeResetTick = it.homeResetTick + 1L
            )
        }
    }

    fun replayOnboarding() {
        _uiState.update {
            it.copy(
                isSettingsOpen = false,
                isFeedOpen = false,
                isDrawerOpen = false,
                isSearchExpanded = false,
                searchQuery = "",
                isReplayingOnboarding = true
            )
        }
    }

    fun dismissSafeModeRecovery() {
        safeModeCoordinator.dismissWithoutReset()
        _uiState.update {
            it.copy(
                isSafeModeRecoveryOpen = false,
                fontFamilyType = preferences.getFontFamilyType(),
                customFontPath = preferences.getCustomFontPath(),
                isSystemWallpaperEnabled = preferences.isSystemWallpaperEnabled(),
                customWallpaperPath = preferences.getCustomWallpaperPath(),
                hostedWidgetIds = preferences.getHostedWidgetIds(),
                hostedWidgetHeights = preferences.getHostedWidgetHeights()
            )
        }
        loadWallpaper()
    }

    fun applySafeModeReset(context: Context = appContext) {
        safeModeCoordinator.applySafeReset()
        _wallpaperBitmap.value = null
        _uiState.update { it.copy(isSafeModeRecoveryOpen = false) }
        reloadAllSettings()
    }

    // --- Planos & Checkout Mercado Pago (Pix / Checkout Pro / Restauração por E-mail) ---

    fun openCheckoutModal(initialPlanId: String? = null) {
        _uiState.update {
            it.copy(
                isCheckoutModalOpen = true,
                preferredCheckoutPlanId = initialPlanId ?: it.preferredCheckoutPlanId,
                checkoutMessage = null,
                isCheckoutMessageError = false,
                restoreMessage = null,
                isRestoreMessageError = false,
                isRestoreOtpSent = false
            )
        }
        viewModelScope.launch {
            paymentClient.fetchPlans().onSuccess { plans ->
                _uiState.update { it.copy(availablePlans = plans) }
            }
        }
        val activeSession = _uiState.value.activeCheckoutSession
        if (activeSession != null && activeSession.status != "approved") {
            startPaymentPolling(activeSession.paymentId)
        }
    }

    fun closeCheckoutModal() {
        paymentPollingJob?.cancel()
        paymentPollingJob = null
        _uiState.update {
            it.copy(
                isCheckoutModalOpen = false,
                checkoutMessage = null,
                isCheckoutMessageError = false,
                restoreMessage = null,
                isRestoreMessageError = false,
                isRestoreOtpSent = false
            )
        }
    }

    fun resetActiveCheckoutSession() {
        paymentPollingJob?.cancel()
        paymentPollingJob = null
        _uiState.update {
            it.copy(
                activeCheckoutSession = null,
                checkoutMessage = null,
                isCheckoutMessageError = false,
                isCreatingCheckout = false
            )
        }
    }

    fun clearCheckoutMessage() {
        _uiState.update {
            it.copy(
                checkoutMessage = null,
                isCheckoutMessageError = false,
                restoreMessage = null,
                isRestoreMessageError = false
            )
        }
    }

    fun startCheckout(
        planId: String,
        email: String,
        method: String,
        onOpenExternalUrl: ((String) -> Unit)? = null
    ) {
        val cleanEmail = email.trim().lowercase()
        if (!EMAIL_REGEX.matches(cleanEmail)) {
            _uiState.update {
                it.copy(
                    checkoutMessage = "Informe um e-mail válido para vincular sua licença.",
                    isCheckoutMessageError = true
                )
            }
            return
        }

        paymentPollingJob?.cancel()
        _uiState.update {
            it.copy(
                isCreatingCheckout = true,
                checkoutMessage = null,
                isCheckoutMessageError = false,
                restoreMessage = null,
                isRestoreMessageError = false,
                isRestoreOtpSent = false
            )
        }

        viewModelScope.launch {
            paymentClient.createCheckout(planId, cleanEmail, method)
                .onSuccess { session ->
                    _uiState.update {
                        it.copy(
                            isCreatingCheckout = false,
                            activeCheckoutSession = session,
                            checkoutMessage = null,
                            isCheckoutMessageError = false
                        )
                    }
                    startPaymentPolling(session.paymentId)
                    if (method == "card" && !session.checkoutUrl.isNullOrBlank()) {
                        onOpenExternalUrl?.invoke(session.checkoutUrl)
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isCreatingCheckout = false,
                            checkoutMessage = error.localizedMessage ?: "Não foi possível iniciar o pagamento.",
                            isCheckoutMessageError = true
                        )
                    }
                }
        }
    }

    fun checkActivePaymentNow() {
        val session = _uiState.value.activeCheckoutSession ?: return
        viewModelScope.launch {
            verifyPaymentId(session.paymentId, showPendingFeedback = true)
        }
    }

    fun restorePurchaseByEmail(email: String, otpCode: String = "") {
        val raw = email.trim()
        val parts = raw.split(OTP_SPLIT_REGEX, limit = 2)
        val cleanEmailPart = parts.firstOrNull().orEmpty().lowercase()
        val explicitOtp = otpCode.trim()
        val inlineOtp = parts.getOrNull(1)?.trim()

        if (!EMAIL_REGEX.matches(cleanEmailPart)) {
            _uiState.update {
                it.copy(
                    restoreMessage = "Informe o e-mail usado na compra para restaurar.",
                    isRestoreMessageError = true
                )
            }
            return
        }

        val resolvedOtp = when {
            explicitOtp.isNotBlank() -> {
                if (!OTP_CODE_REGEX.matches(explicitOtp)) {
                    _uiState.update {
                        it.copy(
                            restoreMessage = "Informe o código numérico de 6 dígitos enviado ao seu e-mail.",
                            isRestoreMessageError = true
                        )
                    }
                    return
                }
                explicitOtp
            }
            inlineOtp != null -> {
                if (!OTP_CODE_REGEX.matches(inlineOtp)) {
                    _uiState.update {
                        it.copy(
                            restoreMessage = "Código inválido. Informe os 6 dígitos recebidos por e-mail.",
                            isRestoreMessageError = true
                        )
                    }
                    return
                }
                inlineOtp
            }
            else -> null
        }

        val queryInput = if (resolvedOtp != null) "$cleanEmailPart $resolvedOtp" else cleanEmailPart

        _uiState.update {
            it.copy(
                isRestoringPurchase = true,
                restoreMessage = null,
                isRestoreMessageError = false
            )
        }

        viewModelScope.launch {
            paymentClient.restorePurchasesByEmail(queryInput)
                .onSuccess { result ->
                    val license = result.licenseInfo
                    if (license != null && license.isCurrentlyValid()) {
                        preferences.saveLicenseInfo(license)
                        paymentPollingJob?.cancel()
                        refreshLicenseStatus()
                        _uiState.update {
                            it.copy(
                                isRestoringPurchase = false,
                                isRestoreOtpSent = false,
                                licenseInfo = license,
                                activeCheckoutSession = null,
                                checkoutMessage = "Licença restaurada com sucesso!",
                                isCheckoutMessageError = false,
                                restoreMessage = null,
                                isRestoreMessageError = false
                            )
                        }
                    } else if (result.status == "otp_sent") {
                        _uiState.update {
                            it.copy(
                                isRestoringPurchase = false,
                                isRestoreOtpSent = true,
                                restoreMessage = result.message ?: "Código de 6 dígitos enviado para o e-mail informado.",
                                isRestoreMessageError = false
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isRestoringPurchase = false,
                                isRestoreOtpSent = false,
                                restoreMessage = result.message ?: "Nenhuma licença ativa encontrada para este e-mail.",
                                isRestoreMessageError = true
                            )
                        }
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isRestoringPurchase = false,
                            restoreMessage = error.localizedMessage ?: "Erro ao consultar licença.",
                            isRestoreMessageError = true
                        )
                    }
                }
        }
    }

    fun autoValidateSavedSubscriptionIfNeeded() {
        // A restauração por e-mail exige verificação OTP de 6 dígitos iniciada pelo usuário;
        // evitar disparo silencioso na inicialização para não enviar e-mails nem consumir cooldown de 60s.
        refreshLicenseStatus()
    }

    fun saveOnboardingUserEmail(email: String) {
        val cleanEmail = email.trim().lowercase()
        if (!EMAIL_REGEX.matches(cleanEmail)) return

        val currentLicense = preferences.getLicenseInfo()
        val updatedLicense = currentLicense.copy(licensedEmail = cleanEmail)
        preferences.saveLicenseInfo(updatedLicense)
        _uiState.update { it.copy(licenseInfo = preferences.getLicenseInfo()) }
    }

    fun validateSubscriptionByEmailForOnboarding(email: String) {
        val raw = email.trim()
        val parts = raw.split(OTP_SPLIT_REGEX, limit = 2)
        val cleanEmailPart = parts.firstOrNull().orEmpty().lowercase()
        val otpCode = parts.getOrNull(1)
        val isEmailValid = EMAIL_REGEX.matches(cleanEmailPart)
        val isOtpValid = otpCode == null || OTP_CODE_REGEX.matches(otpCode)
        if (!isEmailValid || !isOtpValid) {
            _uiState.update {
                it.copy(autoValidationFeedback = "Digite um e-mail válido (ou e-mail + código de 6 dígitos).")
            }
            return
        }

        val curLicense = preferences.getLicenseInfo()
        if (curLicense.licensedEmail.isNullOrBlank()) {
            preferences.saveLicenseInfo(curLicense.copy(licensedEmail = cleanEmailPart))
        }
        val queryInput = if (otpCode != null) "$cleanEmailPart $otpCode" else cleanEmailPart

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    licenseInfo = preferences.getLicenseInfo(),
                    isAutoValidatingSubscription = true,
                    autoValidationFeedback = "Consultando assinatura de $cleanEmailPart..."
                )
            }
            paymentClient.restorePurchasesByEmail(queryInput)
                .onSuccess { result ->
                    val license = result.licenseInfo
                    if (license != null && license.isCurrentlyValid()) {
                        preferences.saveLicenseInfo(license)
                        refreshLicenseStatus()
                        _uiState.update {
                            it.copy(
                                isAutoValidatingSubscription = false,
                                licenseInfo = license,
                                autoValidationFeedback = "Assinatura ${license.planDisplayName()} reconhecida e ativada!"
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isAutoValidatingSubscription = false,
                                autoValidationFeedback = result.message
                                    ?: "Nenhuma assinatura ativa para $cleanEmailPart. Modo Teste de 72h permanece ativo."
                            )
                        }
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isAutoValidatingSubscription = false,
                            autoValidationFeedback = error.localizedMessage
                                ?: "Sem conexão para validar agora. Você pode usar o Modo Teste de 72h."
                        )
                    }
                }
        }
    }

    fun clearLocalLicense() {
        preferences.clearLicenseInfo()
        refreshLicenseStatus()
        _uiState.update {
            it.copy(
                licenseInfo = com.tessera.launcher.data.model.LicenseInfo(),
                activeCheckoutSession = null,
                isRestoreOtpSent = false,
                checkoutMessage = "Licença online desvinculada deste dispositivo.",
                isCheckoutMessageError = false
            )
        }
    }

    fun handlePaymentCallbackUri(uri: Uri?) {
        if (uri == null || uri.scheme != "tessera" || uri.host != "payment") return
        val session = _uiState.value.activeCheckoutSession ?: return
        val callbackRef = uri.getQueryParameter("ref")
        if (!callbackRef.isNullOrBlank() && session.externalReference != null && callbackRef != session.externalReference) {
            return
        }

        val callbackStatus = uri.getQueryParameter("status")
        val targetId = uri.getQueryParameter("payment_id")
            ?: uri.getQueryParameter("collection_id")
            ?: session.paymentId

        _uiState.update {
            it.copy(
                isCheckoutModalOpen = true,
                checkoutMessage = when (callbackStatus) {
                    "failure" -> "O pagamento não foi concluído. Você pode tentar novamente."
                    "pending" -> "Pagamento em processamento. Verificando confirmação..."
                    else -> null
                },
                isCheckoutMessageError = callbackStatus == "failure"
            )
        }

        if (targetId.isNotBlank()) {
            viewModelScope.launch {
                val approved = verifyPaymentId(targetId, showPendingFeedback = false)
                if (!approved && callbackStatus != "failure") {
                    startPaymentPolling(targetId)
                }
            }
        }
    }

    private fun startPaymentPolling(paymentId: String) {
        paymentPollingJob?.cancel()
        paymentPollingJob = viewModelScope.launch {
            repeat(75) {
                delay(4_000)
                if (!_uiState.value.isCheckoutModalOpen) return@launch
                val approved = verifyPaymentId(paymentId, showPendingFeedback = false)
                if (approved) return@launch
            }
        }
    }

    private suspend fun verifyPaymentId(paymentId: String, showPendingFeedback: Boolean): Boolean {
        val result = paymentClient.checkPaymentStatus(paymentId).getOrElse { error ->
            if (showPendingFeedback) {
                _uiState.update {
                    it.copy(
                        checkoutMessage = error.localizedMessage ?: "Erro ao verificar pagamento.",
                        isCheckoutMessageError = true
                    )
                }
            }
            return false
        }

        val license = result.licenseInfo
        val verified = if (license != null && license.isCurrentlyValid()) {
            licenseManager.verifyOnlineToken(license.licenseToken, license.licensedEmail)
        } else null

        if (license != null && verified != null) {
            preferences.saveLicenseInfo(license)
            paymentPollingJob?.cancel()
            paymentPollingJob = null
            refreshLicenseStatus()
            _uiState.update {
                it.copy(
                    licenseInfo = license,
                    activeCheckoutSession = it.activeCheckoutSession?.copy(status = "approved"),
                    isRestoreOtpSent = false,
                    checkoutMessage = "Pagamento confirmado! Tessera Pro ativado.",
                    isCheckoutMessageError = false
                )
            }
            return true
        }

        if (showPendingFeedback) {
            _uiState.update {
                it.copy(
                    checkoutMessage = "Pagamento ainda aguardando confirmação do banco.",
                    isCheckoutMessageError = false
                )
            }
        }
        return false
    }

    fun clearGoogleAuthFeedback() {
        _uiState.update { it.copy(googleAuthFeedback = null) }
    }

    fun signInWithGoogle(activityContext: Context) {
        if (_uiState.value.isGoogleAuthLoading) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGoogleAuthLoading = true,
                    googleAuthFeedback = null
                )
            }
            when (val outcome = GoogleAuthHelper.requestGoogleSignIn(activityContext)) {
                is GoogleSignInOutcome.Cancelled -> {
                    _uiState.update { it.copy(isGoogleAuthLoading = false) }
                }
                is GoogleSignInOutcome.Unavailable -> {
                    _uiState.update {
                        it.copy(
                            isGoogleAuthLoading = false,
                            googleAuthFeedback = outcome.reason
                        )
                    }
                }
                is GoogleSignInOutcome.Error -> {
                    _uiState.update {
                        it.copy(
                            isGoogleAuthLoading = false,
                            googleAuthFeedback = outcome.message
                        )
                    }
                }
                is GoogleSignInOutcome.Success -> {
                    val cred = outcome.credential
                    billingDelegate.authenticateWithGoogle(cred.idToken)
                        .onSuccess { auth ->
                            val preferredName = auth.user.givenName?.takeIf { it.isNotBlank() }
                                ?: auth.user.displayName?.substringBefore(" ")?.takeIf { it.isNotBlank() }
                                ?: cred.givenName?.takeIf { it.isNotBlank() }
                            preferences.saveGoogleAccount(
                                sub = auth.user.sub,
                                email = auth.user.email,
                                name = auth.user.displayName ?: cred.displayName
                            )
                            if (preferences.getGreetingUserName().isBlank() && !preferredName.isNullOrBlank()) {
                                preferences.setGreetingUserName(preferredName)
                            }
                            val license = auth.licenseInfo
                            if (license != null && license.isCurrentlyValid()) {
                                preferences.saveLicenseInfo(license)
                            } else if (preferences.getLicenseInfo().licensedEmail.isNullOrBlank()) {
                                val cur = preferences.getLicenseInfo()
                                preferences.saveLicenseInfo(cur.copy(licensedEmail = auth.user.email))
                            }
                            refreshLicenseStatus()
                            _uiState.update { state ->
                                state.copy(
                                    isGoogleAuthLoading = false,
                                    googleAccountEmail = auth.user.email,
                                    googleAccountName = auth.user.displayName ?: preferredName,
                                    greetingUserName = preferences.getGreetingUserName(),
                                    licenseInfo = preferences.getLicenseInfo(),
                                    googleAuthFeedback = auth.message ?: "Conta ${auth.user.email} conectada!"
                                )
                            }
                        }
                        .onFailure { err ->
                            // Mesmo se o Worker falhar temporariamente offline, preserva nome/email locais sem conceder Pro falso
                            val fallbackName = cred.givenName?.takeIf { it.isNotBlank() }
                                ?: cred.displayName?.substringBefore(" ")?.takeIf { it.isNotBlank() }
                            if (preferences.getGreetingUserName().isBlank() && !fallbackName.isNullOrBlank()) {
                                preferences.setGreetingUserName(fallbackName)
                            }
                            _uiState.update {
                                it.copy(
                                    isGoogleAuthLoading = false,
                                    greetingUserName = preferences.getGreetingUserName(),
                                    googleAuthFeedback = err.localizedMessage
                                        ?: "Não foi possível validar sua conta no servidor agora."
                                )
                            }
                        }
                }
            }
        }
    }

    fun signOutGoogleAccount() {
        preferences.clearGoogleAccount()
        preferences.setAutoDriveBackupEnabled(false)
        preferences.setDriveBackupAccountEmail(null)
        preferences.setLastDriveBackupError(null)
        com.tessera.launcher.data.service.GoogleDriveBackupScheduler.cancelPeriodic(appContext)
        _uiState.update {
            it.copy(
                googleAccountEmail = null,
                googleAccountName = null,
                googleAuthFeedback = "Conta Google desconectada deste dispositivo.",
                isAutoDriveBackupEnabled = false,
                driveBackupAccountEmail = null,
                driveBackupError = null,
                driveBackupMessage = null
            )
        }
    }

    private fun syncAutoDriveBackupScheduleOnStartup() {
        if (preferences.isAutoDriveBackupEnabled() && resolveEffectiveLicenseStatus().hasProAccess) {
            com.tessera.launcher.data.service.GoogleDriveBackupScheduler.schedulePeriodic(appContext)
            if (com.tessera.launcher.data.helper.GoogleDriveBackupManager.shouldRunAutoBackup(
                    enabled = true,
                    lastBackupAtMs = preferences.getLastDriveBackupAt(),
                    nowMs = System.currentTimeMillis()
                )
            ) {
                scheduleDebouncedAutoDriveBackup(delayMs = 8_000L)
            }
        } else {
            com.tessera.launcher.data.service.GoogleDriveBackupScheduler.cancelPeriodic(appContext)
        }
    }

    private fun scheduleDebouncedAutoDriveBackup(delayMs: Long = 12_000L) {
        autoDriveBackupJob?.cancel()
        autoDriveBackupJob = viewModelScope.launch {
            kotlinx.coroutines.delay(delayMs)
            if (!preferences.isAutoDriveBackupEnabled()) return@launch
            if (!resolveEffectiveLicenseStatus().hasProAccess) return@launch
            if (!com.tessera.launcher.data.helper.GoogleDriveBackupManager.isNetworkAvailable(appContext)) return@launch

            val accountEmail = preferences.getDriveBackupAccountEmail() ?: preferences.getGoogleAccountEmail()
            when (val auth = com.tessera.launcher.data.helper.GoogleDriveBackupManager.requestDriveAccessToken(appContext, accountEmail)) {
                is com.tessera.launcher.data.helper.DriveAuthResult.Authorized -> {
                    executeDriveUpload(auth.accessToken, auth.accountEmail, silent = true)
                }
                is com.tessera.launcher.data.helper.DriveAuthResult.NeedsResolution -> {
                    val msg = "Autorize o Google Drive em Geral & Backup."
                    preferences.setLastDriveBackupError(msg)
                    _uiState.update { it.copy(driveBackupError = msg) }
                }
                is com.tessera.launcher.data.helper.DriveAuthResult.Error -> {
                    preferences.setLastDriveBackupError(auth.message)
                    _uiState.update { it.copy(driveBackupError = auth.message) }
                }
            }
        }
    }

    fun clearDriveBackupFeedback() {
        _uiState.update { it.copy(driveBackupMessage = null) }
    }

    fun toggleAutoDriveBackup(
        context: Context,
        enabled: Boolean,
        onNeedsResolution: (android.app.PendingIntent) -> Unit
    ) {
        if (!enabled) {
            autoDriveBackupJob?.cancel()
            preferences.setAutoDriveBackupEnabled(false)
            preferences.setLastDriveBackupError(null)
            com.tessera.launcher.data.service.GoogleDriveBackupScheduler.cancelPeriodic(appContext)
            _uiState.update {
                it.copy(
                    isAutoDriveBackupEnabled = false,
                    driveBackupError = null,
                    driveBackupMessage = "Backup automático no Google Drive desativado."
                )
            }
            return
        }

        requirePro("Backup Automático no Google Drive") {
            startDriveAuthorizedFlow(
                context = context,
                action = PendingDriveAction.ENABLE_AUTO_AND_BACKUP,
                onNeedsResolution = onNeedsResolution
            )
        }
    }

    fun backupToGoogleDriveNow(
        context: Context,
        onNeedsResolution: (android.app.PendingIntent) -> Unit
    ) {
        requirePro("Backup Automático no Google Drive") {
            startDriveAuthorizedFlow(
                context = context,
                action = PendingDriveAction.BACKUP_NOW,
                onNeedsResolution = onNeedsResolution
            )
        }
    }

    fun restoreFromGoogleDrive(
        context: Context,
        onNeedsResolution: (android.app.PendingIntent) -> Unit
    ) {
        requirePro("Backup Automático no Google Drive") {
            startDriveAuthorizedFlow(
                context = context,
                action = PendingDriveAction.RESTORE_NOW,
                onNeedsResolution = onNeedsResolution
            )
        }
    }

    private fun startDriveAuthorizedFlow(
        context: Context,
        action: PendingDriveAction,
        onNeedsResolution: (android.app.PendingIntent) -> Unit
    ) {
        if (_uiState.value.isDriveBackupSyncing || _uiState.value.isDriveRestoring) return
        pendingDriveAction = action
        val isRestore = action == PendingDriveAction.RESTORE_NOW
        _uiState.update {
            it.copy(
                isDriveBackupSyncing = !isRestore,
                isDriveRestoring = isRestore,
                driveBackupMessage = null,
                driveBackupError = null
            )
        }
        viewModelScope.launch {
            val accountEmail = preferences.getDriveBackupAccountEmail() ?: preferences.getGoogleAccountEmail()
            when (val auth = com.tessera.launcher.data.helper.GoogleDriveBackupManager.requestDriveAccessToken(context, accountEmail)) {
                is com.tessera.launcher.data.helper.DriveAuthResult.Authorized -> {
                    performDriveAction(action, auth.accessToken, auth.accountEmail)
                }
                is com.tessera.launcher.data.helper.DriveAuthResult.NeedsResolution -> {
                    _uiState.update {
                        it.copy(
                            isDriveBackupSyncing = false,
                            isDriveRestoring = false
                        )
                    }
                    onNeedsResolution(auth.pendingIntent)
                }
                is com.tessera.launcher.data.helper.DriveAuthResult.Error -> {
                    pendingDriveAction = null
                    preferences.setLastDriveBackupError(auth.message)
                    _uiState.update {
                        it.copy(
                            isDriveBackupSyncing = false,
                            isDriveRestoring = false,
                            driveBackupError = auth.message,
                            driveBackupMessage = auth.message
                        )
                    }
                }
            }
        }
    }

    fun onDriveAuthResolutionResult(context: Context, data: android.content.Intent?) {
        val action = pendingDriveAction ?: return
        pendingDriveAction = null
        val isRestore = action == PendingDriveAction.RESTORE_NOW
        when (val auth = com.tessera.launcher.data.helper.GoogleDriveBackupManager.extractAuthFromIntent(context, data)) {
            is com.tessera.launcher.data.helper.DriveAuthResult.Authorized -> {
                _uiState.update {
                    it.copy(
                        isDriveBackupSyncing = !isRestore,
                        isDriveRestoring = isRestore,
                        driveBackupError = null
                    )
                }
                viewModelScope.launch {
                    performDriveAction(action, auth.accessToken, auth.accountEmail)
                }
            }
            is com.tessera.launcher.data.helper.DriveAuthResult.NeedsResolution,
            is com.tessera.launcher.data.helper.DriveAuthResult.Error -> {
                val msg = (auth as? com.tessera.launcher.data.helper.DriveAuthResult.Error)?.message
                    ?: "Autorização do Google Drive não concluída."
                _uiState.update {
                    it.copy(
                        isDriveBackupSyncing = false,
                        isDriveRestoring = false,
                        driveBackupMessage = msg
                    )
                }
            }
        }
    }

    private suspend fun performDriveAction(
        action: PendingDriveAction,
        accessToken: String,
        accountEmail: String?
    ) {
        pendingDriveAction = null
        when (action) {
            PendingDriveAction.ENABLE_AUTO_AND_BACKUP -> {
                preferences.setAutoDriveBackupEnabled(true)
                if (!accountEmail.isNullOrBlank()) {
                    preferences.setDriveBackupAccountEmail(accountEmail)
                }
                com.tessera.launcher.data.service.GoogleDriveBackupScheduler.schedulePeriodic(appContext)
                _uiState.update {
                    it.copy(
                        isAutoDriveBackupEnabled = true,
                        driveBackupAccountEmail = accountEmail ?: it.driveBackupAccountEmail
                    )
                }
                executeDriveUpload(accessToken, accountEmail, silent = false)
            }
            PendingDriveAction.BACKUP_NOW -> {
                executeDriveUpload(accessToken, accountEmail, silent = false)
            }
            PendingDriveAction.RESTORE_NOW -> {
                executeDriveRestore(accessToken, accountEmail)
            }
        }
    }

    private suspend fun executeDriveUpload(
        accessToken: String,
        accountEmail: String?,
        silent: Boolean
    ) {
        if (!accountEmail.isNullOrBlank()) {
            preferences.setDriveBackupAccountEmail(accountEmail)
        }
        val json = preferences.exportBackupJson()
        val result = com.tessera.launcher.data.helper.GoogleDriveBackupManager.uploadBackup(accessToken, json)
        result.onSuccess {
            val now = System.currentTimeMillis()
            preferences.setLastDriveBackupAt(now)
            preferences.setLastDriveBackupError(null)
            _uiState.update { state ->
                state.copy(
                    isDriveBackupSyncing = false,
                    lastDriveBackupAt = now,
                    driveBackupAccountEmail = accountEmail ?: state.driveBackupAccountEmail,
                    driveBackupError = null,
                    driveBackupMessage = if (silent) state.driveBackupMessage else "Backup salvo no Google Drive!"
                )
            }
        }.onFailure { err ->
            val msg = err.localizedMessage ?: "Falha ao enviar backup para o Google Drive."
            preferences.setLastDriveBackupError(msg)
            _uiState.update {
                it.copy(
                    isDriveBackupSyncing = false,
                    driveBackupError = msg,
                    driveBackupMessage = if (silent) it.driveBackupMessage else msg
                )
            }
        }
    }

    private suspend fun executeDriveRestore(
        accessToken: String,
        accountEmail: String?
    ) {
        if (!accountEmail.isNullOrBlank()) {
            preferences.setDriveBackupAccountEmail(accountEmail)
        }
        val download = com.tessera.launcher.data.helper.GoogleDriveBackupManager.downloadLatestBackup(accessToken)
        download.onSuccess { (_, json) ->
            val imported = preferences.importBackupJson(json)
            if (imported) {
                reloadAllSettings()
                _uiState.update { state ->
                    state.copy(
                        isDriveRestoring = false,
                        driveBackupAccountEmail = accountEmail ?: state.driveBackupAccountEmail,
                        driveBackupError = null,
                        driveBackupMessage = "Configurações restauradas do Google Drive!"
                    )
                }
            } else {
                val msg = "O arquivo de backup no Google Drive é inválido."
                _uiState.update {
                    it.copy(
                        isDriveRestoring = false,
                        driveBackupError = msg,
                        driveBackupMessage = msg
                    )
                }
            }
        }.onFailure { err ->
            val msg = err.localizedMessage ?: "Falha ao restaurar backup do Google Drive."
            _uiState.update {
                it.copy(
                    isDriveRestoring = false,
                    driveBackupError = msg,
                    driveBackupMessage = msg
                )
            }
        }
    }

    // =========================================================================
    // Assistente de Voz Tessera (Exclusivo Master)
    // =========================================================================

    fun setVoiceAssistantEnabled(enabled: Boolean) {
        if (!_uiState.value.isMasterAccess) return
        preferences.setVoiceAssistantEnabled(enabled)
        _uiState.update { it.copy(isVoiceAssistantEnabled = enabled) }
        if (!enabled) {
            closeVoiceAssistant()
        }
        syncWakeWordListeningState()
    }

    fun setVoiceWakeWordEnabled(enabled: Boolean, onNeedPermission: (() -> Unit)? = null) {
        if (!_uiState.value.isMasterAccess) return
        if (enabled && !voiceEngine.hasRecordAudioPermission()) {
            pendingAudioPermissionOpenAssistant = false
            preferences.setVoiceWakeWordEnabled(true)
            _uiState.update { it.copy(isVoiceWakeWordEnabled = true) }
            onNeedPermission?.invoke()
            return
        }
        preferences.setVoiceWakeWordEnabled(enabled)
        _uiState.update { it.copy(isVoiceWakeWordEnabled = enabled) }
        syncWakeWordListeningState()
    }

    fun setVoiceTtsEnabled(enabled: Boolean) {
        if (!_uiState.value.isMasterAccess) return
        preferences.setVoiceTtsEnabled(enabled)
        _uiState.update { it.copy(isVoiceTtsEnabled = enabled) }
        if (!enabled) {
            stopVoiceSpeaking()
        }
    }

    fun toggleVoiceTts() {
        setVoiceTtsEnabled(!_uiState.value.isVoiceTtsEnabled)
    }

    fun setVoiceOfflineOnly(enabled: Boolean) {
        if (!_uiState.value.isMasterAccess) return
        preferences.setVoiceOfflineOnly(enabled)
        _uiState.update { it.copy(isVoiceOfflineOnly = enabled) }
    }

    fun onRecordAudioPermissionResult(granted: Boolean, context: Context) {
        _uiState.update { it.copy(hasRecordAudioPermission = granted) }
        if (granted) {
            if (pendingAudioPermissionOpenAssistant || _uiState.value.voiceAssistantState.isOpen) {
                pendingAudioPermissionOpenAssistant = false
                openVoiceAssistant(context)
            } else {
                syncWakeWordListeningState()
            }
        } else {
            pendingAudioPermissionOpenAssistant = false
            if (_uiState.value.isVoiceWakeWordEnabled) {
                preferences.setVoiceWakeWordEnabled(false)
                _uiState.update { it.copy(isVoiceWakeWordEnabled = false) }
            }
            if (_uiState.value.voiceAssistantState.isOpen) {
                _uiState.update {
                    it.copy(
                        voiceAssistantState = it.voiceAssistantState.copy(
                            phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.ERROR,
                            errorMessage = "Permissão de microfone negada. Você ainda pode digitar comandos abaixo."
                        )
                    )
                }
            }
        }
    }

    fun prepareAudioPermissionForAssistant() {
        pendingAudioPermissionOpenAssistant = true
    }

    fun syncWakeWordListeningState() {
        val state = _uiState.value
        val shouldListenWake = isHomeResumedForVoice &&
            state.isMasterAccess &&
            state.isVoiceAssistantEnabled &&
            state.isVoiceWakeWordEnabled &&
            voiceEngine.hasRecordAudioPermission() &&
            !state.voiceAssistantState.isOpen &&
            !state.isDrawerOpen &&
            !state.isSettingsOpen &&
            !state.isFeedOpen &&
            !state.shouldShowOnboarding &&
            !state.isPhotoStandByOpen &&
            !state.isNotificationsHubOpen &&
            !state.isCheckoutModalOpen &&
            !state.isWidgetPickerOpen

        if (!shouldListenWake) {
            voiceEngine.stopWakeWordLoop()
            if (state.isWakeWordListeningActive) {
                _uiState.update { it.copy(isWakeWordListeningActive = false) }
            }
            return
        }

        if (state.isWakeWordListeningActive) return
        _uiState.update { it.copy(isWakeWordListeningActive = true) }
        voiceEngine.startWakeWordLoop(
            onWakeDetected = { wakeMatch ->
                _uiState.update { it.copy(isWakeWordListeningActive = false) }
                if (wakeMatch.trailingCommand.isNotBlank()) {
                    openVoiceAssistantWithCommand(wakeMatch.trailingCommand, appContext)
                } else {
                    openVoiceAssistant(appContext)
                }
            },
            onLoopStopped = {
                _uiState.update { it.copy(isWakeWordListeningActive = false) }
            }
        )
    }

    fun openVoiceAssistant(context: Context) {
        val state = _uiState.value
        if (!state.isMasterAccess || !state.isVoiceAssistantEnabled) return

        voiceAssistantJob?.cancel()
        voiceCountdownJob?.cancel()
        pendingSensitiveVoiceAction = null
        voiceEngine.stopWakeWordLoop()
        voiceEngine.stopSpeaking()

        val hasAudioPerm = voiceEngine.hasRecordAudioPermission()
        _uiState.update {
            it.copy(
                hasRecordAudioPermission = hasAudioPerm,
                isWakeWordListeningActive = false,
                voiceAssistantState = com.tessera.launcher.ui.state.VoiceAssistantState(
                    isOpen = true,
                    phase = if (hasAudioPerm) {
                        com.tessera.launcher.ui.state.VoiceAssistantPhase.LISTENING
                    } else {
                        com.tessera.launcher.ui.state.VoiceAssistantPhase.NEEDS_PERMISSION
                    },
                    statusSubtitle = if (hasAudioPerm) "Fale um comando ou pergunta" else ""
                )
            )
        }

        if (hasAudioPerm) {
            startVoiceListeningInternal(context)
        }
    }

    private fun openVoiceAssistantWithCommand(command: String, context: Context) {
        val state = _uiState.value
        if (!state.isMasterAccess || !state.isVoiceAssistantEnabled) return
        voiceAssistantJob?.cancel()
        voiceCountdownJob?.cancel()
        pendingSensitiveVoiceAction = null
        voiceEngine.stopWakeWordLoop()
        voiceEngine.stopSpeaking()

        _uiState.update {
            it.copy(
                isWakeWordListeningActive = false,
                voiceAssistantState = com.tessera.launcher.ui.state.VoiceAssistantState(
                    isOpen = true,
                    phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.THINKING,
                    transcript = command,
                    statusSubtitle = "Executando..."
                )
            )
        }
        processVoiceTranscript(command, context)
    }

    fun retryVoiceListening(context: Context) {
        if (!_uiState.value.isMasterAccess) return
        voiceAssistantJob?.cancel()
        voiceCountdownJob?.cancel()
        pendingSensitiveVoiceAction = null
        voiceEngine.stopSpeaking()

        if (!voiceEngine.hasRecordAudioPermission()) {
            _uiState.update {
                it.copy(
                    hasRecordAudioPermission = false,
                    voiceAssistantState = com.tessera.launcher.ui.state.VoiceAssistantState(
                        isOpen = true,
                        phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.NEEDS_PERMISSION
                    )
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                voiceAssistantState = com.tessera.launcher.ui.state.VoiceAssistantState(
                    isOpen = true,
                    phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.LISTENING,
                    statusSubtitle = "Fale um comando ou pergunta"
                )
            )
        }
        startVoiceListeningInternal(context)
    }

    fun closeVoiceAssistant() {
        voiceAssistantJob?.cancel()
        voiceCountdownJob?.cancel()
        pendingSensitiveVoiceAction = null
        voiceEngine.stopListening()
        voiceEngine.stopSpeaking()
        _uiState.update {
            it.copy(voiceAssistantState = com.tessera.launcher.ui.state.VoiceAssistantState())
        }
        syncWakeWordListeningState()
    }

    fun submitVoiceTextCommand(text: String, context: Context) {
        if (!_uiState.value.isMasterAccess) return
        val clean = text.trim()
        if (clean.isBlank()) return
        voiceAssistantJob?.cancel()
        voiceCountdownJob?.cancel()
        pendingSensitiveVoiceAction = null
        voiceEngine.stopListening()
        voiceEngine.stopSpeaking()

        _uiState.update {
            it.copy(
                voiceAssistantState = it.voiceAssistantState.copy(
                    isOpen = true,
                    phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.THINKING,
                    transcript = clean,
                    rmsLevel = 0f,
                    statusSubtitle = "Analisando..."
                )
            )
        }
        processVoiceTranscript(clean, context)
    }

    private fun startVoiceListeningInternal(context: Context) {
        voiceEngine.startCommandListening(
            onReady = {
                _uiState.update {
                    if (!it.voiceAssistantState.isOpen) it
                    else it.copy(
                        voiceAssistantState = it.voiceAssistantState.copy(
                            phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.LISTENING,
                            rmsLevel = 0.08f
                        )
                    )
                }
            },
            onRmsChanged = { rms ->
                _uiState.update {
                    if (!it.voiceAssistantState.isOpen ||
                        it.voiceAssistantState.phase != com.tessera.launcher.ui.state.VoiceAssistantPhase.LISTENING
                    ) it else it.copy(
                        voiceAssistantState = it.voiceAssistantState.copy(rmsLevel = rms)
                    )
                }
            },
            onPartialTranscript = { partial ->
                _uiState.update {
                    if (!it.voiceAssistantState.isOpen) it
                    else it.copy(
                        voiceAssistantState = it.voiceAssistantState.copy(transcript = partial)
                    )
                }
            },
            onFinalTranscript = { finalText ->
                _uiState.update {
                    if (!it.voiceAssistantState.isOpen) it
                    else it.copy(
                        voiceAssistantState = it.voiceAssistantState.copy(
                            phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.THINKING,
                            transcript = finalText,
                            rmsLevel = 0f,
                            statusSubtitle = "Analisando..."
                        )
                    )
                }
                processVoiceTranscript(finalText, context)
            },
            onError = { message ->
                _uiState.update {
                    if (!it.voiceAssistantState.isOpen) it
                    else it.copy(
                        voiceAssistantState = it.voiceAssistantState.copy(
                            phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.ERROR,
                            rmsLevel = 0f,
                            errorMessage = message
                        )
                    )
                }
            }
        )
    }

    private fun processVoiceTranscript(transcript: String, context: Context) {
        voiceAssistantJob?.cancel()
        voiceAssistantJob = viewModelScope.launch {
            val state = _uiState.value
            val isCoreInstalled = TesseraCoreBridgeClient.isCoreInstalled()
            val route = withContext(Dispatchers.Default) {
                VoiceIntentRouter.route(
                    rawTranscript = transcript,
                    installedApps = allApps,
                    allowAiFallback = !state.isVoiceOfflineOnly,
                    isCoreAvailable = isCoreInstalled
                )
            }

            when (route) {
                is VoiceRouteResult.EmptyOrWakeOnly -> {
                    _uiState.update {
                        it.copy(
                            voiceAssistantState = it.voiceAssistantState.copy(
                                phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.LISTENING,
                                transcript = "",
                                statusSubtitle = route.message
                            )
                        )
                    }
                    startVoiceListeningInternal(context)
                }

                is VoiceRouteResult.Action -> {
                    handleRoutedVoiceAction(route.action, context)
                }

                is VoiceRouteResult.UnsupportedOffline -> {
                    val msg = "Modo 100% offline ativo e nenhum comando local correspondeu a \"$transcript\"."
                    _uiState.update {
                        it.copy(
                            voiceAssistantState = it.voiceAssistantState.copy(
                                phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.ERROR,
                                errorMessage = msg
                            )
                        )
                    }
                }

                is VoiceRouteResult.AskAi -> {
                    _uiState.update {
                        it.copy(
                            voiceAssistantState = it.voiceAssistantState.copy(
                                phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.THINKING,
                                statusSubtitle = "Consultando IA..."
                            )
                        )
                    }
                    val provider = _uiState.value.aiProvider
                    val apiKey = if (provider.equals("GEMINI", ignoreCase = true)) {
                        _uiState.value.geminiApiKey
                    } else {
                        _uiState.value.groqApiKey
                    }
                    when (val result = aiEngine.query(route.cleanPrompt, provider = provider, apiKey = apiKey)) {
                        is com.tessera.launcher.data.helper.AiAnswerResult.Success -> {
                            _uiState.update {
                                it.copy(
                                    voiceAssistantState = it.voiceAssistantState.copy(
                                        phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.AI_REPLY,
                                        aiReplyText = result.answer,
                                        aiProviderLabel = result.provider
                                    )
                                )
                            }
                            maybeSpeakVoiceText(result.answer)
                        }
                        is com.tessera.launcher.data.helper.AiAnswerResult.Error -> {
                            _uiState.update {
                                it.copy(
                                    voiceAssistantState = it.voiceAssistantState.copy(
                                        phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.ERROR,
                                        errorMessage = result.message
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun handleRoutedVoiceAction(action: VoiceAction, context: Context) {
        when (action) {
            is VoiceAction.CallContact -> {
                if (!contactSearchHelper.hasContactsPermission()) {
                    openDialerWithNumber("", action.contactQuery, context)
                    return
                }
                val matches = withContext(Dispatchers.IO) {
                    contactSearchHelper.searchContacts(action.contactQuery, limit = 5)
                }
                when {
                    matches.isEmpty() -> {
                        _uiState.update {
                            it.copy(
                                voiceAssistantState = it.voiceAssistantState.copy(
                                    phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.ERROR,
                                    errorMessage = "Não encontrei o contato \"${action.contactQuery}\"."
                                )
                            )
                        }
                    }
                    matches.size == 1 -> {
                        val c = matches.first()
                        scheduleSensitiveCountdown(
                            action = VoiceAction.CallContact("${c.name} (${c.phoneNumber})"),
                            subtitle = "Ligando em 2 segundos...",
                            resolvedContact = c,
                            contactMode = "CALL",
                            contactMessage = null,
                            context = context
                        )
                    }
                    else -> {
                        _uiState.update {
                            it.copy(
                                voiceAssistantState = it.voiceAssistantState.copy(
                                    phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.CONTACT_PICKER,
                                    statusTitle = "Escolha quem ligar:",
                                    contactCandidates = matches,
                                    pendingContactMode = "CALL",
                                    pendingContactMessage = null
                                )
                            )
                        }
                    }
                }
            }

            is VoiceAction.WhatsAppMessage -> {
                if (!contactSearchHelper.hasContactsPermission()) {
                    launchWhatsAppDirect(phone = null, message = action.message, context = context)
                    return
                }
                val matches = withContext(Dispatchers.IO) {
                    contactSearchHelper.searchContacts(action.contactQuery, limit = 5)
                }
                when {
                    matches.isEmpty() -> {
                        _uiState.update {
                            it.copy(
                                voiceAssistantState = it.voiceAssistantState.copy(
                                    phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.ERROR,
                                    errorMessage = "Não encontrei o contato \"${action.contactQuery}\" na agenda."
                                )
                            )
                        }
                    }
                    matches.size == 1 -> {
                        val c = matches.first()
                        scheduleSensitiveCountdown(
                            action = VoiceAction.WhatsAppMessage(c.name, action.message),
                            subtitle = "Abrindo WhatsApp em 2 segundos...",
                            resolvedContact = c,
                            contactMode = "WHATSAPP",
                            contactMessage = action.message,
                            context = context
                        )
                    }
                    else -> {
                        _uiState.update {
                            it.copy(
                                voiceAssistantState = it.voiceAssistantState.copy(
                                    phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.CONTACT_PICKER,
                                    statusTitle = "Escolha o contato no WhatsApp:",
                                    contactCandidates = matches,
                                    pendingContactMode = "WHATSAPP",
                                    pendingContactMessage = action.message
                                )
                            )
                        }
                    }
                }
            }

            else -> {
                if (action.isSensitive) {
                    scheduleSensitiveCountdown(
                        action = action,
                        subtitle = "Executando em 2 segundos...",
                        context = context
                    )
                } else {
                    executeImmediateSafeAction(action, context)
                }
            }
        }
    }

    private var pendingResolvedContact: ContactInfo? = null
    private var pendingResolvedContactMode: String? = null
    private var pendingResolvedContactMsg: String? = null

    private fun scheduleSensitiveCountdown(
        action: VoiceAction,
        subtitle: String,
        resolvedContact: ContactInfo? = null,
        contactMode: String? = null,
        contactMessage: String? = null,
        context: Context
    ) {
        voiceCountdownJob?.cancel()
        pendingSensitiveVoiceAction = action
        pendingResolvedContact = resolvedContact
        pendingResolvedContactMode = contactMode
        pendingResolvedContactMsg = contactMessage
        val token = System.currentTimeMillis()

        _uiState.update {
            it.copy(
                voiceAssistantState = it.voiceAssistantState.copy(
                    phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.COUNTDOWN,
                    actionLabel = action.displayTitle,
                    actionIconKey = action.iconKey,
                    statusTitle = action.displayTitle,
                    statusSubtitle = subtitle,
                    countdownTotalMs = 2_000,
                    countdownRemainingMs = 2_000,
                    pendingActionToken = token
                )
            )
        }

        voiceCountdownJob = viewModelScope.launch {
            delay(2_000L)
            confirmVoiceCountdownNow(context)
        }
    }

    fun cancelVoiceCountdown() {
        voiceCountdownJob?.cancel()
        pendingSensitiveVoiceAction = null
        pendingResolvedContact = null
        pendingResolvedContactMode = null
        pendingResolvedContactMsg = null
        _uiState.update {
            it.copy(
                voiceAssistantState = it.voiceAssistantState.copy(
                    phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.LISTENING,
                    transcript = "",
                    statusSubtitle = "Ação cancelada. Pode falar outro comando."
                )
            )
        }
        startVoiceListeningInternal(appContext)
    }

    fun selectVoiceContact(contact: ContactInfo, context: Context) {
        val state = _uiState.value.voiceAssistantState
        val mode = state.pendingContactMode ?: "CALL"
        val message = state.pendingContactMessage
        val action = if (mode == "WHATSAPP") {
            VoiceAction.WhatsAppMessage(contact.name, message)
        } else {
            VoiceAction.CallContact("${contact.name} (${contact.phoneNumber})")
        }
        scheduleSensitiveCountdown(
            action = action,
            subtitle = if (mode == "WHATSAPP") "Abrindo WhatsApp em 2 segundos..." else "Ligando em 2 segundos...",
            resolvedContact = contact,
            contactMode = mode,
            contactMessage = message,
            context = context
        )
    }

    fun confirmVoiceCountdownNow(context: Context) {
        voiceCountdownJob?.cancel()
        val action = pendingSensitiveVoiceAction ?: return
        val contact = pendingResolvedContact
        val mode = pendingResolvedContactMode
        val message = pendingResolvedContactMsg
        pendingSensitiveVoiceAction = null
        pendingResolvedContact = null
        pendingResolvedContactMode = null
        pendingResolvedContactMsg = null

        viewModelScope.launch {
            when (action) {
                is VoiceAction.LockScreen -> {
                    val res = GestureFallbackResolver.resolveLockScreen(
                        tryDeviceAdminLock = { TesseraDeviceAdminReceiver.lockNow(context) }
                    )
                    if (res == GestureFallbackResolver.LockResolution.LOCKED_BY_DEVICE_ADMIN) {
                        closeVoiceAssistant()
                    } else {
                        _uiState.update {
                            it.copy(
                                isLockGestureSetupDialogOpen = true,
                                voiceAssistantState = it.voiceAssistantState.copy(
                                    phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.ERROR,
                                    errorMessage = "Ative o Administrador do Dispositivo para bloquear a tela."
                                )
                            )
                        }
                    }
                }
                is VoiceAction.DriveBackupNow -> {
                    closeVoiceAssistant()
                    backupToGoogleDriveNow(context) {
                        openSettingsAt(com.tessera.launcher.ui.state.SettingsSubScreen.EXTRAS)
                    }
                }
                is VoiceAction.CallContact -> {
                    val number = contact?.phoneNumber.orEmpty()
                    closeVoiceAssistant()
                    openDialerWithNumber(number, action.contactQuery, context)
                }
                is VoiceAction.WhatsAppMessage -> {
                    closeVoiceAssistant()
                    launchWhatsAppDirect(contact?.phoneNumber, message, context)
                }
                is VoiceAction.CoreTransaction -> {
                    val res = TesseraCoreBridgeClient.quickTransaction(
                        amount = action.amount,
                        type = action.type,
                        description = action.description
                    )
                    res.onSuccess { msg ->
                        showVoiceDoneAndMaybeSpeak(
                            title = action.displayTitle,
                            subtitle = msg,
                            iconKey = action.iconKey,
                            spoken = msg
                        )
                    }.onFailure { err ->
                        showVoiceError(err.localizedMessage ?: "Falha ao registrar no Tessera Core.")
                    }
                }
                is VoiceAction.CoreMarket -> {
                    TesseraCoreBridgeClient.addMarketItems(action.items)
                        .onSuccess { msg ->
                            showVoiceDoneAndMaybeSpeak(action.displayTitle, msg, action.iconKey, msg)
                        }
                        .onFailure { err ->
                            showVoiceError(err.localizedMessage ?: "Falha ao adicionar ao mercado.")
                        }
                }
                is VoiceAction.CorePunchClock -> {
                    TesseraCoreBridgeClient.punchTimeClock("TOGGLE")
                        .onSuccess { msg ->
                            showVoiceDoneAndMaybeSpeak(action.displayTitle, msg, action.iconKey, msg)
                        }
                        .onFailure { err ->
                            showVoiceError(err.localizedMessage ?: "Falha ao bater ponto.")
                        }
                }
                is VoiceAction.CoreWater -> {
                    TesseraCoreBridgeClient.logHealth(waterMl = action.ml)
                        .onSuccess { msg ->
                            showVoiceDoneAndMaybeSpeak(action.displayTitle, msg, action.iconKey, "Água registrada.")
                        }
                        .onFailure { err ->
                            showVoiceError(err.localizedMessage ?: "Falha ao registrar hidratação.")
                        }
                }
                is VoiceAction.CoreWeight -> {
                    TesseraCoreBridgeClient.logHealth(weightKg = action.kg)
                        .onSuccess { msg ->
                            showVoiceDoneAndMaybeSpeak(action.displayTitle, msg, action.iconKey, "Peso atualizado.")
                        }
                        .onFailure { err ->
                            showVoiceError(err.localizedMessage ?: "Falha ao registrar peso.")
                        }
                }
                else -> {}
            }
        }
    }

    private suspend fun executeImmediateSafeAction(action: VoiceAction, context: Context) {
        when (action) {
            is VoiceAction.OpenApp -> {
                showVoiceDoneAndMaybeSpeak(
                    title = action.displayTitle,
                    subtitle = "Abrindo aplicativo...",
                    iconKey = action.iconKey,
                    spoken = "Abrindo ${action.app.label}"
                )
                delay(240L)
                closeVoiceAssistant()
                launchApp(action.app)
            }
            is VoiceAction.OpenSettings -> {
                closeVoiceAssistant()
                openSettingsAt(action.screen)
            }
            is VoiceAction.ToggleTorch -> {
                val desired = action.desiredState
                if (desired == null || desired != _uiState.value.isTorchOn) {
                    toggleTorch()
                }
                val isOnNow = desired ?: !_uiState.value.isTorchOn
                val text = if (isOnNow) "Lanterna ligada." else "Lanterna desligada."
                showVoiceDoneAndMaybeSpeak(text, "Controle rápido", action.iconKey, text)
            }
            is VoiceAction.SetRingerMode -> {
                val target = when (action.mode) {
                    "SILENT" -> android.media.AudioManager.RINGER_MODE_SILENT
                    "VIBRATE" -> android.media.AudioManager.RINGER_MODE_VIBRATE
                    else -> android.media.AudioManager.RINGER_MODE_NORMAL
                }
                quickSettingsHelper.setRingerMode(target)
                showVoiceDoneAndMaybeSpeak(action.displayTitle, "Áudio do aparelho atualizado", action.iconKey, action.displayTitle)
            }
            is VoiceAction.MediaControl -> {
                if (!_uiState.value.hasNotificationAccess) {
                    showVoiceError("Ative o Acesso a Notificações em Permissões para controlar músicas.")
                    return
                }
                when (action.command) {
                    "NEXT" -> skipNextMedia()
                    "PREV" -> skipPreviousMedia()
                    else -> togglePlayPauseMedia()
                }
                showVoiceDoneAndMaybeSpeak(action.displayTitle, "Mídia controlada", action.iconKey, null)
            }
            is VoiceAction.StartZenMode -> {
                startZenMode(action.minutes)
                val msg = "Modo Foco ativado por ${action.minutes} minutos."
                showVoiceDoneAndMaybeSpeak(msg, "Apps de distração bloqueados", action.iconKey, msg)
            }
            is VoiceAction.StopZenMode -> {
                stopZenMode()
                showVoiceDoneAndMaybeSpeak("Modo Foco desativado", "Todos os apps liberados", action.iconKey, "Modo Foco desativado.")
            }
            is VoiceAction.OpenStandBy -> {
                closeVoiceAssistant()
                openPhotoStandBy()
            }
            is VoiceAction.SetThemeMode -> {
                setThemeMode(action.mode)
                showVoiceDoneAndMaybeSpeak(action.displayTitle, "Tema atualizado", action.iconKey, action.displayTitle)
            }
            is VoiceAction.AddNote -> {
                addNoteTask(action.text)
                showVoiceDoneAndMaybeSpeak("Nota salva", action.text, action.iconKey, "Anotado.")
            }
            is VoiceAction.SetTimer -> {
                val ok = runCatching {
                    val intent = android.content.Intent(android.provider.AlarmClock.ACTION_SET_TIMER).apply {
                        putExtra(android.provider.AlarmClock.EXTRA_LENGTH, action.seconds)
                        putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, false)
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    true
                }.getOrDefault(false)
                if (ok) {
                    closeVoiceAssistant()
                } else {
                    showVoiceError("Não foi possível abrir o relógio para definir o timer.")
                }
            }
            is VoiceAction.SetAlarm -> {
                val ok = runCatching {
                    val intent = android.content.Intent(android.provider.AlarmClock.ACTION_SET_ALARM).apply {
                        putExtra(android.provider.AlarmClock.EXTRA_HOUR, action.hour)
                        putExtra(android.provider.AlarmClock.EXTRA_MINUTES, action.minute)
                        putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, false)
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    true
                }.getOrDefault(false)
                if (ok) {
                    closeVoiceAssistant()
                } else {
                    showVoiceError("Não foi possível abrir o relógio para agendar o alarme.")
                }
            }
            is VoiceAction.QueryWeather -> {
                val weather = _uiState.value.weatherInfo
                if (weather == null) {
                    refreshWeather(force = true)
                    showVoiceDoneAndMaybeSpeak(
                        "Clima indisponível",
                        "Verifique a localização em Permissões ou cidade manual nos Widgets.",
                        action.iconKey,
                        "Ainda não tenho a previsão do tempo carregada."
                    )
                } else {
                    val reply = "Em ${weather.cityName}, faz ${weather.displayTemperature} com ${weather.condition.lowercase()} e sensação de ${weather.displayApparent}."
                    showVoiceDoneAndMaybeSpeak("${weather.displayTemperature} • ${weather.cityName}", reply, action.iconKey, reply)
                }
            }
            is VoiceAction.QueryCalendar -> {
                val events = _uiState.value.upcomingCalendarEvents
                if (!_uiState.value.hasCalendarPermission) {
                    showVoiceError("Ative a permissão de Agenda em Permissões para eu consultar seus compromissos.")
                } else if (events.isEmpty()) {
                    val msg = "Você não tem compromissos próximos na agenda."
                    showVoiceDoneAndMaybeSpeak("Agenda livre", msg, action.iconKey, msg)
                } else {
                    val next = events.first()
                    val msg = "Seu próximo compromisso é \"${next.title}\" às ${next.timeFormatted}."
                    showVoiceDoneAndMaybeSpeak(next.title, msg, action.iconKey, msg)
                }
            }
            is VoiceAction.QueryScreenTime -> {
                val info = _uiState.value.screenTimeInfo
                if (info == null || !info.hasPermission) {
                    showVoiceError("Ative o Acesso a Dados de Uso em Permissões para consultar o tempo de tela.")
                } else {
                    val topApp = info.topApps.firstOrNull()?.let { " O mais usado foi ${it.appName} (${it.formattedTime})." }.orEmpty()
                    val msg = "Você usou o celular por ${info.formattedTotalTime} hoje.$topApp"
                    showVoiceDoneAndMaybeSpeak("Uso hoje: ${info.formattedTotalTime}", msg, action.iconKey, msg)
                }
            }
            is VoiceAction.ExternalSearch -> {
                val encoded = Uri.encode(action.query)
                val uri = when (action.engine) {
                    "YOUTUBE" -> Uri.parse("https://www.youtube.com/results?search_query=$encoded")
                    "MAPS" -> Uri.parse("geo:0,0?q=$encoded")
                    else -> Uri.parse("https://www.google.com/search?q=$encoded")
                }
                closeVoiceAssistant()
                runCatching {
                    context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, uri).apply {
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                }
            }
            is VoiceAction.LocalOmni -> {
                val r = action.omniResult
                val detail = listOfNotNull(r.primaryResult, r.secondaryDetail).joinToString(" — ")
                showVoiceDoneAndMaybeSpeak(r.primaryResult, r.secondaryDetail.orEmpty(), action.iconKey, r.primaryResult)
            }
            is VoiceAction.CoreBalance -> {
                val snap = TesseraCoreBridgeClient.snapshot.value
                if (snap == null || !snap.hasSyncedData) {
                    showVoiceError("Tessera Core não sincronizado ainda.")
                } else if (snap.isFinanceMasked) {
                    showVoiceDoneAndMaybeSpeak("Valores ocultos", "Desative a máscara no Tessera Core para ver valores.", action.iconKey, "Seus valores financeiros estão ocultos por privacidade.")
                } else {
                    val value = if (action.kind == "VR") snap.financeVrBalance else snap.financeBalance
                    val formatted = "R$ %.2f".format(value).replace('.', ',')
                    val title = if (action.kind == "VR") "Saldo VR: $formatted" else "Saldo Geral: $formatted"
                    showVoiceDoneAndMaybeSpeak(title, "Sincronizado do Tessera Core", action.iconKey, "Seu $title")
                }
            }
            else -> {}
        }
    }

    private fun openDialerWithNumber(phoneNumber: String, fallbackName: String, context: Context) {
        val clean = phoneNumber.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        runCatching {
            val intent = android.content.Intent(
                android.content.Intent.ACTION_DIAL,
                if (clean.isNotBlank()) Uri.parse("tel:$clean") else Uri.parse("tel:")
            ).apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            showVoiceError("Não foi possível abrir o discador para $fallbackName.")
        }
    }

    private fun launchWhatsAppDirect(phone: String?, message: String?, context: Context) {
        val digits = phone?.filter { it.isDigit() }.orEmpty()
        val encodedText = Uri.encode(message.orEmpty())
        val uri = when {
            digits.isNotBlank() && !message.isNullOrBlank() ->
                Uri.parse("https://api.whatsapp.com/send?phone=$digits&text=$encodedText")
            digits.isNotBlank() ->
                Uri.parse("https://api.whatsapp.com/send?phone=$digits")
            !message.isNullOrBlank() ->
                Uri.parse("whatsapp://send?text=$encodedText")
            else -> Uri.parse("whatsapp://send")
        }
        runCatching {
            context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, uri).apply {
                setPackage("com.whatsapp")
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }.onFailure {
            runCatching {
                context.packageManager.getLaunchIntentForPackage("com.whatsapp")?.let { fallback ->
                    fallback.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(fallback)
                }
            }
        }
    }

    private fun showVoiceDoneAndMaybeSpeak(
        title: String,
        subtitle: String,
        iconKey: String?,
        spoken: String?
    ) {
        _uiState.update {
            it.copy(
                voiceAssistantState = it.voiceAssistantState.copy(
                    phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.ACTION_DONE,
                    actionLabel = title,
                    actionIconKey = iconKey,
                    statusTitle = title,
                    statusSubtitle = subtitle
                )
            )
        }
        if (!spoken.isNullOrBlank()) {
            maybeSpeakVoiceText(spoken)
        }
    }

    private fun showVoiceError(message: String) {
        _uiState.update {
            it.copy(
                voiceAssistantState = it.voiceAssistantState.copy(
                    phase = com.tessera.launcher.ui.state.VoiceAssistantPhase.ERROR,
                    errorMessage = message
                )
            )
        }
    }

    private fun maybeSpeakVoiceText(text: String) {
        if (!_uiState.value.isVoiceTtsEnabled) return
        voiceEngine.speak(text, forceEvenIfSilent = false) { speaking ->
            _uiState.update {
                it.copy(
                    voiceAssistantState = it.voiceAssistantState.copy(isSpeaking = speaking)
                )
            }
        }
    }

    fun speakVoiceReplyNow() {
        val vs = _uiState.value.voiceAssistantState
        val text = vs.aiReplyText?.takeIf { it.isNotBlank() }
            ?: vs.statusSubtitle.takeIf { it.isNotBlank() }
            ?: vs.actionLabel
            ?: return
        voiceEngine.speak(text, forceEvenIfSilent = true) { speaking ->
            _uiState.update {
                it.copy(
                    voiceAssistantState = it.voiceAssistantState.copy(isSpeaking = speaking)
                )
            }
        }
    }

    fun stopVoiceSpeaking() {
        voiceEngine.stopSpeaking()
        _uiState.update {
            it.copy(voiceAssistantState = it.voiceAssistantState.copy(isSpeaking = false))
        }
    }

    companion object {
        private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}\$")
        private val OTP_SPLIT_REGEX = Regex("[:|\\s]+")
        private val OTP_CODE_REGEX = Regex("^\\d{6}\$")
    }
}


