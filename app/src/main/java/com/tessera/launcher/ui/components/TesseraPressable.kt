package com.tessera.launcher.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.SemanticsModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.tessera.launcher.ui.theme.tokens.LateralSpatialMath
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * CompositionLocal que expõe uma lambda estável `() -> Float` com o progresso contínuo (0f..1f)
 * da Tela Lateral (-1). Por ser uma lambda lida exclusivamente dentro do `Modifier.graphicsLayer`,
 * a animação e o arraste ocorrem 100% na GPU sem disparar nenhuma recomposição de Compose!
 */
val LocalLateralPanelProgress = compositionLocalOf<() -> Float> { { 1f } }

private val PressSpringSpec = spring<Float>(dampingRatio = 0.62f, stiffness = 480f)
private val SheenTweenSpec = tween<Float>(durationMillis = 120)

/**
 * Modificador universal de física tátil elástica com micro-reflexo luminoso e háptica,
 * implementado via `Modifier.Node` zero-alocação em GPU (`placeWithLayer` + `Brush` em cache).
 */
fun Modifier.tesseraPressable(
    pressedScale: Float = 0.95f,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    showPressSheen: Boolean = true
): Modifier = this then TesseraPressableElement(
    pressedScale = pressedScale,
    onClick = onClick,
    onLongClick = onLongClick,
    enabled = enabled,
    showPressSheen = showPressSheen
)

private data class TesseraPressableElement(
    val pressedScale: Float,
    val onClick: (() -> Unit)?,
    val onLongClick: (() -> Unit)?,
    val enabled: Boolean,
    val showPressSheen: Boolean
) : ModifierNodeElement<TesseraPressableNode>() {

    override fun create(): TesseraPressableNode = TesseraPressableNode(
        pressedScale = pressedScale,
        onClick = onClick,
        onLongClick = onLongClick,
        enabled = enabled,
        showPressSheen = showPressSheen
    )

    override fun update(node: TesseraPressableNode) {
        node.updateParams(
            pressedScale = pressedScale,
            onClick = onClick,
            onLongClick = onLongClick,
            enabled = enabled,
            showPressSheen = showPressSheen
        )
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "tesseraPressable"
        properties["pressedScale"] = pressedScale
        properties["enabled"] = enabled
        properties["showPressSheen"] = showPressSheen
    }
}

private class TesseraPressableNode(
    var pressedScale: Float,
    var onClick: (() -> Unit)?,
    var onLongClick: (() -> Unit)?,
    var enabled: Boolean,
    var showPressSheen: Boolean
) : DelegatingNode(),
    LayoutModifierNode,
    DrawModifierNode,
    SemanticsModifierNode,
    CompositionLocalConsumerModifierNode {

    private val scaleAnim = Animatable(1f)
    private val sheenAnim = Animatable(0f)

    private var cachedSize: Size = Size.Unspecified
    private var cachedSheenBrush: Brush? = null

    private val pointerNode = delegate(
        SuspendingPointerInputModifierNode {
            detectTapGestures(
                onPress = {
                    if (!enabled || (onClick == null && onLongClick == null)) return@detectTapGestures
                    animatePressState(pressed = true)
                    try {
                        tryAwaitRelease()
                    } finally {
                        animatePressState(pressed = false)
                    }
                },
                onTap = {
                    if (enabled) {
                        onClick?.let { action ->
                            currentValueOf(LocalHapticFeedback)
                                .performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            action.invoke()
                        }
                    }
                },
                onLongPress = {
                    if (enabled) {
                        onLongClick?.let { longAction ->
                            currentValueOf(LocalHapticFeedback)
                                .performHapticFeedback(HapticFeedbackType.LongPress)
                            longAction.invoke()
                        }
                    }
                }
            )
        }
    )

    private fun animatePressState(pressed: Boolean) {
        coroutineScope.launch {
            val targetScale = if (pressed && enabled) pressedScale else 1f
            scaleAnim.animateTo(targetScale, PressSpringSpec)
        }
        coroutineScope.launch {
            val targetSheen = if (pressed && enabled && showPressSheen) 0.12f else 0f
            sheenAnim.animateTo(targetSheen, SheenTweenSpec)
        }
    }

    fun updateParams(
        pressedScale: Float,
        onClick: (() -> Unit)?,
        onLongClick: (() -> Unit)?,
        enabled: Boolean,
        showPressSheen: Boolean
    ) {
        this.pressedScale = pressedScale
        this.onClick = onClick
        this.onLongClick = onLongClick
        this.enabled = enabled
        this.showPressSheen = showPressSheen
        if (!enabled && isAttached) {
            animatePressState(pressed = false)
        }
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val s = scaleAnim.value
                scaleX = s
                scaleY = s
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val alpha = sheenAnim.value
        if (alpha > 0.002f && size.width > 0f && size.height > 0f) {
            if (cachedSheenBrush == null || cachedSize != size) {
                cachedSize = size
                cachedSheenBrush = Brush.radialGradient(
                    colors = listOf(Color.White, Color.Transparent),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.width.coerceAtLeast(size.height)
                )
            }
            cachedSheenBrush?.let { brush ->
                drawRect(brush = brush, alpha = alpha)
            }
        }
    }

    override fun SemanticsPropertyReceiver.applySemantics() {
        if (onClick != null || onLongClick != null) {
            role = Role.Button
            if (!enabled) disabled()
            onClick?.let { action ->
                onClick(action = {
                    if (enabled) {
                        action()
                        true
                    } else {
                        false
                    }
                })
            }
            onLongClick?.let { longAction ->
                onLongClick(action = {
                    if (enabled) {
                        longAction()
                        true
                    } else {
                        false
                    }
                })
            }
        }
    }
}

/**
 * Componente que orquestra a entrada e saída escalonadas (stagger cascade) dos blocos da página.
 * Executado inteiramente via GPU (`Modifier.graphicsLayer`) sem disparar recomposições de Compose,
 * sincronizado em tempo real tanto no arraste 1:1 com o dedo quanto na animação lenta de ~650ms.
 */
@Composable
fun JournalCascadeItem(
    index: Int,
    visible: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (!visible) return
    val progressProvider = LocalLateralPanelProgress.current
    // Se o item for composto quando o painel já está aberto (ex: posts carregados via rede no Feed),
    // executa um fade suave local; caso contrário, é 100% governado pelo progresso espacial bidirecional.
    val mountedAfterOpen = remember { progressProvider() > 0.96f }
    val mountAnim = remember { Animatable(if (mountedAfterOpen) 0f else 1f) }

    LaunchedEffect(mountedAfterOpen) {
        if (mountedAfterOpen) {
            delay((index.coerceAtMost(8) * 36L))
            mountAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 380, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
            )
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            val spatialProgress = LateralSpatialMath.cascadeItemProgress(progressProvider(), index)
            val effective = spatialProgress * mountAnim.value
            alpha = effective
            translationY = (1f - effective) * 24.dp.toPx()
            translationX = -(1f - effective) * 16.dp.toPx()
            val s = 0.955f + (0.045f * effective)
            scaleX = s
            scaleY = s
        }
    ) {
        content()
    }
}
