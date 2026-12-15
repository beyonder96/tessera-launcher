package com.tessera.launcher.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VolumeMute
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tessera.launcher.data.helper.ContactInfo
import com.tessera.launcher.ui.state.VoiceAssistantPhase
import com.tessera.launcher.ui.state.VoiceAssistantState
import com.tessera.launcher.ui.theme.AmoledCardBackground
import com.tessera.launcher.ui.theme.AmoledCardBorder
import com.tessera.launcher.ui.theme.DarkSurface
import com.tessera.launcher.ui.theme.DarkSurfaceBorder
import com.tessera.launcher.ui.theme.GeminiCyan
import com.tessera.launcher.ui.theme.GeminiPurple
import com.tessera.launcher.ui.theme.LightCardBackground
import com.tessera.launcher.ui.theme.LightCardBorder
import com.tessera.launcher.ui.theme.LightTextPrimary
import com.tessera.launcher.ui.theme.LightTextSecondary
import com.tessera.launcher.ui.theme.PillShape
import com.tessera.launcher.ui.theme.TextPrimary
import com.tessera.launcher.ui.theme.TextSecondary
import com.tessera.launcher.ui.theme.geminiLinearBrush
import com.tessera.launcher.ui.theme.tokens.Tessera
import kotlin.math.max

