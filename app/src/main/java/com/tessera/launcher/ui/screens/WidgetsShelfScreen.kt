package com.tessera.launcher.ui.screens

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.tessera.launcher.data.bridge.TesseraCoreBridgeClient
import com.tessera.launcher.data.helper.CalendarEventInfo
import com.tessera.launcher.data.helper.RamInfo
import com.tessera.launcher.data.helper.ScreenTimeInfo
import com.tessera.launcher.data.helper.SmartGlanceBriefing
import com.tessera.launcher.data.helper.WeatherInfo
import com.tessera.launcher.data.model.AppInfo
import com.tessera.launcher.data.model.AppNotificationItem
import com.tessera.launcher.data.preference.WidgetType
import com.tessera.launcher.data.service.MediaPlaybackInfo
import com.tessera.launcher.ui.components.AppleMusicJournalCard
import com.tessera.launcher.ui.components.DinoWidgetCard
import com.tessera.launcher.ui.components.JournalCascadeItem
import com.tessera.launcher.ui.components.JournalEditorialHeader
import com.tessera.launcher.ui.components.JournalTelemetryRingsRow
import com.tessera.launcher.ui.components.NoteTask
import com.tessera.launcher.ui.components.NotificationsWidgetCard
import com.tessera.launcher.ui.components.QuickControlBentoGrid
import com.tessera.launcher.ui.components.SmartDockRow
import com.tessera.launcher.ui.components.TesseraFinancePulseCard
import com.tessera.launcher.ui.components.TesseraMarketCard
import com.tessera.launcher.ui.components.TesseraTimeClockCard
import com.tessera.launcher.ui.components.VerseFocusWidgetCard
import com.tessera.launcher.ui.components.WidgetsQuickEditBottomSheet
import com.tessera.launcher.ui.components.ZenFocusCard
import com.tessera.launcher.ui.components.openOrRequestDigitalWellbeing
import com.tessera.launcher.ui.state.WidgetConfigType
import com.tessera.launcher.ui.theme.CardShape
import com.tessera.launcher.ui.theme.DarkSurface
import com.tessera.launcher.ui.theme.DarkSurfaceBorder
import com.tessera.launcher.ui.theme.LiquidGlassBackground
import com.tessera.launcher.ui.theme.LiquidGlassBorderBrush

/**
 * Página Dedicada de Widgets (Shelf — Tela −1).
 * Layout editorial Bento Journal com estética de papel quente (#F7F4EB),
 * Player estilo Apple Music, anéis de telemetria e medalhões lapidados.
 */
