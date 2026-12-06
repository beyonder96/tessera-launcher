package com.tessera.launcher.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.tessera.launcher.ui.theme.CardShape
import com.tessera.launcher.ui.theme.DarkSurface
import com.tessera.launcher.ui.theme.DarkSurfaceBorder
import com.tessera.launcher.ui.theme.LiquidGlassBorderBrush
import com.tessera.launcher.ui.theme.LiquidGlassSurfaceBrush
import com.tessera.launcher.ui.theme.PillShape
import com.tessera.launcher.ui.theme.TextPrimary
import com.tessera.launcher.ui.theme.TextSecondary
import com.tessera.launcher.ui.theme.TextTertiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoWidget(
    photoUriString: String?,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onPhotoClick: () -> Unit = {},
    onDisableWidget: (() -> Unit)? = null,
    isLiquidGlass: Boolean = true,
    isLightMode: Boolean = false,
    isAmoledMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var showOptionsDialog by remember { mutableStateOf(false) }

    val bitmap by produceState<Bitmap?>(initialValue = null, photoUriString) {
        value = if (!photoUriString.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                com.tessera.launcher.data.helper.loadSampledPhotoBitmap(
                    context = context,
                    photoUriOrPath = photoUriString,
                    maxDimensionPx = 720
                )
            }
        } else {
            null
        }
    }

    if (showOptionsDialog) {
        val palette = rememberPremiumSheetPalette(isLightMode, isAmoledMode)
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        // Fecha o sheet com animação antes de executar a ação
        val dismissThen: (() -> Unit) -> Unit = { action ->
            scope.launch { sheetState.hide() }.invokeOnCompletion {
                showOptionsDialog = false
                action()
            }
        }
        val thumb = remember(bitmap) {
            runCatching { bitmap?.takeIf { !it.isRecycled }?.asImageBitmap() }.getOrNull()
        }

        PremiumModalSheet(
            palette = palette,
            sheetState = sheetState,
            onDismissRequest = { showOptionsDialog = false }
        ) {
            PremiumSheetHeader(
                palette = palette,
                eyebrow = "Widget · Tela inicial",
                title = "Moldura de Foto",
                subtitle = if (thumb != null) "Sua lembrança em destaque" else "Nenhuma foto selecionada",
                onClose = { dismissThen {} }
            ) {
                if (thumb != null) {
                    Image(
                        bitmap = thumb,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .border(0.5.dp, palette.groupBorder, RoundedCornerShape(15.dp))
                    )
                } else {
                    PremiumIconMedallion(palette = palette, icon = Icons.Outlined.AddPhotoAlternate)
                }
            }

            PremiumSectionLabel(palette = palette, text = "Foto")
            PremiumActionGroup(palette = palette) {
                if (thumb != null) {
                    PremiumActionRow(
                        palette = palette,
                        icon = Icons.Outlined.Fullscreen,
                        title = "Abrir Modo Repouso",
                        subtitle = "Exibir a foto em tela cheia",
                        showChevron = true,
                        onClick = { dismissThen(onPhotoClick) }
                    )
                    PremiumActionDivider(palette = palette)
                }
                PremiumActionRow(
                    palette = palette,
                    icon = Icons.Outlined.Edit,
                    title = if (thumb != null) "Trocar foto" else "Escolher foto",
                    subtitle = "Selecionar uma imagem da galeria",
                    showChevron = true,
                    onClick = { dismissThen(onPickPhoto) }
                )
            }

            if (!photoUriString.isNullOrBlank() || onDisableWidget != null) {
                PremiumSectionLabel(palette = palette, text = "Gerenciar")
                PremiumActionGroup(palette = palette) {
                    if (!photoUriString.isNullOrBlank()) {
                        PremiumActionRow(
                            palette = palette,
                            icon = Icons.Outlined.Delete,
                            title = "Remover foto",
                            subtitle = "A moldura volta a ficar vazia",
                            onClick = { dismissThen(onRemovePhoto) }
                        )
                    }
                    if (!photoUriString.isNullOrBlank() && onDisableWidget != null) {
                        PremiumActionDivider(palette = palette)
                    }
                    if (onDisableWidget != null) {
                        PremiumActionRow(
                            palette = palette,
                            icon = Icons.Outlined.VisibilityOff,
                            title = "Ocultar da Tela Inicial",
                            subtitle = "Reative em Personalização a qualquer momento",
                            isDestructive = true,
                            onClick = { dismissThen(onDisableWidget) }
                        )
                    }
                }
            }
        }
    }

    val frameShape = RoundedCornerShape(24.dp)
    val frameBorder = if (isLiquidGlass) {
        BorderStroke(1.dp, LiquidGlassBorderBrush)
    } else {
        BorderStroke(1.dp, DarkSurfaceBorder)
    }
    val frameBackground = if (isLiquidGlass) {
        Modifier.background(LiquidGlassSurfaceBrush)
    } else {
        Modifier.background(DarkSurface)
    }

    Box(
        modifier = modifier
            .sizeIn(maxWidth = 180.dp, maxHeight = 180.dp)
            .fillMaxWidth(0.48f)
            .aspectRatio(1f)
            .shadow(
                elevation = if (isLiquidGlass) 10.dp else 5.dp,
                shape = frameShape,
                ambientColor = if (isLiquidGlass) Color(0x33000000) else Color.Black.copy(alpha = 0.4f),
                spotColor = if (isLiquidGlass) Color(0x4D000000) else Color.Black.copy(alpha = 0.4f)
            )
            .border(frameBorder, frameShape)
            .clip(frameShape)
            .then(frameBackground)
            .pointerInput(bitmap) {
                detectTapGestures(
                    onTap = {
                        if (bitmap != null) {
                            onPhotoClick()
                        } else {
                            onPickPhoto()
                        }
                    },
                    onLongPress = {
                        if (bitmap != null || onDisableWidget != null) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showOptionsDialog = true
                        }
                    }
                )
            }
    ) {
        val safePhotoBitmap = remember(bitmap) {
            runCatching {
                bitmap?.takeIf { !it.isRecycled }?.asImageBitmap()
            }.getOrNull()
        }
        if (safePhotoBitmap != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    bitmap = safePhotoBitmap,
                    contentDescription = "Foto da tela inicial",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Vinheta sutil e sofisticada na base
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0x66000000)),
                                startY = 100f
                            )
                        )
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddPhotoAlternate,
                    contentDescription = "Adicionar foto",
                    tint = TextTertiary,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Toque para adicionar uma foto",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}