@Composable
fun TesseraVoiceAssistantSheet(
    state: VoiceAssistantState,
    isTtsEnabled: Boolean,
    isWakeWordEnabled: Boolean,
    hasAudioPermission: Boolean,
    isLightMode: Boolean,
    isAmoledMode: Boolean,
    accentColor: Color,
    onDismiss: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onRetryListen: () -> Unit,
    onSubmitTextCommand: (String) -> Unit,
    onCancelCountdown: () -> Unit,
    onConfirmCountdownNow: () -> Unit,
    onSelectContact: (ContactInfo) -> Unit,
    onToggleTts: () -> Unit,
    onSpeakReplyNow: () -> Unit,
    onStopSpeaking: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var isKeyboardInputVisible by remember(state.isOpen) { mutableStateOf(false) }
    var typedCommand by remember(state.isOpen) { mutableStateOf("") }

    val scrimAlpha = if (isLightMode) 0.24f else 0.42f
    val sheetBg = when {
        isLightMode -> Color(0xFFF6F2E7)
        isAmoledMode -> AmoledCardBackground
        else -> DarkSurface
    }
    val innerCardBg = when {
        isLightMode -> LightCardBackground
        isAmoledMode -> Color(0xFF0E0E13)
        else -> Color(0xFF232329)
    }
    val sheetBorder = when {
        isLightMode -> LightCardBorder
        isAmoledMode -> AmoledCardBorder
        else -> DarkSurfaceBorder
    }
    val textPrimary = if (isLightMode) LightTextPrimary else TextPrimary
    val textSecondary = if (isLightMode) LightTextSecondary else TextSecondary
    val resolvedAccent = if (isLightMode) Color(0xFF4338CA) else GeminiCyan

    AnimatedVisibility(
        visible = state.isOpen,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150)),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            // Edge Aura orgânica na base da tela
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(92.dp)
                    .blur(26.dp)
                    .background(
                        Brush.horizontalGradient(
                            if (isLightMode) {
                                listOf(
                                    Color.Transparent,
                                    Color(0x554338CA),
                                    Color(0x55B45309),
                                    Color.Transparent
                                )
                            } else {
                                listOf(
                                    Color.Transparent,
                                    GeminiCyan.copy(alpha = 0.42f),
                                    GeminiPurple.copy(alpha = 0.42f),
                                    Color.Transparent
                                )
                            }
                        )
                    )
            )

            AnimatedVisibility(
                visible = state.isOpen,
                enter = slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                ) + fadeIn(tween(180)),
                exit = slideOutVertically(
                    targetOffsetY = { it / 2 },
                    animationSpec = tween(durationMillis = 180)
                ) + fadeOut(tween(140)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = sheetBg,
                    border = BorderStroke(1.dp, sheetBorder),
                    shadowElevation = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {} // Consome cliques dentro do card
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Filete luminoso sutil no topo do painel
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .clip(PillShape)
                                .background(
                                    if (isLightMode) {
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF4338CA), Color(0xFFB45309))
                                        )
                                    } else {
                                        geminiLinearBrush(0.9f)
                                    }
                                )
                        )

                        // Cabeçalho: Identidade Master + Controles TTS / Teclado / Fechar
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(resolvedAccent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = resolvedAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "TESSERA VOZ • MASTER",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.1.sp
                                    ),
                                    color = resolvedAccent
                                )
                                Text(
                                    text = if (isWakeWordEnabled) "Ativação por \"Tessera\" ativa na Home" else "Assistente rápida do aparelho",
                                    fontSize = 11.sp,
                                    color = textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Botão Alternar Voz de Resposta (TTS: Falada / Silenciosa)
                            SheetMiniIconButton(
                                icon = if (isTtsEnabled) {
                                    Icons.AutoMirrored.Outlined.VolumeUp
                                } else {
                                    Icons.AutoMirrored.Outlined.VolumeOff
                                },
                                contentDescription = if (isTtsEnabled) "Silenciar resposta por voz" else "Ativar resposta por voz",
                                tint = if (isTtsEnabled) resolvedAccent else textSecondary,
                                bg = innerCardBg,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleTts()
                                }
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            // Botão Alternar Teclado
                            SheetMiniIconButton(
                                icon = Icons.Outlined.Keyboard,
                                contentDescription = "Digitar comando",
                                tint = if (isKeyboardInputVisible) resolvedAccent else textSecondary,
                                bg = innerCardBg,
                                onClick = { isKeyboardInputVisible = !isKeyboardInputVisible }
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            // Botão Fechar
                            SheetMiniIconButton(
                                icon = Icons.Outlined.Close,
                                contentDescription = "Fechar assistente",
                                tint = textSecondary,
                                bg = innerCardBg,
                                onClick = onDismiss
                            )
                        }

                        // Conteúdo Dinâmico por Fase
                        AnimatedContent(
                            targetState = state.phase,
                            transitionSpec = {
                                fadeIn(tween(160)) togetherWith fadeOut(tween(120))
                            },
                            label = "voice_phase"
                        ) { phase ->
                            when (phase) {
                                VoiceAssistantPhase.NEEDS_PERMISSION -> {
                                    VoicePermissionStage(
                                        innerCardBg = innerCardBg,
                                        border = sheetBorder,
                                        accent = resolvedAccent,
                                        textPrimary = textPrimary,
                                        textSecondary = textSecondary,
                                        isLightMode = isLightMode,
                                        onRequestMicPermission = onRequestMicPermission,
                                        onUseKeyboard = { isKeyboardInputVisible = true }
                                    )
                                }

                                VoiceAssistantPhase.LISTENING,
                                VoiceAssistantPhase.IDLE -> {
                                    VoiceListeningStage(
                                        transcript = state.transcript,
                                        rmsLevel = state.rmsLevel,
                                        statusSubtitle = state.statusSubtitle,
                                        accent = resolvedAccent,
                                        innerCardBg = innerCardBg,
                                        border = sheetBorder,
                                        textPrimary = textPrimary,
                                        textSecondary = textSecondary,
                                        isLightMode = isLightMode,
                                        onChipClick = { cmd ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSubmitTextCommand(cmd)
                                        },
                                        onMicTap = onRetryListen
                                    )
                                }

                                VoiceAssistantPhase.THINKING -> {
                                    VoiceThinkingStage(
                                        transcript = state.transcript,
                                        subtitle = state.statusSubtitle.ifBlank { "Processando..." },
                                        accent = resolvedAccent,
                                        textPrimary = textPrimary,
                                        textSecondary = textSecondary
                                    )
                                }

                                VoiceAssistantPhase.COUNTDOWN -> {
                                    VoiceCountdownStage(
                                        state = state,
                                        innerCardBg = innerCardBg,
                                        border = sheetBorder,
                                        accent = resolvedAccent,
                                        textPrimary = textPrimary,
                                        textSecondary = textSecondary,
                                        isLightMode = isLightMode,
                                        onCancel = onCancelCountdown,
                                        onConfirmNow = onConfirmCountdownNow
                                    )
                                }

                                VoiceAssistantPhase.CONTACT_PICKER -> {
                                    VoiceContactPickerStage(
                                        state = state,
                                        innerCardBg = innerCardBg,
                                        border = sheetBorder,
                                        accent = resolvedAccent,
                                        textPrimary = textPrimary,
                                        textSecondary = textSecondary,
                                        onSelect = onSelectContact,
                                        onCancel = onCancelCountdown
                                    )
                                }

                                VoiceAssistantPhase.ACTION_DONE -> {
                                    VoiceDoneStage(
                                        title = state.actionLabel ?: state.statusTitle,
                                        subtitle = state.statusSubtitle,
                                        icon = iconForKey(state.actionIconKey),
                                        accent = resolvedAccent,
                                        innerCardBg = innerCardBg,
                                        border = sheetBorder,
                                        textPrimary = textPrimary,
                                        textSecondary = textSecondary,
                                        isSpeaking = state.isSpeaking,
                                        onSpeak = onSpeakReplyNow,
                                        onStopSpeaking = onStopSpeaking,
                                        onMicAgain = onRetryListen
                                    )
                                }

                                VoiceAssistantPhase.AI_REPLY -> {
                                    VoiceAiReplyStage(
                                        transcript = state.transcript,
                                        replyText = state.aiReplyText.orEmpty(),
                                        providerLabel = state.aiProviderLabel ?: "IA Tessera",
                                        isSpeaking = state.isSpeaking,
                                        innerCardBg = innerCardBg,
                                        border = sheetBorder,
                                        accent = resolvedAccent,
                                        textPrimary = textPrimary,
                                        textSecondary = textSecondary,
                                        onCopy = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Tessera Voz", state.aiReplyText.orEmpty()))
                                            Toast.makeText(context, "Resposta copiada", Toast.LENGTH_SHORT).show()
                                        },
                                        onSpeak = onSpeakReplyNow,
                                        onStopSpeaking = onStopSpeaking,
                                        onMicAgain = onRetryListen
                                    )
                                }

                                VoiceAssistantPhase.ERROR -> {
                                    VoiceErrorStage(
                                        message = state.errorMessage ?: "Não foi possível concluir o comando.",
                                        hasAudioPermission = hasAudioPermission,
                                        innerCardBg = innerCardBg,
                                        border = sheetBorder,
                                        accent = resolvedAccent,
                                        textPrimary = textPrimary,
                                        textSecondary = textSecondary,
                                        onRetry = onRetryListen,
                                        onUseKeyboard = { isKeyboardInputVisible = true }
                                    )
                                }
                            }
                        }

                        // Campo de texto alternativo no próprio painel (útil em locais silenciosos/offline)
                        AnimatedVisibility(visible = isKeyboardInputVisible) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(innerCardBg)
                                    .border(1.dp, sheetBorder, RoundedCornerShape(18.dp))
                                    .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                            ) {
                                BasicTextField(
                                    value = typedCommand,
                                    onValueChange = { typedCommand = it },
                                    singleLine = true,
                                    cursorBrush = SolidColor(resolvedAccent),
                                    textStyle = TextStyle(
                                        color = textPrimary,
                                        fontSize = 14.sp
                                    ),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(
                                        onSend = {
                                            val cmd = typedCommand.trim()
                                            if (cmd.isNotEmpty()) {
                                                typedCommand = ""
                                                onSubmitTextCommand(cmd)
                                            }
                                        }
                                    ),
                                    decorationBox = { inner ->
                                        Box(contentAlignment = Alignment.CenterStart) {
                                            if (typedCommand.isEmpty()) {
                                                Text(
                                                    text = "Digite um comando (ex.: abre o Spotify)...",
                                                    fontSize = 13.sp,
                                                    color = textSecondary
                                                )
                                            }
                                            inner()
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )

                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(resolvedAccent.copy(alpha = 0.16f))
                                        .clickable {
                                            val cmd = typedCommand.trim()
                                            if (cmd.isNotEmpty()) {
                                                typedCommand = ""
                                                onSubmitTextCommand(cmd)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Send,
                                        contentDescription = "Enviar comando",
                                        tint = resolvedAccent,
                                        modifier = Modifier.size(18.dp)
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
private fun SheetMiniIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    bg: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun VoicePermissionStage(
    innerCardBg: Color,
    border: Color,
    accent: Color,
    textPrimary: Color,
    textSecondary: Color,
    isLightMode: Boolean,
    onRequestMicPermission: () -> Unit,
    onUseKeyboard: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = innerCardBg,
            border = BorderStroke(1.dp, border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Mic,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Permitir microfone para a Tessera",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Usado só quando você chama a assistente. Não usa Acessibilidade e não interfere em apps de banco.",
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = textSecondary
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(innerCardBg)
                    .border(1.dp, border, RoundedCornerShape(14.dp))
                    .clickable(onClick = onUseKeyboard),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Digitar comando",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = textPrimary
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isLightMode) LightTextPrimary else Color.White)
                    .clickable(onClick = onRequestMicPermission),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Permitir Microfone",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isLightMode) Color.White else Color.Black
                )
            }
        }
    }
}

