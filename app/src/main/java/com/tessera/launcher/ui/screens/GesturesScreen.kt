package com.tessera.launcher.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SettingsApplications
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tessera.launcher.data.model.AppInfo
import com.tessera.launcher.ui.components.SubscriptionMicroTag
import com.tessera.launcher.ui.state.AppShortcutItem
import com.tessera.launcher.ui.state.LauncherUiState
import com.tessera.launcher.ui.theme.DarkBackground
import com.tessera.launcher.ui.theme.LightBackground
import com.tessera.launcher.ui.theme.LightCardBackground
import com.tessera.launcher.ui.theme.LightCardBorder
import com.tessera.launcher.ui.theme.LightDivider
import com.tessera.launcher.ui.theme.LightIconBackground
import com.tessera.launcher.ui.theme.LightTextPrimary
import com.tessera.launcher.ui.theme.LightTextSecondary
import com.tessera.launcher.ui.theme.TextPrimary
import com.tessera.launcher.ui.theme.TextSecondary
import com.tessera.launcher.ui.theme.TextTertiary
import com.tessera.launcher.ui.viewmodel.MainViewModel

private val GesturesCardShape = RoundedCornerShape(24.dp)

fun getActionDisplayName(actionKey: String, apps: List<AppInfo>, isMasterAccess: Boolean = false): String {
    return when {
        actionKey == "launcher_settings" -> "Configurações do launcher"
        actionKey == "system_settings" -> "Configurações do sistema"
        actionKey == "notifications" -> "Cortina de Notificações (Sistema)"
        actionKey == "quick_settings" -> "Configurações rápidas (Sistema)"
        actionKey == "open_notifications_hub" -> "Hub de Notificações Tessera"
        actionKey == "toggle_torch" -> "Ligar/Desligar Lanterna"
        actionKey == "standby_mode" -> "Modo StandBy Pro"
        actionKey == "lock_screen" -> "Bloquear Tela"
        actionKey == "open_keyboard" -> "Abrir busca e teclado"
        actionKey == "open_widgets" -> "Central de Widgets"
        actionKey == "open_feed" -> "Feed de Notícias (RSS)"
        actionKey == "ai_search" -> if (isMasterAccess) "Pesquisa com IA (Groq / Gemini)" else "Central de Widgets"
        actionKey == "tessera_voice" -> if (isMasterAccess) "Assistente de Voz Tessera" else "Central de Widgets"
        actionKey.startsWith("app:") -> {
            val pkg = actionKey.removePrefix("app:")
            apps.firstOrNull { it.packageName == pkg }?.label ?: "Abrir aplicativo"
        }
        actionKey.startsWith("shortcut:") -> {
            val parts = actionKey.removePrefix("shortcut:").split(":::")
            if (parts.size >= 3) parts[2] else "Atalho"
        }
        else -> "Ação"
    }
}

