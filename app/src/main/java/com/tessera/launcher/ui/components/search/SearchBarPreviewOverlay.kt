package com.tessera.launcher.ui.components.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.tessera.launcher.ui.components.SearchMorphingDock
import com.tessera.launcher.ui.components.clock.ClockTierBadge
import com.tessera.launcher.ui.theme.TextPrimary
import com.tessera.launcher.ui.theme.TextSecondary
import kotlin.math.absoluteValue

/**
 * Modo preview in-place sobre a Home ao pressionar e segurar a barra de pesquisa.
 * Permite deslizar entre todos os estilos (FREE e PRO), vê-los ao vivo e aplicar ou desbloquear.
 */
@Composable
fun SearchBarPreviewOverlay(
    isOpen: Boolean,
    currentStyle: String,
    searchBarTextType: String,
    searchBarCustomText: String,
    currentTime: String,
    isLiquidGlass: Boolean,
    isAmoledMode: Boolean,
    isLightMode: Boolean,
    searchBarOpacity: Int,
    accentColor: Color,
    hasProAccess: Boolean,
    onApplyStyle: (String) -> Unit,
    onRequirePro: (featureName: String, onAllowed: () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = isOpen,
        enter = fadeIn() + scaleIn(initialScale = 0.94f),
        exit = fadeOut() + scaleOut(targetScale = 0.94f)
    ) {
        BackHandler(onBack = onDismiss)

        val options = SearchBarStyleCatalog.options
        val normalizedCurrent = remember(currentStyle) { SearchBarStyleCatalog.normalize(currentStyle) }
        val initialPage = remember(normalizedCurrent) { SearchBarStyleCatalog.indexOf(normalizedCurrent) }
        val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { options.size })
        val dummyFocusRequester = remember { FocusRequester() }

        val backdropColor = if (isLightMode) Color(0xEAF5F2E8) else Color(0xDE060609)
        val primaryText = if (isLightMode) Color(0xFF1C1917) else TextPrimary
        val secondaryText = if (isLightMode) Color(0xFF57534E) else TextSecondary
        val cardSurface = if (isLightMode) Color(0xFFF7F4EB) else Color(0xFF111116)
        val cardBorder = if (isLightMode) Color(0x1A000000) else Color(0x1CFFFFFF)

        val activeOption = options[pagerState.currentPage]
        val isCurrentApplied = activeOption.key == normalizedCurrent
        val isLocked = activeOption.isPro && !hasProAccess

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backdropColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Topo: título + fechar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PREVIEW DA BARRA DE PESQUISA",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp
                        ),
                        color = secondaryText
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isLightMode) Color(0x14000000) else Color(0x1FFFFFFF))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Fechar preview",
                            tint = primaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Centro: Pager com a barra ao vivo
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    contentPadding = PaddingValues(horizontal = 28.dp),
                    pageSpacing = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { pageIndex ->
                    val option = options[pageIndex]
                    val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                    val cardScale = lerp(1f, 0.88f, pageOffset)
                    val cardAlpha = lerp(1f, 0.45f, pageOffset)
                    val isPageSelected = option.key == normalizedCurrent

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = cardScale
                                scaleY = cardScale
                                alpha = cardAlpha
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(26.dp))
                                .background(cardSurface)
                                .border(
                                    BorderStroke(
                                        width = if (isPageSelected) 1.5.dp else 1.dp,
                                        color = if (isPageSelected) accentColor else cardBorder
                                    ),
                                    RoundedCornerShape(26.dp)
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {}
                                )
                                .padding(horizontal = 18.dp, vertical = 18.dp)
                        ) {
                            ClockTierBadge(
                                isPro = option.isPro,
                                hasProAccess = hasProAccess,
                                accentColor = accentColor,
                                isLight = isLightMode,
                                modifier = Modifier.align(Alignment.TopEnd)
                            )

                            SearchMorphingDock(
                                isExpanded = true,
                                searchQuery = "",
                                onQueryChange = {},
                                onExpandClick = {},
                                onOpenSettings = {},
                                focusRequester = dummyFocusRequester,
                                searchBarStyle = option.key,
                                searchBarTextType = searchBarTextType,
                                searchBarCustomText = searchBarCustomText,
                                currentTime = currentTime,
                                isLiquidGlass = isLiquidGlass,
                                isAmoledMode = isAmoledMode,
                                isLightMode = isLightMode,
                                searchBarOpacity = searchBarOpacity,
                                isGeminiGlowEnabled = false,
                                showAiAssistant = false,
                                accentColor = accentColor,
                                isPreviewMode = true,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }

                // Rodapé: nome, descrição, dots e botão principal
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = activeOption.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp
                            ),
                            color = primaryText
                        )
                        ClockTierBadge(
                            isPro = activeOption.isPro,
                            hasProAccess = hasProAccess,
                            accentColor = accentColor,
                            isLight = isLightMode
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = activeOption.description,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = secondaryText,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        options.forEachIndexed { index, _ ->
                            val selected = index == pagerState.currentPage
                            Box(
                                modifier = Modifier
                                    .height(5.dp)
                                    .width(if (selected) 16.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) accentColor else secondaryText.copy(alpha = 0.35f))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    val ctaContentColor = if (accentColor.luminance() > 0.5f) Color(0xFF111111) else Color.White
                    Button(
                        onClick = {
                            if (isLocked) {
                                onRequirePro("Barra ${activeOption.title}") {
                                    onApplyStyle(activeOption.key)
                                    onDismiss()
                                }
                            } else {
                                onApplyStyle(activeOption.key)
                                onDismiss()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCurrentApplied && !isLocked) {
                                if (isLightMode) Color(0x18000000) else Color(0x22FFFFFF)
                            } else accentColor,
                            contentColor = if (isCurrentApplied && !isLocked) primaryText else ctaContentColor
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (isLocked) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Desbloquear com Pro",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        } else if (isCurrentApplied) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Estilo atual",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        } else {
                            Text(
                                text = "Aplicar estilo",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}
