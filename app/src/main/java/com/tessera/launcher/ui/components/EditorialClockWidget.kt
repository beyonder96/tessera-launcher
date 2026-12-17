package com.tessera.launcher.ui.components

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tessera.launcher.ui.components.clock.AnalogHaloClock
import com.tessera.launcher.ui.components.clock.ClockPalette
import com.tessera.launcher.ui.components.clock.DayArcClock
import com.tessera.launcher.ui.components.clock.FlipClock
import com.tessera.launcher.ui.components.clock.HomeClockCatalog
import com.tessera.launcher.ui.components.clock.HomeClockTimeParser
import com.tessera.launcher.ui.components.clock.MonolithClock
import com.tessera.launcher.ui.components.clock.OutlineGiantClock
import com.tessera.launcher.ui.components.clock.WordClockFace
import com.tessera.launcher.ui.theme.TextPrimary
import com.tessera.launcher.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Matrizes 5x7 de pontos para dígitos de 0 a 9 e dois-pontos (:), inspiradas no design Dot-Matrix do Nothing OS.
 */
private val DIGIT_MATRICES = mapOf(
    '0' to arrayOf(
        " 111 ",
        "1   1",
        "1  11",
        "1 1 1",
        "11  1",
        "1   1",
        " 111 "
    ),
    '1' to arrayOf(
        "  1  ",
        " 11  ",
        "  1  ",
        "  1  ",
        "  1  ",
        "  1  ",
        " 111 "
    ),
    '2' to arrayOf(
        " 111 ",
        "1   1",
        "    1",
        "  11 ",
        " 1   ",
        "1    ",
        "11111"
    ),
    '3' to arrayOf(
        "1111 ",
        "    1",
        "    1",
        " 111 ",
        "    1",
        "    1",
        "1111 "
    ),
    '4' to arrayOf(
        "1   1",
        "1   1",
        "1   1",
        "11111",
        "    1",
        "    1",
        "    1"
    ),
    '5' to arrayOf(
        "11111",
        "1    ",
        "1111 ",
        "    1",
        "    1",
        "1   1",
        " 111 "
    ),
    '6' to arrayOf(
        " 111 ",
        "1    ",
        "1111 ",
        "1   1",
        "1   1",
        "1   1",
        " 111 "
    ),
    '7' to arrayOf(
        "11111",
        "    1",
        "   1 ",
        "  1  ",
        " 1   ",
        " 1   ",
        " 1   "
    ),
    '8' to arrayOf(
        " 111 ",
        "1   1",
        "1   1",
        " 111 ",
        "1   1",
        "1   1",
        " 111 "
    ),
    '9' to arrayOf(
        " 111 ",
        "1   1",
        "1   1",
        " 1111",
        "    1",
        "    1",
        " 111 "
    ),
    ':' to arrayOf(
        " ",
        "1",
        " ",
        " ",
        " ",
        "1",
        " "
    ),
    '-' to arrayOf(
        "     ",
        "     ",
        "     ",
        "11111",
        "     ",
        "     ",
        "     "
    ),
    ' ' to arrayOf(
        "   ",
        "   ",
        "   ",
        "   ",
        "   ",
        "   ",
        "   "
    )
)

@Composable
fun NothingDotMatrixClock(
    timeString: String,
    accentColor: Color,
    isLightMode: Boolean,
    modifier: Modifier = Modifier,
    dotSize: Dp = 4.dp,
    dotSpacing: Dp = 2.dp
) {
    val inactiveDotColor = if (isLightMode) Color(0x161C1917) else Color(0x1EFFFFFF)
    val activeDotColor = if (isLightMode) Color(0xFF1C1917) else Color.White

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        timeString.forEachIndexed { charIndex, char ->
            val matrix = DIGIT_MATRICES[char] ?: DIGIT_MATRICES[' ']
            if (matrix != null) {
                val cols = matrix[0].length
                val rows = matrix.size

                val charWidth = (dotSize * cols) + (dotSpacing * (cols - 1))
                val charHeight = (dotSize * rows) + (dotSpacing * (rows - 1))

                Canvas(modifier = Modifier.size(width = charWidth, height = charHeight)) {
                    val dotPx = dotSize.toPx()
                    val spacingPx = dotSpacing.toPx()
                    val radiusPx = dotPx / 2f

                    for (r in 0 until rows) {
                        val rowStr = matrix[r]
                        for (c in 0 until cols) {
                            val isActive = rowStr.getOrNull(c) == '1'
                            val x = c * (dotPx + spacingPx) + radiusPx
                            val y = r * (dotPx + spacingPx) + radiusPx

                            val color = when {
                                isActive && char == ':' -> accentColor
                                isActive -> activeDotColor
                                else -> inactiveDotColor
                            }

                            drawCircle(
                                color = color,
                                radius = radiusPx * 0.88f,
                                center = Offset(x, y)
                            )
                        }
                    }
                }

                if (charIndex < timeString.length - 1) {
                    Spacer(modifier = Modifier.width(if (char == ':' || timeString[charIndex + 1] == ':') 5.dp else 9.dp))
                }
            }
        }
    }
}

