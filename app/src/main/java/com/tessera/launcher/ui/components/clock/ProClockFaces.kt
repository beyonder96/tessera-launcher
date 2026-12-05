package com.tessera.launcher.ui.components.clock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/** Paleta resolvida uma vez por [ClockFace] e repassada aos relógios Pro. */
internal data class ClockPalette(
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val isLight: Boolean
)

@Composable
private fun ClockDateLabel(date: String, palette: ClockPalette, spacing: Float = 1.6f) {
    Text(
        text = date.uppercase(Locale.getDefault()),
        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = spacing.sp),
        color = palette.secondary
    )
}

// -------------------------------------------------------------
// ANALOG HALO
// -------------------------------------------------------------
@Composable
internal fun AnalogHaloClock(hour: Int, minute: Int, date: String, palette: ClockPalette) {
    val hourAngle = remember(hour, minute) { ((hour % 12) + minute / 60f) * 30f }
    val minuteAngle = remember(minute) { minute * 6f }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(modifier = Modifier.size(150.dp)) {
            val r = size.minDimension / 2f
            val c = center
            drawCircle(color = palette.primary.copy(alpha = 0.04f), radius = r)
            drawCircle(color = palette.primary.copy(alpha = 0.14f), radius = r, style = Stroke(width = 1.dp.toPx()))

            for (i in 0 until 12) {
                val major = i % 3 == 0
                rotate(degrees = i * 30f, pivot = c) {
                    drawLine(
                        color = palette.primary.copy(alpha = if (major) 0.75f else 0.28f),
                        start = Offset(c.x, c.y - r + 8.dp.toPx()),
                        end = Offset(c.x, c.y - r + (if (major) 18.dp else 13.dp).toPx()),
                        strokeWidth = (if (major) 2.5.dp else 1.5.dp).toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            rotate(degrees = hourAngle, pivot = c) {
                drawLine(
                    color = palette.primary,
                    start = c,
                    end = Offset(c.x, c.y - r * 0.48f),
                    strokeWidth = 6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            rotate(degrees = minuteAngle, pivot = c) {
                drawLine(
                    color = palette.primary,
                    start = Offset(c.x, c.y + r * 0.08f),
                    end = Offset(c.x, c.y - r * 0.74f),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            drawCircle(color = palette.accent, radius = 5.dp.toPx(), center = c)
            drawCircle(
                color = if (palette.isLight) Color(0xFFF7F4EB) else Color.Black,
                radius = 1.8.dp.toPx(),
                center = c
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        ClockDateLabel(date, palette)
    }
}

// -------------------------------------------------------------
// PALAVRAS (WORD CLOCK)
// -------------------------------------------------------------
@Composable
internal fun WordClockFace(hour: Int, minute: Int, date: String, palette: ClockPalette) {
    val words = remember(hour, minute) { WordClock.toWords(hour, minute) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        words.lines.forEachIndexed { index, line ->
            val isAccent = index == words.accentLine
            Text(
                text = line,
                style = TextStyle(
                    fontSize = 40.sp,
                    fontWeight = if (isAccent) FontWeight.SemiBold else FontWeight.Light,
                    letterSpacing = (-1).sp,
                    lineHeight = 44.sp,
                    textAlign = TextAlign.Center
                ),
                color = if (isAccent) palette.accent else palette.primary
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        ClockDateLabel(date, palette)
    }
}

// -------------------------------------------------------------
// MONOLITH
// -------------------------------------------------------------
@Composable
internal fun MonolithClock(hourText: String, minuteText: String, date: String, palette: ClockPalette) {
    val strokePx = with(LocalDensity.current) { 2.dp.toPx() }
    val base = TextStyle(
        fontSize = 96.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = (-4).sp,
        lineHeight = 86.sp
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = hourText, style = base, color = palette.primary)
        Text(
            text = minuteText,
            style = base.copy(drawStyle = Stroke(width = strokePx)),
            color = palette.accent
        )
        Spacer(modifier = Modifier.height(10.dp))
        ClockDateLabel(date, palette, spacing = 3f)
    }
}

// -------------------------------------------------------------
// ARCO DO DIA
// -------------------------------------------------------------
@Composable
internal fun DayArcClock(hour: Int, minute: Int, timeText: String, date: String, palette: ClockPalette) {
    val progress = remember(hour, minute) { (hour * 60 + minute) / 1440f }
    val percent = remember(progress) { (progress * 100).toInt() }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(160.dp)) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val stroke = 8.dp.toPx()
                val inset = stroke / 2f
                val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = palette.primary.copy(alpha = 0.10f),
                    startAngle = 0f, sweepAngle = 360f, useCenter = false,
                    topLeft = Offset(inset, inset), size = arcSize,
                    style = Stroke(width = stroke)
                )
                drawArc(
                    color = palette.accent,
                    startAngle = -90f, sweepAngle = 360f * progress, useCenter = false,
                    topLeft = Offset(inset, inset), size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = timeText,
                    style = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Light, letterSpacing = (-1).sp),
                    color = palette.primary
                )
                Text(
                    text = "$percent% do dia",
                    style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp),
                    color = palette.secondary
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        ClockDateLabel(date, palette)
    }
}

// -------------------------------------------------------------
// FLIP
// -------------------------------------------------------------
private val TopHalfShape = GenericShape { size, _ -> addRect(Rect(0f, 0f, size.width, size.height / 2f)) }
private val BottomHalfShape = GenericShape { size, _ -> addRect(Rect(0f, size.height / 2f, size.width, size.height)) }

@Composable
internal fun FlipClock(hourText: String, minuteText: String, date: String, palette: ClockPalette) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            hourText.forEachIndexed { i, ch ->
                if (i > 0) Spacer(modifier = Modifier.width(5.dp))
                FlipDigitCard(digit = ch, palette = palette)
            }
            Column(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                repeat(2) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette.accent)
                    )
                }
            }
            minuteText.forEachIndexed { i, ch ->
                if (i > 0) Spacer(modifier = Modifier.width(5.dp))
                FlipDigitCard(digit = ch, palette = palette)
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        ClockDateLabel(date, palette)
    }
}

@Composable
private fun FlipDigitCard(digit: Char, palette: ClockPalette) {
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

    val cardColor = if (palette.isLight) Color(0xFF2A2724) else Color(0xFF1C1C22)
    val digitColor = if (palette.isLight) Color(0xFFF7F4EB) else Color.White
    val shape = RoundedCornerShape(10.dp)
    val isFlipping = previous != current

    Box(
        modifier = Modifier
            .size(width = 50.dp, height = 70.dp)
            .border(1.dp, Color.White.copy(alpha = 0.06f), shape)
    ) {
        // Metade superior: já mostra o novo dígito
        FlipHalf(current, TopHalfShape, cardColor, digitColor, shape)
        // Metade inferior: mantém o dígito antigo até a aba cair
        FlipHalf(if (isFlipping) previous else current, BottomHalfShape, cardColor, digitColor, shape)

        if (isFlipping) {
            val angle = rotation.value
            if (angle < 90f) {
                FlipHalf(previous, TopHalfShape, cardColor, digitColor, shape, rotationX = -angle)
            } else {
                FlipHalf(current, BottomHalfShape, cardColor, digitColor, shape, rotationX = 180f - angle)
            }
        }

        // Dobradiça central
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(1.5.dp)
                .background(Color.Black.copy(alpha = 0.55f))
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.FlipHalf(
    digit: Char,
    halfShape: GenericShape,
    cardColor: Color,
    digitColor: Color,
    cardShape: RoundedCornerShape,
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
            .background(cardColor, cardShape)
    ) {
        Text(
            text = digit.toString(),
            style = TextStyle(fontSize = 46.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
            color = digitColor
        )
    }
}

// -------------------------------------------------------------
// OUTLINE GIANT
// -------------------------------------------------------------
@Composable
internal fun OutlineGiantClock(hourText: String, minuteText: String, date: String, palette: ClockPalette) {
    val strokePx = with(LocalDensity.current) { 1.4.dp.toPx() }
    val outline = TextStyle(
        fontSize = 86.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-2).sp,
        lineHeight = 90.sp,
        drawStyle = Stroke(width = strokePx)
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = hourText, style = outline, color = palette.primary)
            Text(
                text = ":",
                style = outline.copy(drawStyle = null, fontWeight = FontWeight.Light),
                color = palette.accent,
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 0.dp)
            )
            Text(text = minuteText, style = outline, color = palette.primary)
        }
        Spacer(modifier = Modifier.height(6.dp))
        ClockDateLabel(date, palette, spacing = 3f)
    }
}
