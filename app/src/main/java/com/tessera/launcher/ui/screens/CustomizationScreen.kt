package com.tessera.launcher.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.WebAsset
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tessera.launcher.ui.components.AccentColorBottomSheet
import com.tessera.launcher.ui.components.HomeClockStyleBottomSheet
import com.tessera.launcher.ui.components.clock.HomeClockCatalog
import com.tessera.launcher.ui.components.IconPackBottomSheet
import com.tessera.launcher.ui.components.IconShapeBottomSheet
import com.tessera.launcher.ui.components.SearchBarStyleBottomSheet
import com.tessera.launcher.ui.components.search.SearchBarStyleCatalog
import com.tessera.launcher.ui.components.SearchBarTextBottomSheet
import com.tessera.launcher.ui.components.SubscriptionMicroTag
import com.tessera.launcher.ui.components.SubscriptionMicroTagLabel
import com.tessera.launcher.ui.components.TypographyBottomSheet
import com.tessera.launcher.ui.theme.ACCENT_COLOR_OPTIONS
import androidx.compose.material.icons.outlined.AccessTime
import com.tessera.launcher.ui.state.LauncherUiState
import com.tessera.launcher.ui.state.SettingsSubScreen
import com.tessera.launcher.ui.theme.AmoledBlack
import com.tessera.launcher.ui.theme.AmoledCardBackground
import com.tessera.launcher.ui.theme.AmoledCardBorder
import com.tessera.launcher.ui.theme.DarkSurface
import com.tessera.launcher.ui.theme.DarkSurfaceBorder
import com.tessera.launcher.ui.theme.LightBackground
import com.tessera.launcher.ui.theme.LightCardBackground
import com.tessera.launcher.ui.theme.LightCardBorder
import com.tessera.launcher.ui.theme.LightDivider
import com.tessera.launcher.ui.theme.LightIconBackground
import com.tessera.launcher.ui.theme.LightIconTint
import com.tessera.launcher.ui.theme.LightTextPrimary
import com.tessera.launcher.ui.theme.LightTextSecondary
import com.tessera.launcher.ui.theme.TextPrimary
import com.tessera.launcher.ui.theme.TextSecondary
import com.tessera.launcher.ui.theme.TextTertiary
import com.tessera.launcher.ui.viewmodel.MainViewModel

