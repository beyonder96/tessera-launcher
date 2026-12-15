package com.tessera.launcher.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VpnKey
import com.tessera.launcher.ui.TesseraLauncherUpdatePill
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tessera.launcher.BuildConfig
import com.tessera.launcher.R
import com.tessera.launcher.data.helper.TesseraCrashHandler
import com.tessera.launcher.data.license.BillingConfig
import com.tessera.launcher.ui.components.AppleProSettingsBanner
import com.tessera.launcher.ui.components.LanguageBottomSheet
import com.tessera.launcher.ui.components.ModernSearchIcon
import com.tessera.launcher.ui.components.SettingsCatalog
import com.tessera.launcher.ui.components.SubscriptionMicroTagLabel
import com.tessera.launcher.ui.state.SettingsSubScreen
import com.tessera.launcher.ui.theme.AmoledBlack
import com.tessera.launcher.ui.theme.AmoledCardBorder
import com.tessera.launcher.ui.theme.CharcoalBackground
import com.tessera.launcher.ui.theme.CharcoalCardBackground
import com.tessera.launcher.ui.theme.CharcoalCardBorder
import com.tessera.launcher.ui.theme.LightBackground
import com.tessera.launcher.ui.theme.LightCardBackground
import com.tessera.launcher.ui.theme.LightCardBorder
import com.tessera.launcher.ui.theme.LightDivider
import com.tessera.launcher.ui.theme.LightTextPrimary
import com.tessera.launcher.ui.theme.LightTextSecondary
import com.tessera.launcher.ui.theme.TextPrimary
import com.tessera.launcher.ui.theme.TextSecondary
import com.tessera.launcher.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

