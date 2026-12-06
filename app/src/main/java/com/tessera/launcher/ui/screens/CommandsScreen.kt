package com.tessera.launcher.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.tessera.launcher.ui.components.SubscriptionMicroTagLabel
import com.tessera.launcher.ui.state.CommandItem
import com.tessera.launcher.ui.state.LauncherUiState
import com.tessera.launcher.ui.theme.CardShape
import com.tessera.launcher.ui.theme.DarkBackground
import com.tessera.launcher.ui.theme.DarkSurface
import com.tessera.launcher.ui.theme.DarkSurfaceBorder
import com.tessera.launcher.ui.theme.LightBackground
import com.tessera.launcher.ui.theme.LightCardBackground
import com.tessera.launcher.ui.theme.LightCardBorder
import com.tessera.launcher.ui.theme.LightDivider
import com.tessera.launcher.ui.theme.LightIconBackground
import com.tessera.launcher.ui.theme.LightTextPrimary
import com.tessera.launcher.ui.theme.LightTextSecondary
import com.tessera.launcher.ui.theme.PillShape
import com.tessera.launcher.ui.theme.TextPrimary
import com.tessera.launcher.ui.theme.TextSecondary
import com.tessera.launcher.ui.theme.TextTertiary
import com.tessera.launcher.ui.viewmodel.MainViewModel

private val CommandCardShape = RoundedCornerShape(24.dp)
private val DeleteRedColor = Color(0xFFCF6679)

