package com.tessera.launcher

import android.Manifest
import android.app.ActivityOptions
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.ViewModelProvider
import com.tessera.launcher.ui.screens.HomeScreen
import com.tessera.launcher.ui.theme.TesseraTheme
import com.tessera.launcher.ui.viewmodel.MainViewModel
import com.tessera.launcher.ui.viewmodel.MainViewModelFactory

import android.os.Build
import android.view.WindowManager

import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: MainViewModel

    // Seletor Moderno de Imagens (Photo Picker Nativo do Android)
    private val photoPickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.savePhotoWidgetFromUri(uri, this)
        }
    }

    // Seletor de Papel de Parede Personalizado (Photo Picker Nativo)
    private val wallpaperPickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setCustomWallpaper(uri, this)
        }
    }

    // Launcher de Permissão de Calendário
    private val calendarPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.refreshCalendarAndPermissions()
    }

    // Launcher de Permissão de Contatos
    private val contactsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.setContactsPermissionGranted(isGranted)
    }

    // Launcher de Permissão de Localização (Android 12+ exige FINE e COARSE em conjunto)
    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val isGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.updateLocationPermission(isGranted)
    }

    // Launcher de Permissão de Microfone (Assistente de Voz Tessera — Exclusivo Master)
    private val recordAudioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (::viewModel.isInitialized) {
            viewModel.onRecordAudioPermissionResult(isGranted, this)
        }
    }

    // Gerenciador de Widgets Nativos do Android (AppWidgetHost)
    private val APPWIDGET_HOST_ID = 2048
    private val REQUEST_CODE_CONFIGURE = 5001
    private var pendingAppWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingAppWidgetPackage: String? = null
    private lateinit var appWidgetHost: AppWidgetHost
    private lateinit var appWidgetManager: AppWidgetManager

    private val widgetConfigLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && pendingAppWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            commitPendingWidget(pendingAppWidgetId, pendingAppWidgetPackage)
        } else if (pendingAppWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            appWidgetHost.deleteAppWidgetId(pendingAppWidgetId)
            pendingAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            pendingAppWidgetPackage = null
        }
    }

    private val widgetBindLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && pendingAppWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val appWidgetInfo = appWidgetManager.getAppWidgetInfo(pendingAppWidgetId)
            if (appWidgetInfo != null) {
                configureOrAddWidget(pendingAppWidgetId, appWidgetInfo, pendingAppWidgetPackage)
            } else {
                commitPendingWidget(pendingAppWidgetId, pendingAppWidgetPackage)
            }
        } else if (pendingAppWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            appWidgetHost.deleteAppWidgetId(pendingAppWidgetId)
            pendingAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            pendingAppWidgetPackage = null
        }
    }

    fun pickAndAddAppWidget() {
        viewModel.openWidgetPicker()
    }

    fun pickAndLinkWidgetForApp(packageName: String) {
        viewModel.openWidgetPicker(packageName)
    }

    private fun commitPendingWidget(appWidgetId: Int, targetPackage: String?) {
        if (targetPackage != null) {
            viewModel.linkWidgetToApp(targetPackage, appWidgetId)
            pendingAppWidgetPackage = null
        } else {
            viewModel.addHostedWidgetId(appWidgetId)
        }
        pendingAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private fun configureOrAddWidget(appWidgetId: Int, providerInfo: AppWidgetProviderInfo, targetPackage: String?) {
        val hasConfigure = providerInfo.configure != null
        val isConfigOptional = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (providerInfo.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL != 0)
        } else false

        if (hasConfigure && !isConfigOptional) {
            val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                try {
                    ActivityOptions.makeBasic().apply {
                        setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                    }.toBundle()
                } catch (_: Throwable) {
                    null
                }
            } else null

            try {
                // Utiliza o AppWidgetHost para iniciar a activity de configuração, contornando android:exported="false"
                appWidgetHost.startAppWidgetConfigureActivityForResult(
                    this,
                    appWidgetId,
                    0,
                    REQUEST_CODE_CONFIGURE,
                    options
                )
            } catch (_: Exception) {
                // Fallback para Intent explícito se o host falhar
                try {
                    val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                        component = providerInfo.configure
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    }
                    widgetConfigLauncher.launch(intent)
                } catch (_: Exception) {
                    commitPendingWidget(appWidgetId, targetPackage)
                }
            }
        } else {
            commitPendingWidget(appWidgetId, targetPackage)
        }
    }

    fun onWidgetSelected(providerInfo: AppWidgetProviderInfo, targetPackage: String? = null) {
        val newId = appWidgetHost.allocateAppWidgetId()
        pendingAppWidgetId = newId
        pendingAppWidgetPackage = targetPackage

        val canBind = try {
            appWidgetManager.bindAppWidgetIdIfAllowed(newId, providerInfo.provider)
        } catch (_: Exception) {
            false
        }

        if (canBind) {
            configureOrAddWidget(newId, providerInfo, targetPackage)
        } else {
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, newId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, providerInfo.provider)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, providerInfo.profile)
                }
            }
            try {
                widgetBindLauncher.launch(intent)
            } catch (_: Exception) {
                appWidgetHost.deleteAppWidgetId(newId)
                pendingAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
                pendingAppWidgetPackage = null
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_CONFIGURE) {
            val widgetId = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingAppWidgetId)
                ?: pendingAppWidgetId

            if (resultCode == RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                commitPendingWidget(widgetId, pendingAppWidgetPackage)
            } else if (pendingAppWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                appWidgetHost.deleteAppWidgetId(pendingAppWidgetId)
                pendingAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
                pendingAppWidgetPackage = null
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Inicializar ponte de integração do ecossistema Tessera (Core ↔ Launcher)
        com.tessera.launcher.data.bridge.TesseraCoreBridgeClient.init(this)

        appWidgetManager = AppWidgetManager.getInstance(this)
        appWidgetHost = AppWidgetHost(this, APPWIDGET_HOST_ID)

        // Maximizar taxa de atualização da tela para 120Hz / alta fluidez
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val currentDisplay = display
            val maxMode = currentDisplay?.supportedModes?.maxByOrNull { it.refreshRate }
            if (maxMode != null) {
                val params = window.attributes
                params.preferredDisplayModeId = maxMode.modeId
                window.attributes = params
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            @Suppress("DEPRECATION")
            val currentDisplay = window.windowManager.defaultDisplay
            val maxMode = currentDisplay?.supportedModes?.maxByOrNull { it.refreshRate }
            if (maxMode != null) {
                val params = window.attributes
                params.preferredDisplayModeId = maxMode.modeId
                window.attributes = params
            }
        }

        if (savedInstanceState != null) {
            pendingAppWidgetId = savedInstanceState.getInt(
                "pending_appwidget_id",
                AppWidgetManager.INVALID_APPWIDGET_ID
            )
            pendingAppWidgetPackage = savedInstanceState.getString("pending_appwidget_pkg")
        }

        val factory = MainViewModelFactory(this)
        viewModel = ViewModelProvider(this, factory)[MainViewModel::class.java]
        handlePaymentIntent(intent)

        setContent {
            val windowSlice by androidx.compose.runtime.remember(viewModel) {
                viewModel.windowConfigFlow
            }.collectAsStateWithLifecycle(initialValue = viewModel.currentWindowConfigSlice())

            LaunchedEffect(windowSlice.isShowStatusBarEnabled) {
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                if (windowSlice.isShowStatusBarEnabled) {
                    insetsController.show(WindowInsetsCompat.Type.statusBars())
                } else {
                    insetsController.hide(WindowInsetsCompat.Type.statusBars())
                    insetsController.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            }

            var lastAppliedBlur by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(-1) }
            LaunchedEffect(windowSlice.targetWindowBlur) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val targetBlur = windowSlice.targetWindowBlur
                    if (targetBlur != lastAppliedBlur) {
                        lastAppliedBlur = targetBlur
                        try {
                            window.setBackgroundBlurRadius(targetBlur)
                        } catch (_: Throwable) {}

                        try {
                            if (targetBlur > 0) {
                                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                            } else {
                                window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                            }
                            val params = window.attributes
                            params.blurBehindRadius = targetBlur
                            window.attributes = params
                        } catch (_: Throwable) {}
                    }
                }
            }

            TesseraTheme(
                themeMode = windowSlice.effectiveThemeMode,
                accentColor = windowSlice.activeAccentColor
            ) {
                HomeScreen(
                    viewModel = viewModel,
                    onPickPhoto = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onPickWallpaper = {
                        wallpaperPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRequestCalendarPermission = {
                        calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                    },
                    onRequestContactsPermission = {
                        contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                    },
                    onRequestLocationPermission = {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    onRequestRecordAudioPermission = {
                        recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    appWidgetHost = if (windowSlice.isSafeModeRecoveryOpen) null else appWidgetHost,
                    appWidgetManager = if (windowSlice.isSafeModeRecoveryOpen) null else appWidgetManager,
                    onAddAppWidget = { pickAndAddAppWidget() },
                    onPickAndLinkWidget = { pickAndLinkWidgetForApp(it) },
                    onSelectAppWidget = { providerInfo, targetPackage ->
                        onWidgetSelected(providerInfo, targetPackage)
                    },
                    onRemoveAppWidget = { widgetId ->
                        appWidgetHost.deleteAppWidgetId(widgetId)
                        viewModel.removeHostedWidgetId(widgetId)
                    }
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("pending_appwidget_id", pendingAppWidgetId)
        outState.putString("pending_appwidget_pkg", pendingAppWidgetPackage)
    }

    override fun onStart() {
        super.onStart()
        val safeModeGuard = com.tessera.launcher.data.helper.TesseraCrashHandler.isSafeModePending(this)
        if (::appWidgetHost.isInitialized && !safeModeGuard) {
            appWidgetHost.startListening()
        }
    }

    override fun onPause() {
        if (::viewModel.isInitialized) {
            viewModel.onLauncherPaused()
        }
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        if (::appWidgetHost.isInitialized) {
            appWidgetHost.stopListening()
        }
        if (::viewModel.isInitialized) {
            viewModel.onLauncherStopped()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::viewModel.isInitialized) {
            viewModel.onLauncherResumed(this)
        }
        com.tessera.launcher.data.bridge.TesseraCoreBridgeClient.refreshSnapshot()
    }

    override fun onDestroy() {
        com.tessera.launcher.data.service.TesseraMediaService.setStandBySystemHeadsUpSuppressed(this, false)
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlePaymentIntent(intent)
        if (::viewModel.isInitialized && intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.onSystemHomePressed()
        }
    }

    private fun handlePaymentIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (::viewModel.isInitialized && data.scheme == "tessera" && data.host == "payment") {
            viewModel.handlePaymentCallbackUri(data)
        }
    }
}