@Composable
private fun VoiceListeningStage(
    transcript: String,
    rmsLevel: Float,
    statusSubtitle: String,
    accent: Color,
    innerCardBg: Color,
    border: Color,
    textPrimary: Color,
    textSecondary: Color,
    isLightMode: Boolean,
    onChipClick: (String) -> Unit,
    onMicTap: () -> Unit
) {
    val smoothedRms by animateFloatAsState(
        targetValue = rmsLevel.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 85, easing = LinearEasing),
        label = "rms_smooth"
    )
    val infinite = rememberInfiniteTransition(label = "voice_idle_wave")
    val idlePulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idle_wave"
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Orbe / Espectro minimalista de 5 barras em Canvas (zero alocações por frame)
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.35f), CircleShape)
                    .clickable(onClick = onMicTap),
                contentAlignment = Alignment.Center
            ) {
                val secondaryWaveColor = if (isLightMode) Color(0xFFB45309) else GeminiPurple
                Canvas(modifier = Modifier.size(28.dp)) {
                    val barCount = 5
                    val barWidth = size.width / (barCount * 2f - 1f)
                    val maxBarHeight = size.height * 0.86f
                    val minBarHeight = size.height * 0.24f
                    val energy = max(smoothedRms, 0.16f + idlePulse * 0.18f)

                    for (i in 0 until barCount) {
                        val centerWeight = when (i) {
                            2 -> 1.0f
                            1, 3 -> 0.72f
                            else -> 0.45f
                        }
                        val waveOffset = if (i % 2 == 0) idlePulse * 0.16f else (1f - idlePulse) * 0.16f
                        val h = (minBarHeight + (maxBarHeight - minBarHeight) * (energy * centerWeight + waveOffset))
                            .coerceIn(minBarHeight, maxBarHeight)
                        val x = i * (barWidth * 2f)
                        val y = (size.height - h) / 2f
                        drawRoundRect(
                            color = if (i == 2) accent else accent.copy(alpha = 0.75f).let {
                                if (i == 4) secondaryWaveColor.copy(alpha = 0.8f) else it
                            },
                            topLeft = Offset(x, y),
                            size = Size(barWidth, h),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (transcript.isNotBlank()) transcript else "Ouvindo você...",
                    fontSize = if (transcript.isNotBlank()) 20.sp else 18.sp,
                    lineHeight = 25.sp,
                    fontWeight = if (transcript.isNotBlank()) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (transcript.isNotBlank()) textPrimary else textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (transcript.isBlank() && statusSubtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = statusSubtitle,
                        fontSize = 12.sp,
                        color = textSecondary
                    )
                }
            }
        }

        if (transcript.isBlank()) {
            val suggestions = remember {
                listOf("Abrir Spotify", "Ligar lanterna", "Timer 10 min", "Clima hoje")
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                suggestions.forEach { cmd ->
                    Surface(
                        shape = PillShape,
                        color = innerCardBg,
                        border = BorderStroke(1.dp, border),
                        modifier = Modifier.clickable { onChipClick(cmd) }
                    ) {
                        Text(
                            text = cmd,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceThinkingStage(
    transcript: String,
    subtitle: String,
    accent: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        CircularProgressIndicator(
            color = accent,
            strokeWidth = 2.5.dp,
            modifier = Modifier.size(30.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            if (transcript.isNotBlank()) {
                Text(
                    text = "\"$transcript\"",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = subtitle,
                fontSize = 12.5.sp,
                color = textSecondary
            )
        }
    }
}

@Composable
private fun VoiceCountdownStage(
    state: VoiceAssistantState,
    innerCardBg: Color,
    border: Color,
    accent: Color,
    textPrimary: Color,
    textSecondary: Color,
    isLightMode: Boolean,
    onCancel: () -> Unit,
    onConfirmNow: () -> Unit
) {
    val progress = remember(state.pendingActionToken) { Animatable(1f) }
    LaunchedEffect(state.pendingActionToken) {
        progress.snapTo(1f)
        progress.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = state.countdownTotalMs.coerceAtLeast(300),
                easing = LinearEasing
            )
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = innerCardBg,
            border = BorderStroke(1.dp, border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = iconForKey(state.actionIconKey),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.actionLabel ?: state.statusTitle,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textPrimary
                        )
                        if (state.statusSubtitle.isNotBlank()) {
                            Text(
                                text = state.statusSubtitle,
                                fontSize = 12.sp,
                                color = textSecondary
                            )
                        }
                    }
                }

                // Barra de contagem regressiva suave (2s)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(PillShape)
                        .background(border)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                            .height(4.dp)
                            .clip(PillShape)
                            .background(accent)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x22EF4444))
                    .border(1.dp, Color(0x44EF4444), RoundedCornerShape(14.dp))
                    .clickable(onClick = onCancel),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Cancelar",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isLightMode) Color(0xFFB91C1C) else Color(0xFFFCA5A5)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isLightMode) LightTextPrimary else Color.White)
                    .clickable(onClick = onConfirmNow),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Executar agora",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isLightMode) Color.White else Color.Black
                )
            }
        }
    }
}