@Composable
fun CustomizationScreen(
    viewModel: MainViewModel,
    uiState: LauncherUiState,
    onBack: () -> Unit,
    onPickWallpaper: () -> Unit = {},
    onPickPhoto: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isLight = uiState.isLightMode
    val bg = if (isLight) LightBackground else if (uiState.isAmoledMode) AmoledBlack else DarkSurface
    val cardBg = if (isLight) LightCardBackground else if (uiState.isAmoledMode) AmoledCardBackground else DarkSurface
    val cardBorder = if (isLight) LightCardBorder else if (uiState.isAmoledMode) AmoledCardBorder else DarkSurfaceBorder
    val textPrimary = if (isLight) LightTextPrimary else TextPrimary
    val textSecondary = if (isLight) LightTextSecondary else TextSecondary

    var openModal by remember { mutableStateOf<String?>(null) }

    when (openModal) {
        "style" -> {
            SearchBarStyleBottomSheet(
                currentStyle = uiState.searchBarStyle,
                searchBarTextType = uiState.searchBarTextType,
                searchBarCustomText = uiState.searchBarCustomText,
                currentTime = uiState.formattedTime,
                isLiquidGlass = uiState.isLiquidGlassEnabled,
                searchBarOpacity = uiState.searchBarOpacity,
                accentColor = uiState.activeAccentColor,
                hasProAccess = uiState.hasProAccess,
                onSelectStyle = { viewModel.setSearchBarStyle(it) },
                onRequirePro = { feat, onAllowed -> viewModel.requirePro(feat, onAllowed) },
                onDismiss = { openModal = null },
                isAmoled = uiState.isAmoledMode,
                isLight = isLight
            )
        }
        "text" -> {
            SearchBarTextBottomSheet(
                currentTextType = uiState.searchBarTextType,
                customText = uiState.searchBarCustomText,
                onSelectTextType = { viewModel.setSearchBarTextType(it) },
                onSaveCustomText = { viewModel.setSearchBarCustomText(it) },
                onDismiss = { openModal = null },
                isAmoled = uiState.isAmoledMode,
                isLight = isLight
            )
        }
        "typography" -> {
            TypographyBottomSheet(
                currentFontType = uiState.fontFamilyType,
                customFontPath = uiState.customFontPath,
                onSelectFontType = { viewModel.setFontFamilyType(it) },
                onImportFont = { uri -> viewModel.importCustomFont(uri, context) },
                onDismiss = { openModal = null },
                isAmoled = uiState.isAmoledMode,
                isLight = isLight
            )
        }
        "shape" -> {
            IconShapeBottomSheet(
                currentShape = uiState.iconShape,
                onSelectShape = { viewModel.setIconShape(it) },
                onDismiss = { openModal = null },
                isAmoled = uiState.isAmoledMode,
                isLight = isLight
            )
        }
        "pack" -> {
            IconPackBottomSheet(
                selectedPack = uiState.selectedIconPack,
                installedPacks = viewModel.getInstalledIconPacks(),
                onSelectPack = { pack ->
                    viewModel.setSelectedIconPack(pack)
                },
                onDismiss = { openModal = null },
                isAmoled = uiState.isAmoledMode,
                isLight = isLight
            )
        }
        "clock_style" -> {
            HomeClockStyleBottomSheet(
                currentStyle = uiState.homeClockStyle,
                formattedTime = uiState.formattedTime,
                formattedDate = uiState.formattedDate,
                accentColor = uiState.activeAccentColor,
                hasProAccess = uiState.hasProAccess,
                onSelectStyle = { viewModel.setHomeClockStyle(it) },
                onRequirePro = { feat, onAllowed -> viewModel.requirePro(feat, onAllowed) },
                onDismiss = { openModal = null },
                isAmoled = uiState.isAmoledMode,
                isLight = isLight
            )
        }
        "accent_color" -> {
            AccentColorBottomSheet(
                currentColorName = uiState.accentColorName,
                onSelectColor = { viewModel.setAccentColor(it) },
                onDismiss = { openModal = null },
                isAmoled = uiState.isAmoledMode,
                isLight = isLight
            )
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val cutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val safeTopPadding = maxOf(statusBarTop, cutoutTop).coerceAtLeast(36.dp) + 8.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .padding(top = safeTopPadding)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header: Voltar e Título "CUSTOMIZATION"
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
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
                        imageVector = Icons.Outlined.ArrowBack,
                        contentDescription = "Voltar",
                        tint = textPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "CUSTOMIZATION",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        ),
                        color = textSecondary
                    )
                    SubscriptionMicroTag(licenseStatus = uiState.licenseStatus, isLightMode = isLight)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // CARD 1: Papel de Parede do Sistema & Cor sólida
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Papel de Parede do Sistema Switch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Papel de Parede do Sistema",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    ),
                                    color = textPrimary
                                )
                                SubscriptionMicroTag(licenseStatus = uiState.licenseStatus, isLightMode = isLight)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Usa cores sólidas do tema quando está desligado",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = textSecondary
                            )
                        }

                        Switch(
                            checked = uiState.isSystemWallpaperEnabled,
                            onCheckedChange = { isChecked -> viewModel.requirePro("Papel de Parede") { viewModel.setSystemWallpaperEnabled(isChecked) } },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = if (isLight) Color(0xFFF7F4EB) else Color.Black,
                                checkedTrackColor = uiState.activeAccentColor,
                                uncheckedThumbColor = if (isLight) Color(0xFFA8A29E) else textSecondary,
                                uncheckedTrackColor = if (isLight) Color(0xFFDDD8CB) else Color(0xFF222228),
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    }

                    // Menos brilho para dar mais contraste (Pill Slider)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        PillPercentSlider(
                            title = "Borrão da Tela Inicial",
                            subtitle = "Desfoque vítreo suave do papel de parede",
                            percent = uiState.homeWallpaperBlur,
                            onPercentChange = { viewModel.requirePro("Papel de Parede") { viewModel.setHomeWallpaperBlur(it) } },
                            isLight = isLight
                        )
                    }

                    CustomDivider(isLight = isLight)

                    // Escolher Imagem de Papel de Parede (Photo Picker Nativo da Galeria)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { viewModel.requirePro("Papel de Parede") { onPickWallpaper() } }
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isLight) Color(0xFFE8E4D8) else Color(0xFF191920)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddPhotoAlternate,
                                contentDescription = null,
                                tint = textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (uiState.customWallpaperPath != null) "Trocar Imagem de Fundo" else "Escolher Imagem de Fundo",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp
                                ),
                                color = textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Aplica borrão vítreo suave em tempo real a 120Hz",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = textSecondary
                            )
                        }

                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (uiState.customWallpaperPath != null) {
                        CustomDivider(isLight = isLight)

                        // Sincronizar com Papel de Parede do Sistema
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        viewModel.requirePro("Papel de Parede") {
                                            val success = viewModel.applyCustomWallpaperToSystem(context)
                                            Toast.makeText(
                                                context,
                                                if (success) "Papel de parede aplicado ao sistema e tela de bloqueio!" else "Não foi possível aplicar ao sistema.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isLight) Color(0xFFE8E4D8) else Color(0xFF191920)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Aplicar ao Sistema e Bloqueio",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    ),
                                    color = textPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Define esta mesma imagem no Android e na tela de bloqueio",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = textSecondary
                                )
                            }
                        }

                        CustomDivider(isLight = isLight)

                        // Remover Papel de Parede Personalizado
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        viewModel.requirePro("Papel de Parede") {
                                            viewModel.clearCustomWallpaper(context)
                                            Toast.makeText(context, "Imagem de fundo removida.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isLight) Color(0xFFFFEBEE) else Color(0xFF2A1518)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = Color(0xFFFF5252),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Remover Imagem Personalizada",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    ),
                                    color = Color(0xFFFF5252)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Volta a exibir o papel de parede padrão",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = textSecondary
                                )
                            }
                        }
                    } else {
                        CustomDivider(isLight = isLight)

                        // Alterar Papel de Parede via Sistema
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        context.startActivity(Intent(Intent.ACTION_SET_WALLPAPER).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        })
                                    }
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isLight) Color(0xFFE8E4D8) else Color(0xFF191920)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Image,
                                    contentDescription = null,
                                    tint = textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Papel de Parede do Android",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    ),
                                    color = textPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Abre as configurações de papel de parede do aparelho",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = textSecondary
                                )
                            }

                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Dica de compatibilidade Android 13+
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .background(
                                    if (isLight) Color(0xFFEAEAEA) else Color(0xFF14141A),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "💡 Dica: Para obter desfoque vítreo em alta definição a 120Hz no Android 13+, use 'Escolher Imagem de Fundo' para selecionar a imagem pela galeria.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 16.sp),
                                color = textSecondary
                            )
                        }
                    }

                    CustomDivider()

                    // Cor sólida
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Cor sólida",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    ),
                                    color = textPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Usa uma cor lisa em vez de papel de parede.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = textSecondary
                                )
                            }

                            // 3 Amostras de cores
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val colors = listOf("#000000", "#1C1C24", "#F7F4EB")
                                colors.forEach { hex ->
                                    val isSelected = uiState.solidWallpaperColor.equals(hex, ignoreCase = true)
                                    val c = Color(android.graphics.Color.parseColor(hex))
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) Color.White else Color(0xFF444450),
                                                shape = CircleShape
                                            )
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = {
                                                    viewModel.requirePro("Papel de Parede") {
                                                        viewModel.applySolidWallpaper(hex, uiState.solidWallpaperTarget, context)
                                                    }
                                                }
                                            )
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Seletor Segmentado: [ INICIAL | BLOQUEIO | AMBAS ]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isLight) Color(0xFFEAEAEE) else Color(0xFF131318))
                                .border(1.dp, if (isLight) Color(0xFFDCDCE2) else Color(0xFF22222A), RoundedCornerShape(12.dp))
                                .padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val targets = listOf(
                                "home" to "INICIAL",
                                "lock" to "BLOQUEIO",
                                "both" to "AMBAS"
                            )
                            targets.forEach { (targetKey, targetLabel) ->
                                val isSelected = uiState.solidWallpaperTarget == targetKey
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(
                                            if (isSelected) {
                                                if (isLight) Color.White else Color(0xFF282832)
                                            } else {
                                                Color.Transparent
                                            }
                                        )
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = {
                                                viewModel.requirePro("Papel de Parede") {
                                                    viewModel.applySolidWallpaper(uiState.solidWallpaperColor, targetKey, context)
                                                }
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = targetLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = if (isSelected) textPrimary else textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // CARD 2: Vidro na Gaveta
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Vidro na Gaveta",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    ),
                                    color = textPrimary
                                )
                                SubscriptionMicroTag(licenseStatus = uiState.licenseStatus, isLightMode = isLight)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Mostra o papel de parede atrás dos resultados",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = textSecondary
                            )
                        }

                        Switch(
                            checked = uiState.isDrawerGlassEnabled,
                            onCheckedChange = { isChecked -> viewModel.requirePro("Vidro na Gaveta") { viewModel.setDrawerGlassEnabled(isChecked) } },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = if (isLight) Color(0xFFF7F4EB) else Color.Black,
                                checkedTrackColor = uiState.activeAccentColor,
                                uncheckedThumbColor = if (isLight) Color(0xFFA8A29E) else textSecondary,
                                uncheckedTrackColor = if (isLight) Color(0xFFDDD8CB) else Color(0xFF222228),
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        PillPercentSlider(
                            title = "Desfoque do Vidro",
                            subtitle = "Ajuste a intensidade do efeito de blur do fundo",
                            percent = uiState.drawerGlassOpacity,
                            onPercentChange = { viewModel.requirePro("Vidro na Gaveta") { viewModel.setDrawerGlassOpacity(it) } },
                            isLight = isLight
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // CARD SMART DOCK: Previsão Contextual de Apps
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Smart Dock (Previsão Contextual)",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    ),
                                    color = textPrimary
                                )
                                SubscriptionMicroTag(licenseStatus = uiState.licenseStatus, isLightMode = isLight)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Sugere apps contextuais no topo da lista com base no momento",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = textSecondary
                            )
                        }

                        Switch(
                            checked = uiState.isSmartDockEnabled,
                            onCheckedChange = { isChecked -> viewModel.requirePro("Smart Dock") { viewModel.setSmartDockEnabled(isChecked) } },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = if (isLight) Color(0xFFF7F4EB) else Color.Black,
                                checkedTrackColor = uiState.activeAccentColor,
                                uncheckedThumbColor = if (isLight) Color(0xFFA8A29E) else textSecondary,
                                uncheckedTrackColor = if (isLight) Color(0xFFDDD8CB) else Color(0xFF222228),
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    }

                    if (uiState.isSmartDockEnabled) {
                        HorizontalDivider(
                            color = if (isLight) LightCardBorder else Color(0xFF1A1A22),
                            thickness = 1.dp
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Quantidade de Apps",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = textPrimary
                            )

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isLight) Color(0xFFEFEFF2) else Color(0xFF131318))
                                    .border(1.dp, if (isLight) LightCardBorder else Color(0xFF22222A), RoundedCornerShape(10.dp))
                                    .padding(2.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(3, 4, 5).forEach { count ->
                                    val isSelected = uiState.smartDockAppCount == count
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isSelected) {
                                                    if (isLight) Color.White else Color(0xFF282832)
                                                } else Color.Transparent
                                            )
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = {
                                                    viewModel.requirePro("Smart Dock") {
                                                        viewModel.setSmartDockAppCount(count)
                                                    }
                                                }
                                            )
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) textPrimary else textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // CARD CATEGORIAS: Categorias Automáticas na Gaveta
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Categorias na Gaveta",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    ),
                                    color = textPrimary
                                )
                                SubscriptionMicroTag(licenseStatus = uiState.licenseStatus, isLightMode = isLight)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Agrupa apps por Produtividade, Social, Mídia, Utilitários e Jogos",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = textSecondary
                            )
                        }

                        Switch(
                            checked = uiState.isAppCategoriesEnabled,
                            onCheckedChange = { isChecked -> viewModel.requirePro("Categorias na Gaveta") { viewModel.setAppCategoriesEnabled(isChecked) } },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = if (isLight) Color(0xFFF7F4EB) else Color.Black,
                                checkedTrackColor = uiState.activeAccentColor,
                                uncheckedThumbColor = if (isLight) Color(0xFFA8A29E) else textSecondary,
                                uncheckedTrackColor = if (isLight) Color(0xFFDDD8CB) else Color(0xFF222228),
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    }

                    CustomDivider(isLight = isLight)

                    // Alinhar apps à direita (Modo Canhoto / Uso com outra mão)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Alinhar apps à direita",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    ),
                                    color = textPrimary
                                )
                                SubscriptionMicroTag(licenseStatus = uiState.licenseStatus, isLightMode = isLight)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Inverte a posição dos itens para facilitar o alcance com a outra mão",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = textSecondary
                            )
                        }

                        Switch(
                            checked = uiState.isDrawerRightAligned,
                            onCheckedChange = { isChecked -> viewModel.requirePro("Alinhamento da Gaveta") { viewModel.setDrawerRightAligned(isChecked) } },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = if (isLight) Color(0xFFF7F4EB) else Color.Black,
                                checkedTrackColor = uiState.activeAccentColor,
                                uncheckedThumbColor = if (isLight) Color(0xFFA8A29E) else textSecondary,
                                uncheckedTrackColor = if (isLight) Color(0xFFDDD8CB) else Color(0xFF222228),
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // CARD 3: Estilos, Barra, Tipografia e Ícones
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                val subTag = uiState.subscriptionTagLabel
                val isTrialTag = uiState.licenseStatus.isTrialActive
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Relógio da Tela Inicial (Editorial Clocks)
                    CustomSettingsRow(
                        icon = Icons.Outlined.AccessTime,
                        title = "Relógio da Tela Inicial",
                        subtitle = HomeClockCatalog.find(uiState.homeClockStyle)?.title ?: "Cupertino Minimal",
                        onClick = { openModal = "clock_style" },
                        isLight = isLight,
                        badgeTag = if (!uiState.hasProAccess) "FREE + PRO" else subTag,
                        isTrialTag = isTrialTag
                    )

                    CustomDivider(isLight = isLight)

                    // Cor de Destaque (Accent Pop)
                    CustomSettingsRow(
                        icon = Icons.Outlined.Palette,
                        title = "Cor de Destaque (Accent Pop)",
                        subtitle = ACCENT_COLOR_OPTIONS.firstOrNull { it.id.equals(uiState.accentColorName, ignoreCase = true) }?.displayName ?: "Monocromático",
                        onClick = { viewModel.requirePro("Cores de Destaque") { openModal = "accent_color" } },
                        isLight = isLight,
                        badgeTag = subTag,
                        isTrialTag = isTrialTag
                    )

                    CustomDivider(isLight = isLight)

                    // Search Bar Style
                    CustomSettingsRow(
                        icon = Icons.Outlined.WebAsset,
                        title = "Estilo da Barra de Pesquisa",
                        subtitle = SearchBarStyleCatalog.find(uiState.searchBarStyle)?.title ?: "Split Pill",
                        onClick = { openModal = "style" },
                        isLight = isLight,
                        badgeTag = if (!uiState.hasProAccess) "FREE + PRO" else subTag,
                        isTrialTag = isTrialTag
                    )

                    CustomDivider(isLight = isLight)

                    // Texto da barra
                    CustomSettingsRow(
                        icon = Icons.Outlined.TextFields,
                        title = "Texto da barra",
                        subtitle = when (uiState.searchBarTextType) {
                            "app_name" -> "Tessera..."
                            "current_time" -> "Hora atual"
                            "greeting" -> "Saudação"
                            "custom" -> uiState.searchBarCustomText.ifBlank { "Texto próprio" }
                            else -> "Tessera..."
                        },
                        onClick = { viewModel.requirePro("Barra de Pesquisa") { openModal = "text" } },
                        isLight = isLight,
                        badgeTag = subTag,
                        isTrialTag = isTrialTag
                    )

                    CustomDivider(isLight = isLight)

                    // Opacidade da Barra de Pesquisa (Liquid Design)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        PillPercentSlider(
                            title = "Opacidade da Barra de Pesquisa",
                            subtitle = "Transparência do vidro com acabamento Liquid Design",
                            percent = uiState.searchBarOpacity,
                            onPercentChange = { viewModel.requirePro("Barra de Pesquisa") { viewModel.setSearchBarOpacity(it) } },
                            isLight = isLight
                        )
                    }

                    CustomDivider(isLight = isLight)

                    // Typography
                    CustomSettingsRow(
                        icon = Icons.Outlined.FontDownload,
                        title = "Typography",
                        subtitle = when (uiState.fontFamilyType) {
                            "tessera" -> "Tessera"
                            "system" -> "System"
                            "custom" -> "Custom Font"
                            else -> "Tessera"
                        },
                        onClick = { viewModel.requirePro("Tipografia") { openModal = "typography" } },
                        isLight = isLight,
                        badgeTag = subTag,
                        isTrialTag = isTrialTag
                    )

                    CustomDivider(isLight = isLight)

                    // Pacote de ícones
                    CustomSettingsRow(
                        icon = Icons.Outlined.GridView,
                        title = "Pacote de ícones",
                        subtitle = uiState.selectedIconPack?.substringAfterLast(".") ?: "Padrão",
                        onClick = { viewModel.requirePro("Personalização de Ícones") { openModal = "pack" } },
                        isLight = isLight,
                        badgeTag = subTag,
                        isTrialTag = isTrialTag
                    )

                    CustomDivider(isLight = isLight)

                    // Forma dos ícones
                    CustomSettingsRow(
                        icon = Icons.Outlined.Palette,
                        title = "Forma dos ícones",
                        subtitle = when (uiState.iconShape) {
                            "CYLINDER" -> "Cilindro"
                            "CIRCLE" -> "Círculo"
                            "RECTANGLE" -> "Retângulo"
                            "LOSANGO" -> "Losango"
                            "SQUIRCLE" -> "Squircle"
                            "SQUARE" -> "Quadrado"
                            else -> "Padrão"
                        },
                        onClick = { viewModel.requirePro("Personalização de Ícones") { openModal = "shape" } },
                        isLight = isLight,
                        badgeTag = subTag,
                        isTrialTag = isTrialTag
                    )

                    CustomDivider(isLight = isLight)

                    // Switch Ícones com tema
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Ícones com tema",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    ),
                                    color = textPrimary
                                )
                                SubscriptionMicroTag(licenseStatus = uiState.licenseStatus, isLightMode = isLight)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Tinge os ícones na cor do seu tema.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = textSecondary
                            )
                        }

                        Switch(
                            checked = uiState.isThemedIconsEnabled,
                            onCheckedChange = { isChecked -> viewModel.requirePro("Personalização de Ícones") { viewModel.setThemedIconsEnabled(isChecked) } },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = if (isLight) Color(0xFFF7F4EB) else Color.Black,
                                checkedTrackColor = uiState.activeAccentColor,
                                uncheckedThumbColor = if (isLight) Color(0xFFA8A29E) else textSecondary,
                                uncheckedTrackColor = if (isLight) Color(0xFFDDD8CB) else Color(0xFF222228),
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    }

                    CustomDivider(isLight = isLight)

                    // Switch Ocultar nomes dos apps
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Ocultar nomes dos apps",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    ),
                                    color = textPrimary
                                )
                                SubscriptionMicroTag(licenseStatus = uiState.licenseStatus, isLightMode = isLight)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Mostra só os ícones nos resultados.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = textSecondary
                            )
                        }

                        Switch(
                            checked = uiState.isHideAppLabelsEnabled,
                            onCheckedChange = { isChecked -> viewModel.requirePro("Personalização de Ícones") { viewModel.setHideAppLabelsEnabled(isChecked) } },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = if (isLight) Color(0xFFF7F4EB) else Color.Black,
                                checkedTrackColor = uiState.activeAccentColor,
                                uncheckedThumbColor = if (isLight) Color(0xFFA8A29E) else textSecondary,
                                uncheckedTrackColor = if (isLight) Color(0xFFDDD8CB) else Color(0xFF222228),
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // CARD WIDGET DE FOTO: Moldura opcional na Tela Inicial (desativada por padrão)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Widget de Foto na Tela Inicial",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp
                                ),
                                color = textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Adiciona uma moldura minimalista de foto na Home (opcional)",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = textSecondary
                            )
                        }

                        Switch(
                            checked = uiState.isPhotoWidgetEnabled,
                            onCheckedChange = { isChecked ->
                                viewModel.setPhotoWidgetEnabled(isChecked)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = if (isLight) Color(0xFFF7F4EB) else Color.Black,
                                checkedTrackColor = uiState.activeAccentColor,
                                uncheckedThumbColor = if (isLight) Color(0xFFA8A29E) else textSecondary,
                                uncheckedTrackColor = if (isLight) Color(0xFFDDD8CB) else Color(0xFF222228),
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    }

                    if (uiState.isPhotoWidgetEnabled) {
                        CustomDivider(isLight = isLight)

                        CustomSettingsRow(
                            icon = Icons.Outlined.AddPhotoAlternate,
                            title = if (uiState.photoWidgetUri != null) "Trocar foto da moldura" else "Escolher foto para a Home",
                            subtitle = if (uiState.photoWidgetUri != null) "Foto salva • toque para alterar" else "Selecionar imagem da galeria",
                            onClick = onPickPhoto,
                            isLight = isLight
                        )

                        if (uiState.photoWidgetUri != null) {
                            CustomDivider(isLight = isLight)

                            CustomSettingsRow(
                                icon = Icons.Outlined.Delete,
                                title = "Remover foto selecionada",
                                subtitle = "Limpa a imagem da moldura mantendo o widget ativo",
                                onClick = {
                                    viewModel.clearPhotoWidget(context)
                                    Toast.makeText(context, "Foto da moldura removida.", Toast.LENGTH_SHORT).show()
                                },
                                isLight = isLight
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // CARD TELA −1: Página de Widgets & Feed
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Tela Lateral (−1)",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp
                                ),
                                color = textPrimary
                            )
                            SubscriptionMicroTag(licenseStatus = uiState.licenseStatus, isLightMode = isLight)
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Acesso ao deslizar para a direita a partir da tela inicial",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = textSecondary
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Seletor Segmentado: [ WIDGETS | FEED | AMBOS | DESATIVADO ]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isLight) Color(0xFFE8E4D8) else Color(0xFF131318))
                                .border(1.dp, if (isLight) Color(0xFFDDD8CB) else Color(0xFF22222A), RoundedCornerShape(12.dp))
                                .padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val modes = listOf(
                                "both" to "AMBOS",
                                "widgets" to "WIDGETS",
                                "feed" to "FEED",
                                "disabled" to "OFF"
                            )
                            modes.forEach { (modeKey, modeLabel) ->
                                val isSelected = uiState.leftScreenMode == modeKey
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(
                                            if (isSelected) {
                                                if (isLight) Color(0xFFF7F4EB) else Color(0xFF282832)
                                            } else {
                                                Color.Transparent
                                            }
                                        )
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = {
                                                if (modeKey == "disabled") {
                                                    viewModel.setLeftScreenMode("disabled")
                                                } else {
                                                    viewModel.requirePro("Tela Lateral (−1)") {
                                                        viewModel.setLeftScreenMode(modeKey)
                                                    }
                                                }
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = modeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = if (isSelected) textPrimary else textSecondary
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.leftScreenMode != "disabled") {
                        CustomDivider(isLight = isLight)

                        CustomSettingsRow(
                            icon = Icons.Outlined.GridView,
                            title = "Central de Widgets & Feed Social",
                            subtitle = "Configure widgets, fontes de feed RSS e opções da tela lateral",
                            onClick = {
                                viewModel.requirePro("Tela Lateral (−1)") {
                                    viewModel.navigateToSettingsSubScreen(SettingsSubScreen.WIDGETS_CENTER)
                                }
                            },
                            isLight = isLight,
                            badgeTag = uiState.subscriptionTagLabel,
                            isTrialTag = uiState.licenseStatus.isTrialActive
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))
        }
    }
}

