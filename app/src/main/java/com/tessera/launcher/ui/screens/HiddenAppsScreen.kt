package com.tessera.launcher.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import android.content.Context
import android.os.Build
import android.os.CancellationSignal
import android.hardware.biometrics.BiometricPrompt
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tessera.launcher.data.model.AppInfo
import com.tessera.launcher.ui.components.SubscriptionMicroTag
import com.tessera.launcher.ui.state.AppsListState
import com.tessera.launcher.ui.state.LauncherUiState
import com.tessera.launcher.ui.theme.DarkBackground
import com.tessera.launcher.ui.theme.DarkSurface
import com.tessera.launcher.ui.theme.DarkSurfaceBorder
import com.tessera.launcher.ui.theme.TextPrimary
import com.tessera.launcher.ui.theme.TextSecondary
import com.tessera.launcher.ui.theme.TextTertiary
import com.tessera.launcher.ui.viewmodel.MainViewModel

private val HiddenCardShape = RoundedCornerShape(24.dp)

private fun drawableToBitmap(drawable: Drawable?): Bitmap? {
    if (drawable == null) return null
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

private fun canUseBiometrics(context: Context): Boolean {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val bm = context.getSystemService(android.hardware.biometrics.BiometricManager::class.java)
            bm?.canAuthenticate(
                android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG
            ) == android.hardware.biometrics.BiometricManager.BIOMETRIC_SUCCESS
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_FINGERPRINT)
        } else {
            false
        }
    } catch (_: Exception) {
        false
    }
}

private fun triggerBiometricPrompt(
    context: Context,
    onSuccess: () -> Unit,
    onCancelOrFallback: () -> Unit
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        try {
            val builder = BiometricPrompt.Builder(context)
                .setTitle("Apps Ocultos")
                .setSubtitle("Confirme sua identidade com biometria")
                .setNegativeButton("Digitar PIN", context.mainExecutor) { _, _ ->
                    onCancelOrFallback()
                }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG
                )
            }
            val prompt = builder.build()

            val signal = CancellationSignal()
            prompt.authenticate(signal, context.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    super.onAuthenticationError(errorCode, errString)
                    onCancelOrFallback()
                }
            })
        } catch (_: Exception) {
            onCancelOrFallback()
        }
    } else {
        onCancelOrFallback()
    }
}