enum class GestureTarget {
    DOUBLE_TAP,
    HOLD,
    SWIPE_DOWN,
    SWIPE_UP,
    SWIPE_LEFT,
    SWIPE_RIGHT,
    SWIPE_DOWN_TWO_FINGERS,
    SWIPE_UP_TWO_FINGERS,
    PINCH_IN,
    PINCH_OUT,
    DOUBLE_FINGER_TAP
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GesturesScreen(
    viewModel: MainViewModel,
    uiState: LauncherUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeGesturePicker by remember { mutableStateOf<GestureTarget?>(null) }
    var isBrowsingApps by remember { mutableStateOf(false) }
    val isLight = uiState.isLightMode

    val allApps = (uiState.appsState as? com.tessera.launcher.ui.state.AppsListState.Success)?.apps ?: emptyList()

    val screenBg = if (isLight) LightBackground else DarkBackground
    val cardBg = if (isLight) LightCardBackground else Color(0xFF0F0F12)
    val cardBorder = if (isLight) LightCardBorder else Color(0xFF1D1D22)
    val dividerColor = if (isLight) LightDivider else Color(0xFF18181D)
    val iconBg = if (isLight) LightIconBackground else Color(0xFF19191E)
    val primaryTextColor = if (isLight) LightTextPrimary else TextPrimary
    val secondaryTextColor = if (isLight) LightTextSecondary else TextSecondary
    val tertiaryTextColor = if (isLight) Color(0xFF625B55) else TextTertiary

    val statusBarTop = if (uiState.isShowStatusBarEnabled) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    } else {
        0.dp
    }
    val cutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val safeTopPadding = maxOf(statusBarTop, cutoutTop).coerceAtLeast(36.dp) + 8.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(screenBg)
            .padding(top = safeTopPadding)
            .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
    ) {
        // Top Bar Centrada: Seta voltar + "GESTOS"
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onBack
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Voltar",
                    tint = primaryTextColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "GESTOS",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    ),
                    color = secondaryTextColor,
                    textAlign = TextAlign.Center
                )
                SubscriptionMicroTag(licenseStatus = uiState.licenseStatus, isLightMode = isLight)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            // Seção 1: GESTOS DE MOVIMENTO
            Text(
                text = "GESTOS DE MOVIMENTO",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = tertiaryTextColor,
                modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
            )

            Surface(
                shape = GesturesCardShape,
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(iconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Vibration,
                            contentDescription = null,
                            tint = primaryTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gestos de Movimento",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp
                            ),
                            color = primaryTextColor
                        )
                        Text(
                            text = "Gire, balance ou incline para realizar ações.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            color = secondaryTextColor
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = tertiaryTextColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Seção 2: GESTOS DO SISTEMA
            Text(
                text = "GESTOS DO SISTEMA",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = tertiaryTextColor,
                modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
            )

            Surface(
                shape = GesturesCardShape,
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    // 1. Toque Duplo
                    GestureToggleRow(
                        icon = Icons.Outlined.TouchApp,
                        title = "Gesto de toque duplo",
                        subtitle = "Toque duas vezes na tela inicial.",
                        checked = uiState.isDoubleTapEnabled,
                        onCheckedChange = { isChecked -> viewModel.requirePro("Gestos Personalizados") { viewModel.setDoubleTapEnabled(isChecked) } },
                        isLight = isLight,
                        iconBg = iconBg,
                        primaryColor = primaryTextColor,
                        secondaryColor = secondaryTextColor
                    )
                    if (uiState.isDoubleTapEnabled) {
                        HorizontalDivider(color = dividerColor, thickness = 1.dp)
                        GestureActionRow(
                            title = "Ação de toque duplo",
                            subtitle = getActionDisplayName(uiState.doubleTapAction, allApps, uiState.isMasterAccess),
                            onClick = {
                                viewModel.requirePro("Gestos Personalizados") {
                                    isBrowsingApps = false
                                    activeGesturePicker = GestureTarget.DOUBLE_TAP
                                }
                            },
                            iconBg = iconBg,
                            primaryColor = primaryTextColor,
                            secondaryColor = secondaryTextColor,
                            tertiaryColor = tertiaryTextColor
                        )
                    }

                    HorizontalDivider(color = dividerColor, thickness = 1.dp)

                    // 2. Gesto de Segurar
                    GestureToggleRow(
                        icon = Icons.Outlined.Fingerprint,
                        title = "Gesto de Segurar",
                        subtitle = "Segure na tela inicial.",
                        checked = uiState.isHoldEnabled,
                        onCheckedChange = { isChecked -> viewModel.requirePro("Gestos Personalizados") { viewModel.setHoldEnabled(isChecked) } },
                        isLight = isLight,
                        iconBg = iconBg,
                        primaryColor = primaryTextColor,
                        secondaryColor = secondaryTextColor
                    )
                    if (uiState.isHoldEnabled) {
                        HorizontalDivider(color = dividerColor, thickness = 1.dp)
                        GestureActionRow(
                            title = "Ação ao segurar",
                            subtitle = getActionDisplayName(uiState.holdAction, allApps, uiState.isMasterAccess),
                            onClick = {
                                viewModel.requirePro("Gestos Personalizados") {
                                    isBrowsingApps = false
                                    activeGesturePicker = GestureTarget.HOLD
                                }
                            },
                            iconBg = iconBg,
                            primaryColor = primaryTextColor,
                            secondaryColor = secondaryTextColor,
                            tertiaryColor = tertiaryTextColor
                        )
                    }

                    HorizontalDivider(color = dividerColor, thickness = 1.dp)

                    // 3. Deslizar para baixo
                    GestureToggleRow(
                        icon = Icons.Outlined.ArrowDownward,
                        title = "Gesto de deslizar para baixo",
                        subtitle = "Deslize para baixo na tela inicial.",
                        checked = uiState.isSwipeDownEnabled,
                        onCheckedChange = { isChecked -> viewModel.requirePro("Gestos Personalizados") { viewModel.setSwipeDownEnabled(isChecked) } },
                        isLight = isLight,
                        iconBg = iconBg,
                        primaryColor = primaryTextColor,
                        secondaryColor = secondaryTextColor
                    )
                    if (uiState.isSwipeDownEnabled) {
                        HorizontalDivider(color = dividerColor, thickness = 1.dp)
                        GestureActionRow(
                            title = "Ação de deslizar para baixo",
                            subtitle = getActionDisplayName(uiState.swipeDownAction, allApps, uiState.isMasterAccess),
                            onClick = {
                                viewModel.requirePro("Gestos Personalizados") {
                                    isBrowsingApps = false
                                    activeGesturePicker = GestureTarget.SWIPE_DOWN
                                }
                            },
                            iconBg = iconBg,
                            primaryColor = primaryTextColor,
                            secondaryColor = secondaryTextColor,
                            tertiaryColor = tertiaryTextColor
                        )
                    }

                    HorizontalDivider(color = dividerColor, thickness = 1.dp)

                    // 4. Deslizar para cima
                    GestureToggleRow(
                        icon = Icons.Outlined.ArrowUpward,
                        title = "Gesto de deslizar para cima",
                        subtitle = "Deslize de baixo para cima.",
                        checked = uiState.isSwipeUpEnabled,
                        onCheckedChange = { isChecked -> viewModel.requirePro("Gestos Personalizados") { viewModel.setSwipeUpEnabled(isChecked) } },
                        isLight = isLight,
                        iconBg = iconBg,
                        primaryColor = primaryTextColor,
                        secondaryColor = secondaryTextColor
                    )
                    if (uiState.isSwipeUpEnabled) {
                        HorizontalDivider(color = dividerColor, thickness = 1.dp)
                        GestureActionRow(
                            title = "Ação ao deslizar para cima",
                            subtitle = getActionDisplayName(uiState.swipeUpAction, allApps, uiState.isMasterAccess),
                            onClick = {
                                viewModel.requirePro("Gestos Personalizados") {
                                    isBrowsingApps = false
                                    activeGesturePicker = GestureTarget.SWIPE_UP
                                }
                            },
                            iconBg = iconBg,
                            primaryColor = primaryTextColor,
                            secondaryColor = secondaryTextColor,
                            tertiaryColor = tertiaryTextColor
                        )
                    }

                    HorizontalDivider(color = dividerColor, thickness = 1.dp)

                    // 5. Deslizar para a esquerda
                    GestureToggleRow(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        title = "Gesto de deslizar para a esquerda",
                        subtitle = "Deslize para a esquerda na tela inicial.",
                        checked = uiState.isSwipeLeftEnabled,
                        onCheckedChange = { isChecked -> viewModel.requirePro("Gestos Personalizados") { viewModel.setSwipeLeftEnabled(isChecked) } },
                        isLight = isLight,
                        iconBg = iconBg,
                        primaryColor = primaryTextColor,
                        secondaryColor = secondaryTextColor
                    )
                    if (uiState.isSwipeLeftEnabled) {
                        HorizontalDivider(color = dividerColor, thickness = 1.dp)
                        GestureActionRow(
                            title = "Ação ao deslizar para a esquerda",
                            subtitle = getActionDisplayName(uiState.swipeLeftAction, allApps, uiState.isMasterAccess),
                            onClick = {
                                viewModel.requirePro("Gestos Personalizados") {
                                    isBrowsingApps = false
                                    activeGesturePicker = GestureTarget.SWIPE_LEFT
                                }
                            },
                            iconBg = iconBg,
                            primaryColor = primaryTextColor,
                            secondaryColor = secondaryTextColor,
                            tertiaryColor = tertiaryTextColor
                        )
                    }

                    HorizontalDivider(color = dividerColor, thickness = 1.dp)

                    // 6. Deslizar para a direita
                    GestureToggleRow(
                        icon = Icons.AutoMirrored.Outlined.ArrowForward,
                        title = "Gesto de deslizar para a direita",
                        subtitle = "Deslize para a direita na tela inicial.",
                        checked = uiState.isSwipeRightEnabled,
                        onCheckedChange = { isChecked -> viewModel.requirePro("Gestos Personalizados") { viewModel.setSwipeRightEnabled(isChecked) } },
                        isLight = isLight,
                        iconBg = iconBg,
                        primaryColor = primaryTextColor,
                        secondaryColor = secondaryTextColor
                    )
                    if (uiState.isSwipeRightEnabled) {
                        HorizontalDivider(color = dividerColor, thickness = 1.dp)
                        GestureActionRow(
                            title = "Ação ao deslizar para a direita",
                            subtitle = getActionDisplayName(uiState.swipeRightAction, allApps, uiState.isMasterAccess),
                            onClick = {
                                viewModel.requirePro("Gestos Personalizados") {
                                    isBrowsingApps = false
                                    activeGesturePicker = GestureTarget.SWIPE_RIGHT
                                }
                            },
                            iconBg = iconBg,
                            primaryColor = primaryTextColor,
                            secondaryColor = secondaryTextColor,
                            tertiaryColor = tertiaryTextColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Seção 3: GESTOS COM DOIS DEDOS
            Text(
                text = "GESTOS COM DOIS DEDOS",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = tertiaryTextColor,
                modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
            )

            Surface(
                shape = GesturesCardShape,
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    // 1. Deslizar 2 dedos para baixo
                    GestureToggleRow(
                        icon = Icons.Outlined.ArrowDownward,
                        title = "Deslizar 2 dedos para baixo",
                        subtitle = "Deslize dois dedos para baixo na tela inicial.",
                        checked = uiState.isSwipeDownTwoFingersEnabled,
                        onCheckedChange = { isChecked -> viewModel.requirePro("Gestos Personalizados") { viewModel.setSwipeDownTwoFingersEnabled(isChecked) } },
                        isLight = isLight,
                        iconBg = iconBg,
                        primaryColor = primaryTextColor,
                        secondaryColor = secondaryTextColor
                    )
                    if (uiState.isSwipeDownTwoFingersEnabled) {
                        HorizontalDivider(color = dividerColor, thickness = 1.dp)
                        GestureActionRow(
                            title = "Ação deslizar 2 dedos para baixo",
                            subtitle = getActionDisplayName(uiState.swipeDownTwoFingersAction, allApps, uiState.isMasterAccess),
                            onClick = {
                                viewModel.requirePro("Gestos Personalizados") {
                                    isBrowsingApps = false
                                    activeGesturePicker = GestureTarget.SWIPE_DOWN_TWO_FINGERS
                                }
                            },
                            iconBg = iconBg,
                            primaryColor = primaryTextColor,
                            secondaryColor = secondaryTextColor,
                            tertiaryColor = tertiaryTextColor
                        )
                    }

                    HorizontalDivider(color = dividerColor, thickness = 1.dp)

                    // 2. Deslizar 2 dedos para cima
                    GestureToggleRow(
                        icon = Icons.Outlined.ArrowUpward,
                        title = "Deslizar 2 dedos para cima",
                        subtitle = "Deslize dois dedos para cima na tela inicial.",
                        checked = uiState.isSwipeUpTwoFingersEnabled,
                        onCheckedChange = { isChecked -> viewModel.requirePro("Gestos Personalizados") { viewModel.setSwipeUpTwoFingersEnabled(isChecked) } },
                        isLight = isLight,
                        iconBg = iconBg,
                        primaryColor = primaryTextColor,
                        secondaryColor = secondaryTextColor
                    )
                    if (uiState.isSwipeUpTwoFingersEnabled) {
                        HorizontalDivider(color = dividerColor, thickness = 1.dp)
                        GestureActionRow(
                            title = "Ação deslizar 2 dedos para cima",
                            subtitle = getActionDisplayName(uiState.swipeUpTwoFingersAction, allApps, uiState.isMasterAccess),
                            onClick = {
                                viewModel.requirePro("Gestos Personalizados") {
                                    isBrowsingApps = false
                                    activeGesturePicker = GestureTarget.SWIPE_UP_TWO_FINGERS
                                }
                            },
                            iconBg = iconBg,
                            primaryColor = primaryTextColor,
                            secondaryColor = secondaryTextColor,
                            tertiaryColor = tertiaryTextColor
                        )
                    }

                    HorizontalDivider(color = dividerColor, thickness = 1.dp)

                    // 3. Pinça para dentro
                    GestureToggleRow(
                        icon = Icons.Outlined.TouchApp,
                        title = "Pinça para dentro",
                        subtitle = "Gesto de pinça fechando com dois dedos.",
                        checked = uiState.isPinchInEnabled,
                        onCheckedChange = { isChecked -> viewModel.requirePro("Gestos Personalizados") { viewModel.setPinchInEnabled(isChecked) } },
                        isLight = isLight,
                        iconBg = iconBg,
                        primaryColor = primaryTextColor,
                        secondaryColor = secondaryTextColor
                    )
                    if (uiState.isPinchInEnabled) {
                        HorizontalDivider(color = dividerColor, thickness = 1.dp)
                        GestureActionRow(
                            title = "Ação pinça para dentro",
                            subtitle = getActionDisplayName(uiState.pinchInAction, allApps, uiState.isMasterAccess),
                            onClick = {
                                viewModel.requirePro("Gestos Personalizados") {
                                    isBrowsingApps = false
                                    activeGesturePicker = GestureTarget.PINCH_IN
                                }
                            },
                            iconBg = iconBg,
                            primaryColor = primaryTextColor,
                            secondaryColor = secondaryTextColor,
                            tertiaryColor = tertiaryTextColor
                        )
                    }

                    HorizontalDivider(color = dividerColor, thickness = 1.dp)

                    // 4. Pinça para fora
                    GestureToggleRow(
                        icon = Icons.Outlined.TouchApp,
                        title = "Pinça para fora",
                        subtitle = "Gesto de pinça abrindo com dois dedos.",
                        checked = uiState.isPinchOutEnabled,
                        onCheckedChange = { isChecked -> viewModel.requirePro("Gestos Personalizados") { viewModel.setPinchOutEnabled(isChecked) } },
                        isLight = isLight,
                        iconBg = iconBg,
                        primaryColor = primaryTextColor,
                        secondaryColor = secondaryTextColor
                    )
                    if (uiState.isPinchOutEnabled) {
                        HorizontalDivider(color = dividerColor, thickness = 1.dp)
                        GestureActionRow(
                            title = "Ação pinça para fora",
                            subtitle = getActionDisplayName(uiState.pinchOutAction, allApps, uiState.isMasterAccess),
                            onClick = {
                                viewModel.requirePro("Gestos Personalizados") {
                                    isBrowsingApps = false
                                    activeGesturePicker = GestureTarget.PINCH_OUT
                                }
                            },
                            iconBg = iconBg,
                            primaryColor = primaryTextColor,
                            secondaryColor = secondaryTextColor,
                            tertiaryColor = tertiaryTextColor
                        )
                    }

                    HorizontalDivider(color = dividerColor, thickness = 1.dp)

                    // 5. Toque duplo com dois dedos
                    GestureToggleRow(
                        icon = Icons.Outlined.TouchApp,
                        title = "Toque duplo com dois dedos",
                        subtitle = "Toque duplo simultâneo na tela inicial.",
                        checked = uiState.isDoubleFingerTapEnabled,
                        onCheckedChange = { isChecked -> viewModel.requirePro("Gestos Personalizados") { viewModel.setDoubleFingerTapEnabled(isChecked) } },
                        isLight = isLight,
                        iconBg = iconBg,
                        primaryColor = primaryTextColor,
                        secondaryColor = secondaryTextColor
                    )
                    if (uiState.isDoubleFingerTapEnabled) {
                        HorizontalDivider(color = dividerColor, thickness = 1.dp)
                        GestureActionRow(
                            title = "Ação toque duplo com dois dedos",
                            subtitle = getActionDisplayName(uiState.doubleFingerTapAction, allApps, uiState.isMasterAccess),
                            onClick = {
                                viewModel.requirePro("Gestos Personalizados") {
                                    isBrowsingApps = false
                                    activeGesturePicker = GestureTarget.DOUBLE_FINGER_TAP
                                }
                            },
                            iconBg = iconBg,
                            primaryColor = primaryTextColor,
                            secondaryColor = secondaryTextColor,
                            tertiaryColor = tertiaryTextColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        // Bottom Sheet de Seleção de Ação para o Gesto
        activeGesturePicker?.let { target ->
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val currentAction = when (target) {
                GestureTarget.DOUBLE_TAP -> uiState.doubleTapAction
                GestureTarget.HOLD -> uiState.holdAction
                GestureTarget.SWIPE_DOWN -> uiState.swipeDownAction
                GestureTarget.SWIPE_UP -> uiState.swipeUpAction
                GestureTarget.SWIPE_LEFT -> uiState.swipeLeftAction
                GestureTarget.SWIPE_RIGHT -> uiState.swipeRightAction
                GestureTarget.SWIPE_DOWN_TWO_FINGERS -> uiState.swipeDownTwoFingersAction
                GestureTarget.SWIPE_UP_TWO_FINGERS -> uiState.swipeUpTwoFingersAction
                GestureTarget.PINCH_IN -> uiState.pinchInAction
                GestureTarget.PINCH_OUT -> uiState.pinchOutAction
                GestureTarget.DOUBLE_FINGER_TAP -> uiState.doubleFingerTapAction
            }

            fun onSelectAction(actionKey: String) {
                when (target) {
                    GestureTarget.DOUBLE_TAP -> viewModel.setDoubleTapAction(actionKey)
                    GestureTarget.HOLD -> viewModel.setHoldAction(actionKey)
                    GestureTarget.SWIPE_DOWN -> viewModel.setSwipeDownAction(actionKey)
                    GestureTarget.SWIPE_UP -> viewModel.setSwipeUpAction(actionKey)
                    GestureTarget.SWIPE_LEFT -> viewModel.setSwipeLeftAction(actionKey)
                    GestureTarget.SWIPE_RIGHT -> viewModel.setSwipeRightAction(actionKey)
                    GestureTarget.SWIPE_DOWN_TWO_FINGERS -> viewModel.setSwipeDownTwoFingersAction(actionKey)
                    GestureTarget.SWIPE_UP_TWO_FINGERS -> viewModel.setSwipeUpTwoFingersAction(actionKey)
                    GestureTarget.PINCH_IN -> viewModel.setPinchInAction(actionKey)
                    GestureTarget.PINCH_OUT -> viewModel.setPinchOutAction(actionKey)
                    GestureTarget.DOUBLE_FINGER_TAP -> viewModel.setDoubleFingerTapAction(actionKey)
                }
                activeGesturePicker = null
            }

            ModalBottomSheet(
                onDismissRequest = { activeGesturePicker = null },
                sheetState = sheetState,
                containerColor = if (isLight) LightBackground else Color(0xFF0F0F12),
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(vertical = 10.dp)
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(if (isLight) Color(0xFFDDD8CB) else Color(0xFF333338))
                    )
                }
            ) {
                if (!isBrowsingApps) {
                    // Vista 1: ESCOLHER AÇÃO
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 32.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "ESCOLHER AÇÃO",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            ),
                            color = primaryTextColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 20.dp)
                        )

                        Text(
                            text = "FUNCIONAM NA HORA (0 PERMISSÕES)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            ),
                            color = tertiaryTextColor,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )

                        ActionOptionItem(
                            icon = Icons.Outlined.Keyboard,
                            title = "Abrir busca e teclado",
                            badge = "PRONTO",
                            isBadgeReady = true,
                            isSelected = currentAction == "open_keyboard",
                            onClick = { onSelectAction("open_keyboard") },
                            isLight = isLight,
                            primaryColor = primaryTextColor
                        )
                        ActionOptionItem(
                            icon = Icons.Outlined.FlashlightOn,
                            title = "Ligar/Desligar Lanterna",
                            badge = "PRONTO",
                            isBadgeReady = true,
                            isSelected = currentAction == "toggle_torch",
                            onClick = { onSelectAction("toggle_torch") },
                            isLight = isLight,
                            primaryColor = primaryTextColor
                        )
                        ActionOptionItem(
                            icon = Icons.Outlined.Nightlight,
                            title = "Modo StandBy Pro",
                            badge = "PRONTO",
                            isBadgeReady = true,
                            isSelected = currentAction == "standby_mode",
                            onClick = { onSelectAction("standby_mode") },
                            isLight = isLight,
                            primaryColor = primaryTextColor
                        )
                        ActionOptionItem(
                            icon = Icons.Outlined.NotificationsActive,
                            title = "Hub de Notificações Tessera",
                            badge = "PRONTO",
                            isBadgeReady = true,
                            isSelected = currentAction == "open_notifications_hub",
                            onClick = { onSelectAction("open_notifications_hub") },
                            isLight = isLight,
                            primaryColor = primaryTextColor
                        )
                        ActionOptionItem(
                            icon = Icons.Outlined.GridView,
                            title = "Central de Widgets",
                            badge = "PRONTO",
                            isBadgeReady = true,
                            isSelected = currentAction == "open_widgets",
                            onClick = { onSelectAction("open_widgets") },
                            isLight = isLight,
                            primaryColor = primaryTextColor
                        )
                        ActionOptionItem(
                            icon = Icons.Outlined.Dashboard,
                            title = "Feed de Notícias (RSS)",
                            badge = "PRONTO",
                            isBadgeReady = true,
                            isSelected = currentAction == "open_feed",
                            onClick = { onSelectAction("open_feed") },
                            isLight = isLight,
                            primaryColor = primaryTextColor
                        )
                        ActionOptionItem(
                            icon = Icons.Outlined.Tune,
                            title = "Configurações do launcher",
                            badge = "PRONTO",
                            isBadgeReady = true,
                            isSelected = currentAction == "launcher_settings",
                            onClick = { onSelectAction("launcher_settings") },
                            isLight = isLight,
                            primaryColor = primaryTextColor
                        )
                        ActionOptionItem(
                            icon = Icons.Outlined.Settings,
                            title = "Configurações do sistema",
                            badge = "PRONTO",
                            isBadgeReady = true,
                            isSelected = currentAction == "system_settings",
                            onClick = { onSelectAction("system_settings") },
                            isLight = isLight,
                            primaryColor = primaryTextColor
                        )
                        if (uiState.isMasterAccess) {
                            ActionOptionItem(
                                icon = Icons.Outlined.Mic,
                                title = "Assistente de Voz Tessera",
                                badge = "MASTER",
                                isBadgeReady = true,
                                isSelected = currentAction == "tessera_voice",
                                onClick = { onSelectAction("tessera_voice") },
                                isLight = isLight,
                                primaryColor = primaryTextColor
                            )
                            ActionOptionItem(
                                icon = Icons.Outlined.AutoAwesome,
                                title = "Pesquisa com IA (Groq / Gemini)",
                                badge = "PRONTO",
                                isBadgeReady = true,
                                isSelected = currentAction == "ai_search",
                                onClick = { onSelectAction("ai_search") },
                                isLight = isLight,
                                primaryColor = primaryTextColor
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "AÇÕES DO SISTEMA (OPCIONAIS)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            ),
                            color = tertiaryTextColor,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )

                        val isLockReady = uiState.hasDeviceAdminLock
                        ActionOptionItem(
                            icon = Icons.Outlined.Lock,
                            title = "Bloquear Tela",
                            badge = if (isLockReady) "ATIVO" else "1 TOQUE",
                            isBadgeReady = isLockReady,
                            isSelected = currentAction == "lock_screen",
                            onClick = { onSelectAction("lock_screen") },
                            isLight = isLight,
                            primaryColor = primaryTextColor
                        )
                        ActionOptionItem(
                            icon = Icons.Outlined.Notifications,
                            title = "Cortina de Notificações (Sistema)",
                            badge = "COMPAT.",
                            isBadgeReady = false,
                            isSelected = currentAction == "notifications",
                            onClick = { onSelectAction("notifications") },
                            isLight = isLight,
                            primaryColor = primaryTextColor
                        )
                        ActionOptionItem(
                            icon = Icons.Outlined.SettingsApplications,
                            title = "Configurações rápidas (Sistema)",
                            badge = "COMPAT.",
                            isBadgeReady = false,
                            isSelected = currentAction == "quick_settings",
                            onClick = { onSelectAction("quick_settings") },
                            isLight = isLight,
                            primaryColor = primaryTextColor
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "APLICAÇÕES",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            ),
                            color = tertiaryTextColor,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { isBrowsingApps = true }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(iconBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.GridView,
                                    contentDescription = null,
                                    tint = primaryTextColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = "Navegar Apps",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = primaryTextColor,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = tertiaryTextColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                } else {
                    // Vista 2: NAVEGAR APPS
                    BrowseAppsSheetContent(
                        viewModel = viewModel,
                        allApps = allApps,
                        currentAction = currentAction,
                        onBack = { isBrowsingApps = false },
                        onSelectAction = { onSelectAction(it) },
                        isLight = isLight,
                        primaryColor = primaryTextColor,
                        secondaryColor = secondaryTextColor,
                        tertiaryColor = tertiaryTextColor,
                        iconBg = iconBg
                    )
                }
            }
        }
    }
}

@Composable
private fun BrowseAppsSheetContent(
    viewModel: MainViewModel,
    allApps: List<AppInfo>,
    currentAction: String,
    onBack: () -> Unit,
    onSelectAction: (String) -> Unit,
    isLight: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    tertiaryColor: Color,
    iconBg: Color
) {
    var searchQuery by remember { mutableStateOf("") }
    var expandedPackage by remember { mutableStateOf<String?>(null) }
    var appShortcutsMap by remember { mutableStateOf<Map<String, List<AppShortcutItem>>>(emptyMap()) }

    val filtered = remember(searchQuery, allApps) {
        if (searchQuery.isBlank()) allApps
        else allApps.filter { it.label.contains(searchQuery, ignoreCase = true) || it.packageName.contains(searchQuery, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(520.dp)
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Voltar",
                    tint = primaryColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "NAVEGAR APPS",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                ),
                color = tertiaryColor
            )
        }

        // Barra de Busca
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(if (isLight) Color(0xFFE8E4D8) else Color(0xFF16161A))
                .border(BorderStroke(1.dp, if (isLight) Color(0xFFDDD8CB) else Color.Transparent), RoundedCornerShape(22.dp))
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = secondaryColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    textStyle = TextStyle(
                        color = primaryColor,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.SansSerif
                    ),
                    cursorBrush = SolidColor(primaryColor),
                    singleLine = true,
                    decorationBox = { inner ->
                        if (searchQuery.isEmpty()) {
                            Text("Tessera...", color = tertiaryColor, fontSize = 14.sp)
                        }
                        inner()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Lista de Apps
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            items(filtered, key = { it.uniqueKey }) { app ->
                val isExpanded = expandedPackage == app.packageName
                val shortcuts = appShortcutsMap[app.packageName] ?: emptyList()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (isExpanded) {
                                    expandedPackage = null
                                } else {
                                    expandedPackage = app.packageName
                                    if (!appShortcutsMap.containsKey(app.packageName)) {
                                        val list = viewModel.getAppShortcuts(app.packageName)
                                        appShortcutsMap = appShortcutsMap + (app.packageName to list)
                                    }
                                }
                            }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(iconBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = app.firstLetter.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                color = primaryColor
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = primaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (isExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                            contentDescription = null,
                            tint = tertiaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (isExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 50.dp, bottom = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectAction("app:${app.packageName}") }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Abrir ${app.label}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = primaryColor,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = null,
                                    tint = tertiaryColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            shortcuts.forEach { shortcut ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            onSelectAction("shortcut:${app.packageName}:::${shortcut.id}:::${shortcut.shortLabel}")
                                        }
                                        .padding(vertical = 10.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = shortcut.shortLabel.ifBlank { shortcut.longLabel ?: "Atalho" },
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Normal
                                        ),
                                        color = secondaryColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                        contentDescription = null,
                                        tint = tertiaryColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionOptionItem(
    icon: ImageVector,
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    isLight: Boolean,
    primaryColor: Color,
    badge: String? = null,
    isBadgeReady: Boolean = true
) {
    val selectedBg = if (isLight) Color(0xFFE8E4D8) else Color(0xFF1B1C22)
    val iconBoxBg = if (isLight) Color(0xFFEFECE2) else Color(0xFF19191E)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) selectedBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBoxBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = primaryColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            ),
            color = primaryColor,
            modifier = Modifier.weight(1f)
        )
        if (!badge.isNullOrBlank()) {
            val badgeColor = if (isBadgeReady) Color(0xFF10B981) else Color(0xFFF59E0B)
            Box(
                modifier = Modifier
                    .padding(end = if (isSelected) 8.dp else 0.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(badgeColor.copy(alpha = 0.14f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badge,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isLight && !isBadgeReady) Color(0xFFB45309) else badgeColor
                )
            }
        }
        if (isSelected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = if (isLight) primaryColor else Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun GestureToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isLight: Boolean,
    iconBg: Color,
    primaryColor: Color,
    secondaryColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = primaryColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                ),
                color = primaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = secondaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (isLight) LightBackground else Color.Black,
                checkedTrackColor = if (isLight) LightTextPrimary else Color.White,
                checkedBorderColor = if (isLight) LightTextPrimary else Color.White,
                uncheckedThumbColor = if (isLight) Color(0xFF8E8E93) else Color(0xFF636366),
                uncheckedTrackColor = if (isLight) Color(0xFFE5E0D0) else Color(0xFF2C2C2E)
            )
        )
    }
}

@Composable
private fun GestureActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    iconBg: Color,
    primaryColor: Color,
    secondaryColor: Color,
    tertiaryColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Tune,
                contentDescription = null,
                tint = primaryColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                ),
                color = primaryColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = secondaryColor
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = tertiaryColor,
            modifier = Modifier.size(20.dp)
        )
    }
}
