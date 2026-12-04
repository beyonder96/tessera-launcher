package com.tessera.launcher.ui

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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

@Composable
fun TesseraLauncherUpdateDialog(
    updateInfo: AppUpdateInfo,
    updateState: AppUpdateProgressState = AppUpdateProgressState(),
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

    val isBusy = updateState.stage == AppUpdateStage.DOWNLOADING ||
        updateState.stage == AppUpdateStage.VERIFYING

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF141416)),
            border = BorderStroke(1.dp, Color(0xFF2C2C2E)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF34C759).copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SystemUpdate,
                            contentDescription = null,
                            tint = Color(0xFF34C759),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Atualização do Tessera",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Versão v${updateInfo.remoteVersion} disponível",
                            color = Color(0xFF8E8E93),
                            fontSize = 12.5.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 160.dp)
                        .background(Color(0xFF1C1C1E), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = updateInfo.releaseNotes.ifBlank { "Melhorias de fluidez e estabilidade." },
                        color = Color(0xFFD1D1D6),
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }

                when (updateState.stage) {
                    AppUpdateStage.DOWNLOADING -> {
                        Spacer(modifier = Modifier.height(14.dp))
                        val fraction = updateState.progressFraction
                        if (fraction != null) {
                            LinearProgressIndicator(
                                progress = { fraction },
                                color = Color(0xFF34C759),
                                trackColor = Color(0xFF2C2C2E),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            LinearProgressIndicator(
                                color = Color(0xFF34C759),
                                trackColor = Color(0xFF2C2C2E),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Baixando no aplicativo...",
                                color = Color(0xFFD1D1D6),
                                fontSize = 12.sp
                            )
                            val sizeLabel = if (updateState.totalBytes > 0L) {
                                val pct = ((updateState.progressFraction ?: 0f) * 100f).roundToInt()
                                "${formatUpdateBytes(updateState.bytesDownloaded)} / ${formatUpdateBytes(updateState.totalBytes)} ($pct%)"
                            } else {
                                formatUpdateBytes(updateState.bytesDownloaded)
                            }
                            Text(
                                text = sizeLabel,
                                color = Color(0xFF8E8E93),
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    AppUpdateStage.VERIFYING -> {
                        Spacer(modifier = Modifier.height(14.dp))
                        LinearProgressIndicator(
                            color = Color(0xFF34C759),
                            trackColor = Color(0xFF2C2C2E),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Verificando integridade do pacote (SHA-256)...",
                            color = Color(0xFFD1D1D6),
                            fontSize = 12.sp
                        )
                    }

                    AppUpdateStage.PERMISSION_REQUIRED -> {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFBBF24).copy(alpha = 0.12f))
                                .border(
                                    1.dp,
                                    Color(0xFFFBBF24).copy(alpha = 0.32f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Security,
                                contentDescription = null,
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Pacote baixado e verificado! Autorize a instalação de atualizações pelo Tessera para continuar.",
                                color = Color(0xFFFDE68A),
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    AppUpdateStage.READY_TO_INSTALL -> {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF34C759).copy(alpha = 0.12f))
                                .border(
                                    1.dp,
                                    Color(0xFF34C759).copy(alpha = 0.32f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF34C759),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Atualização pronta e verificada! Toque em Instalar caso a tela do sistema não tenha aberto.",
                                color = Color(0xFFD1FAE5),
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    AppUpdateStage.ERROR -> {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFF6B6B).copy(alpha = 0.12f))
                                .border(
                                    1.dp,
                                    Color(0xFFFF6B6B).copy(alpha = 0.32f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = Color(0xFFFF6B6B),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = updateState.errorMessage ?: "Falha ao baixar a atualização.",
                                color = Color(0xFFFECACA),
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    AppUpdateStage.IDLE -> Unit
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isBusy) {
                        TextButton(onClick = onCancelDownload) {
                            Text(text = "Cancelar", color = Color(0xFFFF6B6B))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        TextButton(onClick = onDismiss) {
                            Text(text = "Segundo plano", color = Color(0xFF8E8E93))
                        }
                    } else {
                        TextButton(onClick = onDismiss) {
                            Text(text = "Depois", color = Color(0xFF8E8E93))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        val primaryLabel = when (updateState.stage) {
                            AppUpdateStage.PERMISSION_REQUIRED -> "Autorizar e Instalar"
                            AppUpdateStage.READY_TO_INSTALL -> "Instalar agora"
                            AppUpdateStage.ERROR -> "Tentar novamente"
                            else -> "Atualizar agora"
                        }
                        Button(
                            onClick = {
                                when (updateState.stage) {
                                    AppUpdateStage.PERMISSION_REQUIRED,
                                    AppUpdateStage.READY_TO_INSTALL -> onInstallOrRequestPermission()
                                    else -> onStartUpdate()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF34C759)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = primaryLabel,
                                color = Color.Black,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatUpdateBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.getDefault(), "%.1f MB", mb)
}
