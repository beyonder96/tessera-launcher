package com.tessera.launcher.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tessera.launcher.data.helper.LyricLine
import com.tessera.launcher.data.helper.LyricsHelper
import com.tessera.launcher.data.helper.LyricsUiState
import com.tessera.launcher.data.helper.TrackLyrics
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * Fundo atmosférico vivo estilo Apple Music com deriva suave de luzes radiais extraídas da capa.
 */
@Composable
fun StandByAmbientAnimatedBackdrop(
    primaryColor: Color,
    secondaryColor: Color,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "standByAmbientDrift")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambientPhase"
    )

    val activePhase = if (isPlaying) phase else 0.4f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        primaryColor,
                        secondaryColor,
                        Color(0xFF141112)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(1400f, 900f)
                )
            )
            .drawWithContent {
                val w = size.width
                val h = size.height
                val orb1Center = Offset(
                    x = w * (0.28f + 0.16f * cos(activePhase)),
                    y = h * (0.34f + 0.14f * sin(activePhase))
                )
                val orb2Center = Offset(
                    x = w * (0.74f + 0.14f * sin(activePhase * 0.8f)),
                    y = h * (0.64f + 0.15f * cos(activePhase * 0.9f))
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = if (isPlaying) 0.62f else 0.38f),
                            Color.Transparent
                        ),
                        center = orb1Center,
                        radius = size.maxDimension * 0.65f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondaryColor.copy(alpha = if (isPlaying) 0.52f else 0.30f),
                            primaryColor.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = orb2Center,
                        radius = size.maxDimension * 0.72f
                    )
                )
                drawContent()
            }
    )
}

/**
 * Painel de letras sincronizadas estilo Apple Music para o StandBy:
 * - Linha ativa em foco (escala spring, opacidade 100%, brilho suave)
 * - Linhas adjacentes com desfoque progressivo no Android 12+ e queda de opacidade em APIs anteriores
 * - Scroll automático centralizado com pausa temporária quando o usuário rola manualmente
 * - Toque em qualquer verso sincronizado para pular para aquele instante (seek)
 */
