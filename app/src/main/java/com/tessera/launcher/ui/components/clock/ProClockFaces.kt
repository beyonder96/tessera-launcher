package com.tessera.launcher.ui.components.clock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Paleta resolvida uma vez por [ClockFace] e repassada aos relógios Pro. */
internal data class ClockPalette(
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val isCustomAccent: Boolean,
    val isLight: Boolean
)

@Composable
private fun ClockDateCapsule(
    date: String,
    palette: ClockPalette,
    prefixTime: String? = null
) {
    val pillBg = if (palette.isLight) Color(0x101C1917) else Color(0x14FFFFFF)
    val pillBorder = if (palette.isLight) Color(0x1A1C1917) else Color(0x20FFFFFF)
    val dotColor = if (palette.isCustomAccent) palette.accent else palette.primary.copy(alpha = 0.7f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(CircleShape)
            .background(pillBg)
            .border(0.75.dp, pillBorder, CircleShape)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        if (!prefixTime.isNullOrBlank()) {
            Text(
                text = prefixTime,
                style = TextStyle(
                    fontSize = 10.5.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp
                ),
                color = palette.accent,
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(3.5.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
        } else {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = date.uppercase(Locale.getDefault()),
            style = TextStyle(
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp
            ),
            color = palette.secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// -------------------------------------------------------------
// ANALOG HALO — Cronógrafo Minimalista com 60 marcações e sub-leitura
// -------------------------------------------------------------
@Composable
internal fun AnalogHaloClock(hour: Int, minute: Int, date: String, palette: ClockPalette) {
    val hourAngle = remember(hour, minute) { ((hour % 12) + minute / 60f) * 30f }
    val minuteAngle = remember(minute) { minute * 6f }
    val timeReadout = remember(hour, minute) {
        String.format(Locale.US, "%02d:%02d", ((hour % 24) + 24) % 24, ((minute % 60) + 60) % 60)
    }
    val dialFillTop = if (palette.isLight) Color(0x141C1917) else Color(0x18FFFFFF)
    val dialFillBottom = if (palette.isLight) Color(0x061C1917) else Color(0x06FFFFFF)
    val jewelColor = if (palette.isCustomAccent) palette.accent else if (palette.isLight) Color(0xFF1C1917) else Color.White

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(128.dp)) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val r = size.minDimension / 2f
                val c = center

                // Profundidade vítrea do mostrador
                drawCircle(
                    brush = Brush.verticalGradient(listOf(dialFillTop, dialFillBottom)),
                    radius = r
                )
                drawCircle(
                    color = palette.primary.copy(alpha = 0.22f),
                    radius = r - 0.75.dp.toPx(),
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawCircle(
                    color = palette.primary.copy(alpha = 0.08f),
                    radius = r - 5.dp.toPx(),
                    style = Stroke(width = 0.6.dp.toPx())
                )

                // 60 marcações de minutos / horas
                for (i in 0 until 60) {
                    val isHour = i % 5 == 0
                    val isCardinal = i % 15 == 0
                    val startInset = 5.5.dp.toPx()
                    val tickLen = when {
                        isCardinal -> 10.dp.toPx()
                        isHour -> 7.dp.toPx()
                        else -> 3.dp.toPx()
                    }
                    val tickAlpha = when {
                        isCardinal -> 0.90f
                        isHour -> 0.48f
                        else -> 0.16f
                    }
                    rotate(degrees = i * 6f, pivot = c) {
                        drawLine(
                            color = palette.primary.copy(alpha = tickAlpha),
                            start = Offset(c.x, c.y - r + startInset),
                            end = Offset(c.x, c.y - r + startInset + tickLen),
                            strokeWidth = when {
                                isCardinal -> 2.dp.toPx()
                                isHour -> 1.3.dp.toPx()
                                else -> 0.8.dp.toPx()
                            },
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Ponteiro das horas com contrapeso
                rotate(degrees = hourAngle, pivot = c) {
                    drawLine(
                        color = palette.primary,
                        start = Offset(c.x, c.y + r * 0.10f),
                        end = Offset(c.x, c.y - r * 0.48f),
                        strokeWidth = 4.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Ponteiro dos minutos esguio
                rotate(degrees = minuteAngle, pivot = c) {
                    drawLine(
                        color = palette.primary,
                        start = Offset(c.x, c.y + r * 0.14f),
                        end = Offset(c.x, c.y - r * 0.72f),
                        strokeWidth = 2.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Pino central
                drawCircle(color = jewelColor, radius = 4.2.dp.toPx(), center = c)
                drawCircle(
                    color = if (palette.isLight) Color(0xFFF7F4EB) else Color(0xFF0A0A0E),
                    radius = 1.6.dp.toPx(),
                    center = c
                )
            }

            // Sub-leitura digital discreta às 6h para precisão imediata
            Text(
                text = timeReadout,
                style = TextStyle(
                    fontSize = 9.5.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp
                ),
                color = palette.secondary.copy(alpha = 0.88f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 22.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        ClockDateCapsule(date, palette)
    }
}

// -------------------------------------------------------------
// PALAVRAS (WORD CLOCK) — Tipografia Editorial sem quebras + hora exata integrada
// -------------------------------------------------------------
@Composable
internal fun WordClockFace(
    hour: Int,
    minute: Int,
    timeText: String,
    date: String,
    palette: ClockPalette
) {
    val words = remember(hour, minute) { WordClock.toWords(hour, minute) }
    val maxChars = remember(words) { words.lines.maxOfOrNull { it.length } ?: 10 }
    val baseFontSize = when {
        maxChars >= 16 -> 27.sp
        maxChars >= 12 -> 31.sp
        else -> 35.sp
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        words.lines.forEachIndexed { index, line ->
            val isAccent = index == words.accentLine
            Text(
                text = line,
                style = TextStyle(
                    fontSize = baseFontSize,
                    fontWeight = if (isAccent) FontWeight.Bold else FontWeight.Light,
                    letterSpacing = (-0.8).sp,
                    lineHeight = baseFontSize * 1.08f,
                    textAlign = TextAlign.Center,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = if (isAccent) palette.accent else palette.primary.copy(alpha = 0.90f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            if (index < words.lines.lastIndex) {
                Spacer(modifier = Modifier.height(2.dp))
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        ClockDateCapsule(date = date, palette = palette, prefixTime = timeText)
    }
}

// -------------------------------------------------------------
// MONOLITH — Arquitetura empilhada compacta e legível em qualquer wallpaper
// -------------------------------------------------------------
@Composable
internal fun MonolithClock(hourText: String, minuteText: String, date: String, palette: ClockPalette) {
    val strokePx = with(LocalDensity.current) { 1.6.dp.toPx() }
    val railColor = if (palette.isCustomAccent) palette.accent else palette.primary.copy(alpha = 0.55f)
    val minuteFillColor = if (palette.isCustomAccent) {
        palette.accent.copy(alpha = 0.24f)
    } else {
        palette.primary.copy(alpha = 0.14f)
    }
    val minuteStrokeColor = if (palette.isCustomAccent) palette.accent else palette.primary.copy(alpha = 0.88f)
    val numeralStyle = TextStyle(
        fontSize = 56.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = (-2.4).sp,
        lineHeight = 56.sp,
        platformStyle = PlatformTextStyle(includeFontPadding = false)
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            // Trilho arquitetônico lateral
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(92.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                railColor,
                                railColor.copy(alpha = 0.25f)
                            )
                        )
                    )
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy((-4).dp)
            ) {
                Text(
                    text = hourText,
                    style = numeralStyle,
                    color = palette.primary,
                    maxLines = 1,
                    softWrap = false
                )
                // Dupla camada nos minutos: preenchimento translúcido + contorno nítido para leitura perfeita
                Box {
                    Text(
                        text = minuteText,
                        style = numeralStyle,
                        color = minuteFillColor,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = minuteText,
                        style = numeralStyle.copy(
                            drawStyle = Stroke(width = strokePx, join = StrokeJoin.Round)
                        ),
                        color = minuteStrokeColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        ClockDateCapsule(date, palette)
    }
}

// -------------------------------------------------------------
// ARCO DO DIA — Anel solar de progresso com ponto luminoso e marcadores
// -------------------------------------------------------------
@Composable
internal fun DayArcClock(hour: Int, minute: Int, timeText: String, date: String, palette: ClockPalette) {
    val progress = remember(hour, minute) { ((hour * 60 + minute) / 1440f).coerceIn(0.01f, 1f) }
    val percent = remember(hour, minute) { (((hour * 60 + minute) / 1440f) * 100).toInt().coerceIn(0, 100) }
    val arcColor = if (palette.isCustomAccent) palette.accent else if (palette.isLight) Color(0xFF1C1917) else Color.White

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(134.dp)) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val stroke = 6.5.dp.toPx()
                val inset = stroke / 2f + 2.dp.toPx()
                val arcDiameter = size.minDimension - inset * 2f
                val arcSize = Size(arcDiameter, arcDiameter)
                val arcTopLeft = Offset(inset, inset)
                val radius = arcDiameter / 2f

                // Trilha de fundo sutil
                drawArc(
                    color = palette.primary.copy(alpha = 0.12f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = stroke)
                )

                // Marcadores cardinais discretos (0h, 6h, 12h, 18h)
                for (q in 0 until 4) {
                    rotate(degrees = q * 90f, pivot = center) {
                        drawLine(
                            color = palette.primary.copy(alpha = 0.28f),
                            start = Offset(center.x, inset - 3.dp.toPx()),
                            end = Offset(center.x, inset + 3.dp.toPx()),
                            strokeWidth = 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Arco de progresso do dia
                val sweep = 360f * progress
                drawArc(
                    color = arcColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )

                // Ponto luminoso na ponta do progresso
                val endRad = ((-90f + sweep) * PI / 180.0)
                val tipX = center.x + (radius * cos(endRad)).toFloat()
                val tipY = center.y + (radius * sin(endRad)).toFloat()
                drawCircle(
                    color = arcColor.copy(alpha = 0.35f),
                    radius = 6.5.dp.toPx(),
                    center = Offset(tipX, tipY)
                )
                drawCircle(
                    color = if (palette.isLight) Color(0xFFF7F4EB) else Color.White,
                    radius = 2.6.dp.toPx(),
                    center = Offset(tipX, tipY)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = timeText,
                    style = TextStyle(
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.8).sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = palette.primary,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(arcColor.copy(alpha = if (palette.isLight) 0.10f else 0.16f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "$percent% DO DIA",
                        style = TextStyle(
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = if (palette.isCustomAccent) arcColor else palette.secondary,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        ClockDateCapsule(date, palette)
    }
}

// -------------------------------------------------------------
// FLIP — Cartões mecânicos estilo Dieter Rams / StandBy responsivos
// -------------------------------------------------------------
private val TopHalfShape = GenericShape { size, _ -> addRect(Rect(0f, 0f, size.width, size.height / 2f)) }
private val BottomHalfShape = GenericShape { size, _ -> addRect(Rect(0f, size.height / 2f, size.width, size.height)) }

@Composable
internal fun FlipClock(hourText: String, minuteText: String, date: String, palette: ClockPalette) {
    val safeHour = remember(hourText) { hourText.padStart(2, '0').takeLast(2) }
    val safeMinute = remember(minuteText) { minuteText.padStart(2, '0').takeLast(2) }
    val colonColor = if (palette.isCustomAccent) palette.accent else palette.primary.copy(alpha = 0.85f)

    BoxWithConstraints(contentAlignment = Alignment.Center) {
        val boundedWidth = if (constraints.hasBoundedWidth) maxWidth else 320.dp
        val cardWidth = when {
            boundedWidth < 250.dp -> 40.dp
            boundedWidth < 290.dp -> 44.dp
            else -> 48.dp
        }
        val cardHeight = cardWidth * 1.38f
        val fontSp = when {
            boundedWidth < 250.dp -> 34.sp
            boundedWidth < 290.dp -> 38.sp
            else -> 42.sp
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                safeHour.forEachIndexed { i, ch ->
                    if (i > 0) Spacer(modifier = Modifier.width(4.dp))
                    FlipDigitCard(
                        digit = ch,
                        palette = palette,
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        digitFontSizeSp = fontSp
                    )
                }
                Column(
                    modifier = Modifier.padding(horizontal = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    repeat(2) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(colonColor)
                        )
                    }
                }
                safeMinute.forEachIndexed { i, ch ->
                    if (i > 0) Spacer(modifier = Modifier.width(4.dp))
                    FlipDigitCard(
                        digit = ch,
                        palette = palette,
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        digitFontSizeSp = fontSp
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            ClockDateCapsule(date, palette)
        }
    }
}

@Composable
private fun FlipDigitCard(
    digit: Char,
    palette: ClockPalette,
    cardWidth: Dp,
    cardHeight: Dp,
    digitFontSizeSp: androidx.compose.ui.unit.TextUnit
) {
    var current by remember { mutableStateOf(digit) }
    var previous by remember { mutableStateOf(digit) }
    val rotation = remember { Animatable(0f) }

    LaunchedEffect(digit) {
        if (digit != current) {
            previous = current
            current = digit
            rotation.snapTo(0f)
            rotation.animateTo(180f, tween(durationMillis = 640, easing = FastOutSlowInEasing))
            previous = current
            rotation.snapTo(0f)
        }
    }

    val topCardBrush = if (palette.isLight) {
        Brush.verticalGradient(listOf(Color(0xFF34302C), Color(0xFF282521)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF292932), Color(0xFF1E1E26)))
    }
    val bottomCardBrush = if (palette.isLight) {
        Brush.verticalGradient(listOf(Color(0xFF24211D), Color(0xFF1A1815)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF1A1A21), Color(0xFF131318)))
    }
    val digitColor = if (palette.isLight) Color(0xFFF7F4EB) else Color(0xFFF4F4F8)
    val outerBorder = if (palette.isLight) Color(0x38000000) else Color(0x28FFFFFF)
    val shape = RoundedCornerShape(10.dp)
    val isFlipping = previous != current

    Box(
        modifier = Modifier
            .size(width = cardWidth, height = cardHeight)
            .clip(shape)
    ) {
        // Metade superior estática (novo dígito)
        FlipHalf(current, TopHalfShape, topCardBrush, digitColor, shape, digitFontSizeSp)
        // Metade inferior estática (dígito anterior até a aba passar de 90°)
        FlipHalf(
            if (isFlipping) previous else current,
            BottomHalfShape,
            bottomCardBrush,
            digitColor,
            shape,
            digitFontSizeSp
        )

        if (isFlipping) {
            val angle = rotation.value
            if (angle < 90f) {
                FlipHalf(previous, TopHalfShape, topCardBrush, digitColor, shape, digitFontSizeSp, rotationX = -angle)
            } else {
                FlipHalf(current, BottomHalfShape, bottomCardBrush, digitColor, shape, digitFontSizeSp, rotationX = 180f - angle)
            }
        }

        // Fenda da dobradiça central
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(1.5.dp)
                .background(Color.Black.copy(alpha = 0.65f))
        )

        // Pinos mecânicos laterais
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(width = 2.5.dp, height = 6.dp)
                .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp))
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(width = 2.5.dp, height = 6.dp)
                .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp))
        )

        // Borda especular por cima do cartão para nunca ser coberta pelo fundo das metades
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(0.85.dp, outerBorder, shape)
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.FlipHalf(
    digit: Char,
    halfShape: GenericShape,
    cardBrush: Brush,
    digitColor: Color,
    cardShape: RoundedCornerShape,
    digitFontSizeSp: androidx.compose.ui.unit.TextUnit,
    rotationX: Float = 0f
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .matchParentSize()
            .graphicsLayer {
                this.rotationX = rotationX
                cameraDistance = 14f * density
                transformOrigin = TransformOrigin.Center
                shape = halfShape
                clip = true
            }
            .background(cardBrush, cardShape)
    ) {
        Text(
            text = digit.toString(),
            style = TextStyle(
                fontSize = digitFontSizeSp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            color = digitColor,
            maxLines = 1
        )
    }
}

// -------------------------------------------------------------
// OUTLINE GIANT — Contorno arquitetônico responsivo em linha única
// -------------------------------------------------------------
@Composable
internal fun OutlineGiantClock(hourText: String, minuteText: String, date: String, palette: ClockPalette) {
    val strokePx = with(LocalDensity.current) { 1.8.dp.toPx() }
    val colonColor = if (palette.isCustomAccent) palette.accent else palette.primary.copy(alpha = 0.8f)

    BoxWithConstraints(contentAlignment = Alignment.Center) {
        val boundedWidth = if (constraints.hasBoundedWidth) maxWidth else 320.dp
        val adaptiveFont = when {
            boundedWidth < 250.dp -> 52.sp
            boundedWidth < 300.dp -> 62.sp
            else -> 72.sp
        }
        val fillStyle = TextStyle(
            fontSize = adaptiveFont,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-2).sp,
            lineHeight = adaptiveFont,
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
        val strokeStyle = fillStyle.copy(
            drawStyle = Stroke(width = strokePx, join = StrokeJoin.Round)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                OutlineDigits(text = hourText, fillStyle = fillStyle, strokeStyle = strokeStyle, palette = palette)
                Text(
                    text = ":",
                    style = fillStyle.copy(fontWeight = FontWeight.Light),
                    color = colonColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                OutlineDigits(text = minuteText, fillStyle = fillStyle, strokeStyle = strokeStyle, palette = palette)
            }
            Spacer(modifier = Modifier.height(10.dp))
            ClockDateCapsule(date, palette)
        }
    }
}

@Composable
private fun OutlineDigits(
    text: String,
    fillStyle: TextStyle,
    strokeStyle: TextStyle,
    palette: ClockPalette
) {
    Box(contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = fillStyle,
            color = palette.primary.copy(alpha = if (palette.isLight) 0.08f else 0.10f),
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = text,
            style = strokeStyle,
            color = palette.primary,
            maxLines = 1,
            softWrap = false
        )
    }
}