@Composable
private fun CustomSettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    isLight: Boolean = false,
    badgeTag: String? = null,
    isTrialTag: Boolean = true
) {
    val iconBg = if (isLight) Color(0xFFE8E4D8) else Color(0xFF191920)
    val iconTint = if (isLight) Color(0xFF1C1917) else TextPrimary
    val titleColor = if (isLight) LightTextPrimary else TextPrimary
    val subtitleColor = if (isLight) LightTextSecondary else TextSecondary
    val chevronTint = if (isLight) Color(0xFF78716C) else TextTertiary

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
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp
                    ),
                    color = titleColor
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
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = subtitleColor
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
private fun CustomDivider(isLight: Boolean = false) {
    HorizontalDivider(
        color = if (isLight) LightDivider else Color(0xFF16161C),
        thickness = 1.dp,
        modifier = Modifier.padding(start = 68.dp, end = 16.dp)
    )
}

@Composable
private fun PillPercentSlider(
    title: String,
    subtitle: String? = null,
    percent: Int,
    onPercentChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isLight: Boolean = false
) {
    val trackBg = if (isLight) Color(0xFFE5E7EB) else Color(0xFF14141A)
    val trackBorder = if (isLight) Color(0xFFD1D5DB) else Color(0xFF24242E)
    val handleBg = if (isLight) Color(0xFF111827) else Color.White
    val handleGrip = if (isLight) Color(0xFF6B7280) else Color(0xFF7E7E88)
    val textPrimary = if (isLight) LightTextPrimary else TextPrimary
    val textSecondary = if (isLight) LightTextSecondary else TextSecondary
    val badgeBg = if (isLight) Color(0xFFE5E7EB) else Color(0xFF1E1E28)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    ),
                    color = textPrimary
                )
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = textSecondary
                    )
                }
            }

            // Badge de Porcentagem
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = badgeBg,
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = textPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Trilho deslizante limpo e contínuo com rastreamento a 120Hz
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(trackBg)
                .border(BorderStroke(1.dp, trackBorder), RoundedCornerShape(12.dp))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val totalWidth = size.width.toFloat()
                        if (totalWidth > 0) {
                            val fraction = (down.position.x / totalWidth).coerceIn(0f, 1f)
                            val raw = (fraction * 100).toInt()
                            val snapped = (Math.round(raw / 5.0) * 5).toInt().coerceIn(0, 100)
                            onPercentChange(snapped)
                        }
                        val pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val dragChange = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (dragChange.pressed) {
                                val width = size.width.toFloat()
                                if (width > 0) {
                                    val fraction = (dragChange.position.x / width).coerceIn(0f, 1f)
                                    val raw = (fraction * 100).toInt()
                                    val snapped = (Math.round(raw / 5.0) * 5).toInt().coerceIn(0, 100)
                                    onPercentChange(snapped)
                                }
                                dragChange.consume()
                            } else {
                                break
                            }
                        }
                    }
                }
                .padding(4.dp)
        ) {
            val handleWidth = 46.dp
            val fraction = (percent.coerceIn(0, 100) / 100f)

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val totalW = maxWidth
                val maxOffset = (totalW - handleWidth).coerceAtLeast(0.dp)
                val handleOffset = maxOffset * fraction

                // Pílula / Manopla deslizante sem texto sobreposto
                Box(
                    modifier = Modifier
                        .offset(x = handleOffset)
                        .width(handleWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(9.dp))
                        .background(handleBg),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(14.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(handleGrip)
                    )
                }
            }
        }
    }
}