@Composable
fun StandByLyricsView(
    lyricsState: LyricsUiState,
    positionMs: Long,
    isPlaying: Boolean,
    isLandscape: Boolean,
    onSeekTo: (Long) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = lyricsState,
        transitionSpec = {
            fadeIn(tween(360, easing = FastOutSlowInEasing)) togetherWith
                fadeOut(tween(220))
        },
        contentKey = { state ->
            when (state) {
                LyricsUiState.Idle -> "idle"
                LyricsUiState.Loading -> "loading"
                LyricsUiState.Unavailable -> "unavailable"
                is LyricsUiState.Loaded -> "loaded_${state.lyrics.signature}"
            }
        },
        modifier = modifier,
        label = "standByLyricsState"
    ) { state ->
        when (state) {
            LyricsUiState.Idle -> Box(Modifier.fillMaxSize())

            LyricsUiState.Loading -> {
                StandByLyricsLoadingShimmer(
                    isLandscape = isLandscape,
                    modifier = Modifier.fillMaxSize()
                )
            }

            LyricsUiState.Unavailable -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.45f),
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Letra indisponível para esta faixa",
                        fontSize = if (isLandscape) 18.sp else 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onRetry
                            )
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Tentar novamente",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            is LyricsUiState.Loaded -> {
                StandByLoadedLyricsList(
                    lyrics = state.lyrics,
                    positionMs = positionMs,
                    isPlaying = isPlaying,
                    isLandscape = isLandscape,
                    onSeekTo = onSeekTo,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun StandByLoadedLyricsList(
    lyrics: TrackLyrics,
    positionMs: Long,
    isPlaying: Boolean,
    isLandscape: Boolean,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    var lastUserScrollMs by remember { mutableLongStateOf(0L) }

    val activeIndex by remember(lyrics.lines, lyrics.isSynced, positionMs) {
        derivedStateOf {
            if (!lyrics.isSynced) 0
            else LyricsHelper.findActiveLyricIndex(lyrics.lines, positionMs).coerceAtLeast(0)
        }
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            lastUserScrollMs = System.currentTimeMillis()
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val viewportHeight = maxHeight
        val verticalPad = (viewportHeight * 0.34f).coerceAtLeast(48.dp)
        val centerScrollOffsetPx = remember(viewportHeight, density) {
            with(density) { (viewportHeight * 0.24f).roundToPx() }
        }

        LaunchedEffect(activeIndex, lyrics.signature, lyrics.isSynced) {
            if (!lyrics.isSynced) return@LaunchedEffect
            val userScrolledRecently = (System.currentTimeMillis() - lastUserScrollMs) < 3_800L
            if (userScrolledRecently || listState.isScrollInProgress) return@LaunchedEffect

            val targetIdx = activeIndex.coerceIn(0, (lyrics.lines.size - 1).coerceAtLeast(0))
            runCatching {
                listState.animateScrollToItem(
                    index = targetIdx,
                    scrollOffset = -centerScrollOffsetPx
                )
            }
        }

        // Máscara vertical para esmaecer topo e base suavemente como no Apple Music
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                top = verticalPad,
                bottom = verticalPad,
                start = if (isLandscape) 8.dp else 4.dp,
                end = if (isLandscape) 8.dp else 4.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (isLandscape) 20.dp else 18.dp),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.00f to Color.Transparent,
                            0.14f to Color.Black,
                            0.84f to Color.Black,
                            1.00f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
        ) {
            if (!lyrics.isSynced) {
                item(key = "unsynced_badge") {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "LETRA SIMPLES",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
            }

            itemsIndexed(
                items = lyrics.lines,
                key = { idx, line -> "${lyrics.signature}_${idx}_${line.timestampMs}" }
            ) { index, line ->
                val isBeforeIntro = lyrics.isSynced && positionMs < lyrics.lines.first().timestampMs
                val distance = when {
                    !lyrics.isSynced -> 0
                    isBeforeIntro -> index + 1
                    else -> abs(index - activeIndex)
                }
                val isActive = lyrics.isSynced && !isBeforeIntro && index == activeIndex

                AppleMusicLyricLineRow(
                    line = line,
                    isActive = isActive,
                    isSynced = lyrics.isSynced,
                    isPlaying = isPlaying,
                    distanceFromActive = distance,
                    isLandscape = isLandscape,
                    onClick = {
                        if (lyrics.isSynced) {
                            lastUserScrollMs = 0L
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSeekTo(line.timestampMs)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun AppleMusicLyricLineRow(
    line: LyricLine,
    isActive: Boolean,
    isSynced: Boolean,
    isPlaying: Boolean,
    distanceFromActive: Int,
    isLandscape: Boolean,
    onClick: () -> Unit
) {
    val targetAlpha = when {
        !isSynced -> 0.90f
        isActive -> 1.0f
        distanceFromActive == 1 -> 0.48f
        distanceFromActive == 2 -> 0.29f
        else -> 0.16f
    }
    val targetScale = when {
        !isSynced -> 1.0f
        isActive -> 1.045f
        distanceFromActive == 1 -> 0.96f
        else -> 0.93f
    }
    val targetBlurDp = when {
        !isSynced || isActive -> 0f
        distanceFromActive == 1 -> 0.9f
        distanceFromActive == 2 -> 2.0f
        else -> 3.0f
    }

    val animatedAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "lyricAlpha"
    )
    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "lyricScale"
    )
    val animatedBlur by animateFloatAsState(
        targetValue = targetBlurDp,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "lyricBlur"
    )

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && animatedBlur > 0.1f) {
        Modifier.blur(animatedBlur.dp)
    } else {
        Modifier
    }

    val pulseTransition = rememberInfiniteTransition(label = "instrumentalPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val baseFontSize = if (isLandscape) 26.sp else 23.sp
    val baseLineHeight = if (isLandscape) 33.sp else 30.sp
    val finalScale = if (line.isInstrumental && isActive && isPlaying) {
        animatedScale * pulseScale
    } else {
        animatedScale
    }

    Text(
        text = line.text,
        fontSize = baseFontSize,
        lineHeight = baseLineHeight,
        fontWeight = if (isActive || !isSynced) FontWeight.ExtraBold else FontWeight.Bold,
        letterSpacing = (-0.4).sp,
        color = Color.White,
        textAlign = TextAlign.Start,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = animatedAlpha
                scaleX = finalScale
                scaleY = finalScale
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
            .then(blurModifier)
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                enabled = isSynced,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 2.dp)
    )
}

@Composable
private fun StandByLyricsLoadingShimmer(
    isLandscape: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "lyricsShimmer")
    val shimmerAlpha by transition.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmerAlpha"
    )
    val widths = remember { listOf(0.76f, 0.92f, 0.62f, 0.86f, 0.54f) }

    Column(
        modifier = modifier.padding(horizontal = if (isLandscape) 12.dp else 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically)
    ) {
        widths.forEachIndexed { idx, frac ->
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .height(if (idx == 1) 28.dp else 22.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = if (idx == 1) shimmerAlpha * 1.4f else shimmerAlpha))
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF1F1A24, widthDp = 420, heightDp = 320)
@Composable
private fun StandByLyricsViewPreview() {
    val sample = TrackLyrics(
        signature = "preview",
        trackName = "Exemplo",
        artistName = "Artista",
        isSynced = true,
        lines = listOf(
            LyricLine(0L, "Quando a luz do dia se apagar"),
            LyricLine(4_000L, "E o silêncio começar a falar"),
            LyricLine(8_000L, "A música continua no ar"),
            LyricLine(12_000L, "No ritmo calmo de respirar")
        )
    )
    Box(modifier = Modifier.fillMaxSize()) {
        StandByAmbientAnimatedBackdrop(
            primaryColor = Color(0xFF4B3768),
            secondaryColor = Color(0xFF21182E),
            isPlaying = true
        )
        StandByLyricsView(
            lyricsState = LyricsUiState.Loaded(sample),
            positionMs = 4_500L,
            isPlaying = true,
            isLandscape = true,
            onSeekTo = {},
            onRetry = {}
        )
    }
}
