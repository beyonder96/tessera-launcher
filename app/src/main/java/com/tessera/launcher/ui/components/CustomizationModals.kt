package com.tessera.launcher.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.tessera.launcher.data.helper.IconPackInfo
import com.tessera.launcher.ui.components.clock.ClockTierBadge
import com.tessera.launcher.ui.components.clock.HomeClockCatalog
import com.tessera.launcher.ui.components.clock.HomeClockOption
import com.tessera.launcher.ui.components.search.SearchBarStyleCatalog
import com.tessera.launcher.ui.components.search.SearchBarStyleOption
import com.tessera.launcher.ui.theme.AmoledBlack
import com.tessera.launcher.ui.theme.AmoledCardBackground
import com.tessera.launcher.ui.theme.AmoledCardBorder
import com.tessera.launcher.ui.theme.DarkSurface
import com.tessera.launcher.ui.theme.DarkSurfaceBorder
import com.tessera.launcher.ui.theme.PillShape
import com.tessera.launcher.ui.theme.TextPrimary
import com.tessera.launcher.ui.theme.TextSecondary
import com.tessera.launcher.ui.theme.TextTertiary

// -------------------------------------------------------------
// 1. MODAL: SEARCH BAR STYLE
// -------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchBarStyleBottomSheet(
    currentStyle: String,
    searchBarTextType: String,
    searchBarCustomText: String,
    currentTime: String,
    isLiquidGlass: Boolean,
    searchBarOpacity: Int,
    accentColor: Color,
    hasProAccess: Boolean,
    onSelectStyle: (String) -> Unit,
    onRequirePro: (featureName: String, onAllowed: () -> Unit) -> Unit,
    onDismiss: () -> Unit,
    isAmoled: Boolean = true,
    isLight: Boolean = false
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val containerBg = when {
        isLight -> Color(0xFFF7F4EB)
        isAmoled -> AmoledBlack
        else -> DarkSurface
    }
    val primaryText = if (isLight) Color(0xFF1C1917) else TextPrimary
    val secondaryText = if (isLight) Color(0xFF78716C) else TextSecondary
    val normalizedCurrent = remember(currentStyle) { SearchBarStyleCatalog.normalize(currentStyle) }
    val dummyFocusRequester = remember { FocusRequester() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = containerBg,
        dragHandle = { DragHandleIndicator(isLight = isLight) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "ESTILO DA BARRA DE PESQUISA",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = secondaryText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
            ) {
                items(SearchBarStyleCatalog.options, key = { it.key }) { option ->
                    SearchBarPreviewCard(
                        option = option,
                        isSelected = normalizedCurrent == option.key,
                        searchBarTextType = searchBarTextType,
                        searchBarCustomText = searchBarCustomText,
                        currentTime = currentTime,
                        isLiquidGlass = isLiquidGlass,
                        isAmoled = isAmoled,
                        isLight = isLight,
                        searchBarOpacity = searchBarOpacity,
                        accentColor = accentColor,
                        hasProAccess = hasProAccess,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        focusRequester = dummyFocusRequester,
                        onClick = {
                            if (option.isPro && !hasProAccess) {
                                onRequirePro("Barra ${option.title}") {
                                    onSelectStyle(option.key)
                                    onDismiss()
                                }
                            } else {
                                onSelectStyle(option.key)
                                onDismiss()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchBarPreviewCard(
    option: SearchBarStyleOption,
    isSelected: Boolean,
    searchBarTextType: String,
    searchBarCustomText: String,
    currentTime: String,
    isLiquidGlass: Boolean,
    isAmoled: Boolean,
    isLight: Boolean,
    searchBarOpacity: Int,
    accentColor: Color,
    hasProAccess: Boolean,
    primaryText: Color,
    secondaryText: Color,
    focusRequester: FocusRequester,
    onClick: () -> Unit
) {
    val cardBg = if (isLight) Color(0xFFEFECE2) else Color(0xFF15151B)
    val previewBg = if (isLight) Color(0xFFE6E1D3) else Color(0xFF0C0C10)
    val borderColor = when {
        isSelected -> accentColor
        isLight -> Color(0x18000000)
        else -> Color(0x14FFFFFF)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor), RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(previewBg)
                .padding(horizontal = 12.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            SearchMorphingDock(
                isExpanded = true,
                searchQuery = "",
                onQueryChange = {},
                onExpandClick = {},
                onOpenSettings = {},
                focusRequester = focusRequester,
                searchBarStyle = option.key,
                searchBarTextType = searchBarTextType,
                searchBarCustomText = searchBarCustomText,
                currentTime = currentTime,
                isLiquidGlass = isLiquidGlass,
                isAmoledMode = isAmoled,
                isLightMode = isLight,
                searchBarOpacity = searchBarOpacity,
                isGeminiGlowEnabled = false,
                showAiAssistant = false,
                accentColor = accentColor,
                isPreviewMode = true
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = option.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = if (isSelected) primaryText else secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = option.description,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = secondaryText.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            ClockTierBadge(
                isPro = option.isPro,
                hasProAccess = hasProAccess,
                accentColor = accentColor,
                isLight = isLight
            )

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Selecionado",
                        tint = if (accentColor.luminance() > 0.5f) Color.Black else Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 2. MODAL: TEXTO DA BARRA
// -------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchBarTextBottomSheet(
    currentTextType: String,
    customText: String,
    onSelectTextType: (String) -> Unit,
    onSaveCustomText: (String) -> Unit,
    onDismiss: () -> Unit,
    isAmoled: Boolean = true,
    isLight: Boolean = false
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val containerBg = when {
        isLight -> Color(0xFFF7F4EB)
        isAmoled -> AmoledBlack
        else -> DarkSurface
    }
    val primaryText = if (isLight) Color(0xFF1C1917) else TextPrimary
    val secondaryText = if (isLight) Color(0xFF78716C) else TextSecondary
    val tertiaryText = if (isLight) Color(0xFFA8A29E) else TextTertiary

    val previewBg = if (isLight) Color(0xFFEFECE2) else Color(0xFF131317)
    val previewBorder = if (isLight) Color(0xFFDDD8CB) else Color(0xFF22222A)
    val iconBadgeBg = if (isLight) Color(0xFFE6E2D6) else Color(0xFF1C1C24)

    var editingCustomText by remember { mutableStateOf(customText) }

    val previewText = when (currentTextType) {
        "app_name" -> "Tessera..."
        "current_time" -> "09:41"
        "greeting" -> "Bom dia!"
        "custom" -> editingCustomText.ifBlank { "Tessera..." }
        else -> "Tessera..."
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = containerBg,
        dragHandle = { DragHandleIndicator(isLight = isLight) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "TEXTO DA BARRA",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = secondaryText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "PRÉVIA",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                ),
                color = secondaryText,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )

            // Prévia da Barra
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(previewBg)
                    .border(1.dp, previewBorder, RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = secondaryText,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                        color = primaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            val options = listOf(
                Triple("app_name", "Nome do app", Icons.Outlined.AutoAwesome),
                Triple("current_time", "Hora atual", Icons.Outlined.AccessTime),
                Triple("greeting", "Saudação", Icons.Outlined.WbSunny),
                Triple("custom", "Texto próprio", Icons.Outlined.Edit)
            )

            options.forEach { (typeKey, typeLabel, icon) ->
                val isSelected = currentTextType == typeKey
                val cardBorder = when {
                    isSelected && isLight -> BorderStroke(1.5.dp, Color(0xFF1C1917))
                    isSelected -> BorderStroke(1.5.dp, Color.White)
                    isLight -> BorderStroke(1.dp, Color(0xFFDDD8CB))
                    else -> BorderStroke(1.dp, AmoledCardBorder)
                }
                val cardBg = when {
                    isSelected && isLight -> Color(0xFFE8E4D8)
                    isSelected -> Color(0xFF111116)
                    isLight -> Color(0xFFEFECE2)
                    else -> AmoledCardBackground
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(cardBorder, RoundedCornerShape(16.dp))
                        .background(cardBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectTextType(typeKey) }
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(iconBadgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = primaryText,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Text(
                            text = typeLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 15.sp
                            ),
                            color = primaryText,
                            modifier = Modifier.weight(1f)
                        )

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Selecionado",
                                tint = primaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (currentTextType == "custom") {
                Spacer(modifier = Modifier.height(10.dp))
                BasicTextField(
                    value = editingCustomText,
                    onValueChange = {
                        editingCustomText = it
                        onSaveCustomText(it)
                    },
                    textStyle = TextStyle(
                        color = primaryText,
                        fontSize = 15.sp,
                        fontFamily = FontFamily.SansSerif
                    ),
                    cursorBrush = SolidColor(primaryText),
                    singleLine = true,
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isLight) Color(0xFFEFECE2) else Color(0xFF131318))
                                .border(1.dp, if (isLight) Color(0xFFDDD8CB) else Color(0xFF2E2E38), RoundedCornerShape(12.dp))
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (editingCustomText.isEmpty()) {
                                Text("Digite seu texto próprio...", color = tertiaryText, fontSize = 14.sp)
                            }
                            innerTextField()
                        }
                    }
                )
            }
        }
    }
}

// -------------------------------------------------------------
// 3. MODAL: TYPOGRAPHY
// -------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TypographyBottomSheet(
    currentFontType: String,
    customFontPath: String,
    onSelectFontType: (String) -> Unit,
    onImportFont: (Uri) -> Unit,
    onDismiss: () -> Unit,
    isAmoled: Boolean = true,
    isLight: Boolean = false
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val containerBg = when {
        isLight -> Color(0xFFF7F4EB)
        isAmoled -> AmoledBlack
        else -> DarkSurface
    }
    val primaryText = if (isLight) Color(0xFF1C1917) else TextPrimary
    val secondaryText = if (isLight) Color(0xFF78716C) else TextSecondary
    val tertiaryText = if (isLight) Color(0xFFA8A29E) else TextTertiary

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onImportFont(uri)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = containerBg,
        dragHandle = { DragHandleIndicator(isLight = isLight) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "TYPOGRAPHY",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = secondaryText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "APP FONT",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = secondaryText,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )

            // Card Tessera Font
            FontCard(
                title = "Tessera",
                sample = "Aa Bb Cc 0123",
                subtitle = "Space Grotesk — the built-in face",
                fontFamily = FontFamily.Monospace,
                isSelected = currentFontType == "tessera",
                isLight = isLight,
                onClick = { onSelectFontType("tessera") }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Card System Font
            FontCard(
                title = "System",
                sample = "Aa Bb Cc 0123",
                subtitle = "Whatever your phone uses",
                fontFamily = FontFamily.SansSerif,
                isSelected = currentFontType == "system",
                isLight = isLight,
                onClick = { onSelectFontType("system") }
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "YOUR FONTS",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = secondaryText,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )

            if (customFontPath.isNotBlank() && currentFontType == "custom") {
                FontCard(
                    title = "Custom Font",
                    sample = "Aa Bb Cc 0123",
                    subtitle = customFontPath.substringAfterLast("/"),
                    fontFamily = FontFamily.Default,
                    isSelected = true,
                    isLight = isLight,
                    onClick = { onSelectFontType("custom") }
                )
                Spacer(modifier = Modifier.height(8.dp))
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isLight) Color(0xFFEFECE2) else AmoledCardBackground)
                        .border(1.dp, if (isLight) Color(0xFFDDD8CB) else AmoledCardBorder, RoundedCornerShape(16.dp))
                        .padding(vertical = 20.dp, horizontal = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No fonts added yet. Bring your own .ttf or .otf and Tessera will use it everywhere.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                        color = secondaryText,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Botão [+] ADD A FONT
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isLight) Color(0xFFE6E2D6) else Color(0xFF16161D))
                    .border(1.dp, if (isLight) Color(0xFFDDD8CB) else Color(0xFF262632), RoundedCornerShape(14.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { filePickerLauncher.launch(arrayOf("*/*")) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.PostAdd,
                        contentDescription = null,
                        tint = primaryText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ADD A FONT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = primaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Fonts are copied into Tessera and stay on your device. Only .ttf and .otf files work.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
                color = tertiaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun FontCard(
    title: String,
    sample: String,
    subtitle: String,
    fontFamily: FontFamily,
    isSelected: Boolean,
    isLight: Boolean = false,
    onClick: () -> Unit
) {
    val primaryText = if (isLight) Color(0xFF1C1917) else TextPrimary
    val secondaryText = if (isLight) Color(0xFF78716C) else TextSecondary
    val cardBorder = when {
        isSelected && isLight -> BorderStroke(1.dp, Color(0xFF1C1917))
        isSelected -> BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
        isLight -> BorderStroke(1.dp, Color(0xFFDDD8CB))
        else -> BorderStroke(1.dp, AmoledCardBorder)
    }
    val cardBg = when {
        isSelected && isLight -> Color(0xFFE8E4D8)
        isSelected -> Color(0xFF121217)
        isLight -> Color(0xFFEFECE2)
        else -> AmoledCardBackground
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(cardBorder, RoundedCornerShape(16.dp))
            .background(cardBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                    color = primaryText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = sample,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 18.sp,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    color = primaryText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = secondaryText
                )
            }

            if (isSelected) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Selecionado",
                    tint = primaryText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// -------------------------------------------------------------
// 4. MODAL: FORMA DOS ÍCONES (CARROSSEL HORIZONTAL)
// -------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconShapeBottomSheet(
    currentShape: String,
    onSelectShape: (String) -> Unit,
    onDismiss: () -> Unit,
    isAmoled: Boolean = true,
    isLight: Boolean = false
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val containerBg = when {
        isLight -> Color(0xFFF7F4EB)
        isAmoled -> AmoledBlack
        else -> DarkSurface
    }
    val primaryText = if (isLight) Color(0xFF1C1917) else TextPrimary
    val secondaryText = if (isLight) Color(0xFF78716C) else TextSecondary

    val shapes = listOf(
        "CIRCLE" to "Círculo",
        "CYLINDER" to "Cilindro",
        "RECTANGLE" to "Retângulo",
        "LOSANGO" to "Losango",
        "SQUIRCLE" to "Squircle",
        "SQUARE" to "Quadrado",
        "DEFAULT" to "Padrão"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = containerBg,
        dragHandle = { DragHandleIndicator(isLight = isLight) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 36.dp)
        ) {
            Text(
                text = "FORMA DOS ÍCONES",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = secondaryText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                shapes.forEach { (shapeKey, shapeLabel) ->
                    val isSelected = currentShape.equals(shapeKey, ignoreCase = true)
                    val shapeBorder = when {
                        isSelected && isLight -> BorderStroke(2.dp, Color(0xFF1C1917))
                        isSelected -> BorderStroke(2.dp, Color.White)
                        isLight -> BorderStroke(1.dp, Color(0xFFDDD8CB))
                        else -> BorderStroke(1.dp, AmoledCardBorder)
                    }
                    val shapeBg = when {
                        isSelected && isLight -> Color(0xFFDDD8CB)
                        isSelected -> Color(0xFF26262E)
                        isLight -> Color(0xFFEFECE2)
                        else -> Color(0xFF16161B)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    onSelectShape(shapeKey)
                                    onDismiss()
                                }
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(
                                    when (shapeKey) {
                                        "CIRCLE" -> CircleShape
                                        "CYLINDER" -> RoundedCornerShape(28.dp)
                                        "RECTANGLE" -> RoundedCornerShape(16.dp)
                                        "SQUIRCLE" -> RoundedCornerShape(22.dp)
                                        "SQUARE" -> RoundedCornerShape(6.dp)
                                        else -> RoundedCornerShape(20.dp)
                                    }
                                )
                                .border(
                                    border = shapeBorder,
                                    shape = when (shapeKey) {
                                        "CIRCLE" -> CircleShape
                                        "CYLINDER" -> RoundedCornerShape(28.dp)
                                        "RECTANGLE" -> RoundedCornerShape(16.dp)
                                        "SQUIRCLE" -> RoundedCornerShape(22.dp)
                                        "SQUARE" -> RoundedCornerShape(6.dp)
                                        else -> RoundedCornerShape(20.dp)
                                    }
                                )
                                .background(shapeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            ShapeGlyphVisual(shapeKey = shapeKey, isLight = isLight)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = shapeLabel,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            ),
                            color = if (isSelected) primaryText else secondaryText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShapeGlyphVisual(shapeKey: String, isLight: Boolean = false) {
    val glyphStroke = if (isLight) Color(0xFF1C1917).copy(alpha = 0.8f) else Color.White.copy(alpha = 0.8f)
    when (shapeKey) {
        "CIRCLE" -> {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, glyphStroke, CircleShape)
            )
        }
        "CYLINDER" -> {
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(38.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .border(1.5.dp, glyphStroke, RoundedCornerShape(13.dp))
            )
        }
        "RECTANGLE" -> {
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(36.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(1.5.dp, glyphStroke, RoundedCornerShape(6.dp))
            )
        }
        "LOSANGO" -> {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .rotate(45f)
                    .clip(RoundedCornerShape(4.dp))
                    .border(1.5.dp, glyphStroke, RoundedCornerShape(4.dp))
            )
        }
        "SQUIRCLE" -> {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.5.dp, glyphStroke, RoundedCornerShape(10.dp))
            )
        }
        "SQUARE" -> {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .border(1.5.dp, glyphStroke, RoundedCornerShape(2.dp))
            )
        }
        else -> {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.5.dp, glyphStroke, RoundedCornerShape(8.dp))
            )
        }
    }
}

// -------------------------------------------------------------
// 5. MODAL: PACOTE DE ÍCONES (CARROSSEL HORIZONTAL)
// -------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconPackBottomSheet(
    selectedPack: String?,
    installedPacks: List<IconPackInfo>,
    onSelectPack: (String?) -> Unit,
    onDismiss: () -> Unit,
    isAmoled: Boolean = true,
    isLight: Boolean = false
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val containerBg = when {
        isLight -> Color(0xFFF7F4EB)
        isAmoled -> AmoledBlack
        else -> DarkSurface
    }
    val primaryText = if (isLight) Color(0xFF1C1917) else TextPrimary
    val secondaryText = if (isLight) Color(0xFF78716C) else TextSecondary

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = containerBg,
        dragHandle = { DragHandleIndicator(isLight = isLight) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 36.dp)
        ) {
            Text(
                text = "PACOTE DE ÍCONES",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = secondaryText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Opção Padrão (Sem pacote)
                val isDefaultSelected = selectedPack == null
                val defaultBorder = when {
                    isDefaultSelected && isLight -> BorderStroke(2.dp, Color(0xFF1C1917))
                    isDefaultSelected -> BorderStroke(2.dp, Color.White)
                    isLight -> BorderStroke(1.dp, Color(0xFFDDD8CB))
                    else -> BorderStroke(1.dp, AmoledCardBorder)
                }
                val defaultBg = when {
                    isDefaultSelected && isLight -> Color(0xFFDDD8CB)
                    isDefaultSelected -> Color(0xFF26262E)
                    isLight -> Color(0xFFEFECE2)
                    else -> Color(0xFF141418)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            onSelectPack(null)
                            onDismiss()
                        }
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(defaultBorder, RoundedCornerShape(22.dp))
                            .background(defaultBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "Padrão",
                            tint = primaryText,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Padrão",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (isDefaultSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 13.sp
                        ),
                        color = if (isDefaultSelected) primaryText else secondaryText
                    )
                }

                // Pacotes Instalados
                installedPacks.forEach { pack ->
                    val isSelected = selectedPack == pack.packageName
                    val packBorder = when {
                        isSelected && isLight -> BorderStroke(2.dp, Color(0xFF1C1917))
                        isSelected -> BorderStroke(2.dp, Color.White)
                        isLight -> BorderStroke(1.dp, Color(0xFFDDD8CB))
                        else -> BorderStroke(1.dp, AmoledCardBorder)
                    }
                    val packBg = when {
                        isSelected && isLight -> Color(0xFFDDD8CB)
                        isSelected -> Color(0xFF26262E)
                        isLight -> Color(0xFFEFECE2)
                        else -> Color(0xFF141418)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(84.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    onSelectPack(pack.packageName)
                                    onDismiss()
                                }
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .border(packBorder, RoundedCornerShape(22.dp))
                                .background(packBg),
                            contentAlignment = Alignment.Center
                        ) {
                            if (pack.icon != null) {
                                Image(
                                    bitmap = pack.icon.toBitmap().asImageBitmap(),
                                    contentDescription = pack.label,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = pack.label,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 12.sp
                            ),
                            color = if (isSelected) primaryText else secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DragHandleIndicator(isLight: Boolean = false) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(if (isLight) Color(0xFFDDD8CB) else Color(0xFF383842))
        )
    }
}

// -------------------------------------------------------------
// 7. MODAL: ESTILO DO RELÓGIO DA HOME (EDITORIAL CLOCKS)
// -------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeClockStyleBottomSheet(
    currentStyle: String,
    formattedTime: String,
    formattedDate: String,
    accentColor: Color,
    hasProAccess: Boolean,
    onSelectStyle: (String) -> Unit,
    onRequirePro: (featureName: String, onAllowed: () -> Unit) -> Unit,
    onDismiss: () -> Unit,
    isAmoled: Boolean = true,
    isLight: Boolean = false
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val containerBg = when {
        isLight -> Color(0xFFF7F4EB)
        isAmoled -> AmoledBlack
        else -> DarkSurface
    }
    val primaryText = if (isLight) Color(0xFF1C1917) else TextPrimary
    val secondaryText = if (isLight) Color(0xFF78716C) else TextSecondary
    val normalizedCurrent = remember(currentStyle) { HomeClockCatalog.normalize(currentStyle) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = containerBg,
        dragHandle = { DragHandleIndicator(isLight = isLight) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "ESTILO DO RELÓGIO DA HOME",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = secondaryText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
            ) {
                items(HomeClockCatalog.options, key = { it.key }) { option ->
                    ClockPreviewCard(
                        option = option,
                        isSelected = normalizedCurrent == option.key,
                        formattedTime = formattedTime,
                        formattedDate = formattedDate,
                        accentColor = accentColor,
                        hasProAccess = hasProAccess,
                        isLight = isLight,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onClick = {
                            if (option.isPro && !hasProAccess) {
                                onRequirePro("Relógio ${option.title}") {
                                    onSelectStyle(option.key)
                                    onDismiss()
                                }
                            } else {
                                onSelectStyle(option.key)
                                onDismiss()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ClockPreviewCard(
    option: HomeClockOption,
    isSelected: Boolean,
    formattedTime: String,
    formattedDate: String,
    accentColor: Color,
    hasProAccess: Boolean,
    isLight: Boolean,
    primaryText: Color,
    secondaryText: Color,
    onClick: () -> Unit
) {
    val cardBg = when {
        isLight -> Color(0xFFEFECE2)
        else -> Color(0xFF15151B)
    }
    val previewBg = when {
        isLight -> Color(0xFFE6E1D3)
        else -> Color(0xFF0C0C10)
    }
    val borderColor = when {
        isSelected -> accentColor
        isLight -> Color(0x18000000)
        else -> Color(0x14FFFFFF)
    }
    val previewScale = when (option.key) {
        HomeClockCatalog.MONOLITH -> 0.52f
        HomeClockCatalog.OUTLINE_GIANT -> 0.48f
        HomeClockCatalog.DAY_ARC, HomeClockCatalog.ANALOG_HALO -> 0.52f
        HomeClockCatalog.FLIP -> 0.50f
        HomeClockCatalog.WORD_CLOCK -> 0.52f
        HomeClockCatalog.NOTHING_DOT -> 0.54f
        else -> 0.58f
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor), RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(previewBg),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .wrapContentSize(unbounded = true)
                    .graphicsLayer {
                        scaleX = previewScale
                        scaleY = previewScale
                    },
                contentAlignment = Alignment.Center
            ) {
                ClockFace(
                    clockStyle = option.key,
                    formattedTime = formattedTime,
                    formattedDate = formattedDate,
                    accentColor = accentColor,
                    isLightMode = isLight
                )
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Selecionado",
                        tint = if (accentColor.luminance() > 0.5f) Color.Black else Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = option.title,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = if (isSelected) primaryText else secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            ClockTierBadge(
                isPro = option.isPro,
                hasProAccess = hasProAccess,
                accentColor = accentColor,
                isLight = isLight
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = option.description,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, lineHeight = 13.sp),
            color = secondaryText.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// -------------------------------------------------------------
// 8. MODAL: COR DE DESTAQUE (ACCENT POP)
// -------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccentColorBottomSheet(
    currentColorName: String,
    onSelectColor: (String) -> Unit,
    onDismiss: () -> Unit,
    isAmoled: Boolean = true,
    isLight: Boolean = false
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val containerBg = when {
        isLight -> Color(0xFFF7F4EB)
        isAmoled -> AmoledBlack
        else -> DarkSurface
    }
    val primaryText = if (isLight) Color(0xFF1C1917) else TextPrimary
    val secondaryText = if (isLight) Color(0xFF78716C) else TextSecondary

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = containerBg,
        dragHandle = { DragHandleIndicator(isLight = isLight) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp)
        ) {
            Text(
                text = "COR DE DESTAQUE (ACCENT POP)",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = secondaryText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            com.tessera.launcher.ui.theme.ACCENT_COLOR_OPTIONS.forEach { option ->
                val isSelected = currentColorName.equals(option.id, ignoreCase = true)
                val selectedBg = when {
                    isSelected && isLight -> Color(0xFFEFECE2)
                    isSelected -> Color(0xFF1E1E26)
                    else -> Color.Transparent
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(selectedBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                onSelectColor(option.id)
                                onDismiss()
                            }
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(option.color)
                            .border(BorderStroke(1.dp, if (isLight) Color(0x33000000) else Color(0x33FFFFFF)), CircleShape)
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Text(
                        text = option.displayName,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) primaryText else secondaryText,
                        modifier = Modifier.weight(1f)
                    )

                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "Selecionado",
                            tint = option.color,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
