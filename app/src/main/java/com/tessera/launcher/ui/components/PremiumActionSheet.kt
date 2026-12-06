package com.tessera.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.navigationBarsPadding

/** Paleta adaptativa (claro / escuro / AMOLED) dos modal sheets premium. */
@Immutable
data class PremiumSheetPalette(
    val container: Color,
    val group: Color,
    val groupBorder: Color,
    val divider: Color,
    val handle: Color,
    val medallion: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val danger: Color,
    val dangerContainer: Color,
    val isLight: Boolean
)

fun premiumSheetPalette(isLightMode: Boolean, isAmoledMode: Boolean): PremiumSheetPalette = when {
    isLightMode -> PremiumSheetPalette(
        container = Color(0xFFF7F4EB),
        group = Color(0xFFEFECE2),
        groupBorder = Color(0xFFDDD8CB),
        divider = Color(0xFFDDD8CB),
        handle = Color(0xFFCFC9BA),
        medallion = Color(0xFFE6E1D4),
        textPrimary = Color(0xFF1C1917),
        textSecondary = Color(0xFF6B655E),
        textTertiary = Color(0xFF9A938A),
        danger = Color(0xFFC62828),
        dangerContainer = Color(0x1FC62828),
        isLight = true
    )
    isAmoledMode -> PremiumSheetPalette(
        container = Color(0xFF0A0B0E),
        group = Color(0xFF12141A),
        groupBorder = Color(0x1FFFFFFF),
        divider = Color(0x14FFFFFF),
        handle = Color(0xFF2E3039),
        medallion = Color(0xFF181B22),
        textPrimary = Color(0xFFF7F4EB),
        textSecondary = Color(0xFFA1A1AA),
        textTertiary = Color(0xFF6E6E78),
        danger = Color(0xFFEF5350),
        dangerContainer = Color(0x26EF5350),
        isLight = false
    )
    else -> PremiumSheetPalette(
        container = Color(0xFF12141A),
        group = Color(0xFF1A1D26),
        groupBorder = Color(0x22FFFFFF),
        divider = Color(0x14FFFFFF),
        handle = Color(0xFF33333E),
        medallion = Color(0xFF232733),
        textPrimary = Color(0xFFF7F4EB),
        textSecondary = Color(0xFFA1A1AA),
        textTertiary = Color(0xFF6E6E78),
        danger = Color(0xFFEF5350),
        dangerContainer = Color(0x26EF5350),
        isLight = false
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumModalSheet(
    palette: PremiumSheetPalette,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = palette.container,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(palette.handle)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 20.dp),
            content = content
        )
    }
}

/** Cabeçalho editorial: medalhão + eyebrow + título + subtítulo + fechar. */
@Composable
fun PremiumSheetHeader(
    palette: PremiumSheetPalette,
    eyebrow: String,
    title: String,
    subtitle: String? = null,
    onClose: (() -> Unit)? = null,
    medallion: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        medallion()
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow.uppercase(),
                style = TextStyle(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp
                ),
                color = palette.textTertiary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = title,
                style = TextStyle(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.2).sp,
                    lineHeight = 24.sp
                ),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = TextStyle(fontSize = 12.5.sp, lineHeight = 16.sp),
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (onClose != null) {
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.group)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Fechar",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
fun PremiumIconMedallion(
    palette: PremiumSheetPalette,
    icon: ImageVector,
    tint: Color = palette.textPrimary,
    background: Color = palette.medallion
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun PremiumSectionLabel(palette: PremiumSheetPalette, text: String) {
    Text(
        text = text.uppercase(),
        style = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp),
        color = palette.textTertiary,
        modifier = Modifier.padding(start = 6.dp, top = 18.dp, bottom = 8.dp)
    )
}

/** Cartão agrupado que contém linhas de ação separadas por divisores finos. */
@Composable
fun PremiumActionGroup(
    palette: PremiumSheetPalette,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.group,
        border = BorderStroke(0.5.dp, palette.groupBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
fun PremiumActionDivider(palette: PremiumSheetPalette) {
    HorizontalDivider(
        color = palette.divider,
        thickness = 0.5.dp,
        modifier = Modifier.padding(start = 64.dp)
    )
}

@Composable
fun PremiumActionRow(
    palette: PremiumSheetPalette,
    icon: ImageVector? = null,
    title: String,
    subtitle: String? = null,
    isDestructive: Boolean = false,
    showChevron: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    titleTrailing: (@Composable RowScope.() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val accent = if (isDestructive) palette.danger else palette.textPrimary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        if (leading != null) {
            leading()
        } else if (icon != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isDestructive) palette.dangerContainer else palette.medallion),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.1).sp),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                titleTrailing?.invoke(this)
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = TextStyle(fontSize = 12.5.sp, lineHeight = 16.sp),
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(10.dp))
            trailing()
        } else if (showChevron) {
            Spacer(modifier = Modifier.width(10.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.textTertiary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Botão de rodapé com largura total (primário, secundário ou destrutivo). */
@Composable
fun PremiumSheetButton(
    palette: PremiumSheetPalette,
    text: String,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false,
    isPrimary: Boolean = false,
    onClick: () -> Unit
) {
    val bg = when {
        isDestructive -> palette.danger
        isPrimary -> palette.textPrimary
        else -> palette.group
    }
    val fg = when {
        isDestructive -> Color.White
        isPrimary -> palette.container
        else -> palette.textPrimary
    }
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = bg,
        border = if (!isDestructive && !isPrimary) BorderStroke(0.5.dp, palette.groupBorder) else null,
        modifier = modifier
            .height(50.dp)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = fg
            )
        }
    }
}

@Composable
internal fun rememberPremiumSheetPalette(isLightMode: Boolean, isAmoledMode: Boolean): PremiumSheetPalette =
    remember(isLightMode, isAmoledMode) { premiumSheetPalette(isLightMode, isAmoledMode) }