/**
 * Componente principal de Relógios Tipográficos de Autor (Editorial Clocks).
 * Toque abre os Alarmes; manter pressionado chama [onLongPress] (modo preview de estilos).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EditorialClockWidget(
    clockStyle: String,
    formattedTime: String,
    formattedDate: String,
    accentColor: Color,
    isLightMode: Boolean,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null
) {
    if (clockStyle == "NONE" || clockStyle.isBlank()) return

    val context = LocalContext.current
    val onClockClick: () -> Unit = {
        try {
            val clockIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(clockIntent)
        } catch (_: Exception) {
            try {
                val altIntent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(altIntent)
            } catch (_: Exception) {}
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClockClick,
                onLongClick = onLongPress
            )
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        ClockFace(
            clockStyle = clockStyle,
            formattedTime = formattedTime,
            formattedDate = formattedDate,
            accentColor = accentColor,
            isLightMode = isLightMode
        )
    }
}

/**
 * Renderização pura (sem cliques) de um estilo de relógio. Usada na Home, na galeria
 * de Configurações e no modo preview.
 */
@Composable
fun ClockFace(
    clockStyle: String,
    formattedTime: String,
    formattedDate: String,
    accentColor: Color,
    isLightMode: Boolean,
    modifier: Modifier = Modifier
) {
    val style = remember(clockStyle) { HomeClockCatalog.normalize(clockStyle) }

    val dateFormatted = remember(formattedDate) {
        try {
            val cal = Calendar.getInstance()
            val sdf = SimpleDateFormat("EEE, d 'de' MMMM", Locale.forLanguageTag("pt-BR"))
            sdf.format(cal.time).replaceFirstChar { it.uppercase() }
        } catch (_: Exception) {
            formattedDate
        }
    }

    val primaryTextColor = if (isLightMode) Color(0xFF1C1917) else TextPrimary
    val secondaryTextColor = if (isLightMode) Color(0xFF57534E) else TextSecondary
    val isCustomAccent = accentColor != Color.White &&
        accentColor != Color(0xFF111827) &&
        accentColor != Color(0xFF334155) &&
        accentColor != Color(0xFF1C1917)
    val proAccentColor = if (isCustomAccent) accentColor else primaryTextColor

    val timeParts = remember(formattedTime) {
        val now = Calendar.getInstance()
        HomeClockTimeParser.parse(
            formattedTime = formattedTime,
            fallbackHour24 = now.get(Calendar.HOUR_OF_DAY),
            fallbackMinute = now.get(Calendar.MINUTE)
        )
    }
    val hour24 = timeParts.hour24
    val minuteNow = timeParts.minute
    val timeText = timeParts.formatted24
    val hourText = timeParts.hourText
    val minuteText = timeParts.minuteText
    val palette = remember(primaryTextColor, secondaryTextColor, proAccentColor, isCustomAccent, isLightMode) {
        ClockPalette(
            primary = primaryTextColor,
            secondary = secondaryTextColor,
            accent = proAccentColor,
            isCustomAccent = isCustomAccent,
            isLight = isLightMode
        )
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        when (style) {
            "NONE" -> {
                Text(
                    text = "Sem relógio",
                    style = androidx.compose.ui.text.TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.sp
                    ),
                    color = secondaryTextColor.copy(alpha = 0.6f)
                )
            }
            "CUPERTINO_MINIMAL", "CLEAN_MINIMAL", "MINIMAL" -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = formattedTime.ifBlank { "12:00" },
                        style = androidx.compose.ui.text.TextStyle(
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = (-1.2).sp,
                            lineHeight = 48.sp
                        ),
                        color = primaryTextColor
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (accentColor != Color.White && accentColor != Color(0xFF111827) && accentColor != Color(0xFF334155) && accentColor != Color(0xFF1C1917)) accentColor else secondaryTextColor.copy(alpha = 0.6f))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = dateFormatted.uppercase(Locale.getDefault()),
                            style = androidx.compose.ui.text.TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.2.sp
                            ),
                            color = secondaryTextColor
                        )
                    }
                }
            }

            "EDITORIAL_ELEGANCE", "STACKED_BOLD" -> {
                val parts = formattedTime.split(":")
                val hour = parts.getOrNull(0) ?: "12"
                val min = parts.getOrNull(1) ?: "00"

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = hour,
                            style = androidx.compose.ui.text.TextStyle(
                                fontSize = 52.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = (-2).sp,
                                lineHeight = 54.sp
                            ),
                            color = primaryTextColor
                        )
                        Text(
                            text = ":",
                            style = androidx.compose.ui.text.TextStyle(
                                fontSize = 46.sp,
                                fontWeight = FontWeight.Light
                            ),
                            color = if (accentColor != Color.White && accentColor != Color(0xFF111827) && accentColor != Color(0xFF334155) && accentColor != Color(0xFF1C1917)) accentColor else secondaryTextColor,
                            modifier = Modifier.padding(start = 2.dp, end = 2.dp, bottom = 4.dp)
                        )
                        Text(
                            text = min,
                            style = androidx.compose.ui.text.TextStyle(
                                fontSize = 52.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = (-2).sp,
                                lineHeight = 54.sp
                            ),
                            color = primaryTextColor
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isLightMode) Color(0x10000000) else Color(0x14FFFFFF))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = dateFormatted,
                            style = androidx.compose.ui.text.TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.4.sp
                            ),
                            color = secondaryTextColor
                        )
                    }
                }
            }

            "INLINE_GLANCE", "OVERSIZED_THIN" -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isLightMode) Color(0x0C000000) else Color(0x12FFFFFF))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = formattedTime,
                        style = androidx.compose.ui.text.TextStyle(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = primaryTextColor
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "•",
                        style = androidx.compose.ui.text.TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (accentColor != Color.White && accentColor != Color(0xFF111827) && accentColor != Color(0xFF334155) && accentColor != Color(0xFF1C1917)) accentColor else secondaryTextColor
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = dateFormatted,
                        style = androidx.compose.ui.text.TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp
                        ),
                        color = secondaryTextColor
                    )
                }
            }

            "NOTHING_DOT" -> {
                val dotAccent = if (isCustomAccent) accentColor else Color(0xFFFF3B30)
                val pillBg = if (isLightMode) Color(0x101C1917) else Color(0x14FFFFFF)
                val pillBorder = if (isLightMode) Color(0x1E1C1917) else Color(0x22FFFFFF)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    NothingDotMatrixClock(
                        timeString = timeText,
                        accentColor = dotAccent,
                        isLightMode = isLightMode,
                        dotSize = 5.dp,
                        dotSpacing = 2.6.dp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(pillBg)
                            .border(0.75.dp, pillBorder, CircleShape)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(dotAccent)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = dateFormatted.uppercase(Locale.getDefault()),
                            style = androidx.compose.ui.text.TextStyle(
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.6.sp
                            ),
                            color = secondaryTextColor
                        )
                    }
                }
            }

            HomeClockCatalog.ANALOG_HALO -> AnalogHaloClock(hour24, minuteNow, dateFormatted, palette)
            HomeClockCatalog.WORD_CLOCK -> WordClockFace(hour24, minuteNow, timeText, dateFormatted, palette)
            HomeClockCatalog.MONOLITH -> MonolithClock(hourText, minuteText, dateFormatted, palette)
            HomeClockCatalog.DAY_ARC -> DayArcClock(hour24, minuteNow, timeText, dateFormatted, palette)
            HomeClockCatalog.FLIP -> FlipClock(hourText, minuteText, dateFormatted, palette)
            HomeClockCatalog.OUTLINE_GIANT -> OutlineGiantClock(hourText, minuteText, dateFormatted, palette)

            else -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = formattedTime.ifBlank { "12:00" },
                        style = androidx.compose.ui.text.TextStyle(
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = (-1.2).sp,
                            lineHeight = 48.sp
                        ),
                        color = primaryTextColor
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = dateFormatted.uppercase(Locale.getDefault()),
                        style = androidx.compose.ui.text.TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp
                        ),
                        color = secondaryTextColor
                    )
                }
            }
        }
    }
}
