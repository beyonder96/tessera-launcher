package com.tessera.launcher.ui.screens

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.tessera.launcher.ui.theme.tokens.Tessera
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tessera.launcher.BuildConfig
import com.tessera.launcher.data.helper.ContactInfo
import com.tessera.launcher.data.helper.TesseraCrashHandler
import com.tessera.launcher.data.license.BillingConfig
import com.tessera.launcher.data.model.AppInfo
import com.tessera.launcher.data.receiver.TesseraDeviceAdminReceiver
import com.tessera.launcher.data.service.TesseraMediaService
import com.tessera.launcher.ui.TesseraLauncherUpdateDialog
import com.tessera.launcher.ui.components.AiResponseCard
import com.tessera.launcher.ui.components.Alphabet
import com.tessera.launcher.ui.components.AlphabetScroller
import com.tessera.launcher.ui.components.AppCategoriesBar
import com.tessera.launcher.ui.components.AppContextMenu
import com.tessera.launcher.ui.components.AppPopUpWidgetModal
import com.tessera.launcher.ui.components.ZenFocusCard
import com.tessera.launcher.ui.components.AppListEmptyState
import com.tessera.launcher.ui.components.AppListErrorState
import com.tessera.launcher.ui.components.AppListItem
import com.tessera.launcher.ui.components.AppListSkeleton
import com.tessera.launcher.ui.components.CalculatorCard
import com.tessera.launcher.ui.components.EditorialClockWidget
import com.tessera.launcher.ui.components.clock.HomeClockCatalog
import com.tessera.launcher.ui.components.clock.HomeClockPreviewOverlay
import com.tessera.launcher.ui.components.search.SearchBarPreviewOverlay
import com.tessera.launcher.ui.components.search.SearchBarStyleCatalog
import com.tessera.launcher.ui.components.DrawerFoldersSection
import com.tessera.launcher.ui.components.FolderSearchCard
import com.tessera.launcher.ui.components.LocalLateralPanelProgress
import com.tessera.launcher.ui.components.ModernWidgetPickerBottomSheet
import com.tessera.launcher.ui.screens.ProUpgradeDialog
import com.tessera.launcher.ui.screens.OnboardingScreen
import com.tessera.launcher.ui.components.OmniResultCard
import com.tessera.launcher.ui.components.BatteryConfigBottomSheet
import com.tessera.launcher.ui.components.CalendarConfigBottomSheet
import com.tessera.launcher.ui.components.FolderViewBottomSheet
import com.tessera.launcher.ui.components.MediaConfigBottomSheet
import com.tessera.launcher.ui.components.NotesConfigBottomSheet
import com.tessera.launcher.ui.components.NotesTasksManagerBottomSheet
import com.tessera.launcher.ui.components.PhotoStandByModal
import com.tessera.launcher.ui.components.PhotoWidget
import com.tessera.launcher.ui.components.SearchExternalActions
import com.tessera.launcher.ui.components.SearchMorphingDock
import com.tessera.launcher.ui.components.SettingIndexItem
import com.tessera.launcher.ui.components.CommandsChipsRow
import com.tessera.launcher.ui.components.SmartDockRow
import com.tessera.launcher.ui.components.WeatherConfigBottomSheet
import com.tessera.launcher.ui.components.NotificationsHubBottomSheet
import com.tessera.launcher.ui.components.TesseraCheckoutModal
import com.tessera.launcher.ui.components.TesseraVoiceAssistantSheet
import com.tessera.launcher.ui.components.WidgetsPanel
import com.tessera.launcher.ui.components.TesseraSegmentedControl
import com.tessera.launcher.ui.state.AppFolder
import com.tessera.launcher.ui.state.AppsListState
import com.tessera.launcher.ui.state.FeedState
import com.tessera.launcher.ui.state.SettingsSubScreen
import com.tessera.launcher.ui.state.WidgetConfigType
import com.tessera.launcher.ui.theme.AmoledBlack
import com.tessera.launcher.ui.theme.CharcoalBackground
import com.tessera.launcher.ui.theme.DarkBackground
import com.tessera.launcher.ui.theme.DarkBackgroundTranslucent
import com.tessera.launcher.ui.theme.LightBackground
import com.tessera.launcher.ui.theme.tokens.LateralSpatialMath
import com.tessera.launcher.ui.viewmodel.MainViewModel
import com.tessera.launcher.ui.viewmodel.delegates.HomeGestureMath
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onPickPhoto: () -> Unit,
    onPickWallpaper: () -> Unit = {},
    onRequestCalendarPermission: () -> Unit,
    onRequestContactsPermission: () -> Unit = {},
    onRequestLocationPermission: () -> Unit = {},
    onRequestRecordAudioPermission: () -> Unit = {},
    appWidgetHost: AppWidgetHost? = null,
    appWidgetManager: AppWidgetManager? = null,
    onAddAppWidget: () -> Unit = {},
    onPickAndLinkWidget: (String) -> Unit = {},
    onSelectAppWidget: (AppWidgetProviderInfo, String?) -> Unit = { _, _ -> },
    onRemoveAppWidget: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val wallpaperBitmap by viewModel.wallpaperBitmap.collectAsStateWithLifecycle()

    LaunchedEffect(
        uiState.isMasterAccess,
        uiState.isVoiceAssistantEnabled,
        uiState.isVoiceWakeWordEnabled,
        uiState.hasRecordAudioPermission,
        uiState.voiceAssistantState.isOpen,
        uiState.isDrawerOpen,
        uiState.isSettingsOpen,
        uiState.isFeedOpen,
        uiState.shouldShowOnboarding,
        uiState.isPhotoStandByOpen,
        uiState.isNotificationsHubOpen,
        uiState.isCheckoutModalOpen,
        uiState.isWidgetPickerOpen
    ) {
        viewModel.syncWakeWordListeningState()
    }

    val isDrawerOrSearchOpen = uiState.isDrawerOpen || uiState.isSearchExpanded || uiState.searchQuery.isNotEmpty()
    val isOtherOpen = uiState.isSettingsOpen || uiState.isFeedOpen

    val targetBlurDp = when {
        isDrawerOrSearchOpen -> {
            val base = if (uiState.homeWallpaperBlur > 0) {
                ((uiState.homeWallpaperBlur / 100f) * 20f + 25f).dp
            } else {
                28.dp
            }
            val extra = if (uiState.isDrawerGlassEnabled && uiState.drawerGlassOpacity > 0) {
                ((uiState.drawerGlassOpacity / 100f) * 20f).dp
            } else {
                12.dp
            }
            (base + extra).coerceIn(25.dp, 65.dp)
        }
        isOtherOpen -> 25.dp
        else -> {
            if (uiState.homeWallpaperBlur <= 0) 0.dp
            else ((uiState.homeWallpaperBlur / 100f) * 40f).dp
        }
    }

    val animatedBlurDp by animateDpAsState(
        targetValue = targetBlurDp,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "wallpaperBlurAnimation"
    )

    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }.coerceAtLeast(1f)
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }.coerceAtLeast(1f)

    val panelProgress = remember { Animatable(if (uiState.isFeedOpen) 1f else 0f) }
    val drawerProgress = remember { Animatable(if (uiState.isDrawerOpen || uiState.searchQuery.isNotEmpty()) 1f else 0f) }
    var pendingPanelVelocity by remember { mutableFloatStateOf(0f) }
    var pendingDrawerVelocity by remember { mutableFloatStateOf(0f) }
    var drawerPredictiveBack by remember { mutableFloatStateOf(0f) }
    var settingsPredictiveBack by remember { mutableFloatStateOf(0f) }
    var isDraggingLateral by remember { mutableStateOf(false) }
    var isDraggingDrawer by remember { mutableStateOf(false) }
    val lateralSnapGen = remember { intArrayOf(0) }
    val drawerSnapGen = remember { intArrayOf(0) }

    val drawerKeyboardDismissNestedScroll = remember(keyboardController, focusManager) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && abs(available.y) > 4f) {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(uiState.isFeedOpen, isDraggingLateral) {
        val vel = pendingPanelVelocity
        pendingPanelVelocity = 0f
        if (uiState.isFeedOpen) {
            panelProgress.animateTo(
                targetValue = 1f,
                animationSpec = LateralSpatialMath.springSpatialCinematic,
                initialVelocity = vel
            )
        } else if (!isDraggingLateral && panelProgress.value > 0f) {
            panelProgress.animateTo(
                targetValue = 0f,
                animationSpec = LateralSpatialMath.springSpatialCinematic,
                initialVelocity = vel
            )
        }
    }

    val targetDrawerOpen = uiState.isDrawerOpen || uiState.searchQuery.isNotEmpty()
    val drawerSpatialSpec = Tessera.motion.springDrawer
    val isPanelAtRest by remember { derivedStateOf { panelProgress.value <= 0.01f } }
    val isDrawerAtRest by remember { derivedStateOf { drawerProgress.value <= 0.01f } }
    val isClockVisibleByDrawer by remember { derivedStateOf { drawerProgress.value < 0.85f } }
    val isDrawerProgressVisible by remember { derivedStateOf { drawerProgress.value > 0.005f } }

    LaunchedEffect(targetDrawerOpen, isDraggingDrawer) {
        val vel = pendingDrawerVelocity
        pendingDrawerVelocity = 0f
        if (targetDrawerOpen) {
            drawerProgress.animateTo(
                targetValue = 1f,
                animationSpec = drawerSpatialSpec,
                initialVelocity = vel
            )
        } else if (!isDraggingDrawer && drawerProgress.value > 0f) {
            drawerProgress.animateTo(
                targetValue = 0f,
                animationSpec = drawerSpatialSpec,
                initialVelocity = vel
            )
        }
    }

    LaunchedEffect(uiState.shouldShowOnboarding) {
        if (!uiState.shouldShowOnboarding) {
            drawerPredictiveBack = 0f
            settingsPredictiveBack = 0f
            if (!targetDrawerOpen && drawerProgress.value > 0f) {
                drawerProgress.snapTo(0f)
            }
            if (!uiState.isFeedOpen && panelProgress.value > 0f) {
                panelProgress.snapTo(0f)
            }
        }
    }

    val currentTargetDrawerOpen by rememberUpdatedState(targetDrawerOpen)
    val currentIsDraggingDrawer by rememberUpdatedState(isDraggingDrawer)
    val currentIsFeedOpen by rememberUpdatedState(uiState.isFeedOpen)
    val currentIsDraggingLateral by rememberUpdatedState(isDraggingLateral)

    val listState = rememberLazyListState()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                drawerPredictiveBack = 0f
                settingsPredictiveBack = 0f
                if (currentTargetDrawerOpen && !currentIsDraggingDrawer && drawerProgress.value < 1f) {
                    scope.launch { drawerProgress.snapTo(1f) }
                } else if (!currentTargetDrawerOpen && !currentIsDraggingDrawer && drawerProgress.value > 0f) {
                    scope.launch { drawerProgress.snapTo(0f) }
                }
                if (currentIsFeedOpen && !currentIsDraggingLateral && panelProgress.value < 1f) {
                    scope.launch { panelProgress.snapTo(1f) }
                } else if (!currentIsFeedOpen && !currentIsDraggingLateral && panelProgress.value > 0f) {
                    scope.launch { panelProgress.snapTo(0f) }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var selectedAppForMenu by remember { mutableStateOf<AppInfo?>(null) }
    var activePopUpWidgetApp by remember { mutableStateOf<AppInfo?>(null) }
    var isNotesTasksOpen by remember { mutableStateOf(false) }
    var folderToView by remember { mutableStateOf<AppFolder?>(null) }
    var isClockPreviewOpen by remember { mutableStateOf(false) }
    var isSearchBarPreviewOpen by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(uiState.homeResetTick, uiState.isDrawerOpen, uiState.isSettingsOpen, uiState.isFeedOpen) {
        if (uiState.homeResetTick > 0L || uiState.isDrawerOpen || uiState.isSettingsOpen || uiState.isFeedOpen) {
            isClockPreviewOpen = false
            isSearchBarPreviewOpen = false
        }
    }

    DisposableEffect(lifecycleOwner) {
        val stopObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                isClockPreviewOpen = false
                isSearchBarPreviewOpen = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(stopObserver)
        onDispose { lifecycleOwner.lifecycle.removeObserver(stopObserver) }
    }

    val canStartHomeGesture = !isClockPreviewOpen && !isSearchBarPreviewOpen && HomeGestureMath.canStartHomeGesture(
        state = uiState,
        hasFolderOpen = folderToView != null,
        hasAppMenuOpen = selectedAppForMenu != null,
        hasPopUpWidgetOpen = activePopUpWidgetApp != null
    )

    val isRestingHomeScreen = canStartHomeGesture &&
        isPanelAtRest &&
        isDrawerAtRest

    val currentCanStartHomeGesture by rememberUpdatedState(canStartHomeGesture)
    val currentLeftScreenMode by rememberUpdatedState(uiState.leftScreenMode)
    val currentIsZenMode by rememberUpdatedState(uiState.isZenModeActive)
    val currentHasProAccess by rememberUpdatedState(uiState.hasProAccess)
    val currentDoubleTapEnabled by rememberUpdatedState(uiState.isDoubleTapEnabled)
    val currentDoubleTapAction by rememberUpdatedState(uiState.doubleTapAction)
    val currentHoldEnabled by rememberUpdatedState(uiState.isHoldEnabled)
    val currentHoldAction by rememberUpdatedState(uiState.holdAction)
    val currentSwipeDownEnabled by rememberUpdatedState(uiState.isSwipeDownEnabled)
    val currentSwipeDownAction by rememberUpdatedState(uiState.swipeDownAction)
    val currentSwipeUpEnabled by rememberUpdatedState(uiState.isSwipeUpEnabled)
    val currentSwipeUpAction by rememberUpdatedState(uiState.swipeUpAction)
    val currentSwipeLeftEnabled by rememberUpdatedState(uiState.isSwipeLeftEnabled)
    val currentSwipeLeftAction by rememberUpdatedState(uiState.swipeLeftAction)
    val currentSwipeRightEnabled by rememberUpdatedState(uiState.isSwipeRightEnabled)
    val currentSwipeRightAction by rememberUpdatedState(uiState.swipeRightAction)
    val currentPinchInEnabled by rememberUpdatedState(uiState.isPinchInEnabled)
    val currentPinchInAction by rememberUpdatedState(uiState.pinchInAction)
    val currentPinchOutEnabled by rememberUpdatedState(uiState.isPinchOutEnabled)
    val currentPinchOutAction by rememberUpdatedState(uiState.pinchOutAction)
    val currentSwipeUpTwoFingersEnabled by rememberUpdatedState(uiState.isSwipeUpTwoFingersEnabled)
    val currentSwipeUpTwoFingersAction by rememberUpdatedState(uiState.swipeUpTwoFingersAction)
    val currentSwipeDownTwoFingersEnabled by rememberUpdatedState(uiState.isSwipeDownTwoFingersEnabled)
    val currentSwipeDownTwoFingersAction by rememberUpdatedState(uiState.swipeDownTwoFingersAction)
    val currentDoubleFingerTapEnabled by rememberUpdatedState(uiState.isDoubleFingerTapEnabled)
    val currentDoubleFingerTapAction by rememberUpdatedState(uiState.doubleFingerTapAction)

    val allApps = remember(uiState.allInstalledApps, uiState.appsState, uiState.hiddenAppsPackages, uiState.isPinUnlocked) {
        val base = uiState.allInstalledApps.ifEmpty {
            (uiState.appsState as? AppsListState.Success)?.apps ?: emptyList()
        }
        if (uiState.isPinUnlocked || uiState.hiddenAppsPackages.isEmpty()) base
        else base.filterNot { uiState.hiddenAppsPackages.contains(it.packageName) }
    }

    PredictiveBackHandler(enabled = !isRestingHomeScreen) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                val p = backEvent.progress.coerceIn(0f, 1f)
                when {
                    activePopUpWidgetApp != null || folderToView != null || selectedAppForMenu != null -> Unit
                    uiState.isSettingsOpen && uiState.currentSettingsScreen == SettingsSubScreen.MAIN -> {
                        settingsPredictiveBack = p
                    }
                    uiState.isFeedOpen || panelProgress.value > 0.01f -> {
                        panelProgress.snapTo((1f - p * 0.35f).coerceIn(0f, 1f))
                    }
                    uiState.isDrawerOpen || uiState.isSearchExpanded || uiState.searchQuery.isNotEmpty() -> {
                        drawerPredictiveBack = p * 0.55f
                    }
                }
            }
            settingsPredictiveBack = 0f
            drawerPredictiveBack = 0f
            if (activePopUpWidgetApp != null) {
                activePopUpWidgetApp = null
                return@PredictiveBackHandler
            }
            if (uiState.isFeedOpen || panelProgress.value > 0.01f) {
                scope.launch {
                    panelProgress.animateTo(0f, LateralSpatialMath.springSpatialCinematic)
                    viewModel.closeFeed()
                }
                return@PredictiveBackHandler
            }
            val handled = viewModel.handleBackPress()
            if (handled) {
                focusManager.clearFocus()
                keyboardController?.hide()
            }
        } catch (cancel: CancellationException) {
            settingsPredictiveBack = 0f
            drawerPredictiveBack = 0f
            if (uiState.isFeedOpen && panelProgress.value < 1f) {
                scope.launch {
                    panelProgress.animateTo(1f, LateralSpatialMath.springSpatialCinematic)
                }
            }
            throw cancel
        }
    }

    // Abertura imediata e fluida do teclado ao abrir busca ou drawer (com retry resiliente de montagem de layout)
    LaunchedEffect(uiState.isSearchExpanded, uiState.isDrawerOpen, uiState.searchQuery) {
        val isExplicitAiSearch = uiState.isMasterAccess && (
            uiState.searchQuery.contains("@ai", ignoreCase = true) ||
            uiState.searchQuery.contains("@groq", ignoreCase = true) ||
            uiState.searchQuery.contains("@gemini", ignoreCase = true)
        )
        if ((uiState.isSearchExpanded || uiState.isDrawerOpen) && (uiState.isAutoOpenKeyboard || isExplicitAiSearch)) {
            kotlinx.coroutines.delay(16)
            try {
                focusRequester.requestFocus()
                keyboardController?.show()
            } catch (_: Exception) {
                kotlinx.coroutines.delay(55)
                try {
                    focusRequester.requestFocus()
                    keyboardController?.show()
                } catch (_: Exception) {}
            }
        } else if (!uiState.isSearchExpanded && !uiState.isDrawerOpen) {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    // Redefinição de scroll para o topo da gaveta ao abrir ou limpar a busca
    val isAppsReady = uiState.appsState is AppsListState.Success
    LaunchedEffect(uiState.isDrawerOpen, uiState.searchQuery.isEmpty(), isAppsReady) {
        if (uiState.isDrawerOpen && uiState.searchQuery.isEmpty() && isAppsReady) {
            listState.scrollToItem(0)
        }
    }

    // Redefinição imediata do scroll para o topo ao digitar qualquer termo na pesquisa
    LaunchedEffect(uiState.searchQuery) {
        if (uiState.searchQuery.isNotBlank()) {
            listState.scrollToItem(0)
        }
    }

    val statusBarTopPadding = if (uiState.isShowStatusBarEnabled) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    } else {
        0.dp
    }

    // Pastas correspondentes à busca (se houver)
    val matchingFolders = remember(uiState.searchQuery, uiState.appFolders) {
        val normalizedQuery = AppInfo.normalize(uiState.searchQuery.trim())
        if (normalizedQuery.isNotEmpty()) {
            uiState.appFolders.filter { AppInfo.normalize(it.name).contains(normalizedQuery) }
        } else {
            emptyList()
        }
    }

    val baseBackgroundColor = if (uiState.isSystemWallpaperEnabled) {
        Color.Transparent
    } else {
        Tessera.palette.background
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBackgroundColor)
    ) {
        // Camada 0: Papel de Parede da Tela Inicial com Borrão Dinâmico Acelerado por GPU
        if (uiState.isSystemWallpaperEnabled) {
            val safeWallpaper = remember(wallpaperBitmap) {
                runCatching {
                    wallpaperBitmap?.takeIf { !it.isRecycled }?.asImageBitmap()
                }.getOrNull()
            }
            if (safeWallpaper != null) {
                Image(
                    bitmap = safeWallpaper,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (animatedBlurDp > 0.dp) {
                                Modifier
                                    .graphicsLayer {
                                        scaleX = 1.10f
                                        scaleY = 1.10f
                                    }
                                    .blur(radius = animatedBlurDp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                            } else {
                                Modifier
                            }
                        ),
                    contentScale = ContentScale.Crop
                )
            }

            // Camada de Escurecimento / Tint Suave para Legibilidade dos Widgets e Textos
            val restingDimAlpha = ((uiState.homeWallpaperBlur / 100f) * 0.40f).coerceIn(0f, 0.45f)
            val effectiveAlpha = if (wallpaperBitmap != null) {
                restingDimAlpha
            } else {
                ((uiState.homeWallpaperBlur / 100f) * 0.20f).coerceIn(0f, 0.25f)
            }
            if (effectiveAlpha > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (uiState.isLightMode) Color.White.copy(alpha = effectiveAlpha * 0.5f)
                            else Color.Black.copy(alpha = effectiveAlpha)
                        )
                )
            }
        }

        // Camada Principal da Launcher (com profundidade espacial de fundo e paralaxe ao abrir a Tela -1)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = panelProgress.value
                    if (p > 0.001f) {
                        scaleX = LateralSpatialMath.homeScale(p)
                        scaleY = LateralSpatialMath.homeScale(p)
                        translationX = LateralSpatialMath.homeParallaxX(p, screenWidthPx)
                        alpha = LateralSpatialMath.homeAlpha(p)
                    }
                }
                .padding(top = statusBarTopPadding)
                // Gestos com Dois Dedos (passagem Initial: intercepta apenas ao detectar 2+ dedos, sem atrapalhar toques/arrastes de 1 dedo)
                .pointerInput(screenWidthPx, screenHeightPx) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        if (!currentCanStartHomeGesture) {
                            do {
                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                            } while (ev.changes.any { it.pressed })
                            return@awaitEachGesture
                        }
                        var hadTwoPointers = false
                        var initialDistance = 0f
                        var lastDistance = 0f
                        var initialCenterY = 0f
                        var lastCenterY = 0f
                        val startTime = System.currentTimeMillis()

                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val activePointers = event.changes.filter { it.pressed }
                            if (activePointers.size >= 2) {
                                hadTwoPointers = true
                                val p1 = activePointers[0].position
                                val p2 = activePointers[1].position
                                val currentDist = hypot(p1.x - p2.x, p1.y - p2.y)
                                val currentCenter = (p1.y + p2.y) / 2f

                                if (initialDistance == 0f) {
                                    initialDistance = currentDist
                                    initialCenterY = currentCenter
                                }
                                lastDistance = currentDist
                                lastCenterY = currentCenter
                                event.changes.forEach { it.consume() }
                            } else if (hadTwoPointers) {
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })

                        if (hadTwoPointers && initialDistance > 0f && currentCanStartHomeGesture) {
                            val duration = System.currentTimeMillis() - startTime
                            val deltaY = lastCenterY - initialCenterY
                            val distanceDiff = lastDistance - initialDistance
                            val distanceRatio = if (initialDistance > 0f) lastDistance / initialDistance else 1f

                            when {
                                distanceRatio < 0.75f && distanceDiff < -40f && currentPinchInEnabled -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.executeGestureAction(currentPinchInAction, context)
                                }
                                distanceRatio > 1.30f && distanceDiff > 40f && currentPinchOutEnabled -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.executeGestureAction(currentPinchOutAction, context)
                                }
                                deltaY < -50f && abs(deltaY) > abs(distanceDiff) && currentSwipeUpTwoFingersEnabled -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.executeGestureAction(currentSwipeUpTwoFingersAction, context)
                                }
                                deltaY > 50f && abs(deltaY) > abs(distanceDiff) && currentSwipeDownTwoFingersEnabled -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.executeGestureAction(currentSwipeDownTwoFingersAction, context)
                                }
                                duration < 350 && abs(deltaY) < 25f && abs(distanceDiff) < 25f && currentDoubleFingerTapEnabled -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.executeGestureAction(currentDoubleFingerTapAction, context)
                                }
                            }
                        }
                    }
                }
                // Gestos de Toque: Toque duplo e Manter pressionado (chave estável; estado via rememberUpdatedState)
                .pointerInput(screenWidthPx, screenHeightPx) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (currentCanStartHomeGesture && currentDoubleTapEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.executeGestureAction(currentDoubleTapAction, context)
                            }
                        },
                        onLongPress = {
                            if (currentCanStartHomeGesture && currentHoldEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.executeGestureAction(currentHoldAction, context)
                            }
                        }
                    )
                }
                // Gestos de Deslizar 1:1: Gaveta Vertical, Tela Lateral (-1) e Ações Rápidas (nunca cancela no meio do arraste)
                .pointerInput(screenWidthPx, screenHeightPx) {
                    val drawerDragSpanPx = (screenHeightPx * 0.34f).coerceAtLeast(180f)
                    val touchSlop = viewConfiguration.touchSlop.coerceAtLeast(14f)

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        if (!currentCanStartHomeGesture) {
                            do {
                                val ev = awaitPointerEvent()
                            } while (ev.changes.any { it.pressed })
                            return@awaitEachGesture
                        }

                        var totalDragX = 0f
                        var totalDragY = 0f
                        var lockedAxis = 0 // 0=none, 1=horizontal, 2=vertical
                        var trackingLateral = false
                        var trackingDrawer = false
                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)
                        var gestureFinishedCleanly = false
                        val defaultSwipeUpOpensDrawer = !currentSwipeUpEnabled ||
                            currentSwipeUpAction == "open_drawer" ||
                            currentSwipeUpAction == "open_keyboard"

                        try {
                            var lastPos = down.position
                            val pointerId = down.id
                            while (true) {
                                val event = awaitPointerEvent()
                                val activeCount = event.changes.count { it.pressed }
                                if (activeCount >= 2) {
                                    break
                                }
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed) {
                                    gestureFinishedCleanly = true
                                    break
                                }
                                if (change.isConsumed) {
                                    break
                                }

                                val delta = change.position - lastPos
                                lastPos = change.position
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                totalDragX += delta.x
                                totalDragY += delta.y

                                if (lockedAxis == 0) {
                                    val absX = abs(totalDragX)
                                    val absY = abs(totalDragY)
                                    if (absX > touchSlop || absY > touchSlop) {
                                        lockedAxis = if (absX >= absY) 1 else 2
                                        if (lockedAxis == 1 && totalDragX > 0f &&
                                            currentLeftScreenMode != "disabled" &&
                                            !currentIsZenMode &&
                                            currentHasProAccess
                                        ) {
                                            trackingLateral = true
                                            isDraggingLateral = true
                                            viewModel.warmUpLateralPanel()
                                        } else if (lockedAxis == 2 && totalDragY < 0f && defaultSwipeUpOpensDrawer) {
                                            trackingDrawer = true
                                            isDraggingDrawer = true
                                        }
                                    }
                                }

                                if (lockedAxis != 0) {
                                    change.consume()
                                    if (trackingLateral) {
                                        val p = (totalDragX / screenWidthPx).coerceIn(0f, 1f)
                                        val gen = lateralSnapGen[0]
                                        scope.launch {
                                            if (gen == lateralSnapGen[0]) panelProgress.snapTo(p)
                                        }
                                    } else if (trackingDrawer) {
                                        val p = HomeGestureMath.computeDrawerProgress(totalDragY, drawerDragSpanPx)
                                        val gen = drawerSnapGen[0]
                                        scope.launch {
                                            if (gen == drawerSnapGen[0]) drawerProgress.snapTo(p)
                                        }
                                    }
                                }
                            }
                        } finally {
                            lateralSnapGen[0]++
                            drawerSnapGen[0]++
                            isDraggingLateral = false
                            isDraggingDrawer = false

                            if (gestureFinishedCleanly && (trackingLateral || trackingDrawer || currentCanStartHomeGesture)) {
                                val vel = velocityTracker.calculateVelocity()
                                when {
                                    trackingLateral -> {
                                        val currentP = (totalDragX / screenWidthPx).coerceIn(0f, 1f)
                                        val shouldOpen = maxOf(panelProgress.value, currentP) >= LateralSpatialMath.OPEN_PROGRESS_THRESHOLD ||
                                            vel.x >= LateralSpatialMath.FLING_VELOCITY_THRESHOLD_PX
                                        val normVel = LateralSpatialMath.clampNormalizedVelocity(vel.x, screenWidthPx)
                                        if (shouldOpen) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            pendingPanelVelocity = normVel
                                            viewModel.warmUpLateralPanel()
                                            viewModel.openFeed()
                                        } else {
                                            scope.launch {
                                                panelProgress.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = LateralSpatialMath.springSpatialCinematic,
                                                    initialVelocity = normVel
                                                )
                                            }
                                        }
                                    }
                                    trackingDrawer -> {
                                        val currentP = HomeGestureMath.computeDrawerProgress(totalDragY, drawerDragSpanPx)
                                        val shouldOpen = HomeGestureMath.shouldOpenDrawerOnRelease(
                                            currentProgress = maxOf(drawerProgress.value, currentP),
                                            velocityYPx = vel.y
                                        )
                                        val normVel = ((-vel.y) / drawerDragSpanPx).coerceIn(-3f, 3f)
                                        if (shouldOpen) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            pendingDrawerVelocity = normVel
                                            viewModel.openDrawer()
                                        } else {
                                            scope.launch {
                                                drawerProgress.animateTo(0f, drawerSpatialSpec, initialVelocity = normVel)
                                            }
                                        }
                                    }
                                    else -> {
                                        val absX = abs(totalDragX)
                                        val absY = abs(totalDragY)
                                        if (absY > absX && absY > HomeGestureMath.SWIPE_TRIGGER_THRESHOLD_PX) {
                                            if (totalDragY < 0 && currentSwipeUpEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                viewModel.executeGestureAction(currentSwipeUpAction, context)
                                            } else if (totalDragY > 0 && currentSwipeDownEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                viewModel.executeGestureAction(currentSwipeDownAction, context)
                                            }
                                        } else if (absX > absY && absX > HomeGestureMath.SWIPE_TRIGGER_THRESHOLD_PX) {
                                            if (totalDragX < 0 && currentSwipeLeftEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                viewModel.executeGestureAction(currentSwipeLeftAction, context)
                                            } else if (totalDragX > 0) {
                                                if (currentLeftScreenMode != "disabled" && !currentIsZenMode) {
                                                    viewModel.requirePro("Tela Lateral (−1)") {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        viewModel.warmUpLateralPanel()
                                                        viewModel.openFeed()
                                                    }
                                                } else if (currentSwipeRightEnabled && !currentIsZenMode) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    viewModel.executeGestureAction(currentSwipeRightAction, context)
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                if (trackingLateral && !currentIsFeedOpen) {
                                    scope.launch { panelProgress.animateTo(0f, LateralSpatialMath.springSpatialCinematic) }
                                }
                                if (trackingDrawer && !currentTargetDrawerOpen) {
                                    scope.launch { drawerProgress.animateTo(0f, drawerSpatialSpec) }
                                }
                            }
                        }
                    }
                }
    ) {

        // Toque de Descarte Suave: Quando a busca estiver expandida na home, toque fora recolhe a busca e esconde o teclado
        if (uiState.isSearchExpanded && !uiState.isDrawerOpen && uiState.searchQuery.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            viewModel.collapseSearch()
                        }
                    )
            )
        }

        // Centro da Tela Inicial: Relógio Tipográfico de Autor, Dica de Primeiro Uso & Moldura de Foto Minimalista
        if (!uiState.isDrawerOpen && uiState.searchQuery.isEmpty() && isClockVisibleByDrawer) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = drawerProgress.value
                        if (p > 0.001f) {
                            alpha = HomeGestureMath.computeClockFadeAlpha(p)
                            translationY = -p * 42f
                        }
                    }
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {

                // Relógio Tipográfico de Autor (FREE + PRO com preview ao pressionar)
                val effectiveClockStyle = HomeClockCatalog.effective(uiState.homeClockStyle, uiState.hasProAccess)
                if (effectiveClockStyle != HomeClockCatalog.NONE) {
                    val isTallProClock = effectiveClockStyle == HomeClockCatalog.ANALOG_HALO ||
                        effectiveClockStyle == HomeClockCatalog.DAY_ARC ||
                        effectiveClockStyle == HomeClockCatalog.MONOLITH
                    EditorialClockWidget(
                        clockStyle = effectiveClockStyle,
                        formattedTime = uiState.formattedTime,
                        formattedDate = uiState.formattedDate,
                        accentColor = uiState.activeAccentColor,
                        isLightMode = uiState.isLightMode,
                        onLongPress = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isClockPreviewOpen = true
                        },
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(
                                bottom = when {
                                    uiState.isPhotoWidgetEnabled && isTallProClock -> 196.dp
                                    uiState.isPhotoWidgetEnabled -> 170.dp
                                    isTallProClock -> 92.dp
                                    else -> 70.dp
                                }
                            )
                    )
                }

                if (!uiState.isFirstGestureHintDismissed) {
                    FirstRunGestureCoachmark(
                        onDismiss = { viewModel.dismissFirstGestureHint() },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = if (uiState.isPhotoWidgetEnabled) 252.dp else 108.dp)
                    )
                }

                if (uiState.isPhotoWidgetEnabled) {
                    PhotoWidget(
                        photoUriString = uiState.photoWidgetUri,
                        onPickPhoto = { onPickPhoto() },
                        onRemovePhoto = { viewModel.clearPhotoWidget(context) },
                        onPhotoClick = { viewModel.openPhotoStandBy() },
                        onDisableWidget = { viewModel.setPhotoWidgetEnabled(false) },
                        isLiquidGlass = uiState.isLiquidGlassEnabled && !uiState.isAmoledMode,
                        isLightMode = uiState.isLightMode,
                        isAmoledMode = uiState.isAmoledMode,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 88.dp)
                    )
                }
            }
        }

        // Camada de Foco e Desfoque de Fundo da Gaveta (Frosted Glass / Atmospheric Scrim)
        val drawerBackdropAlpha = if (uiState.isDrawerGlassEnabled) {
            val baseMin = if (uiState.isLightMode) 0.45f else (if (uiState.isSystemWallpaperEnabled) 0.48f else 0.68f)
            val baseMax = if (uiState.isLightMode) 0.75f else (if (uiState.isSystemWallpaperEnabled) 0.74f else 0.88f)
            val factor = (uiState.drawerGlassOpacity.coerceIn(0, 100) / 100f)
            baseMin + (baseMax - baseMin) * factor
        } else if (uiState.isAmoledMode) {
            1f
        } else {
            if (uiState.isLightMode) 0.76f else 0.82f
        }

        val drawerBackdropBrush = remember(uiState.isLightMode, drawerBackdropAlpha) {
            if (uiState.isLightMode) {
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFF7F4EB).copy(alpha = (drawerBackdropAlpha * 0.92f).coerceAtMost(1f)),
                        Color(0xFFE8E4D8).copy(alpha = drawerBackdropAlpha)
                    )
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F0F14).copy(alpha = (drawerBackdropAlpha * 0.92f).coerceAtMost(1f)),
                        Color.Black.copy(alpha = drawerBackdropAlpha)
                    )
                )
            }
        }

        val isDrawerActive = uiState.isDrawerOpen || uiState.searchQuery.isNotEmpty() || isDrawerProgressVisible
        val isBackdropVisible = uiState.isSearchExpanded || isDrawerActive
        if (isBackdropVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val base = HomeGestureMath.computeBackdropBaseAlpha(
                            isDrawerActive = isDrawerActive,
                            isSearchExpanded = uiState.isSearchExpanded,
                            drawerProgress = drawerProgress.value
                        )
                        alpha = (base * (1f - drawerPredictiveBack * 0.6f)).coerceIn(0f, 1f)
                    }
                    .background(drawerBackdropBrush)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            viewModel.collapseSearch()
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        }
                    )
            )
        }

        // Gaveta Vertical de Aplicativos & Resultados (1:1 GPU-tracked)
        val isDrawerVisible = isDrawerActive
        if (isDrawerVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = drawerProgress.value.coerceIn(0f, 1f)
                        alpha = (p * (1f - drawerPredictiveBack * 0.55f)).coerceIn(0f, 1f)
                        translationY = (1f - p) * (screenHeightPx * 0.08f)
                        val s = 1f - (drawerPredictiveBack * 0.04f)
                        scaleX = s
                        scaleY = s
                    }
            ) {
            val isCategoriesVisible = uiState.isDrawerOpen && uiState.searchQuery.isEmpty() && uiState.isAppCategoriesEnabled
            val drawerBottomPadding = if (isCategoriesVisible) 136.dp else 88.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            ) {
                val drawerTopPadding = if (uiState.isShowStatusBarEnabled) statusBarTopPadding + 8.dp else 32.dp
                Spacer(modifier = Modifier.height(drawerTopPadding))

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    ) {
                        when (val state = uiState.appsState) {
                            is AppsListState.Loading -> AppListSkeleton()
                            is AppsListState.Empty -> {
                                val isAiSearchActive = uiState.isMasterAccess && uiState.isAiSearchEnabled && (
                                    uiState.isAiSearchLoading ||
                                    !uiState.aiSearchResponse.isNullOrBlank() ||
                                    !uiState.aiSearchError.isNullOrBlank()
                                )
                                val isAiCommand = uiState.isMasterAccess && (
                                    uiState.searchQuery.startsWith("@ai", ignoreCase = true) ||
                                    uiState.searchQuery.startsWith("@gemini", ignoreCase = true) ||
                                    uiState.searchQuery.startsWith("@groq", ignoreCase = true)
                                )

                                val cmdSymbol = uiState.commandActivationSymbol.ifBlank { "@" }
                                val isCalcModeEmpty = uiState.isMasterAccess && (
                                    uiState.calculatorResult != null ||
                                        uiState.searchQuery.startsWith("@calc", ignoreCase = true) ||
                                        uiState.searchQuery.startsWith("${cmdSymbol}calc", ignoreCase = true)
                                )
                                val isContactsModeEmpty = uiState.isMasterAccess && (
                                    uiState.searchQuery.startsWith("@con", ignoreCase = true) ||
                                        uiState.searchQuery.startsWith("${cmdSymbol}con", ignoreCase = true)
                                )
                                val showCommandsChipsEmpty = uiState.isMasterAccess && !isCalcModeEmpty && !isContactsModeEmpty && !isAiCommand &&
                                    (uiState.searchQuery.startsWith("@") || uiState.searchQuery.startsWith(cmdSymbol)) &&
                                    !uiState.searchQuery.contains(" ")

                                // Se a busca tiver IA, comandos, contatos, configurações, calculadora ou pasta, exibe esses resultados
                                if (isAiSearchActive ||
                                    isAiCommand ||
                                    showCommandsChipsEmpty ||
                                    uiState.omniSearchResult != null ||
                                    uiState.calculatorResult != null ||
                                    uiState.matchingContacts.isNotEmpty() ||
                                    (uiState.isSettingsSearchEnabled && uiState.searchQuery.isNotBlank() && uiState.matchingSettings.isNotEmpty()) ||
                                    matchingFolders.isNotEmpty()
                                ) {
                                      LazyColumn(
                                          state = listState,
                                          contentPadding = PaddingValues(top = 10.dp, bottom = drawerBottomPadding),
                                          modifier = Modifier
                                              .fillMaxSize()
                                              .nestedScroll(drawerKeyboardDismissNestedScroll),
                                          verticalArrangement = Arrangement.Bottom
                                      ) {
                                        // Chips de Comandos (Exclusivo Master)
                                        if (showCommandsChipsEmpty) {
                                            item(key = "commands_chips_empty") {
                                                CommandsChipsRow(
                                                    commandsList = uiState.commandsList,
                                                    onChipClick = { prefix ->
                                                        viewModel.onSearchQueryChange(prefix)
                                                    }
                                                )
                                            }
                                        }

                                        // Resposta IA (Gemini / Groq)
                                        if (isAiSearchActive) {
                                            item(key = "ai_response_card") {
                                                AiResponseCard(
                                                    query = uiState.searchQuery,
                                                    response = uiState.aiSearchResponse,
                                                    isLoading = uiState.isAiSearchLoading,
                                                    error = uiState.aiSearchError,
                                                    provider = uiState.aiProvider,
                                                    onRetry = { viewModel.executeAiSearch() },
                                                    onOpenSettings = {
                                                        viewModel.openSettings()
                                                        viewModel.navigateToSettingsSubScreen(SettingsSubScreen.SEARCH)
                                                    },
                                                    isLightMode = uiState.isLightMode,
                                                    isAmoledMode = uiState.isAmoledMode,
                                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                                                )
                                            }
                                        }

                                        // Calculadora (@calc)
                                        uiState.calculatorResult?.let { result ->
                                            item(key = "calc_result") {
                                                CalculatorCard(
                                                    query = uiState.searchQuery,
                                                    result = result,
                                                    isLiquidGlass = uiState.isLiquidGlassEnabled && !uiState.isAmoledMode,
                                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                                                )
                                            }
                                        }

                                        // Omni-Search Avançado (Cálculos, Moedas, Unidades, Ações Rápidas)
                                        uiState.omniSearchResult?.let { omniResult ->
                                            item(key = "omni_result_empty") {
                                                OmniResultCard(
                                                    result = omniResult,
                                                    accentColor = uiState.activeAccentColor,
                                                    isLightMode = uiState.isLightMode,
                                                    isAmoledMode = uiState.isAmoledMode,
                                                    onStartZenMode = { minutes -> viewModel.startZenMode(minutes) },
                                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                                                )
                                            }
                                        }

                                        // Contatos
                                        if (uiState.calculatorResult == null && !isAiSearchActive && uiState.matchingContacts.isNotEmpty()) {
                                            item(key = "contacts_header") {
                                                Text(
                                                    text = "CONTATOS",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = 1.sp
                                                    ),
                                                    color = Tessera.palette.textSecondary,
                                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                                                )
                                            }
                                            items(
                                                items = uiState.matchingContacts,
                                                key = { "contact_${it.name}_${it.phoneNumber}" }
                                            ) { contact ->
                                                ContactListItem(
                                                    contact = contact,
                                                    onClick = { viewModel.callContact(contact.phoneNumber) }
                                                )
                                            }
                                        }

                                        // Atalhos Diretos de Configurações
                                        if (uiState.calculatorResult == null && !isAiSearchActive && uiState.isSettingsSearchEnabled && uiState.searchQuery.isNotBlank() && uiState.matchingSettings.isNotEmpty()) {
                                            item(key = "settings_matches_header_empty") {
                                                Text(
                                                    text = "CONFIGURAÇÕES",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = 1.sp
                                                    ),
                                                    color = Tessera.palette.textSecondary,
                                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                                                )
                                            }
                                            items(
                                                items = uiState.matchingSettings,
                                                key = { "setting_empty_${it.id}" }
                                            ) { settingItem ->
                                                HomeSettingSearchItem(
                                                    item = settingItem,
                                                    onClick = {
                                                        keyboardController?.hide()
                                                        focusManager.clearFocus()
                                                        viewModel.openSettingsAt(settingItem.targetSubScreen)
                                                    }
                                                )
                                            }
                                        }

                                        // Cartões de Pastas encontradas na busca
                                        matchingFolders.forEach { folder ->
                                            item(key = "folder_card_empty_${folder.id}_${folder.name}") {
                                                FolderSearchCard(
                                                    folder = folder,
                                                    allApps = allApps,
                                                    onAppClick = { app -> viewModel.launchApp(app) },
                                                    onAppLongClick = { app -> selectedAppForMenu = app },
                                                    onFolderClick = { f -> folderToView = f },
                                                    iconShape = uiState.iconShape,
                                                    isThemedIcons = uiState.isThemedIconsEnabled,
                                                    isLiquidGlass = uiState.isLiquidGlassEnabled && !uiState.isAmoledMode,
                                                    isLightMode = uiState.isLightMode
                                                )
                                            }
                                        }

                                        // Barra externa de busca / Central de IA
                                        if (uiState.searchQuery.isNotEmpty() && (uiState.isWebSearchEnabled || isAiCommand) && !isAiSearchActive) {
                                            item {
                                                SearchExternalActions(
                                                    query = uiState.searchQuery,
                                                    inAppSearchPackages = uiState.inAppSearchPackages,
                                                    isLiquidGlass = uiState.isLiquidGlassEnabled && !uiState.isAmoledMode,
                                                    isLightMode = uiState.isLightMode,
                                                    isAmoledMode = uiState.isAmoledMode,
                                                    provider = uiState.aiProvider,
                                                    isAiUnlocked = uiState.isMasterAccess,
                                                    onAskAi = if (uiState.isMasterAccess) { { viewModel.executeAiSearch(it) } } else null,
                                                    modifier = Modifier.padding(top = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    AppListEmptyState(
                                        query = state.query,
                                        isLightMode = uiState.isLightMode,
                                        isAmoledMode = uiState.isAmoledMode,
                                        provider = uiState.aiProvider,
                                        isAiUnlocked = uiState.isMasterAccess,
                                        onAskAi = if (uiState.isMasterAccess) { { viewModel.executeAiSearch(it) } } else null
                                    )
                                }
                            }
                            is AppsListState.Error -> {
                                AppListErrorState(
                                    errorMessage = state.message,
                                    onRetry = { viewModel.reloadApps() }
                                )
                            }
                            is AppsListState.Success -> {
                                 LazyColumn(
                                     state = listState,
                                     contentPadding = PaddingValues(top = 10.dp, bottom = drawerBottomPadding),
                                     modifier = Modifier
                                         .fillMaxSize()
                                         .nestedScroll(drawerKeyboardDismissNestedScroll),
                                     verticalArrangement = if (uiState.searchQuery.isNotEmpty()) Arrangement.Bottom else Arrangement.Top
                                 ) {
                                    // Modo Calculadora isolado (@calc) e Contatos (@con) — Exclusivo Master
                                    val cmdSymbol = uiState.commandActivationSymbol.ifBlank { "@" }
                                    val isCalcMode = uiState.isMasterAccess && (
                                        uiState.calculatorResult != null ||
                                            uiState.searchQuery.startsWith("@calc", ignoreCase = true) ||
                                            uiState.searchQuery.startsWith("${cmdSymbol}calc", ignoreCase = true)
                                    )
                                    val isContactsMode = uiState.isMasterAccess && (
                                        uiState.searchQuery.startsWith("@con", ignoreCase = true) ||
                                            uiState.searchQuery.startsWith("${cmdSymbol}con", ignoreCase = true)
                                    )
                                    val isAiCommand = uiState.isMasterAccess && (
                                        uiState.searchQuery.contains("@ai", ignoreCase = true) ||
                                        uiState.searchQuery.contains("@gemini", ignoreCase = true) ||
                                        uiState.searchQuery.contains("@groq", ignoreCase = true)
                                    )

                                    // Resposta IA (Gemini / Groq) — Exibida exclusivamente quando há consulta em andamento, resposta ou erro
                                    val isAiSearchActive = uiState.isMasterAccess && uiState.isAiSearchEnabled && (
                                        uiState.isAiSearchLoading ||
                                        !uiState.aiSearchResponse.isNullOrBlank() ||
                                        !uiState.aiSearchError.isNullOrBlank()
                                    )

                                    if (isAiSearchActive) {
                                        item(key = "ai_response_card") {
                                            AiResponseCard(
                                                query = uiState.searchQuery,
                                                response = uiState.aiSearchResponse,
                                                isLoading = uiState.isAiSearchLoading,
                                                error = uiState.aiSearchError,
                                                provider = uiState.aiProvider,
                                                onRetry = { viewModel.executeAiSearch() },
                                                onOpenSettings = {
                                                    viewModel.openSettings()
                                                    viewModel.navigateToSettingsSubScreen(SettingsSubScreen.SEARCH)
                                                },
                                                isLightMode = uiState.isLightMode,
                                                isAmoledMode = uiState.isAmoledMode,
                                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    // Chips de Comandos (Exclusivo Master) quando digitar @ ou símbolo de ativação
                                    val showCommandsChips = uiState.isMasterAccess && !isCalcMode && !isContactsMode && !isAiCommand &&
                                            (uiState.searchQuery.startsWith("@") || uiState.searchQuery.startsWith(cmdSymbol)) &&
                                            !uiState.searchQuery.contains(" ")

                                    if (showCommandsChips) {
                                        item(key = "commands_chips") {
                                            CommandsChipsRow(
                                                commandsList = uiState.commandsList,
                                                onChipClick = { prefix ->
                                                    viewModel.onSearchQueryChange(prefix)
                                                }
                                            )
                                        }
                                    }

                                    // Cartão da Calculadora (@calc)
                                    uiState.calculatorResult?.let { result ->
                                        item(key = "calc_result") {
                                            CalculatorCard(
                                                query = uiState.searchQuery,
                                                result = result,
                                                isLiquidGlass = uiState.isLiquidGlassEnabled && !uiState.isAmoledMode,
                                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    // Omni-Search Avançado (Cálculos, Moedas, Unidades, Ações Rápidas)
                                    uiState.omniSearchResult?.let { omniResult ->
                                        item(key = "omni_result_card") {
                                            OmniResultCard(
                                                result = omniResult,
                                                accentColor = uiState.activeAccentColor,
                                                isLightMode = uiState.isLightMode,
                                                isAmoledMode = uiState.isAmoledMode,
                                                onStartZenMode = { minutes -> viewModel.startZenMode(minutes) },
                                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                // Contatos encontrados (oculto em modo calculadora)
                                if (!isCalcMode && uiState.matchingContacts.isNotEmpty()) {
                                    item(key = "contacts_header") {
                                        Text(
                                            text = "CONTATOS",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 1.sp
                                            ),
                                            color = Tessera.palette.textSecondary,
                                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                                        )
                                    }
                                    items(
                                        items = uiState.matchingContacts,
                                        key = { "contact_${it.name}_${it.phoneNumber}" }
                                    ) { contact ->
                                        ContactListItem(
                                            contact = contact,
                                            onClick = { viewModel.callContact(contact.phoneNumber) }
                                        )
                                    }
                                }

                                // Atalhos Diretos de Configurações encontrados na busca
                                if (!isCalcMode && !isContactsMode && uiState.isSettingsSearchEnabled && uiState.searchQuery.isNotBlank() && uiState.matchingSettings.isNotEmpty()) {
                                    item(key = "settings_matches_header") {
                                        Text(
                                            text = "CONFIGURAÇÕES",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 1.sp
                                            ),
                                            color = Tessera.palette.textSecondary,
                                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                                        )
                                    }
                                    items(
                                        items = uiState.matchingSettings,
                                        key = { "setting_success_${it.id}" }
                                    ) { settingItem ->
                                        HomeSettingSearchItem(
                                            item = settingItem,
                                            onClick = {
                                                keyboardController?.hide()
                                                focusManager.clearFocus()
                                                viewModel.openSettingsAt(settingItem.targetSubScreen)
                                            }
                                        )
                                    }
                                }

                                // Cartões de Pastas encontradas na busca
                                if (!isCalcMode) {
                                    matchingFolders.forEach { folder ->
                                        item(key = "folder_card_${folder.id}_${folder.name}") {
                                            FolderSearchCard(
                                                folder = folder,
                                                allApps = allApps,
                                                onAppClick = { app -> viewModel.launchApp(app) },
                                                onAppLongClick = { app -> selectedAppForMenu = app },
                                                onFolderClick = { f -> folderToView = f },
                                                iconShape = uiState.iconShape,
                                                isThemedIcons = uiState.isThemedIconsEnabled,
                                                isLiquidGlass = uiState.isLiquidGlassEnabled && !uiState.isAmoledMode,
                                                isLightMode = uiState.isLightMode
                                            )
                                        }
                                    }
                                }

                                val showDrawerFolders = !isCalcMode &&
                                    !isContactsMode &&
                                    uiState.searchQuery.isEmpty() &&
                                    uiState.selectedAppCategory == com.tessera.launcher.data.model.AppCategory.ALL &&
                                    uiState.appFolders.isNotEmpty()
                                val showSuggestedApps = !isCalcMode &&
                                    !isContactsMode &&
                                    uiState.searchQuery.isEmpty() &&
                                    uiState.selectedAppCategory == com.tessera.launcher.data.model.AppCategory.ALL &&
                                    uiState.isSmartDockEnabled &&
                                    uiState.predictedApps.isNotEmpty()

                                  // Aplicativos filtrados (ocultos em modo calculadora/contatos)
                                  if (!isCalcMode && !isContactsMode) {
                                      // Banner do Modo Foco Zen
                                      if (uiState.isZenModeActive) {
                                          item(key = "zen_focus_banner") {
                                              ZenFocusCard(
                                                  endTime = uiState.zenModeEndTime,
                                                  onFinishEarly = { viewModel.stopZenMode() },
                                                  isLightMode = uiState.isLightMode,
                                                  accentColor = uiState.activeAccentColor,
                                                  modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                                              )
                                          }
                                      }
                                      // Faixa de Pastas criadas para acesso direto na gaveta
                                      if (showDrawerFolders) {
                                          item(key = "drawer_folders_section") {
                                              DrawerFoldersSection(
                                                  folders = uiState.appFolders,
                                                  allApps = allApps,
                                                  onFolderClick = { f -> folderToView = f },
                                                  isLightMode = uiState.isLightMode,
                                                  isAmoledMode = uiState.isAmoledMode
                                              )
                                          }
                                      }
                                      // Sugestões da IA no Topo da Gaveta (Estilo Niagara)
                                      if (showSuggestedApps) {
                                          item(key = "ai_suggested_header") {
                                              Text(
                                                  text = "APPS SUGERIDOS",
                                                  style = MaterialTheme.typography.labelSmall.copy(
                                                      fontSize = 11.sp,
                                                      fontWeight = FontWeight.Bold,
                                                      letterSpacing = 1.sp
                                                  ),
                                                  color = Tessera.palette.textSecondary,
                                                  modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                                              )
                                          }
                                          item(key = "ai_suggested_row") {
                                              SmartDockRow(
                                                  apps = uiState.predictedApps,
                                                  onAppClick = { app -> viewModel.launchApp(app) },
                                                  onAppLongClick = { app -> selectedAppForMenu = app },
                                                  iconShape = uiState.iconShape,
                                                  isThemedIcons = uiState.isThemedIconsEnabled,
                                                  isLightMode = uiState.isLightMode,
                                                  isAmoledMode = uiState.isAmoledMode,
                                                  isEmbedded = true,
                                                  notificationCounts = uiState.notificationCounts,
                                                  accentColor = uiState.activeAccentColor,
                                                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                                              )
                                          }
                                          item(key = "ai_suggested_divider") {
                                              Spacer(modifier = Modifier.height(10.dp))
                                          }
                                      }

                                      items(
                                         items = uiState.filteredApps,
                                         key = { it.uniqueKey }
                                     ) { app ->
                                     AppListItem(
                                         app = app,
                                         iconShape = uiState.iconShape,
                                         isThemedIcons = uiState.isThemedIconsEnabled,
                                         isHideAppLabels = uiState.isHideAppLabelsEnabled,
                                         isRightAligned = uiState.isDrawerRightAligned,
                                         hasLinkedWidget = uiState.linkedAppWidgets.containsKey(app.packageName),
                                         notificationCount = uiState.notificationCounts[app.packageName] ?: 0,
                                         accentColor = uiState.activeAccentColor,
                                         isLightMode = uiState.isLightMode,
                                         onClick = {
                                             viewModel.launchApp(app).onFailure { error ->
                                                 Toast.makeText(
                                                     context,
                                                     error.message ?: "Erro ao abrir aplicativo",
                                                     Toast.LENGTH_SHORT
                                                 ).show()
                                             }
                                         },
                                         onLongClick = {
                                             selectedAppForMenu = app
                                         },
                                         onSwipeRight = {
                                             if (uiState.linkedAppWidgets.containsKey(app.packageName)) {
                                                 activePopUpWidgetApp = app
                                             } else {
                                                 selectedAppForMenu = app
                                             }
                                         }
                                     )
                                 }
                             }

                            // Pílula externa de pesquisa (Google + Apps)
                                if (uiState.searchQuery.isNotEmpty() && uiState.isWebSearchEnabled) {
                                    item {
                                        SearchExternalActions(
                                            query = uiState.searchQuery,
                                            inAppSearchPackages = uiState.inAppSearchPackages,
                                            isLiquidGlass = uiState.isLiquidGlassEnabled && !uiState.isAmoledMode,
                                            isLightMode = uiState.isLightMode,
                                            isAmoledMode = uiState.isAmoledMode,
                                            provider = uiState.aiProvider,
                                            showAiHeroCard = !isAiSearchActive,
                                            isAiUnlocked = uiState.isMasterAccess,
                                            onAskAi = if (uiState.isMasterAccess) { { viewModel.executeAiSearch(it) } } else null,
                                            modifier = Modifier.padding(top = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Indexador A-Z Niagara
                if (uiState.appsState is AppsListState.Success && uiState.searchQuery.isEmpty()) {
                    val drawerHeaderOffset = (if (uiState.isZenModeActive) 1 else 0) +
                        (if (uiState.selectedAppCategory == com.tessera.launcher.data.model.AppCategory.ALL && uiState.appFolders.isNotEmpty()) 1 else 0) +
                        (if (uiState.selectedAppCategory == com.tessera.launcher.data.model.AppCategory.ALL && uiState.isSmartDockEnabled && uiState.predictedApps.isNotEmpty()) 3 else 0)
                    AlphabetScroller(
                        availableLetters = uiState.availableLetters.toSet(),
                        accentColor = uiState.activeAccentColor,
                        onLetterSelected = { letter ->
                            val rawIndex = uiState.letterIndexMap[letter] ?: run {
                                val alphabetIndex = Alphabet.indexOf(letter)
                                if (alphabetIndex >= 0) {
                                    val nextLetter = Alphabet.drop(alphabetIndex + 1).firstOrNull { uiState.letterIndexMap.containsKey(it) }
                                    if (nextLetter != null) {
                                        uiState.letterIndexMap[nextLetter]
                                    } else {
                                        Alphabet.take(alphabetIndex).reversed().firstOrNull { uiState.letterIndexMap.containsKey(it) }?.let {
                                            uiState.letterIndexMap[it]
                                        }
                                    }
                                } else null
                            }
                            if (rawIndex != null) {
                                scope.launch {
                                    listState.scrollToItem(rawIndex + drawerHeaderOffset)
                                }
                            }
                        },
                        modifier = Modifier.padding(
                            end = 4.dp,
                            bottom = if (isCategoriesVisible) 128.dp else 80.dp
                        )
                    )
                }
            }
        }
        }
    }

        // Doca Inferior de Pesquisa & Controles Unificada
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            // Difusão atmosférica suave / Frosted Gradient Veil atrás da doca quando a gaveta estiver aberta
            if (uiState.isDrawerOpen) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    if (uiState.isLightMode) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.35f),
                                    if (uiState.isLightMode) Color.White.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.75f)
                                )
                            )
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Barra de Categorias (ancorada acima da barra de pesquisa)
                if (uiState.isDrawerOpen && uiState.searchQuery.isEmpty() && uiState.isAppCategoriesEnabled) {
                    AppCategoriesBar(
                        selectedCategory = uiState.selectedAppCategory,
                        onCategorySelected = { category -> viewModel.selectAppCategory(category) },
                        isLightMode = uiState.isLightMode,
                        accentColor = uiState.activeAccentColor,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                val effectiveSearchBarStyle = SearchBarStyleCatalog.effective(uiState.searchBarStyle, uiState.hasProAccess)
                SearchMorphingDock(
                    isExpanded = !uiState.isCollapseDockEnabled || uiState.isSearchExpanded || uiState.isDrawerOpen || uiState.searchQuery.isNotEmpty(),
                    searchQuery = uiState.searchQuery,
                    onQueryChange = { viewModel.onSearchQueryChange(it) },
                    onExpandClick = {
                        viewModel.openDrawer()
                    },
                    onOpenSettings = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        viewModel.openSettings()
                    },
                    focusRequester = focusRequester,
                    searchBarStyle = effectiveSearchBarStyle,
                    searchBarTextType = uiState.searchBarTextType,
                    searchBarCustomText = uiState.searchBarCustomText,
                    currentTime = uiState.formattedTime,
                    isLiquidGlass = uiState.isLiquidGlassEnabled,
                    isAmoledMode = uiState.isAmoledMode,
                    isLightMode = uiState.isLightMode,
                    searchBarOpacity = uiState.searchBarOpacity,
                    isGeminiGlowEnabled = uiState.isGeminiGlowEnabled && uiState.isMasterAccess,
                    showAiAssistant = uiState.isMasterAccess,
                    accentColor = uiState.activeAccentColor,
                    onLongPress = if (!uiState.isDrawerOpen && uiState.searchQuery.isEmpty()) {
                        {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            isSearchBarPreviewOpen = true
                        }
                    } else null,
                    isPreviewMode = false,
                    showVoiceAssistant = uiState.isMasterAccess && uiState.isVoiceAssistantEnabled,
                    onVoiceAssistantClick = {
                        viewModel.openVoiceAssistant(context)
                    },
                    onAiSearchClick = {
                        if (uiState.isMasterAccess) {
                            if (uiState.searchQuery.isBlank()) viewModel.onSearchQueryChange("@ai ") else viewModel.executeAiSearch()
                        }
                    }
                )
            }
        }


        // Menu de Contexto do Aplicativo com Atalhos & Troca de Ícones (carregado em background sem travar a Main Thread)
        selectedAppForMenu?.let { app ->
            var menuShortcuts by remember(app.uniqueKey) { mutableStateOf<List<com.tessera.launcher.ui.state.AppShortcutItem>>(emptyList()) }
            var menuIconPacks by remember { mutableStateOf<List<com.tessera.launcher.data.helper.IconPackInfo>>(emptyList()) }

            LaunchedEffect(app.uniqueKey, uiState.isAppShortcutsEnabled) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val loadedShortcuts = if (uiState.isAppShortcutsEnabled) {
                        viewModel.getAppShortcuts(app.packageName, app.userSerialNumber)
                    } else emptyList()
                    val loadedPacks = viewModel.getInstalledIconPacks()
                    menuShortcuts = loadedShortcuts
                    menuIconPacks = loadedPacks
                }
            }

            AppContextMenu(
                app = app,
                shortcuts = menuShortcuts,
                installedIconPacks = menuIconPacks,
                currentCustomIconPack = uiState.customAppIcons[app.packageName],
                hasLinkedWidget = uiState.linkedAppWidgets.containsKey(app.packageName),
                subscriptionTagLabel = uiState.subscriptionTagLabel,
                isTrialTag = uiState.licenseStatus.isTrialActive,
                isLightMode = uiState.isLightMode,
                isAmoledMode = uiState.isAmoledMode,
                onShortcutClick = { shortcut ->
                    viewModel.launchShortcut(shortcut.packageName, shortcut.id, app.userSerialNumber)
                },
                onChangeIconPack = { packPkg ->
                    viewModel.requirePro("Troca de Ícones") {
                        viewModel.setCustomAppIcon(app.packageName, packPkg)
                    }
                },
                onLinkWidget = {
                    viewModel.requirePro("Vincular Widget") {
                        onPickAndLinkWidget(app.packageName)
                    }
                },
                onUnlinkWidget = {
                    viewModel.requirePro("Desvincular Widget") {
                        viewModel.unlinkWidgetFromApp(app.packageName)
                        Toast.makeText(context, "Widget desvinculado de ${app.label}", Toast.LENGTH_SHORT).show()
                    }
                },
                onHideApp = {
                    viewModel.requirePro("Apps Ocultos") {
                        if (uiState.hiddenAppsPin.isEmpty()) {
                            selectedAppForMenu = null
                            Toast.makeText(context, "Defina um PIN para proteger aplicativos ocultos", Toast.LENGTH_SHORT).show()
                            viewModel.openSettings()
                            viewModel.navigateToSettingsSubScreen(SettingsSubScreen.HIDDEN_APPS)
                        } else {
                            viewModel.toggleHiddenApp(app.packageName)
                            Toast.makeText(context, "${app.label} ocultado", Toast.LENGTH_SHORT).show()
                            selectedAppForMenu = null
                        }
                    }
                },
                onDismiss = { selectedAppForMenu = null },
                onOpenAppSettings = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.parse("package:${app.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                },
                onUninstallApp = {
                    try {
                        val intent = Intent(Intent.ACTION_DELETE).apply {
                            data = Uri.parse("package:${app.packageName}")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        Toast.makeText(context, "Não foi possível iniciar a desinstalação", Toast.LENGTH_SHORT).show()
                    }
                },
                onRemoveShortcut = {
                    viewModel.removePinnedShortcut(app)
                    Toast.makeText(context, "${app.label} removido", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // Modal de Pop-up Widget Vinculado ao Aplicativo
        activePopUpWidgetApp?.let { app ->
            val widgetId = uiState.linkedAppWidgets[app.packageName]
            if (widgetId != null) {
                AppPopUpWidgetModal(
                    app = app,
                    widgetId = widgetId,
                    appWidgetHost = appWidgetHost,
                    appWidgetManager = appWidgetManager,
                    onDismiss = { activePopUpWidgetApp = null },
                    onOpenApp = {
                        viewModel.launchApp(app)
                        activePopUpWidgetApp = null
                    },
                    onUnlinkWidget = {
                        viewModel.requirePro("Widgets de Apps") {
                            viewModel.unlinkWidgetFromApp(app.packageName)
                            Toast.makeText(context, "Widget desvinculado de ${app.label}", Toast.LENGTH_SHORT).show()
                            activePopUpWidgetApp = null
                        }
                    },
                    isLightMode = uiState.isLightMode,
                    accentColor = uiState.activeAccentColor
                )
            }
        }

        // Modais de Configuração dos Widgets por Toque Longo
        when (uiState.activeWidgetConfigModal) {
            WidgetConfigType.NOTES -> {
                NotesConfigBottomSheet(
                    currentFilter = uiState.notesWidgetFilter,
                    onFilterSelect = { viewModel.setNotesWidgetFilter(it) },
                    onOpenWidgetsCenter = {
                        viewModel.closeWidgetConfig()
                        viewModel.openSettings()
                        viewModel.navigateToSettingsSubScreen(SettingsSubScreen.WIDGETS_CENTER)
                    },
                    onDismiss = { viewModel.closeWidgetConfig() }
                )
            }
            WidgetConfigType.MEDIA -> {
                MediaConfigBottomSheet(
                    currentStyle = uiState.mediaWidgetStyle,
                    onStyleSelect = { viewModel.setMediaWidgetStyle(it) },
                    preferredMusicApp = uiState.defaultMusicApp,
                    onOpenWidgetsCenter = {
                        viewModel.closeWidgetConfig()
                        viewModel.openSettings()
                        viewModel.navigateToSettingsSubScreen(SettingsSubScreen.WIDGETS_CENTER)
                    },
                    onDismiss = { viewModel.closeWidgetConfig() }
                )
            }
            WidgetConfigType.BATTERY -> {
                BatteryConfigBottomSheet(
                    currentStyle = uiState.batteryWidgetStyle,
                    onStyleSelect = { viewModel.setBatteryWidgetStyle(it) },
                    onOpenWidgetsCenter = {
                        viewModel.closeWidgetConfig()
                        viewModel.openSettings()
                        viewModel.navigateToSettingsSubScreen(SettingsSubScreen.WIDGETS_CENTER)
                    },
                    onDismiss = { viewModel.closeWidgetConfig() }
                )
            }
            WidgetConfigType.CALENDAR -> {
                CalendarConfigBottomSheet(
                    hasCalendarPermission = uiState.hasCalendarPermission,
                    onRequestCalendarPermission = onRequestCalendarPermission,
                    howFarAhead = uiState.calendarHowFarAhead,
                    onHowFarAheadChange = { viewModel.setCalendarHowFarAhead(it) },
                    hideFinishedEvents = uiState.calendarHideFinished,
                    onHideFinishedEventsChange = { viewModel.setCalendarHideFinished(it) },
                    is24hFormat = uiState.calendarIs24hFormat,
                    onIs24hFormatChange = { viewModel.setCalendarIs24hFormat(it) },
                    onOpenWidgetsCenter = {
                        viewModel.closeWidgetConfig()
                        viewModel.openSettings()
                        viewModel.navigateToSettingsSubScreen(SettingsSubScreen.WIDGETS_CENTER)
                    },
                    onDismiss = { viewModel.closeWidgetConfig() }
                )
            }
            WidgetConfigType.WEATHER -> {
                WeatherConfigBottomSheet(
                    weatherInfo = uiState.weatherInfo,
                    isCelsius = uiState.isWeatherCelsius,
                    hasLocationPermission = uiState.hasLocationPermission,
                    onCelsiusChange = { viewModel.setWeatherCelsius(it) },
                    onRequestLocationPermission = onRequestLocationPermission,
                    onRefreshWeather = { viewModel.refreshWeather() },
                    onOpenWidgetsCenter = {
                        viewModel.closeWidgetConfig()
                        viewModel.openSettings()
                        viewModel.navigateToSettingsSubScreen(SettingsSubScreen.WIDGETS_CENTER)
                    },
                    onDismiss = { viewModel.closeWidgetConfig() },
                    isLightMode = uiState.isLightMode,
                    isAmoledMode = uiState.isAmoledMode,
                    isAutoLocation = uiState.isWeatherAutoLocation,
                    customCityName = uiState.customWeatherCity,
                    searchResults = uiState.weatherCitySearchResults,
                    isSearchingCities = uiState.isSearchingCities,
                    onSearchCityQuery = { viewModel.searchWeatherCities(it) },
                    onSelectCity = { viewModel.selectCustomWeatherCity(it) },
                    onToggleAutoLocation = { viewModel.setWeatherAutoLocation(it) }
                )
            }
            WidgetConfigType.QUICK_ACTIONS -> {
                LaunchedEffect(Unit) {
                    viewModel.closeWidgetConfig()
                    viewModel.openSettings()
                    viewModel.navigateToSettingsSubScreen(SettingsSubScreen.WIDGETS_CENTER)
                }
            }
            WidgetConfigType.VERSE_FOCUS, null -> {}
        }

        if (isNotesTasksOpen) {
            NotesTasksManagerBottomSheet(
                tasks = uiState.notesTasks,
                onAddTask = { viewModel.addNoteTask(it) },
                onToggleTask = { viewModel.toggleNoteTask(it) },
                onRemoveTask = { viewModel.removeNoteTask(it) },
                isLightMode = uiState.isLightMode,
                onDismiss = { isNotesTasksOpen = false }
            )
        }

        folderToView?.let { selectedFolder ->
            val liveFolder = uiState.appFolders.find { it.id == selectedFolder.id } ?: selectedFolder
            FolderViewBottomSheet(
                folder = liveFolder,
                allApps = allApps,
                onAppClick = { app -> viewModel.launchApp(app) },
                onAppLongClick = { app -> selectedAppForMenu = app },
                onDismiss = { folderToView = null },
                onRenameFolder = { newName ->
                    viewModel.renameFolder(liveFolder.id, newName)
                },
                iconShape = uiState.iconShape,
                isThemedIcons = uiState.isThemedIconsEnabled,
                isHideAppLabels = uiState.isHideAppLabelsEnabled,
                notificationCounts = uiState.notificationCounts,
                accentColor = uiState.activeAccentColor,
                isAmoledMode = uiState.isAmoledMode,
                isLightMode = uiState.isLightMode
            )
        }

        if (uiState.isNotificationsHubOpen) {
            NotificationsHubBottomSheet(
                notifications = uiState.recentNotifications,
                onNotificationClick = { item ->
                    item.contentIntent?.let { pi ->
                        try {
                            pi.send()
                        } catch (_: Exception) {
                            val launchIntent = context.packageManager.getLaunchIntentForPackage(item.packageName)
                            launchIntent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { context.startActivity(launchIntent) }
                        }
                    } ?: run {
                        val launchIntent = context.packageManager.getLaunchIntentForPackage(item.packageName)
                        launchIntent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(launchIntent) }
                    }
                    viewModel.closeNotificationsHub()
                },
                onDismissNotification = { viewModel.dismissNotification(it) },
                onDismissAll = { viewModel.dismissAllNotifications() },
                onDismiss = { viewModel.closeNotificationsHub() },
                isAmoled = uiState.isAmoledMode,
                isLightMode = uiState.isLightMode,
                isLiquidGlass = uiState.isLiquidGlassEnabled,
                accentColor = uiState.activeAccentColor
            )
        }
    }

    // Tela −1: Palco Espacial Cinematográfico (~650ms, Cascata Suave & Cantos Dinâmicos 32dp ↔ 0dp)
    val isPanelVisible = uiState.hasProAccess && (uiState.isFeedOpen || panelProgress.value > 0.001f) && uiState.leftScreenMode != "disabled"
    if (isPanelVisible) {
        val p = panelProgress.value
        val translationXPx = -screenWidthPx * (1f - p)
        val cornerRadiusDp = (LateralSpatialMath.panelCornerFraction(p) * 32f).dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = translationXPx
                    scaleX = LateralSpatialMath.panelScale(p)
                    scaleY = LateralSpatialMath.panelScale(p)
                    alpha = LateralSpatialMath.panelAlpha(p)
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                    if (cornerRadiusDp > 0.5.dp) {
                        shape = RoundedCornerShape(
                            topEnd = cornerRadiusDp,
                            bottomEnd = cornerRadiusDp
                        )
                        clip = true
                    }
                }
                    .pointerInput(screenWidthPx, uiState.isFeedOpen) {
                        var totalDragX = 0f
                        var velocityTracker: VelocityTracker? = null
                        detectHorizontalDragGestures(
                            onDragStart = {
                                totalDragX = 0f
                                velocityTracker = VelocityTracker()
                            },
                            onDragEnd = {
                                val vx = velocityTracker?.calculateVelocity()?.x ?: 0f
                                velocityTracker = null
                                val shouldClose = panelProgress.value < LateralSpatialMath.CLOSE_PROGRESS_THRESHOLD ||
                                    vx <= -LateralSpatialMath.FLING_VELOCITY_THRESHOLD_PX
                                val normVel = LateralSpatialMath.clampNormalizedVelocity(vx, screenWidthPx)
                                if (shouldClose) {
                                    pendingPanelVelocity = normVel
                                    viewModel.closeFeed()
                                } else {
                                    scope.launch {
                                        panelProgress.animateTo(
                                            targetValue = 1f,
                                            animationSpec = LateralSpatialMath.springSpatialCinematic,
                                            initialVelocity = normVel
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                velocityTracker = null
                                scope.launch {
                                    panelProgress.animateTo(1f, LateralSpatialMath.springSpatialCinematic)
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                velocityTracker?.addPosition(change.uptimeMillis, change.position)
                                totalDragX += dragAmount
                                val nextProgress = (1f + totalDragX / screenWidthPx).coerceIn(0f, 1f)
                                scope.launch {
                                    panelProgress.snapTo(nextProgress)
                                }
                            }
                        )
                    }
            ) {
                CompositionLocalProvider(LocalLateralPanelProgress provides { panelProgress.value }) {
                    val showSegmentedSelector = uiState.leftScreenMode == "both"
                    val currentTab = when (uiState.leftScreenMode) {
                        "feed" -> 1
                        "widgets" -> 0
                        else -> uiState.lateralPanelTab
                    }
                    val safeTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding().coerceAtLeast(36.dp) + 12.dp

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (uiState.isLightMode) Color(0xFFF7F4EB)
                                else if (uiState.isAmoledMode) Color.Black
                                else Color(0xFF0B0B0D)
                            )
                            .padding(top = safeTopPadding)
                    ) {
                        if (showSegmentedSelector) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                TesseraSegmentedControl(
                                    options = listOf("Central", "Feed"),
                                    selectedIndex = uiState.lateralPanelTab,
                                    onOptionSelected = {
                                        viewModel.setLateralPanelTab(it)
                                        if (it == 1 && uiState.feedState !is FeedState.Success) {
                                            viewModel.loadFeed()
                                        }
                                    },
                                    isLightMode = uiState.isLightMode
                                )
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            AnimatedContent(
                                targetState = currentTab,
                                transitionSpec = {
                                    if (targetState > initialState) {
                                        (slideInHorizontally(tween(LateralSpatialMath.SPATIAL_TAB_DURATION_MILLIS, easing = LateralSpatialMath.spatialTabEasing)) { it / 3 } +
                                                fadeIn(tween(LateralSpatialMath.SPATIAL_TAB_DURATION_MILLIS))) togetherWith
                                                (slideOutHorizontally(tween(LateralSpatialMath.SPATIAL_TAB_DURATION_MILLIS, easing = LateralSpatialMath.spatialTabEasing)) { -it / 3 } +
                                                        fadeOut(tween(LateralSpatialMath.SPATIAL_TAB_DURATION_MILLIS / 2)))
                                    } else {
                                        (slideInHorizontally(tween(LateralSpatialMath.SPATIAL_TAB_DURATION_MILLIS, easing = LateralSpatialMath.spatialTabEasing)) { -it / 3 } +
                                                fadeIn(tween(LateralSpatialMath.SPATIAL_TAB_DURATION_MILLIS))) togetherWith
                                                (slideOutHorizontally(tween(LateralSpatialMath.SPATIAL_TAB_DURATION_MILLIS, easing = LateralSpatialMath.spatialTabEasing)) { it / 3 } +
                                                        fadeOut(tween(LateralSpatialMath.SPATIAL_TAB_DURATION_MILLIS / 2)))
                                    }
                                },
                                label = "lateralPanelTabs"
                            ) { targetTab ->
                                if (targetTab == 0) {
                                    WidgetsShelfScreen(
                                        userName = uiState.greetingUserName,
                                        onSaveUserName = { viewModel.setGreetingUserName(it) },
                                        hasTopSegmentedControl = showSegmentedSelector,
                                        enabledWidgets = uiState.enabledWidgets,
                                        batteryPercentage = uiState.batteryPercentage,
                                        isCharging = uiState.isCharging,
                                        ramInfo = uiState.ramInfo,
                                        currentTime = uiState.formattedTime,
                                        formattedDate = uiState.formattedDate,
                                        nextCalendarEvent = uiState.nextCalendarEvent,
                                        hasCalendarPermission = uiState.hasCalendarPermission,
                                        onRequestCalendarPermission = onRequestCalendarPermission,
                                        onCalendarClick = { viewModel.launchCalendarApp() },
                                        mediaPlayback = uiState.mediaPlayback,
                                        hasNotificationAccess = uiState.hasNotificationAccess,
                                        onRequestNotificationAccess = {
                                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            })
                                        },
                                        onTogglePlayPause = { viewModel.togglePlayPauseMedia() },
                                        onSkipNext = { viewModel.skipNextMedia() },
                                        onSkipPrevious = { viewModel.skipPreviousMedia() },
                                        onSeekTo = { viewModel.seekToMedia(it) },
                                        onOpenMusicApp = { viewModel.launchDefaultMusicApp() },
                                        isDinoWidgetEnabled = uiState.isDinoWidgetEnabled,
                                        onToggleDino = { viewModel.setDinoWidgetEnabled(it) },
                                        isNotesWidgetEnabled = uiState.isNotesWidgetEnabled,
                                        isTorchOn = uiState.isTorchOn,
                                        isWifiActive = uiState.isWifiActive,
                                        isBluetoothActive = uiState.isBluetoothActive,
                                        ringerMode = uiState.ringerMode,
                                        onToggleTorch = { viewModel.toggleTorch() },
                                        onOpenWifi = { viewModel.openWifiSettings() },
                                        onOpenBluetooth = { viewModel.openBluetoothSettings() },
                                        onCycleRingerMode = { viewModel.cycleRingerMode() },
                                        notesTasks = uiState.notesTasks,
                                        onAddNoteTask = { viewModel.addNoteTask(it) },
                                        onToggleNoteTask = { viewModel.toggleNoteTask(it) },
                                        onRemoveNoteTask = { viewModel.removeNoteTask(it) },
                                        onNotesClick = { isNotesTasksOpen = true },
                                        weatherInfo = uiState.weatherInfo,
                                        hasLocationPermission = uiState.hasLocationPermission,
                                        onRequestLocationPermission = onRequestLocationPermission,
                                        onRefreshWeather = { viewModel.refreshWeather() },
                                        isWeatherLoading = uiState.isWeatherLoading,
                                        weatherError = uiState.weatherError,
                                        batteryWidgetStyle = uiState.batteryWidgetStyle,
                                        mediaWidgetStyle = uiState.mediaWidgetStyle,
                                        notesWidgetFilter = uiState.notesWidgetFilter,
                                        onWidgetLongClick = { configType -> viewModel.openWidgetConfig(configType) },
                                        onToggleWidget = { viewModel.toggleWidget(it) },
                                        onMoveWidgetUp = { viewModel.moveWidgetUp(it) },
                                        onMoveWidgetDown = { viewModel.moveWidgetDown(it) },
                                        isLiquidGlass = (uiState.isLiquidGlassEnabled && !uiState.isAmoledMode) || uiState.searchBarOpacity < 98,
                                        isAmoledMode = uiState.isAmoledMode,
                                        isLightMode = uiState.isLightMode,
                                        smartGlanceBriefing = uiState.smartGlanceBriefing,
                                        isSmartGlanceEnabled = uiState.isSmartGlanceEnabled,
                                        predictedApps = uiState.predictedApps,
                                        isPredictedAppsWidgetEnabled = uiState.isSmartDockEnabled,
                                        onTogglePredictedApps = { viewModel.setSmartDockEnabled(it) },
                                        onAppClick = { app -> viewModel.launchApp(app) },
                                        onAppLongClick = { app -> selectedAppForMenu = app },
                                        iconShape = uiState.iconShape,
                                        isThemedIcons = uiState.isThemedIconsEnabled,
                                        accentColor = uiState.activeAccentColor,
                                        screenTimeInfo = uiState.screenTimeInfo,
                                        isScreenTimeWidgetEnabled = uiState.isScreenTimeWidgetEnabled,
                                        onToggleScreenTime = { viewModel.setScreenTimeWidgetEnabled(it) },
                                        recentNotifications = uiState.recentNotifications,
                                        notificationCounts = uiState.notificationCounts,
                                        onDismissNotification = { viewModel.dismissNotification(it) },
                                        onOpenNotificationsHub = { viewModel.openNotificationsHub() },
                                        hostedWidgetIds = uiState.hostedWidgetIds,
                                        hostedWidgetHeights = uiState.hostedWidgetHeights,
                                        appWidgetHost = appWidgetHost,
                                        appWidgetManager = appWidgetManager,
                                        onAddAppWidget = onAddAppWidget,
                                        onResizeAppWidget = { widgetId, heightDp ->
                                            viewModel.updateHostedWidgetHeight(widgetId, heightDp)
                                        },
                                        onRemoveAppWidget = onRemoveAppWidget,
                                        isZenModeActive = uiState.isZenModeActive,
                                        zenModeEndTime = uiState.zenModeEndTime,
                                        onStartZenMode = { viewModel.startZenMode(it) },
                                        onStopZenMode = { viewModel.stopZenMode() },
                                        onClose = {
                                            scope.launch {
                                                panelProgress.animateTo(0f, LateralSpatialMath.springSpatialCinematic)
                                                viewModel.closeFeed()
                                            }
                                        },
                                        onOpenSettings = {
                                            scope.launch {
                                                panelProgress.animateTo(0f, LateralSpatialMath.springSpatialCinematic)
                                                viewModel.closeFeed()
                                            }
                                            viewModel.openSettings()
                                            viewModel.navigateToSettingsSubScreen(SettingsSubScreen.WIDGETS_CENTER)
                                        }
                                    )
                                } else {
                                    FeedScreen(
                                        hasTopSegmentedControl = showSegmentedSelector,
                                        feedState = uiState.feedState,
                                        customRssSources = uiState.customRssSources,
                                        activeSource = null,
                                        enabledSources = uiState.feedEnabledSources,
                                        isLightMode = uiState.isLightMode,
                                        onSourceSelected = { },
                                        onPostClick = { url ->
                                            val cleanUrl = url.trim()
                                            if (cleanUrl.startsWith("https://", ignoreCase = true) ||
                                                cleanUrl.startsWith("http://", ignoreCase = true)
                                            ) {
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
                                                    addCategory(Intent.CATEGORY_BROWSABLE)
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                runCatching { context.startActivity(intent) }
                                            }
                                        },
                                        onRefresh = { viewModel.refreshFeed() },
                                        onOpenSettings = {
                                            scope.launch {
                                                panelProgress.animateTo(0f, LateralSpatialMath.springSpatialCinematic)
                                                viewModel.closeFeed()
                                            }
                                            viewModel.openSettings()
                                            viewModel.navigateToSettingsSubScreen(SettingsSubScreen.WIDGETS_CENTER)
                                        },
                                        onClose = {
                                            scope.launch {
                                                panelProgress.animateTo(0f, LateralSpatialMath.springSpatialCinematic)
                                                viewModel.closeFeed()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Painel de Configurações da Launcher (com Z-index superior para abrir acima da Central)
        AnimatedVisibility(
            visible = uiState.isSettingsOpen,
            enter = fadeIn(animationSpec = Tessera.motion.fadeStandard),
            exit = fadeOut(animationSpec = Tessera.motion.fadeQuick),
            modifier = Modifier.graphicsLayer {
                if (settingsPredictiveBack > 0.001f) {
                    val s = 1f - 0.07f * settingsPredictiveBack
                    scaleX = s
                    scaleY = s
                    alpha = 1f - 0.22f * settingsPredictiveBack
                }
            }
        ) {
            SettingsScreen(
                viewModel = viewModel,
                onPickPhoto = onPickPhoto,
                onPickWallpaper = onPickWallpaper,
                onRequestCalendarPermission = onRequestCalendarPermission,
                onRequestContactsPermission = onRequestContactsPermission,
                onRequestRecordAudioPermission = onRequestRecordAudioPermission
            )
        }

        // Modo Repouso / StandBy Pro (Ambient Smart Display)
        PhotoStandByModal(
            isOpen = uiState.isPhotoStandByOpen,
            onDismiss = { viewModel.closePhotoStandBy() },
            photoUriString = uiState.photoWidgetUri,
            formattedTime = uiState.formattedTime,
            formattedDate = uiState.formattedDate,
            batteryPercentage = uiState.batteryPercentage,
            isCharging = uiState.isCharging,
            weatherTemp = uiState.weatherInfo?.displayTemperature,
            weatherCondition = uiState.weatherInfo?.condition,
            weatherCity = uiState.weatherInfo?.cityName,
            weatherApparent = uiState.weatherInfo?.displayApparent,
            weatherHumidity = uiState.weatherInfo?.humidity,
            accentColor = uiState.activeAccentColor,
            mediaPlayback = uiState.mediaPlayback,
            recentNotifications = uiState.recentNotifications,
            upcomingCalendarEvents = uiState.upcomingCalendarEvents,
            notesTasks = uiState.notesTasks,
            standByViewMode = uiState.standByViewMode,
            standByClockStyle = uiState.standByClockStyle,
            standByColorPreset = uiState.standByColorPreset,
            isNotificationPrivacyEnabled = uiState.isStandByNotificationPrivacyEnabled,
            onSelectViewMode = { viewModel.setStandByViewMode(it) },
            onSelectClockStyle = { viewModel.setStandByClockStyle(it) },
            onSelectColorPreset = { viewModel.setStandByColorPreset(it) },
            onToggleNotificationPrivacy = { viewModel.setStandByNotificationPrivacyEnabled(it) },
            onTogglePlayPause = { viewModel.togglePlayPauseMedia() },
            onSkipNext = { viewModel.skipNextMedia() },
            onSkipPrevious = { viewModel.skipPreviousMedia() },
            onSeekTo = { viewModel.seekToMedia(it) },
            onOpenMusicApp = { viewModel.launchDefaultMusicApp() },
            onOpenCalendarApp = { viewModel.launchCalendarApp() },
            onToggleNoteTask = { viewModel.toggleNoteTask(it) },
            onNotificationClick = { item ->
                item.contentIntent?.let { pi ->
                    try {
                        pi.send()
                    } catch (_: Exception) {
                        val launchIntent = context.packageManager.getLaunchIntentForPackage(item.packageName)
                        launchIntent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(launchIntent) }
                    }
                } ?: run {
                    val launchIntent = context.packageManager.getLaunchIntentForPackage(item.packageName)
                    launchIntent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(launchIntent) }
                }
            },
            onDismissNotification = { viewModel.dismissNotification(it) },
            onDismissAllNotifications = { viewModel.dismissAllNotifications() }
        )

        // Seletor Moderno de Widgets com Prévia Visual Real (Estilo Pixel Launcher / One UI)
        if (appWidgetManager != null) {
            ModernWidgetPickerBottomSheet(
                isOpen = uiState.isWidgetPickerOpen,
                onDismiss = { viewModel.closeWidgetPicker() },
                onSelectWidget = { providerInfo ->
                    onSelectAppWidget(providerInfo, uiState.widgetPickerFilterPackage)
                },
                appWidgetManager = appWidgetManager,
                filterPackage = uiState.widgetPickerFilterPackage,
                isLightMode = uiState.isLightMode,
                isAmoledMode = uiState.isAmoledMode,
                accentColor = uiState.activeAccentColor
            )
        }

        // Modal de Atualização do Launcher (GitHub Releases — Download & Instalação In-App)
        if (uiState.isAppUpdateDialogOpen && uiState.appUpdateInfo != null) {
            TesseraLauncherUpdateDialog(
                updateInfo = uiState.appUpdateInfo!!,
                updateState = uiState.appUpdateState,
                isLightMode = uiState.isLightMode,
                isAmoledMode = uiState.isAmoledMode,
                onDismiss = { viewModel.dismissAppUpdateDialog() },
                onStartUpdate = { viewModel.startInAppUpdate(context) },
                onCancelDownload = { viewModel.cancelInAppUpdate() },
                onInstallOrRequestPermission = { viewModel.installOrRequestUpdatePermission(context) },
                onResumeFromSettings = { viewModel.onResumeAfterInstallPermission(context) }
            )
        }

        // Modo Preview de Relógios na Home (ao pressionar e segurar o relógio)
        HomeClockPreviewOverlay(
            isOpen = isClockPreviewOpen && !uiState.isSettingsOpen && !uiState.isDrawerOpen && !uiState.isFeedOpen,
            currentStyle = uiState.homeClockStyle,
            formattedTime = uiState.formattedTime,
            formattedDate = uiState.formattedDate,
            accentColor = uiState.activeAccentColor,
            hasProAccess = uiState.hasProAccess,
            isLightMode = uiState.isLightMode,
            onApplyStyle = { viewModel.setHomeClockStyle(it) },
            onRequirePro = { feat, onAllowed -> viewModel.requirePro(feat, onAllowed) },
            onDismiss = { isClockPreviewOpen = false }
        )

        // Modo Preview da Barra de Pesquisa na Home (ao pressionar e segurar a barra)
        SearchBarPreviewOverlay(
            isOpen = isSearchBarPreviewOpen && !uiState.isSettingsOpen && !uiState.isDrawerOpen && !uiState.isFeedOpen,
            currentStyle = uiState.searchBarStyle,
            searchBarTextType = uiState.searchBarTextType,
            searchBarCustomText = uiState.searchBarCustomText,
            currentTime = uiState.formattedTime,
            isLiquidGlass = uiState.isLiquidGlassEnabled,
            isAmoledMode = uiState.isAmoledMode,
            isLightMode = uiState.isLightMode,
            searchBarOpacity = uiState.searchBarOpacity,
            accentColor = uiState.activeAccentColor,
            hasProAccess = uiState.hasProAccess,
            onApplyStyle = { viewModel.setSearchBarStyle(it) },
            onRequirePro = { feat, onAllowed -> viewModel.requirePro(feat, onAllowed) },
            onDismiss = { isSearchBarPreviewOpen = false }
        )

        // Diálogo Freemium de Upgrade Pro
        uiState.proUpgradeFeatureName?.let { feat ->
            ProUpgradeDialog(
                featureName = feat,
                licenseStatus = uiState.licenseStatus,
                isLightMode = uiState.isLightMode,
                onOpenLicenseScreen = {
                    isClockPreviewOpen = false
                    isSearchBarPreviewOpen = false
                    viewModel.dismissProUpgradeDialog()
                    viewModel.openSettings()
                    viewModel.navigateToSettingsSubScreen(SettingsSubScreen.LICENSE)
                },
                onDismiss = { viewModel.dismissProUpgradeDialog() }
            )
        }

        // Modal de Planos & Checkout Mercado Pago (Pix / Checkout Pro / Restauração)
        TesseraCheckoutModal(
            isOpen = uiState.isCheckoutModalOpen,
            plans = uiState.availablePlans,
            preferredPlanId = uiState.preferredCheckoutPlanId,
            licenseInfo = uiState.licenseInfo,
            activeSession = uiState.activeCheckoutSession,
            isCreatingCheckout = uiState.isCreatingCheckout,
            isRestoringPurchase = uiState.isRestoringPurchase,
            isRestoreOtpSent = uiState.isRestoreOtpSent,
            checkoutMessage = uiState.checkoutMessage,
            isCheckoutMessageError = uiState.isCheckoutMessageError,
            restoreMessage = uiState.restoreMessage,
            isRestoreMessageError = uiState.isRestoreMessageError,
            isLightMode = uiState.isLightMode,
            isAmoledMode = uiState.isAmoledMode,
            accentColor = uiState.activeAccentColor,
            onStartCheckout = { planId, email, method, onOpenUrl ->
                viewModel.startCheckout(planId, email, method, onOpenUrl)
            },
            onCheckPaymentNow = { viewModel.checkActivePaymentNow() },
            onBackToPlans = { viewModel.resetActiveCheckoutSession() },
            onRestorePurchase = { email, otpCode -> viewModel.restorePurchaseByEmail(email, otpCode) },
            onClearLicense = { viewModel.clearLocalLicense() },
            onDismiss = { viewModel.closeCheckoutModal() }
        )

        // Diálogo de Recuperação de Modo de Segurança
        if (uiState.isSafeModeRecoveryOpen) {
            val safeVersionName = remember { runCatching { BuildConfig.VERSION_NAME }.getOrDefault("4.2.0") }
            val safeVersionCode = remember { runCatching { BuildConfig.VERSION_CODE }.getOrDefault(76) }
            AlertDialog(
                onDismissRequest = { viewModel.dismissSafeModeRecovery() },
                title = { Text("Recuperação do Launcher") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "O Tessera Launcher detectou falhas consecutivas e ativou o Modo de Segurança temporário para evitar bloqueios. Deseja redefinir os layouts e configurações visuais para o padrão estável?"
                        )
                        uiState.lastCrashSummary?.let { summary ->
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = {
                                    val report = TesseraCrashHandler.buildDiagnosticReport(
                                        context = context,
                                        versionName = safeVersionName,
                                        versionCode = safeVersionCode,
                                        installedAppsCount = uiState.allInstalledApps.size,
                                        themeMode = uiState.themeMode
                                    )
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Tessera Crash Log", report))
                                    Toast.makeText(context, "Diagnóstico copiado!", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Text("Copiar Log")
                            }
                            TextButton(
                                onClick = {
                                    val issueUrl = BillingConfig.buildGitHubIssueUrl(
                                        versionName = safeVersionName,
                                        versionCode = safeVersionCode,
                                        sdkInt = Build.VERSION.SDK_INT,
                                        deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
                                        crashSummary = TesseraCrashHandler.getLastCrashReport(context)
                                    )
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(issueUrl)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        })
                                    }
                                }
                            ) {
                                Text("Reportar Bug")
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.applySafeModeReset()
                        }
                    ) {
                        Text("Redefinir Padrões", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissSafeModeRecovery() }) {
                        Text("Continuar Assim")
                    }
                }
            )
        }

        if (uiState.isLockGestureSetupDialogOpen) {
            AlertDialog(
                onDismissRequest = { viewModel.dismissLockGestureSetupDialog() },
                title = { Text("Bloquear Tela com 2 Toques") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Ative o Bloqueio Rápido em 1 toque (Administrador do Dispositivo — sem bloqueio do Android 13+) ou escolha outra ação para o gesto de toque duplo."
                        )
                        TextButton(
                            onClick = {
                                viewModel.dismissLockGestureSetupDialog()
                                viewModel.openSettings()
                                viewModel.navigateToSettingsSubScreen(SettingsSubScreen.GESTURES)
                            }
                        ) {
                            Text("Trocar Ação do Gesto")
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.dismissLockGestureSetupDialog()
                            runCatching {
                                context.startActivity(
                                    TesseraDeviceAdminReceiver.createActivationIntent(context).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                        }
                    ) {
                        Text("Ativar em 1 Toque")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { viewModel.dismissLockGestureSetupDialog() }
                    ) {
                        Text("Agora não")
                    }
                }
            )
        }

        uiState.notificationGesturePromptAction?.let { pendingAction ->
            val actionLabel = if (pendingAction == "quick_settings") "Configurações Rápidas" else "Cortina de Notificações"
            AlertDialog(
                onDismissRequest = { viewModel.dismissNotificationGesturePrompt() },
                title = { Text("Ação de Sistema Opcional") },
                text = {
                    Text(
                        "Neste aparelho, o Android não permite abrir \"$actionLabel\" por gesto sem serviço de acessibilidade (removido para manter compatibilidade total com apps de banco). Troque este gesto para o Hub de Notificações ou Busca."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.dismissNotificationGesturePrompt()
                            viewModel.openSettings()
                            viewModel.navigateToSettingsSubScreen(SettingsSubScreen.GESTURES)
                        }
                    ) {
                        Text("Trocar Gesto")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { viewModel.dismissNotificationGesturePrompt() }
                    ) {
                        Text("Entendi")
                    }
                }
            )
        }

        // Assistente de Voz Tessera (Exclusivo Master)
        if (uiState.isMasterAccess) {
            TesseraVoiceAssistantSheet(
                state = uiState.voiceAssistantState,
                isTtsEnabled = uiState.isVoiceTtsEnabled,
                isWakeWordEnabled = uiState.isVoiceWakeWordEnabled,
                hasAudioPermission = uiState.hasRecordAudioPermission,
                isLightMode = uiState.isLightMode,
                isAmoledMode = uiState.isAmoledMode,
                accentColor = uiState.activeAccentColor,
                onDismiss = { viewModel.closeVoiceAssistant() },
                onRequestMicPermission = {
                    viewModel.prepareAudioPermissionForAssistant()
                    onRequestRecordAudioPermission()
                },
                onRetryListen = { viewModel.retryVoiceListening(context) },
                onSubmitTextCommand = { viewModel.submitVoiceTextCommand(it, context) },
                onCancelCountdown = { viewModel.cancelVoiceCountdown() },
                onConfirmCountdownNow = { viewModel.confirmVoiceCountdownNow(context) },
                onSelectContact = { viewModel.selectVoiceContact(it, context) },
                onToggleTts = { viewModel.toggleVoiceTts() },
                onSpeakReplyNow = { viewModel.speakVoiceReplyNow() },
                onStopSpeaking = { viewModel.stopVoiceSpeaking() }
            )
        }

        // Onboarding de Boas-Vindas Flagship (Apresentação de Luxo & Conversão)
        androidx.compose.animation.AnimatedVisibility(
            visible = uiState.shouldShowOnboarding,
            enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(300)),
            exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(250))
        ) {
            OnboardingScreen(
                viewModel = viewModel,
                uiState = uiState
            )
        }
    }
}

@Composable
private fun FirstRunGestureCoachmark(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = Tessera.palette
    Surface(
        shape = CircleShape,
        color = palette.surface.copy(alpha = if (palette.isLight) 0.94f else 0.88f),
        border = BorderStroke(1.dp, palette.surfaceBorder),
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Deslize ↑ para apps • Deslize → para Central",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textPrimary
            )
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Fechar dica de gestos",
                tint = palette.textSecondary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun HomeSettingSearchItem(
    item: SettingIndexItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = Tessera.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(palette.surfaceSubtle),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.title,
                tint = palette.accent,
                modifier = Modifier.size(19.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Configurações • ${item.sectionName}",
                fontSize = 11.5.sp,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = palette.textTertiary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ContactListItem(
    contact: ContactInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = Tessera.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(palette.surfaceSubtle),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = null,
                tint = palette.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.name,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp
                ),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = contact.phoneNumber,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 1
            )
        }

        Icon(
            imageVector = Icons.Outlined.Phone,
            contentDescription = "Ligar para ${contact.name}",
            tint = palette.accent,
            modifier = Modifier.size(18.dp)
        )
    }
}

