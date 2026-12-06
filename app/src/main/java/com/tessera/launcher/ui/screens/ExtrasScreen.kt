package com.tessera.launcher.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tessera.launcher.ui.state.LauncherUiState
import com.tessera.launcher.ui.theme.DarkBackground
import com.tessera.launcher.ui.theme.TextPrimary
import com.tessera.launcher.ui.theme.TextSecondary
import com.tessera.launcher.ui.viewmodel.MainViewModel

private val ExtrasCardShape = RoundedCornerShape(24.dp)

@Composable
fun ExtrasScreen(
    viewModel: MainViewModel,
    uiState: LauncherUiState,
    onBack: () -> Unit,
    onNavigateToFolders: () -> Unit,
    onNavigateToCommands: () -> Unit,
    onOpenHiddenApps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLight = uiState.isLightMode
    val isAmoled = uiState.isAmoledMode

    val backgroundColor = when {
        isLight -> Color(0xFFF7F4EB)
        isAmoled -> Color.Black
        else -> DarkBackground
    }
    val cardBackground = when {
        isLight -> Color(0xFFEFECE2)
        isAmoled -> Color(0xFF0A0A0A)
        else -> Color(0xFF0F0F12)
    }
    val cardBorder = when {
        isLight -> Color(0xFFDDD8CB)
        isAmoled -> Color(0xFF1A1A1A)
        else -> Color(0xFF1D1D22)
    }
    val iconBackground = when {
        isLight -> Color(0xFFE6E2D6)
        isAmoled -> Color(0xFF121212)
        else -> Color(0xFF19191E)
    }
    val primaryTextColor = when {
        isLight -> Color(0xFF1C1917)
        else -> TextPrimary
    }
    val secondaryTextColor = when {
        isLight -> Color(0xFF78716C)
        else -> TextSecondary
    }
    val dividerColor = when {
        isLight -> Color(0xFFE5E0D3)
        isAmoled -> Color(0xFF121212)
        else -> Color(0xFF18181D)
    }

    val statusBarPadding = if (uiState.isShowStatusBarEnabled) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    } else {
        0.dp
    }

    val context = LocalContext.current
    var showZenDurationDialog by remember { mutableStateOf(false) }
    var showDriveRestoreConfirmDialog by remember { mutableStateOf(false) }

    val driveAuthLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onDriveAuthResolutionResult(
            context = context,
            data = if (result.resultCode == Activity.RESULT_OK) result.data else null
        )
    }

    LaunchedEffect(uiState.driveBackupMessage) {
        val msg = uiState.driveBackupMessage
        if (!msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            viewModel.clearDriveBackupFeedback()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val success = viewModel.exportBackup(context, uri)
            Toast.makeText(
                context,
                if (success) "Backup exportado com sucesso!" else "Erro ao exportar backup",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val success = viewModel.importBackup(context, uri)
            Toast.makeText(
                context,
                if (success) "Configurações restauradas com sucesso!" else "Erro ao restaurar backup (arquivo inválido)",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(top = statusBarPadding)
            .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
            .verticalScroll(rememberScrollState())
    ) {
        // Top Bar Centrada: Botão Voltar + "EXTRAS"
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

            Text(
                text = "EXTRAS",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                ),
                color = secondaryTextColor,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Card Único de Extras
        Surface(
            shape = ExtrasCardShape,
            color = cardBackground,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                // 1. Pastas
                ExtrasRowItem(
                    icon = Icons.Outlined.Folder,
                    title = "Pastas",
                    subtitle = "Agrupe apps sob uma mesma palavra.",
                    primaryTextColor = primaryTextColor,
                    secondaryTextColor = secondaryTextColor,
                    iconBackground = iconBackground,
                    onClick = onNavigateToFolders
                )

                HorizontalDivider(color = dividerColor, thickness = 1.dp)

                // 2. Apps ocultos
                ExtrasRowItem(
                    icon = Icons.Outlined.Visibility,
                    title = "Apps ocultos",
                    subtitle = "Oculte apps e proteja com um PIN.",
                    primaryTextColor = primaryTextColor,
                    secondaryTextColor = secondaryTextColor,
                    iconBackground = iconBackground,
                    onClick = onOpenHiddenApps
                )

                if (uiState.isMasterAccess) {
                    HorizontalDivider(color = dividerColor, thickness = 1.dp)

                    // 3. Comandos (Exclusivo Master)
                    ExtrasRowItem(
                        icon = Icons.Outlined.Code,
                        title = "Comandos",
                        subtitle = "Prefixos rápidos de ação — como @con para contatos.",
                        primaryTextColor = primaryTextColor,
                        secondaryTextColor = secondaryTextColor,
                        iconBackground = iconBackground,
                        onClick = onNavigateToCommands
                    )
                }

                HorizontalDivider(color = dividerColor, thickness = 1.dp)

                // Modo Foco Zen
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (uiState.isZenModeActive) {
                                    viewModel.stopZenMode()
                                } else {
                                    showZenDurationDialog = true
                                }
                            }
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(iconBackground),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SelfImprovement,
                            contentDescription = null,
                            tint = if (uiState.isZenModeActive) uiState.activeAccentColor else primaryTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Modo Foco Zen",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = primaryTextColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (uiState.isZenModeActive) "Ativo • Bloqueando distrações" else "Bloqueia telas laterais e filtra apps essenciais.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            ),
                            color = secondaryTextColor
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Switch(
                        checked = uiState.isZenModeActive,
                        onCheckedChange = { active ->
                            if (active) {
                                showZenDurationDialog = true
                            } else {
                                viewModel.stopZenMode()
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = if (isLight) Color(0xFFF7F4EB) else Color.Black,
                            checkedTrackColor = uiState.activeAccentColor,
                            checkedBorderColor = Color.Transparent,
                            uncheckedThumbColor = if (isLight) Color(0xFFA8A29E) else Color(0xFF8E8E93),
                            uncheckedTrackColor = if (isLight) Color(0xFFDDD8CB) else Color(0xFF1E1E24),
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }

                HorizontalDivider(color = dividerColor, thickness = 1.dp)

                // 4. Mostrar barra de status (Toggle com Switch)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                viewModel.setShowStatusBarEnabled(!uiState.isShowStatusBarEnabled)
                            }
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(iconBackground),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhoneAndroid,
                            contentDescription = null,
                            tint = primaryTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mostrar barra de status",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = primaryTextColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Mostra a barra de status do Android no topo.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            ),
                            color = secondaryTextColor
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Switch(
                        checked = uiState.isShowStatusBarEnabled,
                        onCheckedChange = { viewModel.setShowStatusBarEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = if (isLight) Color(0xFFF7F4EB) else Color.Black,
                            checkedTrackColor = uiState.activeAccentColor,
                            checkedBorderColor = Color.Transparent,
                            uncheckedThumbColor = if (isLight) Color(0xFFA8A29E) else Color(0xFF8E8E93),
                            uncheckedTrackColor = if (isLight) Color(0xFFDDD8CB) else Color(0xFF1E1E24),
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }

                HorizontalDivider(color = dividerColor, thickness = 1.dp)

                // 5. Modo Repouso ao carregar (Toggle com Switch — Exclusivo Pro)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                viewModel.setPhotoStandByOnChargeEnabled(!uiState.isPhotoStandByOnChargeEnabled)
                            }
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(iconBackground),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BatteryChargingFull,
                            contentDescription = null,
                            tint = primaryTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Modo StandBy Pro ao carregar",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = primaryTextColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Abre telas via swipe (relógios, painel, música, agenda, foto) e notificações em tela cheia ao carregar.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            ),
                            color = secondaryTextColor
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Switch(
                        checked = uiState.isPhotoStandByOnChargeEnabled,
                        onCheckedChange = { viewModel.setPhotoStandByOnChargeEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = if (isLight) Color(0xFFF7F4EB) else Color.Black,
                            checkedTrackColor = uiState.activeAccentColor,
                            checkedBorderColor = Color.Transparent,
                            uncheckedThumbColor = if (isLight) Color(0xFFA8A29E) else Color(0xFF8E8E93),
                            uncheckedTrackColor = if (isLight) Color(0xFFDDD8CB) else Color(0xFF1E1E24),
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "BACKUP E RESTAURAÇÃO",
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            ),
            color = secondaryTextColor,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
        )

        // Card de Backup Automático no Google Drive (Exclusivo Pro)
        val formattedDriveBackupTime = remember(uiState.lastDriveBackupAt) {
            if (uiState.lastDriveBackupAt > 0L) {
                java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
                    .format(java.util.Date(uiState.lastDriveBackupAt))
            } else null
        }

        Surface(
            shape = ExtrasCardShape,
            color = cardBackground,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                // 1. Toggle: Backup automático no Google Drive
                val launchDriveConsent: (android.app.PendingIntent) -> Unit = { pendingIntent ->
                    try {
                        driveAuthLauncher.launch(
                            IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                        )
                    } catch (_: Exception) {
                        Toast.makeText(context, "Não foi possível abrir a autorização do Google Drive.", Toast.LENGTH_SHORT).show()
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                viewModel.toggleAutoDriveBackup(
                                    context = context,
                                    enabled = !uiState.isAutoDriveBackupEnabled,
                                    onNeedsResolution = launchDriveConsent
                                )
                            }
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(iconBackground),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudUpload,
                            contentDescription = null,
                            tint = primaryTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Backup automático no Google Drive",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = primaryTextColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val statusText = when {
                            uiState.isDriveBackupSyncing -> "Sincronizando com o Google Drive..."
                            !uiState.driveBackupError.isNullOrBlank() -> uiState.driveBackupError!!
                            uiState.isAutoDriveBackupEnabled && formattedDriveBackupTime != null -> {
                                val accountLabel = uiState.driveBackupAccountEmail ?: "Google Drive"
                                "Ativo ($accountLabel) • Último: $formattedDriveBackupTime"
                            }
                            uiState.isAutoDriveBackupEnabled -> "Ativo • Sincronização automática em segundo plano."
                            else -> "Salva automaticamente preferências, pastas e atalhos na nuvem."
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            ),
                            color = if (!uiState.driveBackupError.isNullOrBlank() && !uiState.isDriveBackupSyncing) {
                                Color(0xFFEF5350)
                            } else {
                                secondaryTextColor
                            }
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Switch(
                        checked = uiState.isAutoDriveBackupEnabled,
                        onCheckedChange = { checked ->
                            viewModel.toggleAutoDriveBackup(
                                context = context,
                                enabled = checked,
                                onNeedsResolution = launchDriveConsent
                            )
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = if (isLight) Color.White else Color.Black,
                            checkedTrackColor = if (isLight) Color(0xFF1C1917) else Color.White,
                            uncheckedThumbColor = secondaryTextColor,
                            uncheckedTrackColor = iconBackground
                        )
                    )
                }

                HorizontalDivider(color = dividerColor, thickness = 1.dp)

                // 2. Ação manual: Fazer backup agora no Google Drive
                ExtrasDriveActionRow(
                    icon = Icons.Outlined.CloudSync,
                    title = "Fazer backup no Drive agora",
                    subtitle = if (formattedDriveBackupTime != null) {
                        "Último backup na nuvem: $formattedDriveBackupTime"
                    } else {
                        "Enviar suas configurações atuais para a pasta do app no Drive."
                    },
                    isBusy = uiState.isDriveBackupSyncing,
                    primaryTextColor = primaryTextColor,
                    secondaryTextColor = secondaryTextColor,
                    iconBackground = iconBackground,
                    onClick = {
                        viewModel.backupToGoogleDriveNow(
                            context = context,
                            onNeedsResolution = launchDriveConsent
                        )
                    }
                )

                HorizontalDivider(color = dividerColor, thickness = 1.dp)

                // 3. Restaurar do Google Drive
                ExtrasDriveActionRow(
                    icon = Icons.Outlined.CloudDownload,
                    title = "Restaurar do Google Drive",
                    subtitle = "Baixar e aplicar o backup mais recente salvo na nuvem.",
                    isBusy = uiState.isDriveRestoring,
                    primaryTextColor = primaryTextColor,
                    secondaryTextColor = secondaryTextColor,
                    iconBackground = iconBackground,
                    onClick = {
                        viewModel.requirePro("Backup Automático no Google Drive") {
                            showDriveRestoreConfirmDialog = true
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Card de Backup & Restauração Local (Exclusivo Pro)
        Surface(
            shape = ExtrasCardShape,
            color = cardBackground,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                // 1. Exportar backup
                ExtrasRowItem(
                    icon = Icons.Outlined.FileDownload,
                    title = "Exportar backup",
                    subtitle = "Salva suas preferências, pastas e atalhos em um arquivo JSON.",
                    primaryTextColor = primaryTextColor,
                    secondaryTextColor = secondaryTextColor,
                    iconBackground = iconBackground,
                    onClick = {
                        viewModel.requirePro("Backup e Restauração") {
                            val timestamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.getDefault()).format(java.util.Date())
                            exportLauncher.launch("tessera_backup_$timestamp.json")
                        }
                    }
                )

                HorizontalDivider(color = dividerColor, thickness = 1.dp)

                // 2. Restaurar backup
                ExtrasRowItem(
                    icon = Icons.Outlined.FileUpload,
                    title = "Restaurar backup",
                    subtitle = "Restaura todas as configurações a partir de um backup JSON salvo.",
                    primaryTextColor = primaryTextColor,
                    secondaryTextColor = secondaryTextColor,
                    iconBackground = iconBackground,
                    onClick = {
                        viewModel.requirePro("Backup e Restauração") {
                            importLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }

    if (showDriveRestoreConfirmDialog) {
        Dialog(onDismissRequest = { showDriveRestoreConfirmDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardBackground,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Text(
                        text = "Restaurar do Google Drive?",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        ),
                        color = primaryTextColor
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "As configurações, pastas, atalhos e widgets salvos no Google Drive substituirão as configurações locais atuais.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp
                        ),
                        color = secondaryTextColor
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showDriveRestoreConfirmDialog = false }) {
                            Text("Cancelar", color = secondaryTextColor)
                        }
                        TextButton(
                            onClick = {
                                showDriveRestoreConfirmDialog = false
                                viewModel.restoreFromGoogleDrive(
                                    context = context,
                                    onNeedsResolution = { pendingIntent ->
                                        try {
                                            driveAuthLauncher.launch(
                                                IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                                            )
                                        } catch (_: Exception) {
                                            Toast.makeText(
                                                context,
                                                "Não foi possível abrir a autorização do Google Drive.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                            }
                        ) {
                            Text("Restaurar", color = primaryTextColor, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showZenDurationDialog) {
        Dialog(onDismissRequest = { showZenDurationDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardBackground,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Text(
                        text = "Iniciar Sessão de Foco Zen",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        ),
                        color = primaryTextColor
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Escolha a duração desejada para o Modo Zen:",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        color = secondaryTextColor
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    val durations = listOf(15, 25, 30, 45, 60)
                    durations.forEach { mins ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    viewModel.startZenMode(mins)
                                    showZenDurationDialog = false
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp)
                        ) {
                            Text(
                                text = "$mins minutos",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp
                                ),
                                color = primaryTextColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showZenDurationDialog = false }) {
                            Text("Cancelar", color = secondaryTextColor)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExtrasRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    iconBackground: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = primaryTextColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = primaryTextColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                ),
                color = secondaryTextColor
            )
        }

        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = secondaryTextColor.copy(alpha = 0.6f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ExtrasDriveActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isBusy: Boolean,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    iconBackground: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                enabled = !isBusy,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = primaryTextColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = primaryTextColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                ),
                color = secondaryTextColor
            )
        }

        if (isBusy) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = primaryTextColor,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = secondaryTextColor.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