private val SettingsCardShape = RoundedCornerShape(26.dp)
private val ItemDividerColor = Color(0xFF15151A)
private val IconCircleBackground = Color(0xFF16161C)

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onPickPhoto: () -> Unit,
    onPickWallpaper: () -> Unit = {},
    onRequestCalendarPermission: () -> Unit,
    onRequestContactsPermission: () -> Unit = {},
    onRequestRecordAudioPermission: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    when (uiState.currentSettingsScreen) {
        SettingsSubScreen.SEARCH -> {
            SearchSettingsScreen(
                viewModel = viewModel,
                uiState = uiState,
                onBack = { viewModel.navigateBackSettings() },
                onNavigateToWidgetsCenter = {
                    viewModel.navigateToSettingsSubScreen(SettingsSubScreen.WIDGETS_CENTER)
                },
                onRequestContactsPermission = onRequestContactsPermission,
                onRequestRecordAudioPermission = onRequestRecordAudioPermission,
                modifier = modifier
            )
            return
        }
        SettingsSubScreen.WIDGETS_CENTER -> {
            LateralPanelSettingsScreen(
                viewModel = viewModel,
                uiState = uiState,
                initialTab = 0,
                onBack = { viewModel.navigateBackSettings() },
                modifier = modifier
            )
            return
        }
        SettingsSubScreen.FEED -> {
            LateralPanelSettingsScreen(
                viewModel = viewModel,
                uiState = uiState,
                initialTab = 1,
                onBack = { viewModel.navigateBackSettings() },
                modifier = modifier
            )
            return
        }
        SettingsSubScreen.EXTRAS -> {
            ExtrasScreen(
                viewModel = viewModel,
                uiState = uiState,
                onBack = { viewModel.navigateBackSettings() },
                onNavigateToFolders = {
                    viewModel.navigateToSettingsSubScreen(SettingsSubScreen.FOLDERS)
                },
                onNavigateToCommands = {
                    viewModel.navigateToSettingsSubScreen(SettingsSubScreen.COMMANDS)
                },
                onOpenHiddenApps = {
                    viewModel.navigateToSettingsSubScreen(SettingsSubScreen.HIDDEN_APPS)
                },
                modifier = modifier
            )
            return
        }
        SettingsSubScreen.FOLDERS -> {
            FoldersScreen(
                viewModel = viewModel,
                uiState = uiState,
                onBack = { viewModel.navigateBackSettings() },
                modifier = modifier
            )
            return
        }
        SettingsSubScreen.COMMANDS -> {
            if (uiState.isMasterAccess) {
                CommandsScreen(
                    viewModel = viewModel,
                    uiState = uiState,
                    onBack = { viewModel.navigateBackSettings() },
                    modifier = modifier
                )
            } else {
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    viewModel.navigateBackSettings()
                }
            }
            return
        }
        SettingsSubScreen.DEVELOPER -> {
            DeveloperScreen(
                viewModel = viewModel,
                uiState = uiState,
                onBack = { viewModel.navigateBackSettings() },
                modifier = modifier
            )
            return
        }
        SettingsSubScreen.TRANSPARENCY -> {
            TransparencyScreen(
                viewModel = viewModel,
                uiState = uiState,
                onBack = { viewModel.navigateBackSettings() },
                modifier = modifier
            )
            return
        }
        SettingsSubScreen.GESTURES -> {
            GesturesScreen(
                viewModel = viewModel,
                uiState = uiState,
                onBack = { viewModel.navigateBackSettings() },
                modifier = modifier
            )
            return
        }
        SettingsSubScreen.IN_APP_SEARCH -> {
            InAppSearchSettingsScreen(
                viewModel = viewModel,
                uiState = uiState,
                onBack = { viewModel.navigateBackSettings() },
                modifier = modifier
            )
            return
        }
        SettingsSubScreen.HIDDEN_APPS -> {
            HiddenAppsScreen(
                viewModel = viewModel,
                uiState = uiState,
                onBack = { viewModel.navigateBackSettings() },
                modifier = modifier
            )
            return
        }
        SettingsSubScreen.CUSTOMIZATION -> {
            CustomizationScreen(
                viewModel = viewModel,
                uiState = uiState,
                onBack = { viewModel.navigateBackSettings() },
                onPickWallpaper = onPickWallpaper,
                onPickPhoto = onPickPhoto,
                modifier = modifier
            )
            return
        }
        SettingsSubScreen.PERMISSIONS -> {
            PermissionsScreen(
                viewModel = viewModel,
                uiState = uiState,
                onBack = { viewModel.navigateBackSettings() },
                modifier = modifier
            )
            return
        }
        SettingsSubScreen.LICENSE -> {
            LicenseScreen(
                viewModel = viewModel,
                uiState = uiState,
                onBack = { viewModel.navigateBackSettings() },
                modifier = modifier
            )
            return
        }
        SettingsSubScreen.MAIN -> {
            // Exibição do Hub de Configurações Principal
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    val searchResults = remember(searchQuery, uiState.isMasterAccess) {
        SettingsCatalog.search(searchQuery, includeAi = uiState.isMasterAccess)
    }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    var isAiLoading by remember { mutableStateOf(false) }
    var aiResponseText by remember { mutableStateOf<String?>(null) }
    var aiSuggestedSubScreen by remember { mutableStateOf<SettingsSubScreen?>(null) }

    fun requestAiGuidance(prompt: String) {
        if (!uiState.isMasterAccess) return
        val queryText = prompt.trim()
        if (queryText.isBlank()) return

        scope.launch {
            isAiLoading = true
            aiResponseText = null

            val topMatch = SettingsCatalog.search(queryText, includeAi = uiState.isMasterAccess).firstOrNull()
            aiSuggestedSubScreen = topMatch?.targetSubScreen ?: SettingsSubScreen.CUSTOMIZATION

            try {
                val fullPrompt = "Como assistente do Tessera Launcher, responda em no máximo 1 frase direta e diga onde o usuário deve ir para: '$queryText'."
                val response = viewModel.querySettingsAi(fullPrompt)
                aiResponseText = response?.ifBlank {
                    "Você pode configurar isso na seção ${topMatch?.sectionName ?: "Personalização"}."
                }
            } catch (e: Exception) {
                aiResponseText = "Você pode configurar isso na seção ${topMatch?.sectionName ?: "Personalização"}."
            }

            isAiLoading = false
        }
    }

    BackHandler(enabled = searchQuery.isNotEmpty()) {
        searchQuery = ""
        aiResponseText = null
        isAiLoading = false
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    if (uiState.isLanguageModalOpen) {
        LanguageBottomSheet(
            selectedLanguage = uiState.selectedLanguage,
            onSelectLanguage = { viewModel.setSelectedLanguage(it) },
            onDismiss = { viewModel.setLanguageModalOpen(false) },
            isAmoled = uiState.isAmoledMode,
            isLight = uiState.isLightMode
        )
    }

    val isLight = uiState.isLightMode
    val isCharcoal = uiState.effectiveThemeMode == "DARK"
    val isAmoled = uiState.effectiveThemeMode == "AMOLED" || uiState.isAmoledMode

    val screenBg = when {
        isLight -> LightBackground
        isCharcoal -> CharcoalBackground
        else -> AmoledBlack
    }

    val cardBg = when {
        isLight -> LightCardBackground
        isCharcoal -> CharcoalCardBackground
        else -> AmoledBlack
    }

    val cardBorder = when {
        isLight -> LightCardBorder
        isCharcoal -> CharcoalCardBorder
        else -> AmoledCardBorder
    }

    val primaryTextColor = if (isLight) LightTextPrimary else TextPrimary
    val secondaryTextColor = if (isLight) LightTextSecondary else TextSecondary

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val cutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val safeTopPadding = maxOf(statusBarTop, cutoutTop).coerceAtLeast(36.dp) + 14.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(screenBg)
            .padding(top = safeTopPadding)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Barra superior com Voltar e Logo "Tessera."
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (searchQuery.isNotEmpty()) {
                                    searchQuery = ""
                                    aiResponseText = null
                                    isAiLoading = false
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                } else {
                                    viewModel.closeSettings()
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ArrowBack,
                        contentDescription = "Voltar",
                        tint = primaryTextColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Image(
                    painter = painterResource(id = R.drawable.ic_tessera_header_logo),
                    contentDescription = "Tessera",
                    colorFilter = ColorFilter.tint(primaryTextColor),
                    modifier = Modifier
                        .height(64.dp)
                        .align(Alignment.Center)
                )

                // Pílula de atualização disponível ou espaçador balanceador
                if (uiState.appUpdateInfo?.hasUpdate == true) {
                    TesseraLauncherUpdatePill(
                        updateInfo = uiState.appUpdateInfo,
                        updateState = uiState.appUpdateState,
                        onClick = { viewModel.openAppUpdateDialog() },
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                } else {
                    Spacer(
                        modifier = Modifier
                            .size(44.dp)
                            .align(Alignment.CenterEnd)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Barra de Busca de Configurações Rápida & Assistente IA em Primeiro Plano
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (isLight) Color(0xFFEBE8DC) else Color(0xFF14141A))
                    .border(
                        BorderStroke(
                            1.dp,
                            if (isLight) Color(0x20000000) else Color(0x25FFFFFF)
                        ),
                        RoundedCornerShape(22.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 11.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModernSearchIcon(
                        tint = secondaryTextColor,
                        modifier = Modifier.size(19.dp)
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = if (uiState.isMasterAccess) "Buscar recursos ou perguntar à IA..." else "Buscar configurações e recursos...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = secondaryTextColor.copy(alpha = 0.70f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        BasicTextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = it
                                if (it.isBlank()) {
                                    aiResponseText = null
                                    isAiLoading = false
                                }
                            },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = primaryTextColor,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            cursorBrush = SolidColor(if (isLight) Color.Black else Color.White),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    keyboardController?.hide()
                                    if (searchQuery.isNotBlank() && uiState.isMasterAccess) {
                                        requestAiGuidance(searchQuery)
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                    }

                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        searchQuery = ""
                                        aiResponseText = null
                                        isAiLoading = false
                                        focusManager.clearFocus()
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Limpar busca",
                                tint = secondaryTextColor,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    if (uiState.isMasterAccess) {
                        // Botão da IA na barra de pesquisa (exibido apenas para Master)
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isAiLoading) Color(0xFF67E8F9).copy(alpha = 0.25f)
                                    else if (searchQuery.isNotBlank()) Color(0xFF67E8F9).copy(alpha = 0.16f)
                                    else Color.Transparent
                                )
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        if (searchQuery.isNotBlank() || isAiLoading) Color(0xFF67E8F9).copy(alpha = 0.40f)
                                        else Color.Transparent
                                    ),
                                    CircleShape
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        keyboardController?.hide()
                                        requestAiGuidance(searchQuery.ifBlank { "Como personalizar o launcher?" })
                                    }
                                )
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = "Consultar IA",
                                    tint = Color(0xFF67E8F9),
                                    modifier = Modifier.size(17.dp)
                                )
                                if (searchQuery.isNotBlank() || isAiLoading) {
                                    Text(
                                        text = "IA",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF67E8F9)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (searchQuery.isNotEmpty()) {
                // RESULTADOS DA BUSCA EM PRIMEIRO PLANO
                AnimatedVisibility(
                    visible = uiState.isMasterAccess && (isAiLoading || aiResponseText != null),
                    enter = fadeIn(tween(250)),
                    exit = fadeOut(tween(150))
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isLight) Color(0xFFEFF6FF) else Color(0xFF0F1A28),
                        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Assistente de Configurações",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF38BDF8),
                                    letterSpacing = 0.5.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            if (isAiLoading) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = Color(0xFF38BDF8),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Consultando catálogo de funções...",
                                        fontSize = 13.sp,
                                        color = secondaryTextColor
                                    )
                                }
                            } else {
                                aiResponseText?.let { answer ->
                                    Text(
                                        text = answer,
                                        fontSize = 13.5.sp,
                                        lineHeight = 19.sp,
                                        color = primaryTextColor
                                    )

                                    aiSuggestedSubScreen?.let { targetScreen ->
                                        val targetItem = SettingsCatalog.items.firstOrNull { it.targetSubScreen == targetScreen }
                                        val buttonLabel = targetItem?.sectionName ?: "Abrir Seção"

                                        Spacer(modifier = Modifier.height(10.dp))

                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color(0xFF38BDF8).copy(alpha = 0.20f))
                                                .border(BorderStroke(1.dp, Color(0xFF38BDF8)), CircleShape)
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    onClick = {
                                                        keyboardController?.hide()
                                                        viewModel.navigateToSettingsSubScreen(targetScreen)
                                                    }
                                                )
                                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "Ir para $buttonLabel",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFF38BDF8)
                                                )
                                                Icon(
                                                    imageVector = Icons.Outlined.ArrowForward,
                                                    contentDescription = null,
                                                    tint = Color(0xFF38BDF8),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (searchResults.isNotEmpty()) {
                    SectionHeader(
                        title = "RESULTADOS (${searchResults.size})",
                        color = secondaryTextColor
                    )

                    Surface(
                        shape = SettingsCardShape,
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            searchResults.forEachIndexed { index, item ->
                                SettingsItemRow(
                                    icon = item.icon,
                                    title = item.title,
                                    subtitle = "${item.sectionName} • ${item.description}",
                                    onClick = {
                                        keyboardController?.hide()
                                        viewModel.navigateToSettingsSubScreen(item.targetSubScreen)
                                    },
                                    isLight = isLight
                                )
                                if (index < searchResults.size - 1) {
                                    ItemDivider(isLight = isLight)
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = SettingsCardShape,
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Nenhuma configuração encontrada",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor
                            )
                            Text(
                                text = if (uiState.isMasterAccess) "Não encontramos correspondência para \"$searchQuery\". Você pode perguntar à IA onde encontrar essa opção." else "Não encontramos correspondência para \"$searchQuery\". Tente termos mais específicos ou navegue pelas seções.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = secondaryTextColor,
                                textAlign = TextAlign.Center
                            )

                            if (uiState.isMasterAccess) {
                                Spacer(modifier = Modifier.height(4.dp))

                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0xFF38BDF8).copy(alpha = 0.18f))
                                        .border(BorderStroke(1.dp, Color(0xFF38BDF8)), CircleShape)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = {
                                                keyboardController?.hide()
                                                requestAiGuidance(searchQuery)
                                            }
                                        )
                                        .padding(horizontal = 16.dp, vertical = 9.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = null,
                                            tint = Color(0xFF38BDF8),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Perguntar à IA onde encontrar",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF38BDF8)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // MODO PADRÃO: Sugestões rápidas e seções completas de configuração
                val quickSuggestions = listOf(
                    "Papel de Parede",
                    "Gestos",
                    "Ocultar Apps",
                    "Widgets",
                    "Tema AMOLED",
                    "Modo Foco Zen"
                )

                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(quickSuggestions) { tag ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isLight) Color(0x10000000) else Color(0x15FFFFFF))
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        if (isLight) Color(0x15000000) else Color(0x20FFFFFF)
                                    ),
                                    CircleShape
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        searchQuery = tag
                                    }
                                )
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = tag,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = secondaryTextColor
                            )
                        }
                    }
                }

                // HERO LICENSE CARD (Tessera Pro / Trial)
                SectionHeader(title = "ASSINATURA & PRO", color = secondaryTextColor)

                if (uiState.isSubscribedPro) {
                    AppleProSettingsBanner(
                        status = uiState.licenseStatus,
                        licenseInfo = uiState.licenseInfo,
                        greetingUserName = uiState.greetingUserName,
                        accentColor = uiState.activeAccentColor,
                        isLight = isLight,
                        isAmoled = isAmoled && !isCharcoal,
                        onClick = { viewModel.navigateToSettingsSubScreen(SettingsSubScreen.LICENSE) }
                    )
                } else {
                    Surface(
                        shape = SettingsCardShape,
                        color = cardBg,
                        border = BorderStroke(1.dp, if (uiState.hasProAccess) uiState.activeAccentColor.copy(alpha = 0.35f) else cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.navigateToSettingsSubScreen(SettingsSubScreen.LICENSE) }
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
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(uiState.activeAccentColor.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.VpnKey,
                                    contentDescription = null,
                                    tint = uiState.activeAccentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Licença & Tessera Pro",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        ),
                                        color = primaryTextColor
                                    )

                                    val isTrialMode = uiState.licenseStatus.isTrialActive
                                    val heroBadgeBg = when {
                                        isTrialMode -> Color(0xFFE2B714).copy(alpha = 0.18f)
                                        uiState.hasProAccess -> Color(0xFF10B981).copy(alpha = 0.18f)
                                        else -> Color(0xFFEF4444).copy(alpha = 0.18f)
                                    }
                                    val heroBadgeTint = when {
                                        isTrialMode -> if (isLight) Color(0xFFB45309) else Color(0xFFE2B714)
                                        uiState.hasProAccess -> Color(0xFF10B981)
                                        else -> Color(0xFFEF4444)
                                    }
                                    val heroBadgeText = when {
                                        isTrialMode -> "TESTE"
                                        uiState.hasProAccess -> "ATIVO"
                                        else -> "FREE"
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(heroBadgeBg)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = heroBadgeText,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = heroBadgeTint
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                Text(
                                    text = when {
                                        uiState.isMasterAccess -> "Acesso Master Ilimitado • IA Groq / Gemini habilitada"
                                        uiState.licenseInfo.isCurrentlyValid() -> "${uiState.licenseInfo.planDisplayName()} • ${uiState.licenseInfo.licensedEmail ?: "Ativo"}"
                                        uiState.licenseStatus.isTrialActive -> "Modo Teste ativo (${uiState.licenseStatus.daysRemaining}d ${uiState.licenseStatus.hoursRemaining}h restantes) • Toque para assinar"
                                        uiState.hasProAccess -> "Recursos Pro desbloqueados • Toque para ver detalhes"
                                        else -> "Assinar via Pix/Cartão ou ativar chave offline"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = secondaryTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = secondaryTextColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // CATEGORIA 1: TELA & EXPERIÊNCIA
                SectionHeader(title = "TELA & EXPERIÊNCIA", color = secondaryTextColor)

                Surface(
                    shape = SettingsCardShape,
                    color = cardBg,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val subTag = uiState.subscriptionTagLabel
                        val isTrialTag = uiState.licenseStatus.isTrialActive

                        // 1. Central & Feed (Tela −1) — Acesso unificado
                        SettingsItemRow(
                            icon = Icons.Outlined.Dashboard,
                            title = "Central & Feed (Tela −1)",
                            subtitle = "Central de widgets Bento e Feed de notícias RSS.",
                            onClick = { viewModel.navigateToSettingsSubScreen(SettingsSubScreen.WIDGETS_CENTER) },
                            isLight = isLight,
                            badgeTag = subTag,
                            isTrialTag = isTrialTag
                        )

                        ItemDivider(isLight = isLight)

                        // 2. Busca
                        SettingsItemRow(
                            icon = Icons.Outlined.Search,
                            title = if (uiState.isMasterAccess) "Busca & IA" else "Busca",
                            subtitle = if (uiState.isMasterAccess) "Fontes locais, web e provedor Gemini 3.5 Flash-Lite." else "Fontes locais do aparelho e busca na web.",
                            onClick = { viewModel.navigateToSettingsSubScreen(SettingsSubScreen.SEARCH) },
                            isLight = isLight
                        )

                    ItemDivider(isLight = isLight)

                    // 3. Personalização
                    SettingsItemRow(
                        icon = Icons.Outlined.Palette,
                        title = "Personalização",
                        subtitle = "Ícones, papel de parede, relógios e acentos.",
                        onClick = { viewModel.navigateToSettingsSubScreen(SettingsSubScreen.CUSTOMIZATION) },
                        isLight = isLight,
                        badgeTag = subTag,
                        isTrialTag = isTrialTag
                    )

                    ItemDivider(isLight = isLight)

                    // 4. Gestos
                    SettingsItemRow(
                        icon = Icons.Outlined.TouchApp,
                        title = "Gestos",
                        subtitle = "Ações de deslizar e toque duplo na home.",
                        onClick = { viewModel.navigateToSettingsSubScreen(SettingsSubScreen.GESTURES) },
                        isLight = isLight,
                        badgeTag = subTag,
                        isTrialTag = isTrialTag
                    )

                    ItemDivider(isLight = isLight)

                    // 5. Tema inline
                    ThemeSettingsRow(
                        themeMode = uiState.themeMode,
                        onSelectMode = { viewModel.setThemeMode(it) },
                        isLight = isLight
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // CATEGORIA 2: ORGANIZAÇÃO & PRIVACIDADE
            SectionHeader(title = "ORGANIZAÇÃO & PRIVACIDADE", color = secondaryTextColor)

            Surface(
                shape = SettingsCardShape,
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val subTag = uiState.subscriptionTagLabel
                    val isTrialTag = uiState.licenseStatus.isTrialActive

                    // 1. Pastas
                    SettingsItemRow(
                        icon = Icons.Outlined.Folder,
                        title = "Pastas",
                        subtitle = "Agrupe aplicativos sob uma mesma palavra.",
                        onClick = { viewModel.navigateToSettingsSubScreen(SettingsSubScreen.FOLDERS) },
                        isLight = isLight,
                        badgeTag = subTag,
                        isTrialTag = isTrialTag
                    )

                    if (uiState.isMasterAccess) {
                        ItemDivider(isLight = isLight)

                        // 2. Comandos Rápidos (Exclusivo Master)
                        SettingsItemRow(
                            icon = Icons.Outlined.Code,
                            title = "Comandos Rápidos",
                            subtitle = "Prefixos dinâmicos como @con, @calc e atalhos.",
                            onClick = { viewModel.navigateToSettingsSubScreen(SettingsSubScreen.COMMANDS) },
                            isLight = isLight
                        )
                    }

                    ItemDivider(isLight = isLight)

                    // 3. Apps Ocultos
                    SettingsItemRow(
                        icon = Icons.Outlined.Visibility,
                        title = "Apps Ocultos",
                        subtitle = "Oculte apps protegidos com PIN e Biometria.",
                        onClick = { viewModel.navigateToSettingsSubScreen(SettingsSubScreen.HIDDEN_APPS) },
                        isLight = isLight,
                        badgeTag = subTag,
                        isTrialTag = isTrialTag
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // CATEGORIA 3: PREFERÊNCIAS & SISTEMA
            SectionHeader(title = "PREFERÊNCIAS & SISTEMA", color = secondaryTextColor)

            Surface(
                shape = SettingsCardShape,
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 1. Geral & Backup
                    SettingsItemRow(
                        icon = Icons.Outlined.Extension,
                        title = "Geral & Backup",
                        subtitle = "Barra de status, exportação e restauração JSON.",
                        onClick = { viewModel.navigateToSettingsSubScreen(SettingsSubScreen.EXTRAS) },
                        isLight = isLight
                    )

                    ItemDivider(isLight = isLight)

                    // 2. Idioma
                    SettingsItemRow(
                        icon = Icons.Outlined.Language,
                        title = "Idioma",
                        subtitle = "Alterar o idioma do aplicativo.",
                        onClick = { viewModel.setLanguageModalOpen(true) },
                        isLight = isLight
                    )

                    ItemDivider(isLight = isLight)

                    // 3. Lançador padrão
                    SettingsItemRow(
                        icon = Icons.Outlined.Home,
                        title = "Lançador Padrão",
                        subtitle = "Definir o Tessera como início padrão do Android.",
                        onClick = { openDefaultLauncherSettings(context) },
                        isLight = isLight
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // CATEGORIA 4: PRIVACIDADE & SOBRE
            SectionHeader(title = "TRANSPARÊNCIA & SOBRE", color = secondaryTextColor)

            Surface(
                shape = SettingsCardShape,
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 1. Permissões
                    SettingsItemRow(
                        icon = Icons.Outlined.Security,
                        title = "Permissões",
                        subtitle = "Notificações, calendário, contatos e localização.",
                        onClick = { viewModel.navigateToSettingsSubScreen(SettingsSubScreen.PERMISSIONS) },
                        isLight = isLight
                    )

                    ItemDivider(isLight = isLight)

                    // 2. Transparência
                    SettingsItemRow(
                        icon = Icons.Outlined.VisibilityOff,
                        title = "Transparência",
                        subtitle = "Sem rastreio. Sem anúncios. Sem telemetria.",
                        onClick = { viewModel.navigateToSettingsSubScreen(SettingsSubScreen.TRANSPARENCY) },
                        isLight = isLight
                    )

                    ItemDivider(isLight = isLight)

                    // 3. Desenvolvedor (Master) / Sobre mim (demais usuários)
                    SettingsItemRow(
                        icon = if (uiState.isMasterAccess) Icons.Outlined.Code else Icons.Outlined.Info,
                        title = if (uiState.isMasterAccess) "Desenvolvedor" else "Sobre mim",
                        subtitle = if (uiState.isMasterAccess) "Depuração avançada, logs e informações do build."
                        else "Quem está por trás do Tessera e o propósito do projeto.",
                        onClick = { viewModel.navigateToSettingsSubScreen(SettingsSubScreen.DEVELOPER) },
                        isLight = isLight
                    )

                    ItemDivider(isLight = isLight)

                    // 4. Atualizações
                    SettingsItemRow(
                        icon = Icons.Outlined.SystemUpdate,
                        title = "Verificar Atualizações",
                        subtitle = when {
                            uiState.appUpdateState.stage == com.tessera.launcher.ui.state.AppUpdateStage.DOWNLOADING ->
                                "Baixando atualização no app..."
                            uiState.appUpdateState.stage == com.tessera.launcher.ui.state.AppUpdateStage.READY_TO_INSTALL ||
                                uiState.appUpdateState.stage == com.tessera.launcher.ui.state.AppUpdateStage.PERMISSION_REQUIRED ->
                                "Atualização v${uiState.appUpdateInfo?.remoteVersion} pronta para instalar!"
                            uiState.appUpdateInfo?.hasUpdate == true ->
                                "Nova versão v${uiState.appUpdateInfo?.remoteVersion} disponível para atualizar no app!"
                            else ->
                                "Verificar e instalar atualizações diretamente no app."
                        },
                        onClick = {
                            if (uiState.appUpdateInfo?.hasUpdate == true) {
                                viewModel.openAppUpdateDialog()
                            } else {
                                viewModel.checkForLauncherUpdates(force = true, userInitiated = true)
                            }
                        },
                        isLight = isLight
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // CATEGORIA 5: FEEDBACK & SUPORTE (ACESSO ABERTO)
            SectionHeader(title = "FEEDBACK & SUPORTE (ACESSO ABERTO)", color = secondaryTextColor)

            val appVersionName = remember { runCatching { BuildConfig.VERSION_NAME }.getOrDefault("4.2.0") }
            val appVersionCode = remember { runCatching { BuildConfig.VERSION_CODE }.getOrDefault(76) }

            Surface(
                shape = SettingsCardShape,
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsItemRow(
                        icon = Icons.Outlined.BugReport,
                        title = "Enviar Feedback / Reportar Bug",
                        subtitle = "Abre GitHub Issues pré-preenchido com versão e modelo.",
                        onClick = {
                            val issueUrl = BillingConfig.buildGitHubIssueUrl(
                                versionName = appVersionName,
                                versionCode = appVersionCode,
                                sdkInt = Build.VERSION.SDK_INT,
                                deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
                                crashSummary = TesseraCrashHandler.getLastCrashReport(context)
                            )
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(issueUrl)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                })
                            }
                        },
                        isLight = isLight
                    )

                    if (BillingConfig.isWhatsAppConfigured()) {
                        ItemDivider(isLight = isLight)
                        SettingsItemRow(
                            icon = Icons.Outlined.SupportAgent,
                            title = "Suporte Direto (WhatsApp)",
                            subtitle = "+55 11 99182-5388 • Dúvidas, sugestões e contato rápido.",
                            onClick = {
                                val waUrl = BillingConfig.buildWhatsAppSupportUrl(
                                    "v$appVersionName (${Build.MODEL}, Android ${Build.VERSION.RELEASE})"
                                )
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    })
                                }
                            },
                            isLight = isLight
                        )
                    }

                    if (BillingConfig.isTelegramConfigured()) {
                        ItemDivider(isLight = isLight)
                        SettingsItemRow(
                            icon = Icons.Outlined.Forum,
                            title = "Comunidade no Telegram",
                            subtitle = "Acompanhe atualizações e envie sugestões.",
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(BillingConfig.COMMUNITY_TELEGRAM_URL)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            },
                            isLight = isLight
                        )
                    }

                    if (BillingConfig.isEmailConfigured()) {
                        ItemDivider(isLight = isLight)
                        SettingsItemRow(
                            icon = Icons.Outlined.Email,
                            title = "Contato por E-mail",
                            subtitle = BillingConfig.SUPPORT_EMAIL.orEmpty(),
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${BillingConfig.SUPPORT_EMAIL}")).apply {
                                            putExtra(Intent.EXTRA_SUBJECT, "Tessera Launcher v$appVersionName — Feedback")
                                        }
                                    )
                                }
                            },
                            isLight = isLight
                        )
                    }

                    ItemDivider(isLight = isLight)
                    SettingsItemRow(
                        icon = Icons.Outlined.ContentCopy,
                        title = "Copiar Diagnóstico Local",
                        subtitle = "Copia versão, dispositivo e eventual registro de erro.",
                        onClick = {
                            val report = TesseraCrashHandler.buildDiagnosticReport(
                                context = context,
                                versionName = appVersionName,
                                versionCode = appVersionCode,
                                installedAppsCount = uiState.allInstalledApps.size,
                                themeMode = uiState.themeMode
                            )
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Tessera Diagnostic", report))
                            Toast.makeText(context, "Diagnóstico copiado!", Toast.LENGTH_SHORT).show()
                        },
                        isLight = isLight
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(40.dp))
    }
}
}

