package com.tessera.launcher.ui.components

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tessera.launcher.ui.theme.LightTextPrimary
import com.tessera.launcher.ui.theme.LightTextSecondary
import com.tessera.launcher.ui.theme.TextPrimary
import com.tessera.launcher.ui.theme.TextSecondary
import com.tessera.launcher.ui.theme.tokens.tesseraPressFeedback
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Immutable
enum class SpringyInputSubmitMode {
    INSTANT_CONFIRM,
    EXTERNAL_VALIDATION
}

/**
 * Motor matemático puro da animação "Springy Input" (120Hz, zero alocação por frame).
 * Molas 1D integradas em sub-steps + avaliadores de keyframes para cada glifo e cursor elástico.
 */
internal object SpringyInputMath {
    private val STRICT_EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$")
    private val OTP_SPLIT_REGEX = Regex("[:|\\s]+")
    private val OTP_CODE_REGEX = Regex("^\\d{6}$")

    private val dropEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
    private val outEasing = CubicBezierEasing(0.5f, 0f, 0.75f, 0f)
    private val nopeEasing = FastOutSlowInEasing

    const val DROP_DURATION_SEC = 0.50f
    const val OUT_DURATION_SEC = 0.34f
    const val NOPE_DURATION_SEC = 0.46f
    const val FLY_DURATION_SEC = 0.42f

    internal class Spring1D(
        var x: Float,
        var k: Float = 400f,
        var c: Float = 30f
    ) {
        var v: Float = 0f
        var t: Float = x

        fun tune(newK: Float, newC: Float, reduceMotion: Boolean = false) {
            k = newK
            c = if (reduceMotion) 2f * sqrt(newK) else newC
        }

        fun step(dt: Float) {
            val a = -k * (x - t) - c * v
            v += a * dt
            x += v * dt
        }

        fun stepSubdivided(dt: Float, subSteps: Int = 4) {
            if (dt <= 0f) return
            val clamped = dt.coerceIn(0f, 1f / 30f)
            val subDt = clamped / subSteps
            for (i in 0 until subSteps) {
                step(subDt)
            }
        }

        fun isAtRest(posThreshold: Float = 0.2f, velThreshold: Float = 0.8f): Boolean {
            return abs(x - t) <= posThreshold && abs(v) <= velThreshold
        }
    }

    internal data class TextDiffRange(
        val prefixLen: Int,
        val suffixLen: Int,
        val removedStart: Int,
        val removedEndExclusive: Int,
        val insertedText: String
    )

    fun computeTextDiff(prev: String, next: String): TextDiffRange {
        var a = 0
        while (a < prev.length && a < next.length && prev[a] == next[a]) {
            a++
        }
        var b = 0
        while (
            b < prev.length - a &&
            b < next.length - a &&
            prev[prev.length - 1 - b] == next[next.length - 1 - b]
        ) {
            b++
        }
        return TextDiffRange(
            prefixLen = a,
            suffixLen = b,
            removedStart = a,
            removedEndExclusive = prev.length - b,
            insertedText = next.substring(a, next.length - b)
        )
    }