@Composable
fun WidgetsShelfScreen(
    userName: String = "",
    onSaveUserName: (String) -> Unit = {},
    enabledWidgets: List<WidgetType>,
    batteryPercentage: Int,
    isCharging: Boolean,
    ramInfo: RamInfo = RamInfo(),
    currentTime: String,
    formattedDate: String,
    nextCalendarEvent: CalendarEventInfo?,
    hasCalendarPermission: Boolean,
    onRequestCalendarPermission: () -> Unit,
    onCalendarClick: () -> Unit,
    mediaPlayback: MediaPlaybackInfo?,
    hasNotificationAccess: Boolean,
    onRequestNotificationAccess: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit = {},
    onOpenMusicApp: () -> Unit,
    isDinoWidgetEnabled: Boolean,
    onToggleDino: (Boolean) -> Unit = {},
    isNotesWidgetEnabled: Boolean,
    isTorchOn: Boolean,
    isWifiActive: Boolean = true,
    isBluetoothActive: Boolean = false,
    ringerMode: Int,
    onToggleTorch: () -> Unit,
    onOpenWifi: () -> Unit,
    onOpenBluetooth: () -> Unit,
    onCycleRingerMode: () -> Unit,
    notesTasks: List<NoteTask>,
    onAddNoteTask: (String) -> Unit,
    onToggleNoteTask: (Long) -> Unit,
    onRemoveNoteTask: (Long) -> Unit,
    onNotesClick: () -> Unit,
    weatherInfo: WeatherInfo?,
    hasLocationPermission: Boolean,
    onRequestLocationPermission: () -> Unit,
    onRefreshWeather: () -> Unit,
    isWeatherLoading: Boolean,
    weatherError: String?,
    batteryWidgetStyle: String,
    mediaWidgetStyle: String,
    notesWidgetFilter: String,
    onWidgetLongClick: (WidgetConfigType) -> Unit,
    onToggleWidget: (WidgetType) -> Unit = {},
    onMoveWidgetUp: (WidgetType) -> Unit = {},
    onMoveWidgetDown: (WidgetType) -> Unit = {},
    isLiquidGlass: Boolean,
    isAmoledMode: Boolean,
    isLightMode: Boolean,
    smartGlanceBriefing: SmartGlanceBriefing?,
    isSmartGlanceEnabled: Boolean,
    predictedApps: List<AppInfo>,
    isPredictedAppsWidgetEnabled: Boolean,
    onTogglePredictedApps: (Boolean) -> Unit = {},
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    iconShape: String,
    isThemedIcons: Boolean,
    accentColor: Color,
    screenTimeInfo: ScreenTimeInfo?,
    isScreenTimeWidgetEnabled: Boolean,
    onToggleScreenTime: (Boolean) -> Unit = {},
    recentNotifications: List<AppNotificationItem>,
    notificationCounts: Map<String, Int>,
    onDismissNotification: (String) -> Unit,
    onOpenNotificationsHub: () -> Unit,
    hostedWidgetIds: List<Int> = emptyList(),
    hostedWidgetHeights: Map<Int, Int> = emptyMap(),
    appWidgetHost: AppWidgetHost? = null,
    appWidgetManager: AppWidgetManager? = null,
    onAddAppWidget: () -> Unit = {},
    onResizeAppWidget: (Int, Int) -> Unit = { _, _ -> },
    onRemoveAppWidget: (Int) -> Unit = {},
    isZenModeActive: Boolean = false,
    zenModeEndTime: Long = 0L,
    onStartZenMode: (Int) -> Unit = {},
    onStopZenMode: () -> Unit = {},
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    hasTopSegmentedControl: Boolean = false,
    onQuickEditVisibilityChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val ecosystemSnapshot by TesseraCoreBridgeClient.snapshot.collectAsState()
    var isQuickEditOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        TesseraCoreBridgeClient.refreshSnapshot()
        com.tessera.launcher.data.service.TesseraMediaService.ensureConnectedAndRefresh(context)
    }

    LaunchedEffect(isQuickEditOpen) {
        onQuickEditVisibilityChange(isQuickEditOpen)
    }

    // Gating no BackHandler: não fecha a central se o Bottom Sheet estiver aberto
    BackHandler(enabled = !isQuickEditOpen, onBack = onClose)

    val shelfBg = when {
        isLightMode -> Color(0xFFF7F4EB)
        isAmoledMode -> Color.Black
        else -> Color(0xFF0F1014)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(shelfBg)
            .then(if (!hasTopSegmentedControl) Modifier.statusBarsPadding() else Modifier)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 48.dp)
        ) {
            // Zona 1: Cabeçalho Editorial com Saudação Dinâmica e Botões do Topo (Chips exclusivos de Agenda e Tarefas)
            item(key = "zone_editorial_header") {
                JournalCascadeItem(index = 0) {
                    JournalEditorialHeader(
                        userName = userName,
                        formattedDate = formattedDate,
                        weatherInfo = weatherInfo,
                        nextCalendarEvent = nextCalendarEvent,
                        pendingNotesCount = notesTasks.count { !it.isDone },
                        screenTimeInfo = screenTimeInfo,
                        isLightMode = isLightMode,
                        onOpenQuickEdit = { isQuickEditOpen = true },
                        onBackToHome = onClose,
                        onWeatherClick = onRefreshWeather,
                        onCalendarClick = onCalendarClick,
                        onNotesClick = onNotesClick,
                        onScreenTimeClick = {
                            openOrRequestDigitalWellbeing(context, screenTimeInfo?.hasPermission == true)
                        }
                    )
                }
            }

            // Modo Foco Zen Ativo
            if (isZenModeActive) {
                item(key = "zone_zen_focus_active") {
                    JournalCascadeItem(index = 1) {
                        ZenFocusCard(
                            endTime = zenModeEndTime,
                            onFinishEarly = onStopZenMode,
                            isLightMode = isLightMode,
                            accentColor = accentColor,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Zona 1.5: Palco Apple Music Hero Card
            if (enabledWidgets.contains(WidgetType.MEDIA)) {
                item(key = "zone_apple_music_hero") {
                    JournalCascadeItem(index = 1) {
                        AppleMusicJournalCard(
                            media = mediaPlayback,
                            hasNotificationAccess = hasNotificationAccess,
                            onRequestNotificationAccess = onRequestNotificationAccess,
                            onTogglePlayPause = onTogglePlayPause,
                            onSkipNext = onSkipNext,
                            onSkipPrevious = onSkipPrevious,
                            onOpenMusicApp = onOpenMusicApp,
                            onSeekTo = onSeekTo,
                            isLightMode = isLightMode
                        )
                    }
                }
            }

            // Zona 2: Grade Bento 2x2 de Controles Táteis (Wi-Fi, BT, Lanterna, Som)
            item(key = "zone_bento_controls") {
                JournalCascadeItem(index = 2) {
                    QuickControlBentoGrid(
                        isWifiActive = isWifiActive,
                        isBluetoothActive = isBluetoothActive,
                        isTorchOn = isTorchOn,
                        ringerMode = ringerMode,
                        onOpenWifi = onOpenWifi,
                        onOpenBluetooth = onOpenBluetooth,
                        onToggleTorch = onToggleTorch,
                        onCycleRingerMode = onCycleRingerMode,
                        isLightMode = isLightMode,
                        isLiquidGlass = isLiquidGlass
                    )
                }
            }

            // Zona 2.5: Trio de Anéis de Telemetria (Bateria, Clima, Foco/Tempo de Tela Clicável)
            item(key = "zone_telemetry_rings") {
                JournalCascadeItem(index = 3) {
                    JournalTelemetryRingsRow(
                        batteryPercentage = batteryPercentage,
                        isCharging = isCharging,
                        ramInfo = ramInfo,
                        weatherInfo = weatherInfo,
                        screenTimeInfo = screenTimeInfo,
                        isLightMode = isLightMode,
                        isLiquidGlass = isLiquidGlass,
                        onWeatherRefresh = onRefreshWeather,
                        onScreenTimeClick = {
                            openOrRequestDigitalWellbeing(context, screenTimeInfo?.hasPermission == true)
                        }
                    )
                }
            }

            // Zona 3: Módulos Exclusivos em Molduras Bento Journal Alinhadas (Zero Redundância)
            // 1. Central de Alertas e Notificações (Deduplica música ativa)
            if (hasNotificationAccess && recentNotifications.isNotEmpty()) {
                val activeMusicPkg = mediaPlayback?.packageName
                val filteredNotifications = recentNotifications.filterNot { item ->
                    item.isOngoing && activeMusicPkg != null && item.packageName == activeMusicPkg
                }

                if (filteredNotifications.isNotEmpty()) {
                    item(key = "shelf_notifications") {
                        JournalCascadeItem(index = 4) {
                            JournalBentoCard(isLightMode = isLightMode) {
                                NotificationsWidgetCard(
                                    recentNotifications = filteredNotifications,
                                    onOpenHub = onOpenNotificationsHub,
                                    onDismissTop = {
                                        filteredNotifications.firstOrNull()?.let { top ->
                                            onDismissNotification(top.key)
                                        }
                                    },
                                    onDismissNotification = onDismissNotification,
                                    accentColor = accentColor,
                                    isAmoledMode = isAmoledMode,
                                    isLightMode = isLightMode,
                                    isLiquidGlass = isLiquidGlass
                                )
                            }
                        }
                    }
                }
            }

            // 2. Apps Sugeridos (Bandeja Contextual em Card Bento)
            if (isPredictedAppsWidgetEnabled && predictedApps.isNotEmpty()) {
                item(key = "shelf_predicted_apps") {
                    JournalCascadeItem(index = 5) {
                        JournalBentoCard(isLightMode = isLightMode, isLiquidGlass = isLiquidGlass) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "APPS SUGERIDOS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = if (isLightMode) Color(0xFF78716C) else Color(0xFFA8A29E)
                                )
                                SmartDockRow(
                                    apps = predictedApps,
                                    onAppClick = onAppClick,
                                    onAppLongClick = onAppLongClick,
                                    iconShape = iconShape,
                                    isThemedIcons = isThemedIcons,
                                    isLightMode = isLightMode,
                                    isAmoledMode = isAmoledMode,
                                    isEmbedded = true,
                                    notificationCounts = notificationCounts,
                                    accentColor = accentColor
                                )
                            }
                        }
                    }
                }
            }

            // 2.5. Módulos do Ecossistema Tessera Core (Finanças, Ponto CLT, Mercado)
            if (ecosystemSnapshot?.isInstalled == true) {
                item(key = "shelf_tessera_finance") {
                    JournalCascadeItem(index = 6) {
                        TesseraFinancePulseCard(
                            isLiquidGlass = isLiquidGlass,
                            isLightMode = isLightMode
                        )
                    }
                }

                item(key = "shelf_tessera_timeclock") {
                    JournalCascadeItem(index = 7) {
                        TesseraTimeClockCard(
                            isLiquidGlass = isLiquidGlass,
                            isLightMode = isLightMode
                        )
                    }
                }

                item(key = "shelf_tessera_market") {
                    JournalCascadeItem(index = 8) {
                        TesseraMarketCard(
                            isLiquidGlass = isLiquidGlass,
                            isLightMode = isLightMode
                        )
                    }
                }
            }

            // 3. Versículo / Foco Espiritual (Configurável e moldado em Bento)
            item(key = "shelf_verse") {
                JournalCascadeItem(index = 9) {
                    JournalBentoCard(isLightMode = isLightMode) {
                        VerseFocusWidgetCard(
                            isAmoledMode = isAmoledMode,
                            isLightMode = isLightMode,
                            isLiquidGlass = isLiquidGlass,
                            onLongClick = { onWidgetLongClick(WidgetConfigType.VERSE_FOCUS) }
                        )
                    }
                }
            }

            // 4. Dino Game Widget (Card Bento dedicado com altura e contraste corrigidos)
            if (isDinoWidgetEnabled) {
                item(key = "shelf_dino") {
                    JournalCascadeItem(index = 7) {
                        JournalBentoCard(isLightMode = isLightMode) {
                            DinoWidgetCard(
                                isDockMode = true,
                                isLightMode = isLightMode,
                                isLiquidGlass = isLiquidGlass
                            )
                        }
                    }
                }
            }

            // 5. Widgets de Terceiros do Android (Hospedados via AppWidgetHost)
            items(hostedWidgetIds, key = { "hosted_widget_$it" }) { widgetId ->
                JournalCascadeItem(index = 8) {
                    val appWidgetInfo = remember(widgetId) { appWidgetManager?.getAppWidgetInfo(widgetId) }
                    val density = LocalDensity.current
                    val haptics = LocalHapticFeedback.current
                    val defaultHeightDp = remember(appWidgetInfo, density) {
                        if (appWidgetInfo == null) {
                            160
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && appWidgetInfo.targetCellHeight > 0) {
                            (appWidgetInfo.targetCellHeight * 68).coerceIn(100, 360)
                        } else {
                            (appWidgetInfo.minHeight / density.density).toInt().coerceIn(100, 360)
                        }
                    }
                    val currentHeightDp = (hostedWidgetHeights[widgetId] ?: defaultHeightDp).coerceIn(80, 680)
                    val animatedHeightDp by animateDpAsState(
                        targetValue = currentHeightDp.dp,
                        label = "hosted_widget_height_$widgetId"
                    )

                    JournalBentoCard(isLightMode = isLightMode) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = appWidgetInfo?.loadLabel(context.packageManager)?.toString() ?: "Widget",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (isLightMode) Color(0xFF1C1B1F) else Color(0xFFE6E1E5),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (appWidgetHost != null && appWidgetInfo != null) {
                                        val pillBg = if (isLightMode) Color(0xFFE4E0D4) else Color(0x1FFFFFFF)
                                        val controlTint = if (isLightMode) Color(0xFF1C1B1F) else Color(0xFFE6E1E5)
                                        val disabledTint = if (isLightMode) Color(0x4D1C1B1F) else Color(0x4DE6E1E5)
                                        val canDecrease = currentHeightDp > 80
                                        val canIncrease = currentHeightDp < 680

                                        Row(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(pillBg)
                                                .padding(horizontal = 4.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onResizeAppWidget(widgetId, (currentHeightDp - 48).coerceAtLeast(80))
                                                },
                                                enabled = canDecrease,
                                                modifier = Modifier.size(22.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Remove,
                                                    contentDescription = "Diminuir altura do widget",
                                                    tint = if (canDecrease) controlTint else disabledTint,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            Text(
                                                text = "${currentHeightDp}dp",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.sp,
                                                color = if (isLightMode) Color(0xFF5E5A52) else Color(0xFFA8A29E),
                                                modifier = Modifier.padding(horizontal = 4.dp)
                                            )
                                            IconButton(
                                                onClick = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onResizeAppWidget(widgetId, (currentHeightDp + 48).coerceAtMost(680))
                                                },
                                                enabled = canIncrease,
                                                modifier = Modifier.size(22.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Add,
                                                    contentDescription = "Aumentar altura do widget",
                                                    tint = if (canIncrease) controlTint else disabledTint,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = { onRemoveAppWidget(widgetId) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Remover widget",
                                            tint = if (isLightMode) Color(0xFF79747E) else Color(0xFF938F99),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            if (appWidgetHost != null && appWidgetInfo != null) {
                                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                    val availableWidthDp = maxWidth.value.toInt().coerceAtLeast(100)
                                    AndroidView(
                                        factory = { ctx ->
                                            appWidgetHost.createView(ctx, widgetId, appWidgetInfo).apply {
                                                setAppWidget(widgetId, appWidgetInfo)
                                                applyHostedWidgetSize(
                                                    hostView = this,
                                                    appWidgetManager = appWidgetManager,
                                                    widgetId = widgetId,
                                                    widthDp = availableWidthDp,
                                                    heightDp = currentHeightDp
                                                )
                                            }
                                        },
                                        update = { hostView ->
                                            applyHostedWidgetSize(
                                                hostView = hostView,
                                                appWidgetManager = appWidgetManager,
                                                widgetId = widgetId,
                                                widthDp = availableWidthDp,
                                                heightDp = currentHeightDp
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(animatedHeightDp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Widget não disponível ou removido",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isLightMode) Color(0xFF79747E) else Color(0xFF938F99)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Botão para Adicionar Novo Widget do Android
            item(key = "add_hosted_widget_action") {
                OutlinedButton(
                    onClick = onAddAppWidget,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isLightMode) Color(0xFFDDD8CB) else Color(0x33FFFFFF)
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isLightMode) Color(0xFF1C1B1F) else Color(0xFFE6E1E5)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Adicionar Widget do Android",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Bottom Sheet Journal de Personalização Rápida Ao Vivo
        if (isQuickEditOpen) {
            WidgetsQuickEditBottomSheet(
                userName = userName,
                onSaveUserName = onSaveUserName,
                enabledWidgets = enabledWidgets,
                onToggleWidget = onToggleWidget,
                onMoveWidgetUp = onMoveWidgetUp,
                onMoveWidgetDown = onMoveWidgetDown,
                isDinoEnabled = isDinoWidgetEnabled,
                onToggleDino = onToggleDino,
                isScreenTimeEnabled = isScreenTimeWidgetEnabled,
                onToggleScreenTime = onToggleScreenTime,
                isSmartDockEnabled = isPredictedAppsWidgetEnabled,
                onToggleSmartDock = onTogglePredictedApps,
                onAddAppWidget = onAddAppWidget,
                isLightMode = isLightMode,
                onOpenFullSettings = {
                    isQuickEditOpen = false
                    onOpenSettings()
                },
                onDismiss = { isQuickEditOpen = false }
            )
        }
    }
}

/**
 * Moldura Bento Journal consistente com as outras seções da página.
 * Aplica acabamento lapidado, borda sutil e fundo adaptativo (#EFECE2 no claro / #161820 no escuro).
 */
@Composable
private fun JournalBentoCard(
    isLightMode: Boolean,
    isLiquidGlass: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val cardBg = if (isLightMode) Color(0xFFEFECE2) else if (isLiquidGlass) LiquidGlassBackground else DarkSurface
    val cardBorder = if (isLightMode) {
        BorderStroke(0.5.dp, Color(0xFFDDD8CB))
    } else if (isLiquidGlass) {
        BorderStroke(1.dp, LiquidGlassBorderBrush)
    } else {
        BorderStroke(1.dp, DarkSurfaceBorder)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .border(cardBorder, CardShape)
            .clip(CardShape)
            .background(cardBg)
            .padding(16.dp)
    ) {
        content()
    }
}

private fun applyHostedWidgetSize(
    hostView: AppWidgetHostView,
    appWidgetManager: AppWidgetManager?,
    widgetId: Int,
    widthDp: Int,
    heightDp: Int
) {
    val sizeKey = widthDp to heightDp
    if (hostView.tag == sizeKey) return
    hostView.tag = sizeKey

    val options = Bundle().apply {
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
    }
    try {
        appWidgetManager?.updateAppWidgetOptions(widgetId, options)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hostView.updateAppWidgetSize(
                options,
                listOf(android.util.SizeF(widthDp.toFloat(), heightDp.toFloat()))
            )
        } else {
            @Suppress("DEPRECATION")
            hostView.updateAppWidgetSize(options, widthDp, heightDp, widthDp, heightDp)
        }
        hostView.requestLayout()
    } catch (_: Throwable) {
    }
}