@Composable
fun CommandsScreen(
    viewModel: MainViewModel,
    uiState: LauncherUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!uiState.isMasterAccess) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var showSymbolDialog by remember { mutableStateOf(false) }
    var editingCommand by remember { mutableStateOf<CommandItem?>(null) }
    val isLight = uiState.isLightMode

    val screenBg = if (isLight) LightBackground else DarkBackground
    val cardBg = if (isLight) LightCardBackground else Color(0xFF0F0F12)
    val cardBorder = if (isLight) LightCardBorder else Color(0xFF1D1D22)
    val dividerColor = if (isLight) LightDivider else Color(0xFF18181D)
    val iconBg = if (isLight) LightIconBackground else Color(0xFF19191E)
    val chipBg = if (isLight) Color(0xFFE8E4D8) else Color(0xFF1B1C22)
    val chipBorder = if (isLight) Color(0xFFDDD8CB) else Color(0xFF2C2D35)
    val primaryTextColor = if (isLight) LightTextPrimary else TextPrimary
    val secondaryTextColor = if (isLight) LightTextSecondary else TextSecondary
    val tertiaryTextColor = if (isLight) Color(0xFF625B55) else TextTertiary

    val statusBarPadding = if (uiState.isShowStatusBarEnabled) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    } else {
        0.dp
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(screenBg)
            .padding(top = statusBarPadding)
            .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
    ) {
        // Top Bar Centrada: Botão Voltar + "COMANDOS"
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onBack
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.ArrowBack,
                    contentDescription = "Voltar",
                    tint = primaryTextColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "COMANDOS",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    ),
                    color = secondaryTextColor,
                    textAlign = TextAlign.Center
                )
                SubscriptionMicroTagLabel(
                    label = "MASTER",
                    isTrial = false,
                    isLightMode = isLight
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Bloco 1: SÍMBOLO DE ATIVAÇÃO
            Text(
                text = "SÍMBOLO DE ATIVAÇÃO",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = tertiaryTextColor,
                modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 8.dp)
            )

            Surface(
                shape = CommandCardShape,
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { showSymbolDialog = true }
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(iconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tag,
                            contentDescription = null,
                            tint = primaryTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Símbolo de ativação",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = primaryTextColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Símbolo atual: \"${uiState.commandActivationSymbol}\"",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = secondaryTextColor
                        )
                    }

                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = tertiaryTextColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Bloco 2: COMANDOS ATIVOS
            Text(
                text = "COMANDOS ATIVOS",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = tertiaryTextColor,
                modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
            )

            Surface(
                shape = CommandCardShape,
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    uiState.commandsList.forEachIndexed { index, item ->
                        CommandRowItem(
                            item = item,
                            onEdit = { editingCommand = item },
                            onDelete = { viewModel.removeCommand(item.id) },
                            isLight = isLight,
                            iconBg = iconBg,
                            chipBg = chipBg,
                            chipBorder = chipBorder,
                            primaryTextColor = primaryTextColor,
                            secondaryTextColor = secondaryTextColor
                        )
                        HorizontalDivider(color = dividerColor, thickness = 1.dp)
                    }

                    // Item: + Adicionar Comando
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { showAddDialog = true }
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(iconBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = primaryTextColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Adicionar Comando",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = primaryTextColor
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Atalhos rápidos para a barra de busca.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = secondaryTextColor
                            )
                        }

                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = tertiaryTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Bloco 3: AÇÕES RÁPIDAS DO SISTEMA
            Text(
                text = "AÇÕES RÁPIDAS DO SISTEMA",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = tertiaryTextColor,
                modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
            )

            Surface(
                shape = CommandCardShape,
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                Toast.makeText(context, "Ações rápidas do sistema disponíveis via @s", Toast.LENGTH_SHORT).show()
                            }
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(iconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = primaryTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ações Rápidas",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = primaryTextColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Use @s para acessar lanterna, volume e atalhos rápidos.",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = secondaryTextColor
                        )
                    }

                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = tertiaryTextColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showSymbolDialog) {
        var newSymbol by remember { mutableStateOf(uiState.commandActivationSymbol) }
        Dialog(onDismissRequest = { showSymbolDialog = false }) {
            Surface(
                shape = CardShape,
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Símbolo de Ativação",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("@", "/", "#", "!").forEach { sym ->
                            val isSelected = newSymbol == sym
                            Surface(
                                shape = PillShape,
                                color = if (isSelected) (if (isLight) LightTextPrimary else Color.White) else iconBg,
                                border = BorderStroke(1.dp, if (isSelected) (if (isLight) LightTextPrimary else Color.White) else chipBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { newSymbol = sym }
                            ) {
                                Text(
                                    text = sym,
                                    color = if (isSelected) (if (isLight) LightBackground else Color.Black) else primaryTextColor,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "Cancelar",
                            color = secondaryTextColor,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .clickable { showSymbolDialog = false }
                                .padding(8.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "Salvar",
                            color = primaryTextColor,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .clickable {
                                    viewModel.setCommandActivationSymbol(newSymbol)
                                    showSymbolDialog = false
                                }
                                .padding(8.dp)
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var prefix by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showAddDialog = false }) {
            Surface(
                shape = CardShape,
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Novo Comando",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor
                    )

                    BasicTextField(
                        value = title,
                        onValueChange = { title = it },
                        textStyle = TextStyle(color = primaryTextColor, fontSize = 14.sp),
                        cursorBrush = SolidColor(primaryTextColor),
                        singleLine = true,
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .background(if (isLight) Color(0xFFE8E4D8) else Color(0xFF161820), RoundedCornerShape(10.dp))
                                    .border(BorderStroke(1.dp, if (isLight) Color(0xFFDDD8CB) else Color(0xFF282B36)), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (title.isEmpty()) Text("Nome (ex: YouTube)", color = tertiaryTextColor, fontSize = 14.sp)
                                inner()
                            }
                        }
                    )

                    BasicTextField(
                        value = prefix,
                        onValueChange = { prefix = it },
                        textStyle = TextStyle(color = primaryTextColor, fontSize = 14.sp),
                        cursorBrush = SolidColor(primaryTextColor),
                        singleLine = true,
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .background(if (isLight) Color(0xFFE8E4D8) else Color(0xFF161820), RoundedCornerShape(10.dp))
                                    .border(BorderStroke(1.dp, if (isLight) Color(0xFFDDD8CB) else Color(0xFF282B36)), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (prefix.isEmpty()) Text("Prefixo (ex: @yt)", color = tertiaryTextColor, fontSize = 14.sp)
                                inner()
                            }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "Cancelar",
                            color = secondaryTextColor,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .clickable { showAddDialog = false }
                                .padding(8.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "Adicionar",
                            color = primaryTextColor,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .clickable {
                                    if (title.isNotBlank() && prefix.isNotBlank()) {
                                        viewModel.addCommand(title.trim(), prefix.trim())
                                        showAddDialog = false
                                    }
                                }
                                .padding(8.dp)
                        )
                    }
                }
            }
        }
    }

    editingCommand?.let { target ->
        var editTitle by remember(target.id) { mutableStateOf(target.title) }
        var editPrefix by remember(target.id) { mutableStateOf(target.prefix) }
        Dialog(onDismissRequest = { editingCommand = null }) {
            Surface(
                shape = CardShape,
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Editar Comando",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor
                    )

                    BasicTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        textStyle = TextStyle(color = primaryTextColor, fontSize = 14.sp),
                        cursorBrush = SolidColor(primaryTextColor),
                        singleLine = true,
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .background(if (isLight) Color(0xFFE8E4D8) else Color(0xFF161820), RoundedCornerShape(10.dp))
                                    .border(BorderStroke(1.dp, if (isLight) Color(0xFFDDD8CB) else Color(0xFF282B36)), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (editTitle.isEmpty()) Text("Nome do comando", color = tertiaryTextColor, fontSize = 14.sp)
                                inner()
                            }
                        }
                    )

                    BasicTextField(
                        value = editPrefix,
                        onValueChange = { editPrefix = it },
                        textStyle = TextStyle(color = primaryTextColor, fontSize = 14.sp),
                        cursorBrush = SolidColor(primaryTextColor),
                        singleLine = true,
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .background(if (isLight) Color(0xFFE8E4D8) else Color(0xFF161820), RoundedCornerShape(10.dp))
                                    .border(BorderStroke(1.dp, if (isLight) Color(0xFFDDD8CB) else Color(0xFF282B36)), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (editPrefix.isEmpty()) Text("Prefixo (ex: @yt)", color = tertiaryTextColor, fontSize = 14.sp)
                                inner()
                            }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "Cancelar",
                            color = secondaryTextColor,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .clickable { editingCommand = null }
                                .padding(8.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "Salvar",
                            color = primaryTextColor,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .clickable {
                                    if (editTitle.isNotBlank() && editPrefix.isNotBlank()) {
                                        viewModel.editCommand(target.id, editTitle.trim(), editPrefix.trim())
                                        editingCommand = null
                                    }
                                }
                                .padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommandRowItem(
    item: CommandItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    isLight: Boolean,
    iconBg: Color,
    chipBg: Color,
    chipBorder: Color,
    primaryTextColor: Color,
    secondaryTextColor: Color
) {
    val icon = when (item.iconType) {
        "tasks" -> Icons.Outlined.CheckBox
        "notes" -> Icons.Outlined.Description
        "quick_actions" -> Icons.Outlined.ChevronRight
        "send_message" -> Icons.Outlined.Send
        "keep" -> Icons.Outlined.Edit
        "messages" -> Icons.Outlined.Chat
        "whatsapp" -> Icons.Outlined.Chat
        "telegram" -> Icons.Outlined.Send
        "notifications" -> Icons.Outlined.Notifications
        "contacts" -> Icons.Outlined.People
        "activity" -> Icons.Outlined.Schedule
        "obsidian" -> Icons.Outlined.MenuBook
        else -> Icons.Outlined.Tag
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onEdit
            )
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = primaryTextColor,
                modifier = Modifier.size(19.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = primaryTextColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Prefixo \"${item.prefix}\"",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = secondaryTextColor
            )
        }

        Surface(
            shape = PillShape,
            color = chipBg,
            border = BorderStroke(1.dp, chipBorder),
            modifier = Modifier.padding(end = 12.dp)
        ) {
            Text(
                text = item.prefix,
                color = primaryTextColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }

        Icon(
            imageVector = Icons.Outlined.Delete,
            contentDescription = "Remover",
            tint = if (isLight) Color(0xFFB91C1C) else DeleteRedColor,
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDelete
                )
        )
    }
}