@Composable
private fun VoiceContactPickerStage(
    state: VoiceAssistantState,
    innerCardBg: Color,
    border: Color,
    accent: Color,
    textPrimary: Color,
    textSecondary: Color,
    onSelect: (ContactInfo) -> Unit,
    onCancel: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = state.statusTitle.ifBlank { "Escolha o contato" },
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = textPrimary
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.contactCandidates.take(4).forEach { contact ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = innerCardBg,
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(contact) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (state.pendingContactMode == "WHATSAPP") Icons.Outlined.Chat else Icons.Outlined.Call,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = contact.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textPrimary
                            )
                            Text(
                                text = contact.phoneNumber,
                                fontSize = 12.sp,
                                color = textSecondary
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(innerCardBg)
                .clickable(onClick = onCancel),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "Cancelar", fontSize = 13.sp, color = textSecondary)
        }
    }
}

@Composable
private fun VoiceDoneStage(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    innerCardBg: Color,
    border: Color,
    textPrimary: Color,
    textSecondary: Color,
    isSpeaking: Boolean,
    onSpeak: () -> Unit,
    onStopSpeaking: () -> Unit,
    onMicAgain: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = innerCardBg,
            border = BorderStroke(1.dp, border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary
                    )
                    if (subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = textSecondary
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = PillShape,
                color = innerCardBg,
                border = BorderStroke(1.dp, border),
                modifier = Modifier.clickable(onClick = onMicAgain)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.Mic, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                    Text("Novo comando", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = textPrimary)
                }
            }

            if (subtitle.isNotBlank()) {
                Surface(
                    shape = PillShape,
                    color = innerCardBg,
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier.clickable(onClick = if (isSpeaking) onStopSpeaking else onSpeak)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Outlined.VolumeMute else Icons.AutoMirrored.Outlined.VolumeUp,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isSpeaking) "Parar voz" else "Ouvir",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceAiReplyStage(
    transcript: String,
    replyText: String,
    providerLabel: String,
    isSpeaking: Boolean,
    innerCardBg: Color,
    border: Color,
    accent: Color,
    textPrimary: Color,
    textSecondary: Color,
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
    onStopSpeaking: () -> Unit,
    onMicAgain: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (transcript.isNotBlank()) {
            Text(
                text = "\"$transcript\"",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = innerCardBg,
            border = BorderStroke(1.dp, border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = providerLabel.uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = accent
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = replyText,
                        fontSize = 14.5.sp,
                        lineHeight = 20.sp,
                        color = textPrimary
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = PillShape,
                color = accent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                modifier = Modifier.clickable(onClick = onMicAgain)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.Mic, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                    Text("Continuar", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = accent)
                }
            }

            Surface(
                shape = PillShape,
                color = innerCardBg,
                border = BorderStroke(1.dp, border),
                modifier = Modifier.clickable(onClick = if (isSpeaking) onStopSpeaking else onSpeak)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Outlined.VolumeMute else Icons.AutoMirrored.Outlined.VolumeUp,
                        contentDescription = null,
                        tint = textPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(if (isSpeaking) "Parar" else "Ouvir", fontSize = 12.sp, color = textPrimary)
                }
            }

            Surface(
                shape = PillShape,
                color = innerCardBg,
                border = BorderStroke(1.dp, border),
                modifier = Modifier.clickable(onClick = onCopy)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = textPrimary, modifier = Modifier.size(14.dp))
                    Text("Copiar", fontSize = 12.sp, color = textPrimary)
                }
            }
        }
    }
}