    fun isValidEmailInput(raw: String, allowOtpSuffix: Boolean = false): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        if (!allowOtpSuffix) {
            return STRICT_EMAIL_REGEX.matches(trimmed)
        }
        val parts = trimmed.split(OTP_SPLIT_REGEX, limit = 2)
        return when (parts.size) {
            1 -> STRICT_EMAIL_REGEX.matches(parts[0])
            2 -> STRICT_EMAIL_REGEX.matches(parts[0]) && OTP_CODE_REGEX.matches(parts[1])
            else -> false
        }
    }

    fun computeCaretStretchDp(velocityDpPerSec: Float): Float {
        return (abs(velocityDpPerSec) / 80f).coerceAtMost(7f)
    }

    @Immutable
    internal data class GlyphPose(
        val txDp: Float = 0f,
        val tyDp: Float = 0f,
        val rotateDeg: Float = 0f,
        val scale: Float = 1f,
        val alpha: Float = 1f
    )

    fun evaluateDropPose(elapsedSec: Float, delaySec: Float): GlyphPose {
        if (elapsedSec < delaySec) {
            return GlyphPose(
                tyDp = 14f,
                rotateDeg = -16f,
                scale = 0.5f,
                alpha = 0f
            )
        }
        val raw = ((elapsedSec - delaySec) / DROP_DURATION_SEC).coerceIn(0f, 1f)
        if (raw >= 1f) return GlyphPose()
        return when {
            raw <= 0.55f -> {
                val u = dropEasing.transform(raw / 0.55f)
                GlyphPose(
                    tyDp = lerpFloat(14f, -3f, u),
                    rotateDeg = lerpFloat(-16f, 4f, u),
                    scale = lerpFloat(0.5f, 1.10f, u),
                    alpha = lerpFloat(0f, 1f, u)
                )
            }
            raw <= 0.80f -> {
                val u = dropEasing.transform((raw - 0.55f) / 0.25f)
                GlyphPose(
                    tyDp = lerpFloat(-3f, 1f, u),
                    rotateDeg = lerpFloat(4f, -1f, u),
                    scale = lerpFloat(1.10f, 0.98f, u),
                    alpha = 1f
                )
            }
            else -> {
                val u = dropEasing.transform((raw - 0.80f) / 0.20f)
                GlyphPose(
                    tyDp = lerpFloat(1f, 0f, u),
                    rotateDeg = lerpFloat(-1f, 0f, u),
                    scale = lerpFloat(0.98f, 1f, u),
                    alpha = 1f
                )
            }
        }
    }

    fun evaluateOutPose(elapsedSec: Float): GlyphPose {
        val raw = (elapsedSec / OUT_DURATION_SEC).coerceIn(0f, 1f)
        val p = outEasing.transform(raw)
        return GlyphPose(
            tyDp = lerpFloat(0f, -18f, p),
            rotateDeg = lerpFloat(0f, 20f, p),
            scale = lerpFloat(1f, 0.5f, p),
            alpha = lerpFloat(1f, 0f, p)
        )
    }

    fun evaluateNopePose(elapsedSec: Float, delaySec: Float): GlyphPose {
        if (elapsedSec < delaySec) return GlyphPose()
        val raw = ((elapsedSec - delaySec) / NOPE_DURATION_SEC).coerceIn(0f, 1f)
        if (raw >= 1f) return GlyphPose()
        return when {
            raw <= 0.20f -> {
                val u = nopeEasing.transform(raw / 0.20f)
                GlyphPose(txDp = lerpFloat(0f, -4f, u), rotateDeg = lerpFloat(0f, -8f, u))
            }
            raw <= 0.40f -> {
                val u = nopeEasing.transform((raw - 0.20f) / 0.20f)
                GlyphPose(txDp = lerpFloat(-4f, 4f, u), rotateDeg = lerpFloat(-8f, 6f, u))
            }
            raw <= 0.60f -> {
                val u = nopeEasing.transform((raw - 0.40f) / 0.20f)
                GlyphPose(txDp = lerpFloat(4f, -2f, u), rotateDeg = lerpFloat(6f, 0f, u))
            }
            raw <= 0.80f -> {
                val u = nopeEasing.transform((raw - 0.60f) / 0.20f)
                GlyphPose(txDp = lerpFloat(-2f, 1f, u), rotateDeg = 0f)
            }
            else -> {
                val u = nopeEasing.transform((raw - 0.80f) / 0.20f)
                GlyphPose(txDp = lerpFloat(1f, 0f, u), rotateDeg = 0f)
            }
        }
    }

    fun evaluateFlyPose(elapsedSec: Float, delaySec: Float): GlyphPose {
        if (elapsedSec < delaySec) return GlyphPose()
        val raw = ((elapsedSec - delaySec) / FLY_DURATION_SEC).coerceIn(0f, 1f)
        val p = outEasing.transform(raw)
        return GlyphPose(
            tyDp = lerpFloat(0f, -28f, p),
            scale = lerpFloat(1f, 0.6f, p),
            alpha = lerpFloat(1f, 0f, p)
        )
    }

    private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float {
        return start + (stop - start) * fraction
    }
}

private class ActiveGlyph(
    val char: Char,
    var dropStartedAtSec: Float,
    var dropDelaySec: Float,
    var nopeStartedAtSec: Float = -10f,
    var nopeDelaySec: Float = 0f,
    var flyStartedAtSec: Float = -10f,
    var flyDelaySec: Float = 0f
)

private class ExitingGlyph(
    val char: Char,
    val leftDp: Float,
    val startedAtSec: Float
)

private val SpringyPillGreen = Color(0xFF34D17A)
private val SpringyPillOnGreen = Color(0xFF04140A)
private val SpringyErrorOrange = Color(0xFFFF9F0A)

/**
 * Campo de e-mail nativo 120Hz inspirado no estudo de movimento "Springy Input":
 * cada caractere entra com bounce e rotação elástica, caracteres removidos flutuam para cima,
 * o cursor se estica de acordo com sua velocidade e o envio bem-sucedido transforma o campo em pílula verde.
 */
