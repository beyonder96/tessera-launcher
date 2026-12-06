package com.tessera.launcher.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tessera.launcher.data.model.AppInfo
import com.tessera.launcher.ui.state.AppFolder
import com.tessera.launcher.ui.theme.DarkSurface
import com.tessera.launcher.ui.theme.DarkSurfaceBorder
import com.tessera.launcher.ui.theme.LiquidGlassBackground
import com.tessera.launcher.ui.theme.LiquidGlassBorderBrush
import com.tessera.launcher.ui.theme.TextPrimary

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.rotate
import com.tessera.launcher.ui.theme.IconShape
import com.tessera.launcher.ui.theme.LightCardBackground
import com.tessera.launcher.ui.theme.LightCardBorder
import com.tessera.launcher.ui.theme.LightTextPrimary
import com.tessera.launcher.ui.theme.LightTextSecondary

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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderSearchCard(
    folder: AppFolder,
    allApps: List<AppInfo>,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onFolderClick: (AppFolder) -> Unit,
    modifier: Modifier = Modifier,
    iconShape: String = "DEFAULT",
    isThemedIcons: Boolean = false,
    isLiquidGlass: Boolean = true,
    isLightMode: Boolean = false
) {
    val folderApps = remember(folder.packageNames, allApps) {
        folder.packageNames.mapNotNull { pkg -> allApps.find { it.packageName == pkg } }
    }

    val shape = remember(iconShape) {
        when (iconShape) {
            "CIRCLE" -> CircleShape
            "CYLINDER" -> RoundedCornerShape(16.dp)
            "LOSANGO" -> RoundedCornerShape(6.dp)
            "SQUIRCLE" -> RoundedCornerShape(12.dp)
            "SQUARE" -> RoundedCornerShape(4.dp)
            "RECTANGLE" -> RoundedCornerShape(8.dp)
            else -> IconShape
        }
    }

    val border = when {
        isLightMode -> BorderStroke(1.dp, LightCardBorder)
        isLiquidGlass -> BorderStroke(1.dp, LiquidGlassBorderBrush)
        else -> BorderStroke(1.dp, DarkSurfaceBorder)
    }
    val background = when {
        isLightMode -> LightCardBackground
        isLiquidGlass -> LiquidGlassBackground
        else -> DarkSurface
    }
    val tileBg = if (isLightMode) Color(0xFFE8E4D8) else Color(0xFF1B1B22)
    val tileBorder = if (isLightMode) Color(0xFFDDD8CB) else Color(0xFF282834)
    val primaryText = if (isLightMode) LightTextPrimary else TextPrimary
    val secondaryText = if (isLightMode) LightTextSecondary else Color(0xFF8E8E98)

    val colorFilter = remember(isThemedIcons) {
        if (isThemedIcons) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(26.dp))
            .border(border, RoundedCornerShape(26.dp))
            .background(background)
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Cabeçalho da Pasta (Ícone + Nome + Contagem + Chevron) - Clicável para abrir modal
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onFolderClick(folder) }
                    )
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tileBg)
                        .border(BorderStroke(1.dp, tileBorder), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Folder,
                        contentDescription = folder.name,
                        tint = primaryText,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = if (folderApps.size == 1) "1 aplicativo" else "${folderApps.size} aplicativos",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = secondaryText
                    )
                }

                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = "Abrir pasta",
                    tint = secondaryText,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Grade/Linha de Apps da pasta (atalho para abrir diretamente)
            if (folderApps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    folderApps.take(5).forEach { app ->
                        val imageBitmap = app.iconBitmap ?: remember(app.bitmap, app.icon) {
                            app.bitmap?.asImageBitmap() ?: app.icon?.let { drawableToBitmap(it).asImageBitmap() }
                        }

                        val iconModifier = when (iconShape) {
                            "LOSANGO" -> Modifier
                                .size(34.dp)
                                .rotate(45f)
                                .clip(shape)
                            "CYLINDER" -> Modifier
                                .width(32.dp)
                                .height(42.dp)
                                .clip(shape)
                            "RECTANGLE" -> Modifier
                                .width(34.dp)
                                .height(42.dp)
                                .clip(shape)
                            else -> Modifier
                                .size(42.dp)
                                .clip(shape)
                        }

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .combinedClickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onAppClick(app) },
                                    onLongClick = { onAppLongClick(app) }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (imageBitmap != null) {
                                Image(
                                    bitmap = imageBitmap,
                                    contentDescription = app.label,
                                    colorFilter = colorFilter,
                                    modifier = iconModifier
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(shape)
                                        .background(tileBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = app.firstLetter.toString(),
                                        color = primaryText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }
                            }
                        }
                    }

                    // Se a pasta contiver mais de 5 apps, mostra badge de sobra clicável
                    if (folderApps.size > 5) {
                        val remaining = folderApps.size - 5
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(tileBg)
                                .border(BorderStroke(1.dp, tileBorder), RoundedCornerShape(15.dp))
                                .combinedClickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onFolderClick(folder) }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+$remaining",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                ),
                                color = primaryText
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Faixa horizontal de pastas exibida na gaveta de apps para acesso direto com 1 toque.
 */
@Composable
fun DrawerFoldersSection(
    folders: List<AppFolder>,
    allApps: List<AppInfo>,
    onFolderClick: (AppFolder) -> Unit,
    isLightMode: Boolean = false,
    isAmoledMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (folders.isEmpty()) return

    val chipBg = when {
        isLightMode -> LightCardBackground
        isAmoledMode -> Color(0xFF101014)
        else -> DarkSurface
    }
    val chipBorder = if (isLightMode) LightCardBorder else DarkSurfaceBorder
    val primaryText = if (isLightMode) LightTextPrimary else TextPrimary
    val secondaryText = if (isLightMode) LightTextSecondary else Color(0xFF8E8E98)

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "PASTAS",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            ),
            color = secondaryText,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(folders, key = { "drawer_folder_${it.id}_${it.name}" }) { folder ->
                val count = remember(folder.packageNames, allApps) {
                    folder.packageNames.count { pkg -> allApps.any { it.packageName == pkg } }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(chipBg)
                        .border(BorderStroke(1.dp, chipBorder), RoundedCornerShape(16.dp))
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onFolderClick(folder) }
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Folder,
                        contentDescription = null,
                        tint = primaryText,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = secondaryText
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}