@Composable
private fun SectionHeader(title: String, color: Color) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.3.sp
        ),
        color = color,
        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsItemRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    isLight: Boolean = false,
    badgeTag: String? = null,
    isTrialTag: Boolean = true
) {
    val iconCircleBackground = if (isLight) Color(0xFFE8E4D8) else IconCircleBackground
    val iconTint = if (isLight) Color(0xFF1C1917) else TextPrimary
    val titleColor = if (isLight) LightTextPrimary else TextPrimary
    val subtitleColor = if (isLight) LightTextSecondary else TextSecondary
    val chevronTint = if (isLight) Color(0xFF78716C) else TextSecondary.copy(alpha = 0.5f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(iconCircleBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                SubscriptionMicroTagLabel(
                    label = badgeTag,
                    isTrial = isTrialTag,
                    isLightMode = isLight
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Normal,
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = chevronTint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ThemeSettingsRow(
    themeMode: String,
    onSelectMode: (String) -> Unit,
    isLight: Boolean = false
) {
    val iconCircleBackground = if (isLight) Color(0xFFE8E4D8) else IconCircleBackground
    val iconTint = if (isLight) Color(0xFF1C1917) else TextPrimary
    val titleColor = if (isLight) LightTextPrimary else TextPrimary
    val subtitleColor = if (isLight) LightTextSecondary else TextSecondary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(iconCircleBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Palette,
                contentDescription = "Tema",
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Tema",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = titleColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Trocar de estilo",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Normal,
                color = subtitleColor
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Auto
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1E1E24))
                    .border(
                        width = if (themeMode == "AUTO") 1.dp else 0.dp,
                        color = if (themeMode == "AUTO") Color.White else Color.Transparent,
                        shape = CircleShape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelectMode("AUTO") }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (themeMode == "AUTO") {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Auto Ativo",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.BrightnessAuto,
                        contentDescription = "Automático",
                        tint = TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // 2. AMOLED (Preto Puro)
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF000000))
                    .border(
                        width = 1.dp,
                        color = if (themeMode == "AMOLED") Color.White else Color(0xFF33333D),
                        shape = CircleShape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelectMode("AMOLED") }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (themeMode == "AMOLED") {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "AMOLED Ativo",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            // 3. Dark Charcoal
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF26262B))
                    .border(
                        width = if (themeMode == "DARK") 1.dp else 0.dp,
                        color = if (themeMode == "DARK") Color.White else Color.Transparent,
                        shape = CircleShape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelectMode("DARK") }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (themeMode == "DARK") {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Dark Ativo",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            // 4. Light Journal
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF7F4EB))
                    .border(
                        width = if (themeMode == "LIGHT") 1.5.dp else 1.dp,
                        color = if (themeMode == "LIGHT") Color(0xFF1C1917) else Color(0xFFDDD8CB),
                        shape = CircleShape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelectMode("LIGHT") }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (themeMode == "LIGHT") {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Light Ativo",
                        tint = Color.Black,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ItemDivider(isLight: Boolean = false) {
    HorizontalDivider(
        modifier = Modifier.padding(start = 74.dp, end = 16.dp),
        color = if (isLight) LightDivider else ItemDividerColor,
        thickness = 1.dp
    )
}

private fun openDefaultLauncherSettings(context: Context) {
    try {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        try {
            val intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
