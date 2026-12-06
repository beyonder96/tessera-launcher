package com.tessera.launcher.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shortcut
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tessera.launcher.data.helper.IconPackInfo
import com.tessera.launcher.data.model.AppInfo
import com.tessera.launcher.ui.state.AppShortcutItem
import com.tessera.launcher.ui.theme.IconShape
import kotlinx.coroutines.launch

private fun drawableToBitmap(drawable: Drawable): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return drawable.bitmap
    }
    val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 96
    val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 96
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}

/** Páginas internas do sheet de contexto do app. */
private enum class AppMenuPage { MENU, ICON_PICKER, CONFIRM_UNINSTALL }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContextMenu(
    app: AppInfo,
    shortcuts: List<AppShortcutItem> = emptyList(),
    installedIconPacks: List<IconPackInfo> = emptyList(),
    currentCustomIconPack: String? = null,
    hasLinkedWidget: Boolean = false,
    subscriptionTagLabel: String? = null,
    isTrialTag: Boolean = true,
    isLightMode: Boolean = false,
    isAmoledMode: Boolean = false,
    onShortcutClick: (AppShortcutItem) -> Unit = {},
    onChangeIconPack: (String?) -> Unit = {},
    onLinkWidget: () -> Unit = {},
    onUnlinkWidget: () -> Unit = {},
    onDismiss: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onHideApp: () -> Unit = {},
    onUninstallApp: () -> Unit,
    onRemoveShortcut: () -> Unit = {}
) {
    var page by remember { mutableStateOf(AppMenuPage.MENU) }
    val palette = rememberPremiumSheetPalette(isLightMode, isAmoledMode)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    // Fecha o sheet com animação, notifica o host e então executa a ação
    val dismissThen: (() -> Unit) -> Unit = { action ->
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onDismiss()
            action()
        }
    }

    val monoColorFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    val imageBitmap: ImageBitmap? = app.iconBitmap ?: remember(app.bitmap, app.icon) {
        app.bitmap?.asImageBitmap() ?: app.icon?.let { drawableToBitmap(it).asImageBitmap() }
    }

    val appMedallion: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(IconShape)
                .background(palette.medallion)
                .border(0.5.dp, palette.groupBorder, IconShape),
            contentAlignment = Alignment.Center
        ) {
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = app.label,
                    colorFilter = monoColorFilter,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(IconShape)
                )
            } else {
                Text(
                    text = app.firstLetter.toString(),
                    style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
                    color = palette.textSecondary
                )
            }
        }
    }

    PremiumModalSheet(
        palette = palette,
        sheetState = sheetState,
        onDismissRequest = onDismiss
    ) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                (slideInHorizontally(tween(260)) { if (forward) it / 6 else -it / 6 } + fadeIn(tween(220)))
                    .togetherWith(
                        slideOutHorizontally(tween(220)) { if (forward) -it / 6 else it / 6 } + fadeOut(tween(160))
                    )
            },
            label = "appMenuPage"
        ) { current ->
            Column(modifier = Modifier.fillMaxWidth()) {
                when (current) {
                    AppMenuPage.MENU -> {
                        PremiumSheetHeader(
                            palette = palette,
                            eyebrow = if (app.isShortcut) "Atalho" else "Aplicativo",
                            title = app.label,
                            subtitle = app.packageName,
                            onClose = { dismissThen {} },
                            medallion = appMedallion
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 560.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            // Atalhos do Android (LauncherApps Shortcuts) como chips horizontais
                            if (shortcuts.isNotEmpty()) {
                                PremiumSectionLabel(palette = palette, text = "Atalhos")
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(shortcuts, key = { it.id }) { shortcut ->
                                        ShortcutChip(
                                            shortcut = shortcut,
                                            palette = palette,
                                            monoColorFilter = monoColorFilter,
                                            onClick = { dismissThen { onShortcutClick(shortcut) } }
                                        )
                                    }
                                }
                            }

                            PremiumSectionLabel(palette = palette, text = "Personalizar")
                            PremiumActionGroup(palette = palette) {
                                PremiumActionRow(
                                    palette = palette,
                                    icon = Icons.Outlined.Palette,
                                    title = "Trocar ícone",
                                    subtitle = "Personalizar ícone deste aplicativo",
                                    showChevron = true,
                                    titleTrailing = {
                                        SubscriptionMicroTagLabel(
                                            label = subscriptionTagLabel,
                                            isTrial = isTrialTag,
                                            isLightMode = isLightMode
                                        )
                                    },
                                    onClick = { page = AppMenuPage.ICON_PICKER }
                                )
                                PremiumActionDivider(palette = palette)
                                PremiumActionRow(
                                    palette = palette,
                                    icon = Icons.Outlined.Widgets,
                                    title = if (hasLinkedWidget) "Remover widget pop-up" else "Vincular widget pop-up",
                                    subtitle = if (hasLinkedWidget) "Toque para desvincular o widget deste app" else "Deslize o app para a direita para abrir",
                                    titleTrailing = {
                                        SubscriptionMicroTagLabel(
                                            label = subscriptionTagLabel,
                                            isTrial = isTrialTag,
                                            isLightMode = isLightMode
                                        )
                                    },
                                    onClick = {
                                        dismissThen { if (hasLinkedWidget) onUnlinkWidget() else onLinkWidget() }
                                    }
                                )
                            }

                            PremiumSectionLabel(palette = palette, text = "Gerenciar")
                            PremiumActionGroup(palette = palette) {
                                PremiumActionRow(
                                    palette = palette,
                                    icon = Icons.Outlined.Info,
                                    title = "Informações do app",
                                    subtitle = "Permissões, dados e detalhes",
                                    showChevron = true,
                                    onClick = { dismissThen(onOpenAppSettings) }
                                )
                                PremiumActionDivider(palette = palette)
                                PremiumActionRow(
                                    palette = palette,
                                    icon = Icons.Outlined.VisibilityOff,
                                    title = "Ocultar app",
                                    subtitle = "Remover da lista e proteger com PIN",
                                    titleTrailing = {
                                        SubscriptionMicroTagLabel(
                                            label = subscriptionTagLabel,
                                            isTrial = isTrialTag,
                                            isLightMode = isLightMode
                                        )
                                    },
                                    onClick = { dismissThen(onHideApp) }
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            PremiumActionGroup(palette = palette) {
                                PremiumActionRow(
                                    palette = palette,
                                    icon = Icons.Outlined.DeleteOutline,
                                    title = if (app.isShortcut) "Remover atalho / PWA" else "Desinstalar aplicativo",
                                    subtitle = if (app.isShortcut) "Remover da gaveta de apps" else "Remover este app do dispositivo",
                                    isDestructive = true,
                                    onClick = { page = AppMenuPage.CONFIRM_UNINSTALL }
                                )
                            }
                        }
                    }

                    AppMenuPage.ICON_PICKER -> {
                        PremiumSheetHeader(
                            palette = palette,
                            eyebrow = "Pacote de ícones",
                            title = "Escolher ícone",
                            subtitle = "Para ${app.label}",
                            onClose = { page = AppMenuPage.MENU }
                        ) {
                            BackMedallion(palette = palette, onClick = { page = AppMenuPage.MENU })
                        }

                        PremiumSectionLabel(palette = palette, text = "Disponíveis")
                        PremiumActionGroup(
                            palette = palette,
                            modifier = Modifier.heightIn(max = 420.dp)
                        ) {
                            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                                PremiumActionRow(
                                    palette = palette,
                                    icon = Icons.Outlined.Palette,
                                    title = "Padrão do Sistema",
                                    subtitle = "Ícone original do aplicativo",
                                    trailing = { if (currentCustomIconPack == null) SelectedCheck(palette) },
                                    onClick = { dismissThen { onChangeIconPack(null) } }
                                )
                                installedIconPacks.forEach { pack ->
                                    val packBitmap = remember(pack.icon) {
                                        pack.icon?.let { drawableToBitmap(it).asImageBitmap() }
                                    }
                                    PremiumActionDivider(palette = palette)
                                    PremiumActionRow(
                                        palette = palette,
                                        icon = Icons.Outlined.Palette,
                                        title = pack.label,
                                        subtitle = pack.packageName,
                                        leading = packBitmap?.let { bmp ->
                                            {
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(RoundedCornerShape(11.dp))
                                                        .background(palette.medallion),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Image(
                                                        bitmap = bmp,
                                                        contentDescription = pack.label,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                            }
                                        },
                                        trailing = {
                                            if (currentCustomIconPack == pack.packageName) SelectedCheck(palette)
                                        },
                                        onClick = { dismissThen { onChangeIconPack(pack.packageName) } }
                                    )
                                }
                            }
                        }
                        if (installedIconPacks.isEmpty()) {
                            Text(
                                text = "Instale um pacote de ícones na Play Store para ver mais opções aqui.",
                                style = TextStyle(fontSize = 12.5.sp, lineHeight = 17.sp),
                                color = palette.textTertiary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 6.dp, end = 6.dp, top = 12.dp)
                            )
                        }
                    }

                    AppMenuPage.CONFIRM_UNINSTALL -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(contentAlignment = Alignment.BottomEnd) {
                                appMedallion()
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(palette.danger)
                                        .border(2.dp, palette.container, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = null,
                                        tint = androidx.compose.ui.graphics.Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = (if (app.isShortcut) "Remover atalho" else "Desinstalar").uppercase(),
                                style = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp),
                                color = palette.danger
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (app.isShortcut) "Remover \"${app.label}\"?" else "Desinstalar \"${app.label}\"?",
                                style = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp, lineHeight = 26.sp),
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (app.isShortcut) {
                                    "O atalho será removido do Tessera Launcher. Você pode adicioná-lo novamente depois."
                                } else {
                                    "O aplicativo e seus dados serão removidos deste dispositivo."
                                },
                                style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PremiumSheetButton(
                                    palette = palette,
                                    text = "Cancelar",
                                    modifier = Modifier.weight(1f),
                                    onClick = { page = AppMenuPage.MENU }
                                )
                                PremiumSheetButton(
                                    palette = palette,
                                    text = if (app.isShortcut) "Remover" else "Desinstalar",
                                    isDestructive = true,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        dismissThen { if (app.isShortcut) onRemoveShortcut() else onUninstallApp() }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutChip(
    shortcut: AppShortcutItem,
    palette: PremiumSheetPalette,
    monoColorFilter: ColorFilter,
    onClick: () -> Unit
) {
    val shortcutBitmap = remember(shortcut.icon) {
        shortcut.icon?.let { drawableToBitmap(it).asImageBitmap() }
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(palette.group)
            .border(0.5.dp, palette.groupBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .heightIn(min = 92.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(palette.medallion),
            contentAlignment = Alignment.Center
        ) {
            if (shortcutBitmap != null) {
                Image(
                    bitmap = shortcutBitmap,
                    contentDescription = shortcut.shortLabel,
                    colorFilter = monoColorFilter,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Shortcut,
                    contentDescription = null,
                    tint = palette.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = shortcut.shortLabel,
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 15.sp),
            color = palette.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun BackMedallion(palette: PremiumSheetPalette, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(palette.medallion)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Voltar",
            tint = palette.textPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SelectedCheck(palette: PremiumSheetPalette) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(palette.textPrimary),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Check,
            contentDescription = "Selecionado",
            tint = palette.container,
            modifier = Modifier.size(14.dp)
        )
    }
}
