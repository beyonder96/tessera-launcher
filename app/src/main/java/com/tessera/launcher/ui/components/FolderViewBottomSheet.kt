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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tessera.launcher.data.model.AppInfo
import com.tessera.launcher.ui.state.AppFolder
import com.tessera.launcher.ui.theme.AmoledBlack
import com.tessera.launcher.ui.theme.DarkSurface
import com.tessera.launcher.ui.theme.IconShape
import com.tessera.launcher.ui.theme.LightBackground
import com.tessera.launcher.ui.theme.LightCardBackground
import com.tessera.launcher.ui.theme.LightCardBorder
import com.tessera.launcher.ui.theme.LightTextPrimary
import com.tessera.launcher.ui.theme.LightTextSecondary
import com.tessera.launcher.ui.theme.TextPrimary
import com.tessera.launcher.ui.theme.TextSecondary
import com.tessera.launcher.ui.theme.TextTertiary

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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FolderViewBottomSheet(
    folder: AppFolder,
    allApps: List<AppInfo>,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onDismiss: () -> Unit,
    onRenameFolder: ((String) -> Unit)? = null,
    iconShape: String = "DEFAULT",
    isThemedIcons: Boolean = false,
    isHideAppLabels: Boolean = false,
    notificationCounts: Map<String, Int> = emptyMap(),
    accentColor: Color = Color(0xFF3B82F6),
    isAmoledMode: Boolean = false,
    isLightMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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

    val colorFilter = remember(isThemedIcons) {
        if (isThemedIcons) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        } else {
            null
        }
    }

    val containerBg = when {
        isLightMode -> LightBackground
        isAmoledMode -> AmoledBlack
        else -> DarkSurface
    }
    val tileBg = if (isLightMode) LightCardBackground else Color(0xFF1B1B22)
    val tileBorder = if (isLightMode) LightCardBorder else Color(0xFF282834)
    val closeBg = if (isLightMode) Color(0xFFE8E4D8) else Color(0xFF191920)
    val primaryText = if (isLightMode) LightTextPrimary else TextPrimary
    val secondaryText = if (isLightMode) LightTextSecondary else TextSecondary
    val tertiaryText = if (isLightMode) Color(0xFF78716C) else TextTertiary

    var isEditingName by remember(folder.id) { mutableStateOf(false) }
    var draftName by remember(folder.id, folder.name) {
        mutableStateOf(TextFieldValue(folder.name, selection = TextRange(folder.name.length)))
    }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isEditingName) {
        if (isEditingName) {
            draftName = TextFieldValue(folder.name, selection = TextRange(folder.name.length))
            runCatching { focusRequester.requestFocus() }
        }
    }

    fun commitRename() {
        val trimmed = draftName.text.replace(":::", " ").replace(";;;", " ").trim()
        if (trimmed.isNotEmpty() && trimmed != folder.name) {
            onRenameFolder?.invoke(trimmed)
        }
        isEditingName = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = containerBg,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(if (isLightMode) Color(0xFFDDD8CB) else Color(0xFF33333E))
            )
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f)
                .padding(horizontal = 20.dp)
                .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp)
        ) {
            // Header: Ícone da pasta, Nome (editável inline), Contagem e Botão Fechar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tileBg)
                        .border(BorderStroke(1.dp, tileBorder), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Folder,
                        contentDescription = null,
                        tint = primaryText,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    if (isEditingName && onRenameFolder != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tileBg)
                                .border(BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            BasicTextField(
                                value = draftName,
                                onValueChange = { draftName = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryText
                                ),
                                cursorBrush = SolidColor(accentColor),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { commitRename() }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(focusRequester)
                            )

                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF22C55E).copy(alpha = 0.18f))
                                    .clickable { commitRename() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Salvar nome da pasta",
                                    tint = Color(0xFF22C55E),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (onRenameFolder != null) {
                                        Modifier.clickable { isEditingName = true }
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(vertical = 2.dp)
                        ) {
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (onRenameFolder != null) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Renomear pasta",
                                    tint = secondaryText,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (folderApps.size == 1) "1 aplicativo" else "${folderApps.size} aplicativos",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = secondaryText
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(closeBg)
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (isEditingName) {
                                    isEditingName = false
                                } else {
                                    onDismiss()
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = if (isEditingName) "Cancelar edição" else "Fechar",
                        tint = secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (folderApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Nenhum aplicativo nesta pasta.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = tertiaryText,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(
                        items = folderApps,
                        key = { it.uniqueKey }
                    ) { app ->
                        val imageBitmap = app.iconBitmap ?: remember(app.bitmap, app.icon) {
                            app.bitmap?.asImageBitmap() ?: app.icon?.let { drawableToBitmap(it).asImageBitmap() }
                        }
                        val notifCount = notificationCounts[app.packageName] ?: 0

                        val iconModifier = when (iconShape) {
                            "LOSANGO" -> Modifier
                                .size(38.dp)
                                .rotate(45f)
                                .clip(shape)
                            "CYLINDER" -> Modifier
                                .width(36.dp)
                                .height(46.dp)
                                .clip(shape)
                            "RECTANGLE" -> Modifier
                                .width(38.dp)
                                .height(46.dp)
                                .clip(shape)
                            else -> Modifier
                                .size(46.dp)
                                .clip(shape)
                        }
                        val iconContainerModifier = if (iconShape == "CYLINDER" || iconShape == "RECTANGLE") {
                            Modifier.size(46.dp)
                        } else {
                            Modifier.size(46.dp)
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .combinedClickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        onAppClick(app)
                                        onDismiss()
                                    },
                                    onLongClick = {
                                        onAppLongClick(app)
                                    }
                                )
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = iconContainerModifier,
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
                                            .size(46.dp)
                                            .clip(shape)
                                            .background(tileBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = app.firstLetter.toString(),
                                            color = primaryText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        )
                                    }
                                }

                                if (notifCount > 0) {
                                    NotificationBadge(
                                        count = notifCount,
                                        accentColor = accentColor,
                                        isLightMode = isLightMode,
                                        modifier = Modifier.align(Alignment.TopEnd)
                                    )
                                }
                            }

                            if (!isHideAppLabels) {
                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