@Composable
private fun VoiceErrorStage(
    message: String,
    hasAudioPermission: Boolean,
    innerCardBg: Color,
    border: Color,
    accent: Color,
    textPrimary: Color,
    textSecondary: Color,
    onRetry: () -> Unit,
    onUseKeyboard: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = innerCardBg,
            border = BorderStroke(1.dp, border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.GraphicEq,
                    contentDescription = null,
                    tint = textSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = message,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = textPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(innerCardBg)
                    .border(1.dp, border, RoundedCornerShape(14.dp))
                    .clickable(onClick = onUseKeyboard),
                contentAlignment = Alignment.Center
            ) {
                Text("Digitar", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = textPrimary)
            }

            if (hasAudioPermission) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onRetry),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Text("Ouvir de novo", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = accent)
                    }
                }
            }
        }
    }
}

private fun iconForKey(key: String?): ImageVector {
    return when (key) {
        "app" -> Icons.Outlined.Apps
        "settings" -> Icons.Outlined.Settings
        "torch" -> Icons.Outlined.FlashlightOn
        "sound" -> Icons.AutoMirrored.Outlined.VolumeUp
        "media" -> Icons.Outlined.MusicNote
        "zen" -> Icons.Outlined.SelfImprovement
        "standby" -> Icons.Outlined.Nightlight
        "theme" -> Icons.Outlined.Palette
        "note" -> Icons.Outlined.EditNote
        "timer" -> Icons.Outlined.Timer
        "alarm" -> Icons.Outlined.Alarm
        "weather" -> Icons.Outlined.WbSunny
        "calendar" -> Icons.Outlined.CalendarToday
        "screentime" -> Icons.Outlined.Timer
        "search" -> Icons.Outlined.Search
        "lock" -> Icons.Outlined.Lock
        "backup" -> Icons.Outlined.Backup
        "call" -> Icons.Outlined.Call
        "whatsapp" -> Icons.Outlined.Chat
        "market" -> Icons.Outlined.ShoppingCart
        "water" -> Icons.Outlined.WaterDrop
        else -> Icons.Outlined.AutoAwesome
    }
}