@Composable
fun HiddenAppsScreen(
    viewModel: MainViewModel,
    uiState: LauncherUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLight = uiState.isLightMode
    val isAmoled = uiState.isAmoledMode

    val backgroundColor = when {
        isLight -> Color(0xFFF7F4EB)
        isAmoled -> Color.Black
        else -> DarkBackground
    }
    val cardBackground = when {
        isLight -> Color(0xFFEFECE2)
        isAmoled -> Color(0xFF0A0A0A)
        else -> Color(0xFF0F0F12)
    }
    val cardBorder = when {
        isLight -> Color(0xFFDDD8CB)
        isAmoled -> Color(0xFF1A1A1A)
        else -> Color(0xFF1D1D22)
    }
    val inputBackground = when {
        isLight -> Color(0xFFE6E2D6)
        isAmoled -> Color(0xFF121212)
        else -> Color(0xFF19191E)
    }
    val primaryTextColor = when {
        isLight -> Color(0xFF1C1917)
        else -> TextPrimary
    }
    val secondaryTextColor = when {
        isLight -> Color(0xFF78716C)
        else -> TextSecondary
    }
    val tertiaryTextColor = when {
        isLight -> Color(0xFFA8A29E)
        else -> TextTertiary
    }
    val dividerColor = when {
        isLight -> Color(0xFFE5E0D3)
        isAmoled -> Color(0xFF121212)
        else -> Color(0xFF18181D)
    }
    val actionButtonBackground = when {
        isLight -> Color(0xFFDDD8CB)
        isAmoled -> Color(0xFF1A1A1A)
        else -> Color(0xFF1E1E26)
    }
    val saveButtonBackground = when {
        isLight -> Color(0xFF1C1917)
        else -> Color.White
    }
    val saveButtonTextColor = when {
        isLight -> Color(0xFFF7F4EB)
        else -> Color.Black
    }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val hasPinConfigured = uiState.hiddenAppsPin.isNotEmpty()
    var isUnlocked by remember(hasPinConfigured) { mutableStateOf(!hasPinConfigured || uiState.isPinUnlocked) }
    var enteredPin by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var pendingPackageAfterPinSetup by remember { mutableStateOf<String?>(null) }
    var showSetPinDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var pinFeedbackError by remember { mutableStateOf<String?>(null) }

    val isBiometricsAvailable = remember(context) { canUseBiometrics(context) }

    LaunchedEffect(isUnlocked, uiState.isBiometricUnlockEnabled, hasPinConfigured) {
        if (!isUnlocked && uiState.isBiometricUnlockEnabled && hasPinConfigured && isBiometricsAvailable) {
            triggerBiometricPrompt(
                context = context,
                onSuccess = {
                    isUnlocked = true
                    pinFeedbackError = null
                    viewModel.unlockHiddenAppsWithBiometrics()
                },
                onCancelOrFallback = { }
            )
        }
    }

    val allApps = remember(uiState.allInstalledApps, uiState.appsState) {
        if (uiState.allInstalledApps.isNotEmpty()) {
            uiState.allInstalledApps
        } else {
            (uiState.appsState as? AppsListState.Success)?.apps ?: emptyList()
        }
    }

    val hiddenApps = remember(allApps, uiState.hiddenAppsPackages) {
        allApps.filter { uiState.hiddenAppsPackages.contains(it.packageName) }
    }

    val filteredApps = remember(allApps, searchQuery) {
        if (searchQuery.isBlank()) {
            allApps
        } else {
            val q = searchQuery.trim().lowercase()
            allApps.filter {
                it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }
        }
    }

    fun handleBack() {
        viewModel.lockHiddenApps()
        onBack()
    }

    BackHandler {
        handleBack()
    }

    val statusBarPadding = if (uiState.isShowStatusBarEnabled) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    } else {
        0.dp
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(top = statusBarPadding)
            .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
    ) {
        // Barra Superior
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
                        onClick = { handleBack() }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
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
                    text = "APPS OCULTOS",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    ),
                    color = secondaryTextColor,
                    textAlign = TextAlign.Center
                )
                SubscriptionMicroTag(licenseStatus = uiState.licenseStatus, isLightMode = isLight)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (!isUnlocked) {
            // Tela de Autenticação por PIN
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 60.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = primaryTextColor,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Digite seu PIN",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = primaryTextColor
                )
                Text(
                    text = "Acesso protegido a aplicativos ocultos",
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondaryTextColor
                )
                Spacer(modifier = Modifier.height(24.dp))
                BasicTextField(
                    value = enteredPin,
                    onValueChange = { candidate ->
                        if (candidate.length <= 6 && candidate.all { it.isDigit() }) {
                            enteredPin = candidate
                            pinFeedbackError = null
                            if (candidate.length >= 4 && viewModel.checkHiddenAppsPinSilent(candidate)) {
                                isUnlocked = true
                                viewModel.unlockHiddenAppsWithPin(candidate)
                            }
                        }
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            val lockoutSec = viewModel.getPinLockoutRemainingSeconds()
                            if (lockoutSec > 0) {
                                pinFeedbackError = "Muitas tentativas. Aguarde ${lockoutSec}s."
                            } else if (viewModel.unlockHiddenAppsWithPin(enteredPin)) {
                                isUnlocked = true
                                pinFeedbackError = null
                            } else {
                                val nextLockout = viewModel.getPinLockoutRemainingSeconds()
                                pinFeedbackError = if (nextLockout > 0) {
                                    "Bloqueado temporariamente por ${nextLockout}s."
                                } else {
                                    "PIN incorreto."
                                }
                                enteredPin = ""
                            }
                        }
                    ),
                    textStyle = TextStyle(color = primaryTextColor, fontSize = 24.sp, textAlign = TextAlign.Center, letterSpacing = 8.sp),
                    cursorBrush = SolidColor(primaryTextColor),
                    modifier = Modifier
                        .width(180.dp)
                        .background(inputBackground, RoundedCornerShape(12.dp))
                        .padding(vertical = 12.dp, horizontal = 16.dp)
                )

                pinFeedbackError?.let { msg ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFEF5350),
                        textAlign = TextAlign.Center
                    )
                }

                if (isBiometricsAvailable && uiState.isBiometricUnlockEnabled) {
                    Spacer(modifier = Modifier.height(28.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(actionButtonBackground)
                            .clickable {
                                triggerBiometricPrompt(
                                    context = context,
                                    onSuccess = {
                                        isUnlocked = true
                                        pinFeedbackError = null
                                        viewModel.unlockHiddenAppsWithBiometrics()
                                    },
                                    onCancelOrFallback = { }
                                )
                            }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Fingerprint,
                            contentDescription = "Desbloquear com Biometria",
                            tint = uiState.activeAccentColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Usar Biometria",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            color = primaryTextColor
                        )
                    }
                }
            }
        } else {
            val onRequestToggleHide: (String) -> Unit = { pkg ->
                viewModel.requirePro("Apps Ocultos") {
                    val isCurrentlyHidden = uiState.hiddenAppsPackages.contains(pkg)
                    if (!isCurrentlyHidden && !hasPinConfigured) {
                        pendingPackageAfterPinSetup = pkg
                        showSetPinDialog = true
                    } else {
                        viewModel.toggleHiddenApp(pkg)
                    }
                }
            }

            // Seção de Acesso Rápido aos Apps já Ocultos
            if (hiddenApps.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "APPS OCULTOS - ACESSO RÁPIDO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        ),
                        color = tertiaryTextColor,
                        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
                    )

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cardBackground,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(hiddenApps, key = { "quick_${it.uniqueKey}" }) { app ->
                                val imgBitmap = app.iconBitmap ?: remember(app.bitmap, app.icon) {
                                    app.bitmap?.asImageBitmap() ?: drawableToBitmap(app.icon)?.asImageBitmap()
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(64.dp)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { viewModel.launchApp(app) }
                                        )
                                ) {
                                    Box(contentAlignment = Alignment.TopEnd) {
                                        if (imgBitmap != null) {
                                            Image(
                                                bitmap = imgBitmap,
                                                contentDescription = app.label,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(inputBackground),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = app.firstLetter.toString(),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = primaryTextColor
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFEF5350))
                                                .clickable { onRequestToggleHide(app.packageName) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.VisibilityOff,
                                                contentDescription = "Desocultar",
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = primaryTextColor,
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

            // Barra de Busca Rápida de Apps
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .background(cardBackground, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Buscar",
                        tint = tertiaryTextColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        textStyle = TextStyle(
                            color = primaryTextColor,
                            fontSize = 14.sp,
                            fontFamily = FontFamily.SansSerif
                        ),
                        cursorBrush = SolidColor(if (isLight) Color(0xFF1C1917) else Color.White),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        decorationBox = { innerTextField ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Buscar aplicativo para ocultar...",
                                    color = tertiaryTextColor,
                                    fontSize = 14.sp
                                )
                            }
                            innerTextField()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Limpar busca",
                            tint = secondaryTextColor,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { searchQuery = "" }
                        )
                    }
                }
            }

            // Cabeçalho da Lista
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TODOS OS APLICATIVOS (${filteredApps.size})",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    ),
                    color = tertiaryTextColor
                )
                Text(
                    text = if (!hasPinConfigured) "Definir PIN" else "Alterar PIN",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isLight) uiState.activeAccentColor else Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { viewModel.requirePro("Apps Ocultos") { showSetPinDialog = true } }
                        .padding(4.dp)
                )
            }

            // Alternador de Biometria
            if (isBiometricsAvailable && hasPinConfigured) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Fingerprint,
                            contentDescription = null,
                            tint = uiState.activeAccentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Desbloquear com Biometria",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = secondaryTextColor
                        )
                    }
                    Switch(
                        checked = uiState.isBiometricUnlockEnabled,
                        onCheckedChange = { isChecked ->
                            viewModel.requirePro("Apps Ocultos") { viewModel.setBiometricUnlockEnabled(isChecked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = if (isLight) Color(0xFFF7F4EB) else Color.Black,
                            checkedTrackColor = uiState.activeAccentColor,
                            uncheckedThumbColor = if (isLight) Color(0xFFA8A29E) else Color(0xFF636366),
                            uncheckedTrackColor = if (isLight) Color(0xFFDDD8CB) else Color(0xFF2C2C2E)
                        )
                    )
                }
            }

            // Lista de Aplicativos
            Surface(
                shape = HiddenCardShape,
                color = cardBackground,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(vertical = 4.dp)) {
                    items(filteredApps, key = { it.uniqueKey }) { app ->
                        val isHidden = uiState.hiddenAppsPackages.contains(app.packageName)
                        val imgBitmap = app.iconBitmap ?: remember(app.bitmap, app.icon) {
                            app.bitmap?.asImageBitmap() ?: drawableToBitmap(app.icon)?.asImageBitmap()
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onRequestToggleHide(app.packageName) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (imgBitmap != null) {
                                Image(
                                    bitmap = imgBitmap,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(inputBackground),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = app.firstLetter.toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = primaryTextColor
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = primaryTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isHidden) "Oculto (notificações e ícone protegidos)" else app.packageName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                    color = if (isHidden) Color(0xFFEF5350) else secondaryTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Switch(
                                checked = isHidden,
                                onCheckedChange = { onRequestToggleHide(app.packageName) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = if (isLight) Color(0xFFF7F4EB) else Color.Black,
                                    checkedTrackColor = uiState.activeAccentColor,
                                    uncheckedThumbColor = if (isLight) Color(0xFFA8A29E) else Color(0xFF636366),
                                    uncheckedTrackColor = if (isLight) Color(0xFFDDD8CB) else Color(0xFF2C2C2E)
                                )
                            )
                        }
                        HorizontalDivider(color = dividerColor, thickness = 1.dp)
                    }
                }
            }
        }
    }

    if (showSetPinDialog) {
        androidx.compose.ui.window.Dialog(onDismissRequest = {
            pendingPackageAfterPinSetup = null
            showSetPinDialog = false
        }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cardBackground,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Configurar PIN de Acesso",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Defina um PIN numérico (4 a 6 dígitos) para proteger seus aplicativos ocultos e suas notificações.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryTextColor,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    BasicTextField(
                        value = newPinInput,
                        onValueChange = { if (it.length <= 6 && it.all { ch -> ch.isDigit() }) newPinInput = it },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        textStyle = TextStyle(color = primaryTextColor, fontSize = 22.sp, textAlign = TextAlign.Center, letterSpacing = 6.sp),
                        cursorBrush = SolidColor(primaryTextColor),
                        modifier = Modifier
                            .width(160.dp)
                            .background(inputBackground, RoundedCornerShape(10.dp))
                            .padding(vertical = 10.dp, horizontal = 14.dp)
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = actionButtonBackground,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clickable {
                                    newPinInput = ""
                                    pendingPackageAfterPinSetup = null
                                    showSetPinDialog = false
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("Cancelar", color = secondaryTextColor, fontSize = 13.sp)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = saveButtonBackground,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clickable {
                                    if (newPinInput.length in 4..6) {
                                        viewModel.setHiddenAppsPin(newPinInput)
                                        isUnlocked = true
                                        pendingPackageAfterPinSetup?.let { pkg ->
                                            viewModel.toggleHiddenApp(pkg)
                                        }
                                        pendingPackageAfterPinSetup = null
                                        newPinInput = ""
                                        showSetPinDialog = false
                                        Toast.makeText(context, "PIN criptografado salvo com sucesso", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "O PIN deve ter de 4 a 6 dígitos", Toast.LENGTH_SHORT).show()
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("Salvar", color = saveButtonTextColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