@Composable
fun SpringyEmailInput(
    initialValue: String,
    label: String = "Endereço de e-mail",
    successLabel: String = "E-mail vinculado",
    emptyErrorText: String = "Digite seu e-mail primeiro",
    invalidErrorText: String = "Esse e-mail parece incorreto, confira novamente",
    externalHelperText: String? = null,
    isExternalHelperError: Boolean = false,
    submitMode: SpringyInputSubmitMode = SpringyInputSubmitMode.INSTANT_CONFIRM,
    startsConfirmed: Boolean = false,
    isConfirmedExternal: Boolean = false,
    isLoading: Boolean = false,
    allowOtpSuffix: Boolean = false,
    allowTapToEditWhenConfirmed: Boolean = true,
    isLightMode: Boolean,
    accentColor: Color,
    onValidSubmit: (String) -> Unit,
    onValueChange: ((String) -> Unit)? = null,
    onEditConfirmed: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val densityValue = density.density
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer(cacheSize = 128)

    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val textPrimary = if (isLightMode) LightTextPrimary else TextPrimary
    val textSecondary = if (isLightMode) LightTextSecondary else TextSecondary

    val sharedTextStyle = remember {
        TextStyle(
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 22.sp,
            letterSpacing = 0.sp,
            fontFeatureSettings = "\"kern\" 0"
        )
    }

    val glyphLayoutCache = remember(densityValue, sharedTextStyle) {
        HashMap<Char, TextLayoutResult>(64)
    }

    fun getGlyphLayout(ch: Char): TextLayoutResult {
        return glyphLayoutCache.getOrPut(ch) {
            val displayStr = if (ch == ' ') "\u00A0" else ch.toString()
            textMeasurer.measure(
                text = displayStr,
                style = sharedTextStyle,
                softWrap = false,
                maxLines = 1
            )
        }
    }

    fun glyphAdvanceDp(ch: Char): Float {
        val layout = getGlyphLayout(ch)
        val px = maxOf(layout.getLineRight(0), layout.size.width.toFloat())
        return px / densityValue
    }

    val focusRequester = remember { FocusRequester() }
    var textFieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = initialValue,
                selection = TextRange(initialValue.length)
            )
        )
    }

    val initialConfirmed = (startsConfirmed || isConfirmedExternal) && initialValue.isNotBlank()
    var isFocused by remember { mutableStateOf(false) }
    var isError by remember { mutableStateOf(false) }
    var localErrorText by remember { mutableStateOf<String?>(null) }
    var isFlyInProgress by remember { mutableStateOf(false) }
    var isConfirmedPill by remember { mutableStateOf(initialConfirmed) }
    var pendingFocusAfterReset by remember { mutableStateOf(false) }

    LaunchedEffect(pendingFocusAfterReset, isConfirmedPill) {
        if (pendingFocusAfterReset && !isConfirmedPill) {
            pendingFocusAfterReset = false
            runCatching { focusRequester.requestFocus() }
        }
    }

    val activeGlyphs = remember {
        ArrayList<ActiveGlyph>(initialValue.length + 16).apply {
            for (ch in initialValue) {
                add(ActiveGlyph(char = ch, dropStartedAtSec = -10f, dropDelaySec = 0f))
            }
        }
    }
    val exitingGlyphs = remember { ArrayList<ExitingGlyph>(12) }

    val caretSpring = remember {
        SpringyInputMath.Spring1D(x = 0f, k = 700f, c = 32f).apply {
            tune(700f, 32f, reduceMotion)
        }
    }
    val labelSpring = remember {
        SpringyInputMath.Spring1D(
            x = if (initialValue.isNotEmpty()) 1f else 0f,
            k = 420f,
            c = 26f
        ).apply {
            tune(420f, 26f, reduceMotion)
        }
    }
    val widthSpring = remember {
        SpringyInputMath.Spring1D(
            x = if (initialConfirmed) 232f else 0f,
            k = 300f,
            c = 20f
        ).apply {
            tune(300f, 20f, reduceMotion)
        }
    }
    val shakeSpring = remember {
        SpringyInputMath.Spring1D(x = 0f, k = 700f, c = 10f).apply {
            tune(700f, 10f, reduceMotion)
        }
    }

    var simTimeSec by remember { mutableFloatStateOf(0f) }
    var lastMoveSec by remember { mutableFloatStateOf(0f) }
    var scrollDp by remember { mutableFloatStateOf(0f) }
    var boxWidthDp by remember { mutableFloatStateOf(220f) }
    var fullWidthDp by remember { mutableFloatStateOf(300f) }
    var flyMorphTargetSec by remember { mutableFloatStateOf(-1f) }
    var widthResetToZeroSec by remember { mutableFloatStateOf(-1f) }
    var wakeTick by remember { mutableIntStateOf(0) }
    var frameTick by remember { mutableLongStateOf(0L) }

    fun targetSuccessWidthDp(): Float = min(fullWidthDp, 232f).coerceAtLeast(184f)

    fun computeCaretTargetDp(selEnd: Int): Float {
        val count = selEnd.coerceIn(0, activeGlyphs.size)
        var x = 0f
        for (i in 0 until count) {
            x += glyphAdvanceDp(activeGlyphs[i].char)
        }
        return x
    }

    // Inicializa posição do cursor quando há valor pré-preenchido
    LaunchedEffect(Unit) {
        val initialCaret = computeCaretTargetDp(textFieldValue.selection.end)
        caretSpring.x = initialCaret
        caretSpring.t = initialCaret
        if (initialConfirmed && fullWidthDp > 1f) {
            val targetW = targetSuccessWidthDp()
            widthSpring.x = targetW
            widthSpring.t = targetW
        }
        frameTick++
    }

    fun startSuccessFlyAndMorph() {
        isError = false
        localErrorText = null
        val now = simTimeSec
        if (activeGlyphs.isEmpty() || reduceMotion) {
            isFlyInProgress = false
            isConfirmedPill = true
            val full = fullWidthDp.coerceAtLeast(184f)
            widthSpring.x = full
            widthSpring.v = 0f
            widthSpring.tune(300f, 20f, reduceMotion)
            widthSpring.t = targetSuccessWidthDp()
            focusManager.clearFocus()
            wakeTick++
            return
        }
        isFlyInProgress = true
        for (i in activeGlyphs.indices) {
            val g = activeGlyphs[i]
            g.dropStartedAtSec = -10f
            g.nopeStartedAtSec = -10f
            g.flyStartedAtSec = now
            g.flyDelaySec = i * 0.016f
        }
        flyMorphTargetSec = now + 0.25f + activeGlyphs.size * 0.016f
        wakeTick++
    }

    fun resetFromConfirmedPill(requestFocus: Boolean) {
        isConfirmedPill = false
        isFlyInProgress = false
        flyMorphTargetSec = -1f
        val full = fullWidthDp.coerceAtLeast(220f)
        if (widthSpring.x <= 1f) {
            widthSpring.x = targetSuccessWidthDp()
        }
        widthSpring.tune(240f, 20f, reduceMotion)
        widthSpring.t = full
        widthResetToZeroSec = simTimeSec + 0.60f

        val text = textFieldValue.text
        activeGlyphs.clear()
        for (ch in text) {
            activeGlyphs.add(ActiveGlyph(char = ch, dropStartedAtSec = -10f, dropDelaySec = 0f))
        }
        exitingGlyphs.clear()
        val endCaret = computeCaretTargetDp(text.length)
        caretSpring.x = endCaret
        caretSpring.t = endCaret
        caretSpring.v = 0f
        textFieldValue = textFieldValue.copy(selection = TextRange(text.length))
        labelSpring.t = if (text.isNotEmpty()) 1f else 0f
        lastMoveSec = simTimeSec
        if (requestFocus) {
            pendingFocusAfterReset = true
        }
        wakeTick++
    }

    // Sincroniza quando `initialValue` muda externamente (ex.: login Google ou atualização do cofre)
    LaunchedEffect(initialValue) {
        if (initialValue != textFieldValue.text && !isFocused && !isFlyInProgress) {
            textFieldValue = TextFieldValue(
                text = initialValue,
                selection = TextRange(initialValue.length)
            )
            activeGlyphs.clear()
            for (ch in initialValue) {
                activeGlyphs.add(ActiveGlyph(char = ch, dropStartedAtSec = -10f, dropDelaySec = 0f))
            }
            exitingGlyphs.clear()
            val targetCaret = computeCaretTargetDp(initialValue.length)
            caretSpring.x = targetCaret
            caretSpring.t = targetCaret
            caretSpring.v = 0f
            labelSpring.t = if (initialValue.isNotEmpty()) 1f else 0f
            wakeTick++
            frameTick++
        }
    }

    // Sincroniza confirmação externa (ex.: validação no Worker concluiu com Pro ativo)
    LaunchedEffect(isConfirmedExternal) {
        if (submitMode == SpringyInputSubmitMode.EXTERNAL_VALIDATION) {
            if (isConfirmedExternal && !isConfirmedPill && !isFlyInProgress) {
                startSuccessFlyAndMorph()
            } else if (!isConfirmedExternal && isConfirmedPill) {
                resetFromConfirmedPill(requestFocus = false)
            }
        }
    }

    fun applyTextFieldChange(nextValue: TextFieldValue) {
        val prevText = textFieldValue.text
        val nextText = nextValue.text
        textFieldValue = nextValue
        lastMoveSec = simTimeSec

        if (nextText != prevText) {
            val diff = SpringyInputMath.computeTextDiff(prevText, nextText)
            var cursorX = 0f
            val removedCount = diff.removedEndExclusive - diff.removedStart
            if (removedCount > 0) {
                for (i in 0 until diff.removedStart) {
                    cursorX += glyphAdvanceDp(activeGlyphs[i].char)
                }
                for (i in diff.removedStart until diff.removedEndExclusive) {
                    val removed = activeGlyphs[i]
                    if (!reduceMotion) {
                        exitingGlyphs.add(
                            ExitingGlyph(
                                char = removed.char,
                                leftDp = cursorX,
                                startedAtSec = simTimeSec
                            )
                        )
                    }
                    cursorX += glyphAdvanceDp(removed.char)
                }
                for (k in 0 until removedCount) {
                    activeGlyphs.removeAt(diff.removedStart)
                }
            }

            if (diff.insertedText.isNotEmpty()) {
                val insertStart = diff.removedStart
                for (i in diff.insertedText.indices) {
                    val ch = diff.insertedText[i]
                    activeGlyphs.add(
                        insertStart + i,
                        ActiveGlyph(
                            char = ch,
                            dropStartedAtSec = if (reduceMotion) -10f else simTimeSec,
                            dropDelaySec = min(i, 30) * 0.018f
                        )
                    )
                }
            }

            isError = false
            localErrorText = null
            onValueChange?.invoke(nextText)
        }

        labelSpring.t = if (isFocused || nextText.isNotEmpty()) 1f else 0f
        caretSpring.t = computeCaretTargetDp(nextValue.selection.end)
        wakeTick++
    }

    fun triggerSubmit() {
        if (isFlyInProgress || isConfirmedPill || isLoading) return
        val trimmed = textFieldValue.text.trim()
        if (!SpringyInputMath.isValidEmailInput(trimmed, allowOtpSuffix = allowOtpSuffix)) {
            isError = true
            localErrorText = if (trimmed.isEmpty()) emptyErrorText else invalidErrorText
            val now = simTimeSec
            if (!reduceMotion) {
                for (i in activeGlyphs.indices) {
                    val g = activeGlyphs[i]
                    g.dropStartedAtSec = -10f
                    g.nopeStartedAtSec = now
                    g.nopeDelaySec = i * 0.014f
                }
                shakeSpring.v += 420f
            }
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            runCatching { focusRequester.requestFocus() }
            wakeTick++
            return
        }

        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onValidSubmit(trimmed)
        if (submitMode == SpringyInputSubmitMode.INSTANT_CONFIRM) {
            startSuccessFlyAndMorph()
        }
    }

    // Loop de física 120Hz orientado sob demanda (para imediatamente quando todas as molas estabilizam)
    LaunchedEffect(wakeTick, isFocused, isConfirmedPill, isFlyInProgress, reduceMotion) {
        var lastNanos = 0L
        while (true) {
            val now = simTimeSec
            var hasActiveGlyphAnim = exitingGlyphs.isNotEmpty()
            if (!hasActiveGlyphAnim) {
                for (i in activeGlyphs.indices) {
                    val g = activeGlyphs[i]
                    val dropActive = g.dropStartedAtSec >= 0f &&
                        now - g.dropStartedAtSec < SpringyInputMath.DROP_DURATION_SEC + g.dropDelaySec + 0.02f
                    val nopeActive = g.nopeStartedAtSec >= 0f &&
                        now - g.nopeStartedAtSec < SpringyInputMath.NOPE_DURATION_SEC + g.nopeDelaySec + 0.02f
                    val flyActive = g.flyStartedAtSec >= 0f
                    if (dropActive || nopeActive || flyActive) {
                        hasActiveGlyphAnim = true
                        break
                    }
                }
            }

            val wantScroll = (caretSpring.t - boxWidthDp + 6f).coerceAtLeast(0f)
            val scrollNeedsStep = abs(wantScroll - scrollDp) >= 0.3f

            val hasActivePhysics = !caretSpring.isAtRest(0.15f, 0.6f) ||
                !labelSpring.isAtRest(0.005f, 0.02f) ||
                !widthSpring.isAtRest(0.3f, 0.8f) ||
                !shakeSpring.isAtRest(0.15f, 0.8f) ||
                scrollNeedsStep ||
                hasActiveGlyphAnim ||
                flyMorphTargetSec >= 0f ||
                widthResetToZeroSec >= 0f

            if (hasActivePhysics) {
                withFrameNanos { frameNanos ->
                    val dt = if (lastNanos == 0L) {
                        1f / 60f
                    } else {
                        ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 1f / 30f)
                    }
                    lastNanos = frameNanos
                    simTimeSec += dt

                    caretSpring.t = computeCaretTargetDp(textFieldValue.selection.end)
                    labelSpring.t = if (isFocused || textFieldValue.text.isNotEmpty()) 1f else 0f

                    caretSpring.stepSubdivided(dt)
                    labelSpring.stepSubdivided(dt)
                    widthSpring.stepSubdivided(dt)
                    shakeSpring.stepSubdivided(dt)

                    val targetScroll = (caretSpring.t - boxWidthDp + 6f).coerceAtLeast(0f)
                    scrollDp += (targetScroll - scrollDp) * 0.25f
                    if (abs(targetScroll - scrollDp) < 0.3f) {
                        scrollDp = targetScroll
                    }

                    // Remove glifos saindo já finalizados
                    for (i in exitingGlyphs.indices.reversed()) {
                        if (simTimeSec - exitingGlyphs[i].startedAtSec >= SpringyInputMath.OUT_DURATION_SEC) {
                            exitingGlyphs.removeAt(i)
                        }
                    }

                    // Transiciona de wave `fly` para morph verde
                    if (flyMorphTargetSec >= 0f && simTimeSec >= flyMorphTargetSec) {
                        flyMorphTargetSec = -1f
                        isFlyInProgress = false
                        isConfirmedPill = true
                        val full = fullWidthDp.coerceAtLeast(184f)
                        widthSpring.x = full
                        widthSpring.v = 0f
                        widthSpring.tune(300f, 20f, reduceMotion)
                        widthSpring.t = targetSuccessWidthDp()
                        focusManager.clearFocus()
                    }

                    // Após voltar à largura total, libera largura natural
                    if (widthResetToZeroSec >= 0f && simTimeSec >= widthResetToZeroSec) {
                        widthResetToZeroSec = -1f
                        widthSpring.x = 0f
                        widthSpring.t = 0f
                        widthSpring.v = 0f
                    }

                    frameTick++
                }
            } else if (isFocused && !isConfirmedPill) {
                lastNanos = 0L
                delay(120)
                simTimeSec += 0.12f
                frameTick++
            } else {
                break
            }
        }
    }

    val hasError = isError || isExternalHelperError
    val surfaceBg by animateColorAsState(
        targetValue = when {
            isConfirmedPill -> SpringyPillGreen
            isLightMode -> Color(0xFFF2EFE6)
            else -> Color(0xFF1A1A23)
        },
        animationSpec = tween(durationMillis = 280),
        label = "springy_surface_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isConfirmedPill -> Color.Transparent
            hasError -> SpringyErrorOrange
            isFocused -> if (accentColor == Color.White && isLightMode) {
                Color(0xFF1C1917).copy(alpha = 0.45f)
            } else {
                accentColor.copy(alpha = 0.55f)
            }
            isLightMode -> Color(0xFFDDD8CB)
            else -> Color(0xFF262634)
        },
        animationSpec = tween(durationMillis = 220),
        label = "springy_border"
    )

    val isTextEmpty = textFieldValue.text.isEmpty()
    val goButtonScale by animateFloatAsState(
        targetValue = if (isTextEmpty && !isLoading) 0.82f else 1f,
        animationSpec = spring(stiffness = 480f, dampingRatio = 0.62f),
        label = "springy_go_scale"
    )
    val goButtonAlpha by animateFloatAsState(
        targetValue = if (isTextEmpty && !isLoading) 0.35f else 1f,
        animationSpec = tween(durationMillis = 220),
        label = "springy_go_alpha"
    )

    val checkPathProgress = remember { Animatable(if (initialConfirmed) 1f else 0f) }
    LaunchedEffect(isConfirmedPill) {
        if (isConfirmedPill) {
            if (reduceMotion) {
                checkPathProgress.snapTo(1f)
            } else {
                checkPathProgress.snapTo(0f)
                checkPathProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 450,
                        delayMillis = 160,
                        easing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
                    )
                )
            }
        } else {
            checkPathProgress.snapTo(0f)
        }
    }

    val checkFullPath = remember { Path() }
    val checkPartialPath = remember { Path() }
    val checkMeasure = remember { PathMeasure() }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val measuredFullDp = maxWidth.value
            if (abs(fullWidthDp - measuredFullDp) > 0.5f) {
                fullWidthDp = measuredFullDp
            }

            val pillShape = RoundedCornerShape(28.dp)
            Box(
                modifier = Modifier
                    .layout { measurable, constraints ->
                        @Suppress("UNUSED_VARIABLE")
                        val tick = frameTick
                        val maxPx = constraints.maxWidth
                        val targetWidthPx = if (widthSpring.x > 1f || widthSpring.t > 1f) {
                            (widthSpring.x.coerceAtLeast(180f) * density.density)
                                .roundToInt()
                                .coerceIn(0, maxPx)
                        } else {
                            maxPx
                        }
                        val fixedConstraints = constraints.copy(
                            minWidth = targetWidthPx,
                            maxWidth = targetWidthPx
                        )
                        val placeable = measurable.measure(fixedConstraints)
                        layout(placeable.width, placeable.height) {
                            placeable.placeRelative(0, 0)
                        }
                    }
                    .height(56.dp)
                    .graphicsLayer {
                        @Suppress("UNUSED_VARIABLE")
                        val tick = frameTick
                        translationX = shakeSpring.x * densityValue
                    }
                    .clip(pillShape)
                    .background(surfaceBg)
                    .border(BorderStroke(1.2.dp, borderColor), pillShape)
                    .then(
                        if (isConfirmedPill && allowTapToEditWhenConfirmed) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                resetFromConfirmedPill(requestFocus = true)
                                onEditConfirmed?.invoke()
                            }
                        } else {
                            Modifier
                        }
                    )
            ) {
                // Label flutuante (desliza para cima e reduz escala ao focar ou digitar)
                Text(
                    text = label,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Normal,
                    color = textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 20.dp, end = 60.dp, top = 18.dp)
                        .graphicsLayer {
                            @Suppress("UNUSED_VARIABLE")
                            val tick = frameTick
                            val f = labelSpring.x
                            transformOrigin = TransformOrigin(0f, 0f)
                            translationY = (-11.dp.toPx()) * f
                            val s = 1f - 0.26f * f
                            scaleX = s
                            scaleY = s
                            alpha = if (isConfirmedPill) 0f else 1f
                        }
                )

                // Camada de digitação transparente + Canvas espelho 120Hz
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 58.dp, top = 23.dp)
                        .height(24.dp)
                        .alpha(if (isConfirmedPill) 0f else 1f)
                ) {
                    val currentBoxDp = maxWidth.value
                    if (abs(boxWidthDp - currentBoxDp) > 0.5f) {
                        boxWidthDp = currentBoxDp
                    }

                    BasicTextField(
                        value = textFieldValue,
                        onValueChange = { applyTextFieldChange(it) },
                        enabled = !isConfirmedPill && !isFlyInProgress,
                        singleLine = true,
                        textStyle = sharedTextStyle.copy(color = Color.Transparent),
                        cursorBrush = SolidColor(Color.Transparent),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done,
                            autoCorrectEnabled = false
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { triggerSubmit() }
                        ),
                        modifier = Modifier
                            .fillMaxSize()
                            .focusRequester(focusRequester)
                            .onFocusChanged { state ->
                                if (isFocused != state.isFocused) {
                                    isFocused = state.isFocused
                                    lastMoveSec = simTimeSec
                                    labelSpring.t = if (state.isFocused || textFieldValue.text.isNotEmpty()) 1f else 0f
                                    wakeTick++
                                }
                            }
                    )

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                    ) {
                        @Suppress("UNUSED_VARIABLE")
                        val tick = frameTick
                        val now = simTimeSec
                        val pxPerDp = this.density
                        val scrollPx = scrollDp * pxPerDp
                        val lineHeightPx = 22.sp.toPx()

                        // 1. Caracteres removidos flutuando para fora
                        for (i in exitingGlyphs.indices) {
                            val eg = exitingGlyphs[i]
                            val pose = SpringyInputMath.evaluateOutPose(now - eg.startedAtSec)
                            if (pose.alpha <= 0.01f) continue
                            val layout = getGlyphLayout(eg.char)
                            val wPx = maxOf(layout.getLineRight(0), layout.size.width.toFloat())
                            val baseLeftPx = eg.leftDp * pxPerDp - scrollPx
                            val pivotX = baseLeftPx + wPx * 0.5f
                            val pivotY = lineHeightPx * 0.8f

                            withTransform({
                                translate(
                                    left = pose.txDp * pxPerDp,
                                    top = pose.tyDp * pxPerDp
                                )
                                rotate(degrees = pose.rotateDeg, pivot = Offset(pivotX, pivotY))
                                scale(scaleX = pose.scale, scaleY = pose.scale, pivot = Offset(pivotX, pivotY))
                            }) {
                                drawText(
                                    textLayoutResult = layout,
                                    color = textPrimary,
                                    topLeft = Offset(baseLeftPx, 0f),
                                    alpha = pose.alpha
                                )
                            }
                        }

                        // 2. Caracteres ativos (drop + nope + fly)
                        var cursorDp = 0f
                        for (i in activeGlyphs.indices) {
                            val ag = activeGlyphs[i]
                            val layout = getGlyphLayout(ag.char)
                            val wPx = maxOf(layout.getLineRight(0), layout.size.width.toFloat())
                            val advDp = wPx / pxPerDp

                            val dropPose = if (ag.dropStartedAtSec >= 0f) {
                                SpringyInputMath.evaluateDropPose(now - ag.dropStartedAtSec, ag.dropDelaySec)
                            } else {
                                SpringyInputMath.GlyphPose()
                            }
                            val nopePose = if (ag.nopeStartedAtSec >= 0f) {
                                SpringyInputMath.evaluateNopePose(now - ag.nopeStartedAtSec, ag.nopeDelaySec)
                            } else {
                                SpringyInputMath.GlyphPose()
                            }
                            val flyPose = if (ag.flyStartedAtSec >= 0f) {
                                SpringyInputMath.evaluateFlyPose(now - ag.flyStartedAtSec, ag.flyDelaySec)
                            } else {
                                SpringyInputMath.GlyphPose()
                            }

                            val combinedAlpha = (dropPose.alpha * nopePose.alpha * flyPose.alpha).coerceIn(0f, 1f)
                            if (combinedAlpha > 0.01f) {
                                val totalTxPx = (dropPose.txDp + nopePose.txDp + flyPose.txDp) * pxPerDp
                                val totalTyPx = (dropPose.tyDp + nopePose.tyDp + flyPose.tyDp) * pxPerDp
                                val totalRot = dropPose.rotateDeg + nopePose.rotateDeg + flyPose.rotateDeg
                                val totalScale = dropPose.scale * nopePose.scale * flyPose.scale

                                val baseLeftPx = cursorDp * pxPerDp - scrollPx
                                val pivotX = baseLeftPx + wPx * 0.5f
                                val pivotY = lineHeightPx * 0.8f

                                withTransform({
                                    if (totalTxPx != 0f || totalTyPx != 0f) {
                                        translate(left = totalTxPx, top = totalTyPx)
                                    }
                                    if (totalRot != 0f) {
                                        rotate(degrees = totalRot, pivot = Offset(pivotX, pivotY))
                                    }
                                    if (totalScale != 1f) {
                                        scale(scaleX = totalScale, scaleY = totalScale, pivot = Offset(pivotX, pivotY))
                                    }
                                }) {
                                    drawText(
                                        textLayoutResult = layout,
                                        color = textPrimary,
                                        topLeft = Offset(baseLeftPx, 0f),
                                        alpha = combinedAlpha
                                    )
                                }
                            }
                            cursorDp += advDp
                        }

                        // 3. Cursor elástico que se estica conforme a velocidade de deslocamento
                        if (isFocused && !isFlyInProgress && !isConfirmedPill) {
                            val speed = abs(caretSpring.v)
                            val isIdle = (now - lastMoveSec > 0.55f) && speed < 5f
                            val blinkVisible = !isIdle || (((now - lastMoveSec) * 2f).toInt() % 2 == 0)
                            if (blinkVisible) {
                                val stretchDp = if (reduceMotion) {
                                    0f
                                } else {
                                    SpringyInputMath.computeCaretStretchDp(caretSpring.v)
                                }
                                val caretWidthPx = (2f + stretchDp) * pxPerDp
                                val trailingShiftDp = if (caretSpring.v > 0f) stretchDp else 0f
                                val caretLeftPx = (caretSpring.x - scrollDp - trailingShiftDp) * pxPerDp
                                val caretHeightPx = 19.dp.toPx()
                                val caretTopPx = ((size.height - caretHeightPx) / 2f).coerceAtLeast(0f)

                                drawRoundRect(
                                    color = textPrimary,
                                    topLeft = Offset(caretLeftPx, caretTopPx),
                                    size = Size(caretWidthPx, caretHeightPx),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                )
                            }
                        }
                    }
                }

                // Botão circular de envio ("go")
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 8.dp)
                        .size(40.dp)
                        .graphicsLayer {
                            scaleX = goButtonScale
                            scaleY = goButtonScale
                            alpha = if (isConfirmedPill) 0f else goButtonAlpha
                        }
                        .clip(CircleShape)
                        .background(if (isLightMode) Color(0xFF17181A) else Color.White)
                        .clickable(
                            enabled = !isConfirmedPill && !isFlyInProgress && !isLoading,
                            onClick = { triggerSubmit() }
                        )
                        .tesseraPressFeedback(enabled = !isConfirmedPill && !isLoading),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = if (isLightMode) Color.White else Color.Black,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = "Confirmar e-mail",
                            tint = if (isLightMode) Color.White else Color.Black,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Conteúdo da pílula verde de sucesso (check desenhado por PathMeasure + texto)
                androidx.compose.animation.AnimatedVisibility(
                    visible = isConfirmedPill,
                    enter = fadeIn(animationSpec = tween(durationMillis = 280, delayMillis = 120)),
                    exit = fadeOut(animationSpec = tween(durationMillis = 140)),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Canvas(modifier = Modifier.size(19.dp)) {
                            val progress = checkPathProgress.value
                            if (progress > 0f) {
                                checkFullPath.reset()
                                checkFullPath.moveTo(size.width * (5f / 24f), size.height * (12.5f / 24f))
                                checkFullPath.lineTo(size.width * (9.5f / 24f), size.height * (17f / 24f))
                                checkFullPath.lineTo(size.width * (19f / 24f), size.height * (7.5f / 24f))

                                checkMeasure.setPath(checkFullPath, false)
                                checkPartialPath.reset()
                                checkMeasure.getSegment(
                                    0f,
                                    checkMeasure.length * progress,
                                    checkPartialPath,
                                    true
                                )
                                drawPath(
                                    path = checkPartialPath,
                                    color = SpringyPillOnGreen,
                                    style = Stroke(
                                        width = 2.4.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }

                        Text(
                            text = successLabel,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SpringyPillOnGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        val helperMessage = when {
            isConfirmedPill -> {
                val cleanEmail = textFieldValue.text.trim().lowercase()
                if (allowTapToEditWhenConfirmed && cleanEmail.isNotBlank()) {
                    "$cleanEmail • toque para editar"
                } else null
            }
            localErrorText != null -> localErrorText
            !externalHelperText.isNullOrBlank() -> externalHelperText
            else -> null
        }

        if (!helperMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = helperMessage,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                textAlign = TextAlign.Center,
                color = if (hasError) SpringyErrorOrange else textSecondary,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}
