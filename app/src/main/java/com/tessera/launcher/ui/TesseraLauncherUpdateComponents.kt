package com.tessera.launcher.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tessera.launcher.BuildConfig
import com.tessera.launcher.data.helper.AppUpdateInfo
import com.tessera.launcher.ui.state.AppUpdateProgressState
import com.tessera.launcher.ui.state.AppUpdateStage
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun TesseraLauncherUpdatePill(
    updateInfo: AppUpdateInfo?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    updateState: AppUpdateProgressState = AppUpdateProgressState()
) {
    if (updateInfo == null || !updateInfo.hasUpdate) return

    val infiniteTransition = rememberInfiniteTransition(label = "launcherPulseTransition")
    val alphaAnim by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "launcherPulseAlpha"
    )

    val pillText = when (updateState.stage) {
        AppUpdateStage.DOWNLOADING -> {
            val pct = updateState.progressFraction?.let { "${(it * 100f).roundToInt()}%" } ?: "..."
            "Baixando $pct"
        }
        AppUpdateStage.VERIFYING -> "Verificando..."
        AppUpdateStage.READY_TO_INSTALL,
        AppUpdateStage.PERMISSION_REQUIRED -> "Instalar v${updateInfo.remoteVersion}"
        AppUpdateStage.ERROR -> "Erro no update"
        AppUpdateStage.IDLE -> "Update v${updateInfo.remoteVersion}"
    }

    val dotColor = when (updateState.stage) {
        AppUpdateStage.ERROR -> Color(0xFFFF6B6B)
        AppUpdateStage.PERMISSION_REQUIRED -> Color(0xFFFBBF24)
        else -> Color(0xFF34C759)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xFF1C1C1E))
            .border(1.dp, dotColor.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .alpha(alphaAnim)
                .background(dotColor, CircleShape)
        )
        Text(
            text = pillText,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TesseraLauncherUpdateDialog(
    updateInfo: AppUpdateInfo,
    updateState: AppUpdateProgressState = AppUpdateProgressState(),
    isLightMode: Boolean = false,
    isAmoledMode: Boolean = false,
    onDismiss: () -> Unit,
    onStartUpdate: () -> Unit,
    onCancelDownload: () -> Unit = {},
    onInstallOrRequestPermission: () -> Unit = {},
    onResumeFromSettings: () -> Unit = {}
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, updateState.stage) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME &&
                updateState.stage == AppUpdateStage.PERMISSION_REQUIRED
            ) {
                onResumeFromSettings()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currentVersion = remember { runCatching { BuildConfig.VERSION_NAME }.getOrDefault("4.3.7") }
    val isBusy = updateState.stage == AppUpdateStage.DOWNLOADING ||
        updateState.stage == AppUpdateStage.VERIFYING

    val sheetBg = when {
        isLightMode -> Color(0xFFF7F4EB)
        isAmoledMode -> Color(0xFF0A0B0E)
        else -> Color(0xFF12141A)
    }
    val surfaceBg = when {
        isLightMode -> Color(0xFFEFECE2)
        isAmoledMode -> Color(0xFF12141A)
        else -> Color(0xFF1A1D26)
    }
    val borderColor = if (isLightMode) Color(0xFFDDD8CB) else Color(0x22FFFFFF)
    val textPrimary = if (isLightMode) Color(0xFF1C1917) else Color(0xFFF7F4EB)
    val textSecondary = if (isLightMode) Color(0xFF6B655E) else Color(0xFFA1A1AA)
    val textMuted = if (isLightMode) Color(0xFF8A837A) else Color(0xFF71717A)

    val statusColor = when (updateState.stage) {
        AppUpdateStage.ERROR -> Color(0xFFEF4444)
        AppUpdateStage.PERMISSION_REQUIRED -> Color(0xFFF59E0B)
        else -> Color(0xFF22C55E)
    }
    val statusIcon = when (updateState.stage) {
        AppUpdateStage.ERROR -> Icons.Outlined.ErrorOutline
        AppUpdateStage.PERMISSION_REQUIRED -> Icons.Outlined.Security
        AppUpdateStage.READY_TO_INSTALL -> Icons.Outlined.CheckCircle
        else -> Icons.Outlined.SystemUpdate
    }
    val eyebrowLabel = when (updateState.stage) {
        AppUpdateStage.DOWNLOADING -> "BAIXANDO ATUALIZAÇÃO"
        AppUpdateStage.VERIFYING -> "VERIFICANDO PACOTE"
        AppUpdateStage.PERMISSION_REQUIRED -> "AÇÃO NECESSÁRIA"
        AppUpdateStage.READY_TO_INSTALL -> "PRONTO PARA INSTALAR"
        AppUpdateStage.ERROR -> "ATENÇÃO NA ATUALIZAÇÃO"
        AppUpdateStage.IDLE -> "NOVA VERSÃO DISPONÍVEL"
    }

    val parsedNotes = remember(updateInfo.releaseNotes) {
        parseReleaseNotesBlocks(updateInfo.releaseNotes)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(if (isLightMode) Color(0xFFCCC6B6) else Color(0x33FFFFFF))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Cabeçalho Editorial
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(statusColor.copy(alpha = if (isLightMode) 0.14f else 0.16f))
                            .border(1.dp, statusColor.copy(alpha = 0.30f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = eyebrowLabel,
                            color = statusColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = "Tessera Launcher",
                            color = textPrimary,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.4).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(surfaceBg)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Fechar",
                        tint = textSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // Linha de Metadados e Transição de Versão
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = surfaceBg,
                    border = BorderStroke(0.5.dp, borderColor)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "v$currentVersion",
                            color = textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = textMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "v${updateInfo.remoteVersion}",
                            color = textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (updateInfo.sha256ChecksumUrl != null || updateInfo.hasDirectApk) {
                    Surface(
                        shape = CircleShape,
                        color = statusColor.copy(alpha = if (isLightMode) 0.12f else 0.14f),
                        border = BorderStroke(0.5.dp, statusColor.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (updateInfo.sha256ChecksumUrl != null) "SHA-256" else "APK Oficial",
                                color = if (isLightMode) Color(0xFF15803D) else Color(0xFF86EFAC),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Bloco Tipográfico de Notas da Versão
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = surfaceBg,
                border = BorderStroke(0.5.dp, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "NOVIDADES DA VERSÃO",
                            color = textMuted,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        )
                        Text(
                            text = "Release v${updateInfo.remoteVersion}",
                            color = textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    HorizontalDivider(color = borderColor, thickness = 0.5.dp)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 84.dp, max = 230.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        parsedNotes.forEachIndexed { index, block ->
                            when (block) {
                                is ReleaseNoteBlock.Heading -> {
                                    Text(
                                        text = block.text,
                                        color = textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.1).sp,
                                        modifier = Modifier.padding(top = if (index == 0) 0.dp else 4.dp)
                                    )
                                }
                                is ReleaseNoteBlock.Bullet -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 7.dp)
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(statusColor)
                                        )
                                        Text(
                                            text = formatInlineMarkdown(block.text, textPrimary),
                                            color = textSecondary,
                                            fontSize = 13.5.sp,
                                            lineHeight = 20.sp,
                                            letterSpacing = (-0.1).sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                is ReleaseNoteBlock.Paragraph -> {
                                    Text(
                                        text = formatInlineMarkdown(block.text, textPrimary),
                                        color = textSecondary,
                                        fontSize = 13.5.sp,
                                        lineHeight = 20.sp,
                                        letterSpacing = (-0.1).sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Estado Dinâmico de Download / Verificação / Permissão / Erro
            AnimatedContent(
                targetState = updateState.stage,
                label = "update_stage_banner"
            ) { stage ->
                when (stage) {
                    AppUpdateStage.DOWNLOADING -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = surfaceBg,
                            border = BorderStroke(0.5.dp, borderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Baixando pacote...",
                                        color = textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    val sizeLabel = if (updateState.totalBytes > 0L) {
                                        val pct = ((updateState.progressFraction ?: 0f) * 100f).roundToInt()
                                        "${formatUpdateBytes(updateState.bytesDownloaded)} / ${formatUpdateBytes(updateState.totalBytes)} · $pct%"
                                    } else {
                                        formatUpdateBytes(updateState.bytesDownloaded)
                                    }
                                    Text(
                                        text = sizeLabel,
                                        color = textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                val fraction = updateState.progressFraction
                                if (fraction != null) {
                                    LinearProgressIndicator(
                                        progress = { fraction },
                                        color = statusColor,
                                        trackColor = if (isLightMode) Color(0xFFDDD8CB) else Color(0xFF27272A),
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        color = statusColor,
                                        trackColor = if (isLightMode) Color(0xFFDDD8CB) else Color(0xFF27272A),
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(CircleShape)
                                    )
                                }
                            }
                        }
                    }

                    AppUpdateStage.VERIFYING -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = surfaceBg,
                            border = BorderStroke(0.5.dp, borderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Verificando integridade criptográfica (SHA-256)...",
                                    color = textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                LinearProgressIndicator(
                                    color = statusColor,
                                    trackColor = if (isLightMode) Color(0xFFDDD8CB) else Color(0xFF27272A),
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }
                    }

                    AppUpdateStage.PERMISSION_REQUIRED -> {
                        UpdateStatusCallout(
                            icon = Icons.Outlined.Security,
                            title = "Permissão de instalação necessária",
                            message = "Autorize a instalação de atualizações pelo Tessera nas configurações para continuar.",
                            accent = Color(0xFFF59E0B),
                            isLightMode = isLightMode
                        )
                    }

                    AppUpdateStage.READY_TO_INSTALL -> {
                        UpdateStatusCallout(
                            icon = Icons.Outlined.CheckCircle,
                            title = "Pacote pronto e verificado",
                            message = "Toque em Instalar agora caso a janela do sistema não tenha aberto automaticamente.",
                            accent = Color(0xFF22C55E),
                            isLightMode = isLightMode
                        )
                    }

                    AppUpdateStage.ERROR -> {
                        UpdateStatusCallout(
                            icon = Icons.Outlined.ErrorOutline,
                            title = "Não foi possível concluir",
                            message = updateState.errorMessage ?: "Falha ao baixar a atualização.",
                            accent = Color(0xFFEF4444),
                            isLightMode = isLightMode
                        )
                    }

                    AppUpdateStage.IDLE -> Spacer(modifier = Modifier.height(0.dp))
                }
            }

            // Ações do Rodapé
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isBusy) {
                    Button(
                        onClick = onCancelDownload,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFEF4444).copy(alpha = if (isLightMode) 0.12f else 0.16f),
                            contentColor = if (isLightMode) Color(0xFFB91C1C) else Color(0xFFFCA5A5)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier
                            .weight(0.45f)
                            .height(50.dp)
                    ) {
                        Text(
                            text = "Cancelar",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = surfaceBg,
                            contentColor = textPrimary
                        ),
                        border = BorderStroke(0.5.dp, borderColor),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier
                            .weight(0.55f)
                            .height(50.dp)
                    ) {
                        Text(
                            text = "Segundo plano",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                } else {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = surfaceBg,
                            contentColor = textSecondary
                        ),
                        border = BorderStroke(0.5.dp, borderColor),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier
                            .weight(0.36f)
                            .height(50.dp)
                    ) {
                        Text(
                            text = "Depois",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }

                    val primaryLabel = when (updateState.stage) {
                        AppUpdateStage.PERMISSION_REQUIRED -> "Autorizar"
                        AppUpdateStage.READY_TO_INSTALL -> "Instalar agora"
                        AppUpdateStage.ERROR -> "Tentar novamente"
                        else -> "Atualizar agora"
                    }
                    val primaryBg = if (updateState.stage == AppUpdateStage.PERMISSION_REQUIRED) {
                        Color(0xFFF59E0B)
                    } else {
                        Color(0xFF22C55E)
                    }
                    val primaryFg = Color(0xFF07120B)

                    Button(
                        onClick = {
                            when (updateState.stage) {
                                AppUpdateStage.PERMISSION_REQUIRED,
                                AppUpdateStage.READY_TO_INSTALL -> onInstallOrRequestPermission()
                                else -> onStartUpdate()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryBg,
                            contentColor = primaryFg
                        ),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        modifier = Modifier
                            .weight(0.64f)
                            .height(50.dp)
                    ) {
                        Text(
                            text = primaryLabel,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.1).sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateStatusCallout(
    icon: ImageVector,
    title: String,
    message: String,
    accent: Color,
    isLightMode: Boolean
) {
    val titleColor = if (isLightMode) Color(0xFF1C1917) else Color(0xFFF7F4EB)
    val bodyColor = if (isLightMode) Color(0xFF57534E) else Color(0xFFD4D4D8)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = if (isLightMode) 0.11f else 0.13f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(19.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = titleColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = message,
                color = bodyColor,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

private sealed interface ReleaseNoteBlock {
    data class Heading(val text: String) : ReleaseNoteBlock
    data class Bullet(val text: String) : ReleaseNoteBlock
    data class Paragraph(val text: String) : ReleaseNoteBlock
}

private fun parseReleaseNotesBlocks(rawNotes: String): List<ReleaseNoteBlock> {
    val cleaned = rawNotes.trim()
    if (cleaned.isBlank()) {
        return listOf(ReleaseNoteBlock.Paragraph("Melhorias de fluidez, desempenho e estabilidade geral."))
    }

    val blocks = mutableListOf<ReleaseNoteBlock>()
    val lines = cleaned.lines()
    for (rawLine in lines) {
        val line = rawLine.trim()
        if (line.isBlank() || line == "---" || line == "***") continue

        when {
            line.startsWith("#") -> {
                val headingText = line.trimStart('#').trim()
                    .removeSurrounding("**")
                    .removeSurrounding("__")
                if (headingText.isNotBlank()) {
                    blocks.add(ReleaseNoteBlock.Heading(headingText))
                }
            }
            line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ") -> {
                val itemText = line.drop(2).trim()
                if (itemText.isNotBlank()) {
                    blocks.add(ReleaseNoteBlock.Bullet(itemText))
                }
            }
            line.endsWith(":") && line.length <= 48 && !line.contains("http") -> {
                val headingText = line.removeSuffix(":").removeSurrounding("**").trim()
                if (headingText.isNotBlank()) {
                    blocks.add(ReleaseNoteBlock.Heading(headingText))
                }
            }
            else -> {
                blocks.add(ReleaseNoteBlock.Paragraph(line))
            }
        }
    }

    return if (blocks.isEmpty()) {
        listOf(ReleaseNoteBlock.Paragraph("Melhorias de fluidez, desempenho e estabilidade geral."))
    } else {
        blocks
    }
}

private fun formatInlineMarkdown(text: String, highlightColor: Color): AnnotatedString {
    val normalized = text.replace("`", "")
    val boldRegex = Regex("\\*\\*(.+?)\\*\\*")
    return buildAnnotatedString {
        var lastIndex = 0
        for (match in boldRegex.findAll(normalized)) {
            if (match.range.first > lastIndex) {
                append(normalized.substring(lastIndex, match.range.first))
            }
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = highlightColor)) {
                append(match.groupValues[1])
            }
            lastIndex = match.range.last + 1
        }
        if (lastIndex < normalized.length) {
            append(normalized.substring(lastIndex))
        }
    }
}

private fun formatUpdateBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.getDefault(), "%.1f MB", mb)
}

