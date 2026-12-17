package com.tessera.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tessera.launcher.ui.components.search.SearchBarStyleCatalog
import com.tessera.launcher.ui.theme.AmoledCardBackground
import com.tessera.launcher.ui.theme.AmoledCardBorder
import com.tessera.launcher.ui.theme.DarkSurface
import com.tessera.launcher.ui.theme.DarkSurfaceBorder
import com.tessera.launcher.ui.theme.DarkSurfaceBorderHover
import com.tessera.launcher.ui.theme.LightCardBackground
import com.tessera.launcher.ui.theme.LightCardBorder
import com.tessera.launcher.ui.theme.appleLiquidGlassBorderBrush
import com.tessera.launcher.ui.theme.appleLiquidGlassLensBorderBrush
import com.tessera.launcher.ui.theme.appleLiquidGlassLensBrush
import com.tessera.launcher.ui.theme.appleLiquidGlassSheenBrush
import com.tessera.launcher.ui.theme.appleLiquidGlassSurfaceBrush
import com.tessera.launcher.ui.theme.lightLiquidGlassBorderBrush
import com.tessera.launcher.ui.theme.lightLiquidGlassSheenBrush
import com.tessera.launcher.ui.theme.lightLiquidGlassSurfaceBrush
import com.tessera.launcher.ui.theme.liquidGlassBorderBrush
import com.tessera.launcher.ui.theme.liquidGlassSheenBrush
import com.tessera.launcher.ui.theme.liquidGlassSurfaceBrush
import com.tessera.launcher.ui.theme.LightTextPrimary
import com.tessera.launcher.ui.theme.PillShape
import com.tessera.launcher.ui.theme.TextPrimary
import com.tessera.launcher.ui.theme.TextSecondary
import com.tessera.launcher.ui.theme.TextTertiary
import com.tessera.launcher.ui.theme.tokens.Tessera
import java.util.Calendar

@Composable
fun SearchMorphingDock(
    isExpanded: Boolean,
    searchQuery: String,
    onQueryChange: (String) -> Unit,
    onExpandClick: () -> Unit,
    onOpenSettings: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    searchBarStyle: String = "split_pill",
    searchBarTextType: String = "app_name",
    searchBarCustomText: String = "Tessera...",
    currentTime: String = "",
    isLiquidGlass: Boolean = true,
    isAmoledMode: Boolean = true,
    isLightMode: Boolean = false,
    searchBarOpacity: Int = 100,
    isGeminiGlowEnabled: Boolean = true,
    showAiAssistant: Boolean = false,
    accentColor: Color = Color.White,
    onLongPress: (() -> Unit)? = null,
    isPreviewMode: Boolean = false,
    showVoiceAssistant: Boolean = false,
    onVoiceAssistantClick: () -> Unit = {},
    onAiSearchClick: () -> Unit = {},
    onSearchSubmit: (String) -> Unit = {}
) {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val effectiveGeminiGlow = showAiAssistant && isGeminiGlowEnabled && !isPreviewMode

    val normalizedStyle = remember(searchBarStyle) { SearchBarStyleCatalog.normalize(searchBarStyle) }
    val isSplit = normalizedStyle.startsWith("split_")
    val isMinimalLine = normalizedStyle == SearchBarStyleCatalog.MINIMAL_LINE
    val isFloatingGlass = normalizedStyle == SearchBarStyleCatalog.FLOATING_GLASS
    val isNothingDot = normalizedStyle == SearchBarStyleCatalog.NOTHING_DOT
    val isEditorialMono = normalizedStyle == SearchBarStyleCatalog.EDITORIAL_MONO
    val isAccentGlow = normalizedStyle == SearchBarStyleCatalog.ACCENT_GLOW

    val hasCustomAccent = accentColor != Color.White &&
        accentColor != Color(0xFF111827) &&
        accentColor != Color(0xFF334155) &&
        accentColor != Color(0xFF1C1917)
    val resolvedAccent = if (hasCustomAccent) accentColor else if (isLightMode) Color(0xFF1C1917) else Color.White
    val nothingLedColor = if (hasCustomAccent) accentColor else Color(0xFFFF3B30)

    var textFieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = searchQuery,
                selection = TextRange(searchQuery.length)
            )
        )
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery != textFieldValue.text) {
            textFieldValue = TextFieldValue(
                text = searchQuery,
                selection = TextRange(searchQuery.length)
            )
        }
    }

    val dockShape = when (normalizedStyle) {
        SearchBarStyleCatalog.ROUNDED,
        SearchBarStyleCatalog.SPLIT_ROUNDED -> RoundedCornerShape(16.dp)
        SearchBarStyleCatalog.NOTHING_DOT -> RoundedCornerShape(18.dp)
        SearchBarStyleCatalog.SQUARE,
        SearchBarStyleCatalog.SPLIT_SQUARE -> RoundedCornerShape(4.dp)
        SearchBarStyleCatalog.EDITORIAL_MONO -> RoundedCornerShape(10.dp)
        SearchBarStyleCatalog.MINIMAL_LINE -> RoundedCornerShape(14.dp)
        else -> Tessera.shapes.pill
    }
    val buttonShape = when (normalizedStyle) {
        SearchBarStyleCatalog.SPLIT_ROUNDED -> RoundedCornerShape(16.dp)
        SearchBarStyleCatalog.SPLIT_SQUARE -> RoundedCornerShape(4.dp)
        else -> Tessera.shapes.full
    }

    val opacityFraction = (searchBarOpacity.coerceIn(0, 100) / 100f)
    val hasOpaqueEditorialSurface = isEditorialMono || isNothingDot
    val shouldUseLiquidGlass = (isLiquidGlass || opacityFraction < 0.98f || isFloatingGlass || isAccentGlow) &&
        !isMinimalLine && !hasOpaqueEditorialSurface

    // Borda moderna com gradiente sutil de luz física especular
    val modernSpecularBorder = remember(isLightMode, opacityFraction) {
        if (isLightMode) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = (0.80f * opacityFraction).coerceIn(0.20f, 0.95f)),
                    Color(0x22000000).copy(alpha = (0.25f * opacityFraction).coerceIn(0.05f, 0.35f))
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = (0.32f * opacityFraction).coerceIn(0.10f, 0.40f)),
                    Color.White.copy(alpha = (0.06f * opacityFraction).coerceIn(0.02f, 0.12f))
                )
            )
        }
    }

    val dockBorder: BorderStroke? = when {
        isMinimalLine -> null
        effectiveGeminiGlow && isExpanded -> {
            val infiniteTransition = rememberInfiniteTransition(label = "phone_ai_glow")
            val aiGlowAngle by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 3500, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "ai_glow_rotation"
            )
            val rad = Math.toRadians(aiGlowAngle.toDouble())
            val cosVal = Math.cos(rad).toFloat()
            val sinVal = Math.sin(rad).toFloat()
            val aiBorderBrush = remember(aiGlowAngle, isLightMode) {
                Brush.linearGradient(
                    colors = if (isLightMode) com.tessera.launcher.ui.theme.PhoneAiLightGlowColors
                    else com.tessera.launcher.ui.theme.PhoneAiWhiteGlowColors,
                    start = Offset(x = 500f * (1f - cosVal), y = 200f * (1f - sinVal)),
                    end = Offset(x = 500f * (1f + cosVal), y = 200f * (1f + sinVal))
                )
            }
            BorderStroke(0.8.dp, aiBorderBrush)
        }
        isAccentGlow -> BorderStroke(
            1.4.dp,
            Brush.horizontalGradient(
                listOf(
                    resolvedAccent.copy(alpha = 0.35f),
                    resolvedAccent.copy(alpha = 0.95f),
                    resolvedAccent.copy(alpha = 0.35f)
                )
            )
        )
        isNothingDot -> BorderStroke(
            1.dp,
            if (isLightMode) Color(0x281C1917) else Color(0x2AFFFFFF)
        )
        isEditorialMono -> BorderStroke(
            1.15.dp,
            if (isLightMode) Color(0x361C1917) else Color(0x3CFFFFFF)
        )
        isFloatingGlass -> BorderStroke(
            1.1.dp,
            appleLiquidGlassBorderBrush(isLightMode = isLightMode, alphaFactor = (opacityFraction * 1.15f).coerceIn(0.45f, 1f))
        )
        shouldUseLiquidGlass -> BorderStroke(
            0.75.dp,
            appleLiquidGlassBorderBrush(isLightMode = isLightMode, alphaFactor = opacityFraction)
        )
        else -> BorderStroke(0.5.dp, modernSpecularBorder)
    }

    val dockBgModifier = when {
        isMinimalLine -> Modifier.background(
            Brush.verticalGradient(
                if (isLightMode) {
                    listOf(
                        Color(0xFFFFFFFF).copy(alpha = (0.48f * opacityFraction).coerceAtLeast(0.32f)),
                        Color(0xFFF5F2E8).copy(alpha = (0.68f * opacityFraction).coerceAtLeast(0.46f))
                    )
                } else {
                    listOf(
                        Color(0xFF1A1A22).copy(alpha = (0.34f * opacityFraction).coerceAtLeast(0.24f)),
                        Color(0xFF0C0C11).copy(alpha = (0.58f * opacityFraction).coerceAtLeast(0.42f))
                    )
                }
            )
        )
        isEditorialMono -> Modifier.background(
            if (isLightMode) {
                Color(0xFFFAF7EE).copy(alpha = opacityFraction.coerceAtLeast(0.84f))
            } else {
                Color(0xFF0B0B0F).copy(alpha = opacityFraction.coerceAtLeast(0.84f))
            }
        )
        isNothingDot -> Modifier.background(
            if (isLightMode) {
                Color(0xFFF2EFE5).copy(alpha = opacityFraction.coerceAtLeast(0.82f))
            } else {
                Color(0xFF0F0F14).copy(alpha = opacityFraction.coerceAtLeast(0.82f))
            }
        )
        isAccentGlow -> Modifier.background(
            Brush.verticalGradient(
                if (isLightMode) {
                    listOf(
                        Color(0xFFF9F8F4).copy(alpha = (0.90f * opacityFraction).coerceAtLeast(0.55f)),
                        resolvedAccent.copy(alpha = 0.08f)
                    )
                } else {
                    listOf(
                        Color(0xFF181820).copy(alpha = (0.86f * opacityFraction).coerceAtLeast(0.55f)),
                        Color(0xFF0C0C11).copy(alpha = (0.92f * opacityFraction).coerceAtLeast(0.60f))
                    )
                }
            )
        )
        shouldUseLiquidGlass -> Modifier.background(
            appleLiquidGlassSurfaceBrush(
                isLightMode = isLightMode,
                isAmoledMode = isAmoledMode,
                alphaFactor = if (isFloatingGlass) (opacityFraction * 0.90f).coerceAtLeast(0.48f) else opacityFraction
            )
        )
        isAmoledMode -> Modifier.background(
            Brush.verticalGradient(listOf(AmoledCardBackground, Color(0xFF070709)))
        )
        isLightMode -> Modifier.background(
            Brush.verticalGradient(listOf(Color(0xFFFAF8F2), Color(0xFFEFECE2)))
        )
        else -> Modifier.background(
            Brush.verticalGradient(listOf(Color(0xFF16161D), Color(0xFF0F0F14)))
        )
    }

    val shadowElevation = when {
        isMinimalLine -> 0.dp
        isFloatingGlass -> (16.dp * opacityFraction).coerceAtLeast(6.dp)
        isAccentGlow -> (12.dp * opacityFraction).coerceAtLeast(4.dp)
        else -> 10.dp * opacityFraction
    }
    val shadowAmbientColor = when {
        isMinimalLine -> Color.Transparent
        isAccentGlow -> resolvedAccent.copy(alpha = 0.30f)
        isLightMode -> Color(0x14000000)
        else -> Color.Black.copy(alpha = 0.25f * opacityFraction)
    }
    val shadowSpotColor = when {
        isMinimalLine -> Color.Transparent
        isAccentGlow -> resolvedAccent.copy(alpha = 0.42f)
        opacityFraction < 0.95f -> Color.Transparent
        isLightMode -> Color(0x22000000)
        else -> Color.Black.copy(alpha = 0.45f)
    }

    val useWhiteTextOnLowOpacityLight = isLightMode && opacityFraction < 0.35f && !hasOpaqueEditorialSurface && !isMinimalLine
    val dockTextPrimary = if (isLightMode) {
        if (useWhiteTextOnLowOpacityLight) Color.White else LightTextPrimary
    } else {
        TextPrimary
    }
    val dockPlaceholderColor = if (isLightMode) {
        if (useWhiteTextOnLowOpacityLight) Color(0xCCFFFFFF) else Color(0xFF6B7280)
    } else {
        Color(0xFF7A7A86)
    }
    val dockIconTint = when {
        isAccentGlow && hasCustomAccent -> resolvedAccent
        isLightMode -> if (useWhiteTextOnLowOpacityLight) Color.White else Color(0xFF292524)
        else -> Color(0xFFA1A1AA)
    }
    val dockGearTint = when {
        isAccentGlow && hasCustomAccent -> resolvedAccent.copy(alpha = 0.92f)
        isLightMode -> if (useWhiteTextOnLowOpacityLight) Color.White else Color(0xFF44403C)
        else -> Color(0xFFA1A1AA)
    }
    val dockCursorBrush = SolidColor(if (isLightMode && !useWhiteTextOnLowOpacityLight) Color.Black else Color.White)
    val dockFontFamily = if (isNothingDot || isEditorialMono) FontFamily.Monospace else FontFamily.SansSerif

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> "Bom dia!"
            in 12..17 -> "Boa tarde!"
            else -> "Boa noite!"
        }
    }

    val placeholderText = when (searchBarTextType) {
        "app_name" -> "Pesquisar..."
        "current_time" -> if (currentTime.isNotBlank()) currentTime else "09:41"
        "greeting" -> greeting
        "custom" -> searchBarCustomText.ifBlank { "Pesquisar..." }
        else -> "Pesquisar..."
    }

    val maxExpandedWidth = if (isSplit) screenWidth - 94.dp else screenWidth - 32.dp
    val targetWidth = if (isExpanded) maxExpandedWidth else 56.dp
    val animatedWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = Tessera.motion.springSpatialDp,
        label = "dock_width"
    )
    val expandProgress by animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = Tessera.motion.springSpatial,
        label = "expand_progress"
    )

    val dockInteractionSource = remember { MutableInteractionSource() }
    val isDockPressed by dockInteractionSource.collectIsPressedAsState()
    val dockScale by animateFloatAsState(
        targetValue = if (isDockPressed && !isPreviewMode) 0.94f else 1f,
        animationSpec = Tessera.motion.springPress,
        label = "dock_press_scale"
    )

    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val longPressDetector = if (!isPreviewMode) {
        Modifier.pointerInput(Unit) {
            val touchSlop = viewConfiguration.touchSlop
            val longPressTimeout = viewConfiguration.longPressTimeoutMillis
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (currentOnLongPress == null) return@awaitEachGesture

                val startPos = down.position
                var canceled = false
                val completedNormally = withTimeoutOrNull(longPressTimeout) {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.count { it.pressed } > 1) {
                            canceled = true
                            return@withTimeoutOrNull true
                        }
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed || change.changedToUpIgnoreConsumed()) {
                            canceled = true
                            return@withTimeoutOrNull true
                        }
                        if ((change.position - startPos).getDistance() > touchSlop) {
                            canceled = true
                            return@withTimeoutOrNull true
                        }
                    }
                    true
                }

                val longPressed = completedNormally == null && !canceled && currentOnLongPress != null
                if (longPressed) {
                    currentOnLongPress?.invoke()
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { it.consume() }
                        if (event.changes.none { it.pressed }) break
                    }
                }
            }
        }
    } else Modifier

    val dockHeight = if (isPreviewMode) 48.dp else 54.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isPreviewMode) Modifier else Modifier.padding(bottom = 12.dp))
            .then(longPressDetector),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = if (isPreviewMode) Modifier.fillMaxWidth() else Modifier
        ) {
            // Container Central da Doca com Morphing Contínuo e Aura de Blur
            Box(
                contentAlignment = Alignment.Center,
                modifier = if (isPreviewMode) {
                    if (isSplit) Modifier.weight(1f) else Modifier.fillMaxWidth()
                } else Modifier
            ) {
                // Aura de Blur Óptico Fosco / Halo Luminoso
                if (!isMinimalLine && (!isPreviewMode || isAccentGlow)) {
                    Box(
                        modifier = Modifier
                            .then(
                                if (isPreviewMode) Modifier.fillMaxWidth().height(54.dp)
                                else Modifier.width(animatedWidth + 10.dp).height(60.dp)
                            )
                            .graphicsLayer {
                                scaleX = dockScale
                                scaleY = dockScale
                            }
                            .blur(
                                radius = if (isAccentGlow) 18.dp else 16.dp,
                                edgeTreatment = BlurredEdgeTreatment.Unbounded
                            )
                            .background(
                                color = when {
                                    isAccentGlow -> resolvedAccent.copy(
                                        alpha = (if (hasCustomAccent) 0.34f else 0.20f) * opacityFraction.coerceAtLeast(0.6f)
                                    )
                                    isLightMode -> Color.White.copy(alpha = 0.50f * opacityFraction)
                                    else -> Color.Black.copy(alpha = 0.75f * opacityFraction)
                                },
                                shape = dockShape
                            )
                    )
                }

                Box(
                    modifier = Modifier
                        .then(if (isPreviewMode) Modifier.fillMaxWidth() else Modifier.width(animatedWidth))
                        .height(dockHeight)
                        .graphicsLayer {
                            scaleX = dockScale
                            scaleY = dockScale
                        }
                        .then(
                            if (shadowElevation > 0.dp && !isPreviewMode) {
                                Modifier.shadow(
                                    elevation = shadowElevation,
                                    shape = dockShape,
                                    ambientColor = shadowAmbientColor,
                                    spotColor = shadowSpotColor
                                )
                            } else Modifier
                        )
                        .clip(dockShape)
                        .then(dockBgModifier)
                        .then(if (dockBorder != null) Modifier.border(dockBorder, dockShape) else Modifier)
                        .drawBehind {
                            when {
                                isMinimalLine -> {
                                    val lineY = size.height - 1.5.dp.toPx()
                                    val insetX = 10.dp.toPx()
                                    val lineColor = if (hasCustomAccent) resolvedAccent else dockTextPrimary
                                    drawLine(
                                        brush = Brush.horizontalGradient(
                                            listOf(
                                                lineColor.copy(alpha = 0.15f),
                                                lineColor.copy(alpha = if (hasCustomAccent) 0.95f else 0.78f),
                                                lineColor.copy(alpha = 0.15f)
                                            )
                                        ),
                                        start = Offset(insetX, lineY),
                                        end = Offset(size.width - insetX, lineY),
                                        strokeWidth = 2.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }
                                isNothingDot -> {
                                    val pitch = 7.dp.toPx()
                                    val radius = 0.95.dp.toPx()
                                    val dotColor = if (isLightMode) Color(0x161C1917) else Color(0x16FFFFFF)
                                    var y = pitch * 0.65f
                                    while (y < size.height - pitch * 0.4f) {
                                        var x = pitch * 0.75f
                                        while (x < size.width - pitch * 0.4f) {
                                            drawCircle(
                                                color = dotColor,
                                                radius = radius,
                                                center = Offset(x, y)
                                            )
                                            x += pitch
                                        }
                                        y += pitch
                                    }
                                }
                                isFloatingGlass -> {
                                    val insetPx = 2.5.dp.toPx()
                                    val innerCorner = (size.height - insetPx * 2f) / 2f
                                    drawRoundRect(
                                        color = Color.White.copy(alpha = if (isLightMode) 0.55f else 0.16f),
                                        topLeft = Offset(insetPx, insetPx),
                                        size = androidx.compose.ui.geometry.Size(
                                            width = (size.width - insetPx * 2f).coerceAtLeast(0f),
                                            height = (size.height - insetPx * 2f).coerceAtLeast(0f)
                                        ),
                                        cornerRadius = CornerRadius(innerCorner, innerCorner),
                                        style = Stroke(width = 0.65.dp.toPx())
                                    )
                                }
                                isEditorialMono -> {
                                    val pad = 4.5.dp.toPx()
                                    val tick = 5.5.dp.toPx()
                                    val tickColor = if (hasCustomAccent) {
                                        resolvedAccent.copy(alpha = 0.75f)
                                    } else if (isLightMode) {
                                        Color(0x661C1917)
                                    } else {
                                        Color(0x66FFFFFF)
                                    }
                                    val stroke = 1.dp.toPx()
                                    // Top-left & bottom-right micro-marcas editoriais
                                    drawLine(tickColor, Offset(pad, pad), Offset(pad + tick, pad), stroke)
                                    drawLine(tickColor, Offset(pad, pad), Offset(pad, pad + tick), stroke)
                                    drawLine(tickColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - tick, size.height - pad), stroke)
                                    drawLine(tickColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - tick), stroke)
                                }
                            }
                        }
                        .then(
                            if (!isExpanded && !isPreviewMode) {
                                Modifier.clickable(
                                    interactionSource = dockInteractionSource,
                                    indication = null,
                                    onClick = onExpandClick
                                )
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // Brilho especular curvado estilo Vidro Líquido Apple
                    if (!isMinimalLine && !isEditorialMono && !isNothingDot) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(dockShape)
                                .background(
                                    if (shouldUseLiquidGlass) {
                                        appleLiquidGlassSheenBrush(isLightMode = isLightMode, alphaFactor = opacityFraction)
                                    } else {
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = if (isLightMode) 0.22f else 0.08f),
                                                Color.Transparent
                                            )
                                        )
                                    }
                                )
                        )
                    }

                    // Micro-borda de luz pura especular no topo
                    if (shouldUseLiquidGlass) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 10.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = if (isLightMode) 0.50f * opacityFraction else 0.28f * opacityFraction),
                                            Color.White.copy(alpha = if (isLightMode) 0.80f * opacityFraction else 0.45f * opacityFraction),
                                            Color.White.copy(alpha = if (isLightMode) 0.50f * opacityFraction else 0.28f * opacityFraction),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }

                    // 1. Modo Lupa Inativa (Estado Recolhido na Home)
                    if (expandProgress < 0.25f && !isPreviewMode) {
                        val lensInteraction = remember { MutableInteractionSource() }
                        val isLensPressed by lensInteraction.collectIsPressedAsState()
                        val lensScale by animateFloatAsState(
                            targetValue = if (isLensPressed) 0.90f else 1f,
                            animationSpec = Tessera.motion.springPress,
                            label = "lens_press_scale"
                        )

                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .graphicsLayer {
                                    alpha = 1f - (expandProgress * 4f).coerceIn(0f, 1f)
                                    scaleX = lensScale
                                    scaleY = lensScale
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isFloatingGlass) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(appleLiquidGlassLensBrush(isLightMode = isLightMode))
                                        .border(0.8.dp, appleLiquidGlassLensBorderBrush(isLightMode = isLightMode), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ModernSearchIcon(
                                        tint = if (isLightMode) dockTextPrimary else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                ModernSearchIcon(
                                    tint = when {
                                        isAccentGlow -> resolvedAccent
                                        isLightMode -> dockTextPrimary
                                        else -> Color.White
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            if (isNothingDot) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 10.dp, end = 10.dp)
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(nothingLedColor)
                                )
                            }
                        }
                    }

                    // 2. Modo Expandido: Linha de Busca Completa com Lupa
                    if (isExpanded || expandProgress > 0.05f || isPreviewMode) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                horizontal = when {
                                    isMinimalLine -> 12.dp
                                    isFloatingGlass -> 10.dp
                                    else -> 16.dp
                                }
                            )
                            .graphicsLayer {
                                alpha = if (isPreviewMode) 1f else ((expandProgress - 0.05f) / 0.95f).coerceIn(0f, 1f)
                            }
                    ) {
                        if (isNothingDot) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(4.5.dp)
                                        .clip(CircleShape)
                                        .background(nothingLedColor)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(4.5.dp)
                                        .clip(CircleShape)
                                        .background(nothingLedColor.copy(alpha = 0.35f))
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                        }

                        if (isFloatingGlass) {
                            Box(
                                modifier = Modifier
                                    .size(if (isPreviewMode) 30.dp else 32.dp)
                                    .clip(CircleShape)
                                    .background(appleLiquidGlassLensBrush(isLightMode = isLightMode))
                                    .border(0.75.dp, appleLiquidGlassLensBorderBrush(isLightMode = isLightMode), CircleShape)
                                    .then(
                                        if (!isPreviewMode) {
                                            Modifier.clickable(
                                                interactionSource = dockInteractionSource,
                                                indication = null,
                                                onClick = {
                                                    focusRequester.requestFocus()
                                                    onExpandClick()
                                                }
                                            )
                                        } else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                ModernSearchIcon(
                                    tint = if (isLightMode) dockTextPrimary else Color.White.copy(alpha = 0.95f),
                                    modifier = Modifier.size(if (isPreviewMode) 15.dp else 16.dp)
                                )
                            }
                        } else {
                            ModernSearchIcon(
                                tint = when {
                                    isAccentGlow -> resolvedAccent
                                    shouldUseLiquidGlass -> if (isLightMode) dockTextPrimary else Color.White.copy(alpha = 0.92f)
                                    else -> dockIconTint
                                },
                                modifier = Modifier
                                    .size(if (isPreviewMode) 18.dp else 20.dp)
                                    .then(
                                        if (!isPreviewMode) {
                                            Modifier.clickable(
                                                interactionSource = dockInteractionSource,
                                                indication = null,
                                                onClick = {
                                                    focusRequester.requestFocus()
                                                    onExpandClick()
                                                }
                                            )
                                        } else Modifier
                                    )
                            )
                        }

                        if (isEditorialMono) {
                            Spacer(modifier = Modifier.width(11.dp))
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(20.dp)
                                    .background(if (isLightMode) Color(0x221C1917) else Color(0x28FFFFFF))
                            )
                            Spacer(modifier = Modifier.width(11.dp))
                        } else {
                            Spacer(modifier = Modifier.width(if (isFloatingGlass) 10.dp else 12.dp))
                        }

                        if (isPreviewMode) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = placeholderText,
                                    color = dockPlaceholderColor,
                                    fontSize = 14.sp,
                                    fontFamily = dockFontFamily,
                                    maxLines = 1
                                )
                            }
                        } else {
                            BasicTextField(
                                value = textFieldValue,
                                onValueChange = { newTfv ->
                                    textFieldValue = newTfv
                                    if (newTfv.text != searchQuery) {
                                        onQueryChange(newTfv.text)
                                    }
                                },
                                textStyle = TextStyle(
                                    color = dockTextPrimary,
                                    fontSize = 16.sp,
                                    fontFamily = dockFontFamily
                                ),
                                cursorBrush = dockCursorBrush,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        onSearchSubmit(textFieldValue.text)
                                    }
                                ),
                                decorationBox = { innerTextField ->
                                    Box(
                                        modifier = Modifier.fillMaxHeight(),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = placeholderText,
                                                color = dockPlaceholderColor,
                                                fontSize = 15.sp,
                                                fontFamily = dockFontFamily
                                            )
                                        }
                                        innerTextField()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .focusRequester(focusRequester)
                            )
                        }

                        // Ações Dinâmicas da Barra
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End
                        ) {
                            if (!isPreviewMode) {
                                AnimatedVisibility(
                                    visible = searchQuery.isNotEmpty(),
                                    enter = fadeIn(animationSpec = tween(150)) + scaleIn(),
                                    exit = fadeOut(animationSpec = tween(120)) + scaleOut()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = { onQueryChange("") }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isLightMode) Color(0x12000000)
                                                    else Color(0x1FFFFFFF)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Limpar busca",
                                                tint = dockTextPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (searchQuery.isEmpty() || isPreviewMode) {
                                if (showVoiceAssistant && !isPreviewMode) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = {
                                                    keyboardController?.hide()
                                                    focusManager.clearFocus()
                                                    onVoiceAssistantClick()
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Mic,
                                            contentDescription = "Assistente de Voz Tessera",
                                            tint = dockIconTint.copy(alpha = 0.88f),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }

                                if (showAiAssistant && !isPreviewMode) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = onAiSearchClick
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = "IA Assistente",
                                            tint = dockIconTint.copy(alpha = 0.75f),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }

                                if (isEditorialMono) {
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 4.dp)
                                            .width(1.dp)
                                            .height(20.dp)
                                            .background(if (isLightMode) Color(0x221C1917) else Color(0x28FFFFFF))
                                    )
                                }

                                if (!isSplit) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isPreviewMode) 36.dp else 48.dp)
                                            .clip(CircleShape)
                                            .then(
                                                if (!isPreviewMode) {
                                                    Modifier.clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                        onClick = {
                                                            keyboardController?.hide()
                                                            focusManager.clearFocus()
                                                            onOpenSettings()
                                                        }
                                                    )
                                                } else Modifier
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Settings,
                                            contentDescription = "Abrir configurações",
                                            tint = dockGearTint,
                                            modifier = Modifier.size(if (isPreviewMode) 18.dp else 20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

            // Botão de Engrenagem Separado nos modos Split
            if (isSplit) {
                AnimatedVisibility(
                    visible = isExpanded || isPreviewMode,
                    enter = fadeIn(tween(180)) + scaleIn(),
                    exit = fadeOut(tween(120)) + scaleOut()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(modifier = Modifier.width(if (isPreviewMode) 8.dp else 10.dp))

                        val settingsInteractionSource = remember { MutableInteractionSource() }
                        val isSettingsPressed by settingsInteractionSource.collectIsPressedAsState()
                        val settingsScale by animateFloatAsState(
                            targetValue = if (isSettingsPressed && !isPreviewMode) 0.94f else 1f,
                            animationSpec = spring(
                                dampingRatio = 0.82f,
                                stiffness = 380f
                            ),
                            label = "settings_press_scale"
                        )
                        val splitButtonSize = if (isPreviewMode) 46.dp else 50.dp

                        Box(
                            contentAlignment = Alignment.Center
                        ) {
                            if (!isPreviewMode) {
                                // Aura de Blur Óptico Fosco atrás do botão de engrenagem
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .graphicsLayer {
                                            scaleX = settingsScale
                                            scaleY = settingsScale
                                        }
                                        .blur(radius = 12.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                                        .background(
                                            color = if (isLightMode) {
                                                Color.White.copy(alpha = 0.50f * opacityFraction)
                                            } else {
                                                Color.Black.copy(alpha = 0.75f * opacityFraction)
                                            },
                                            shape = buttonShape
                                        )
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(splitButtonSize)
                                    .graphicsLayer {
                                        scaleX = settingsScale
                                        scaleY = settingsScale
                                    }
                                    .then(
                                        if (!isPreviewMode && shadowElevation > 0.dp) {
                                            Modifier.shadow(
                                                elevation = shadowElevation,
                                                shape = buttonShape,
                                                ambientColor = shadowAmbientColor,
                                                spotColor = shadowSpotColor
                                            )
                                        } else Modifier
                                    )
                                    .clip(buttonShape)
                                    .then(dockBgModifier)
                                    .then(if (dockBorder != null) Modifier.border(dockBorder, buttonShape) else Modifier)
                                    .then(
                                        if (!isPreviewMode) {
                                            Modifier.clickable(
                                                interactionSource = settingsInteractionSource,
                                                indication = null,
                                                onClick = {
                                                    keyboardController?.hide()
                                                    focusManager.clearFocus()
                                                    onOpenSettings()
                                                }
                                            )
                                        } else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                // Brilho especular curvado estilo Vidro Líquido Apple
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clip(buttonShape)
                                        .background(
                                            if (shouldUseLiquidGlass) {
                                                appleLiquidGlassSheenBrush(isLightMode = isLightMode, alphaFactor = opacityFraction)
                                            } else {
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.White.copy(alpha = if (isLightMode) 0.22f else 0.08f),
                                                        Color.Transparent
                                                    )
                                                )
                                            }
                                        )
                                )

                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = "Configurações",
                                    tint = dockGearTint,
                                    modifier = Modifier.size(if (isPreviewMode) 19.dp else 22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Ícone Moderno e Minimalista de Lupa de Busca (Redesenho Geométrico Especular).
 * Possui proporções ópticas refinadas, haste esguia a 45 graus com terminação arredondada,
 * sem círculos interiores ou molduras redundantes.
 */
@Composable
fun ModernSearchIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    strokeWidth: Dp = 1.9.dp
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokePx = strokeWidth.toPx()

        // Centro óptico da lente (equilibrado para o quadrante superior-esquerdo)
        val centerX = w * 0.42f
        val centerY = h * 0.42f
        val radius = w * 0.27f

        // 1. Lente circular perfeitamente equilibrada e lapidada
        drawCircle(
            color = tint,
            radius = radius,
            center = Offset(centerX, centerY),
            style = Stroke(
                width = strokePx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // 2. Haste esbelta e elegante a 45 graus com ponta arredondada (estilo iOS Spotlight / SF Symbols)
        val cos45 = 0.70710678f
        val handleStartX = centerX + radius * cos45
        val handleStartY = centerY + radius * cos45
        val handleEndX = w * 0.85f
        val handleEndY = h * 0.85f

        drawLine(
            color = tint,
            start = Offset(handleStartX, handleStartY),
            end = Offset(handleEndX, handleEndY),
            strokeWidth = strokePx * 1.15f,
            cap = StrokeCap.Round
        )
    }
}
