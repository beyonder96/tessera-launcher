package com.tessera.launcher.data.repository

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import com.tessera.launcher.data.helper.AppIconCache
import com.tessera.launcher.data.helper.IconPackHelper
import com.tessera.launcher.data.helper.PinnedShortcutManager
import com.tessera.launcher.data.model.AppInfo
import com.tessera.launcher.data.model.PinnedShortcutInfo
import com.tessera.launcher.ui.state.AppShortcutItem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

class AppRepository(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    val iconPackHelper: IconPackHelper = IconPackHelper(context),
    private val iconCache: AppIconCache = AppIconCache(context)
) {
    private fun rasterizeDrawable(drawable: Drawable?, targetSize: Int = 120): Bitmap? {
        if (drawable == null) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
            return try {
                val bitmap = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                drawable.background?.let { bg ->
                    bg.setBounds(0, 0, targetSize, targetSize)
                    bg.draw(canvas)
                }
                drawable.foreground?.let { fg ->
                    fg.setBounds(0, 0, targetSize, targetSize)
                    fg.draw(canvas)
                }
                bitmap
            } catch (_: Throwable) {
                null
            }
        }
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            val safeBmp = try {
                if (!bmp.isRecycled && (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || bmp.config != Bitmap.Config.HARDWARE)) {
                    if (bmp.width <= targetSize && bmp.height <= targetSize) {
                        bmp
                    } else {
                        Bitmap.createScaledBitmap(bmp, targetSize, targetSize, true)
                    }
                } else {
                    null
                }
            } catch (_: Throwable) {
                null
            }
            if (safeBmp != null) return safeBmp
        }
        return try {
            val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth.coerceAtMost(targetSize) else targetSize
            val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight.coerceAtMost(targetSize) else targetSize
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Carrega 100% dos aplicativos instalados (Pessoal + Work Profile / Espaço Privado),
     * sem excluir `hiddenPackages` na camada de repositório para que Apps Ocultos permaneçam
     * gerenciáveis e desbloqueáveis após reinicializações.
     */
    suspend fun loadApps(
        iconPackPackage: String? = null,
        customIcons: Map<String, String> = emptyMap(),
        @Suppress("UNUSED_PARAMETER") hiddenPackages: Set<String> = emptySet()
    ): List<AppInfo> = withContext(ioDispatcher) {
        val appsList = mutableListOf<AppInfo>()
        val packageManager = context.packageManager
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val myUser = Process.myUserHandle()
        val profiles = userManager?.userProfiles ?: listOf(myUser)

        for (profile in profiles) {
            val userSerial = userManager?.getSerialNumberForUser(profile) ?: 0L
            val isWork = profile != myUser
            val activityList = launcherApps?.getActivityList(null, profile) ?: emptyList()

            for (activity in activityList) {
                val pkgName = activity.applicationInfo.packageName
                if (pkgName == context.packageName && !isWork) continue

                val label = activity.label.toString()
                val customPack = customIcons[pkgName]?.substringBefore(":::")
                val effectivePack = when {
                    !customPack.isNullOrBlank() -> "custom:$customPack"
                    !iconPackPackage.isNullOrBlank() -> "pack:$iconPackPackage"
                    else -> "default"
                }

                val lastUpdateTime = runCatching {
                    packageManager.getPackageInfo(pkgName, 0).lastUpdateTime
                }.getOrDefault(0L)

                val cacheKey = iconCache.buildCacheKey(
                    packageName = pkgName,
                    activityName = activity.name,
                    userSerial = userSerial,
                    lastUpdateTime = lastUpdateTime,
                    activePack = effectivePack
                )

                val cachedImageBitmap = iconCache.get(cacheKey) ?: run {
                    val customIcon = if (!customPack.isNullOrBlank()) {
                        iconPackHelper.getIconForApp(pkgName, activity.name, customPack)
                    } else null
                    val packIcon = if (customIcon == null && !iconPackPackage.isNullOrBlank()) {
                        iconPackHelper.getIconForApp(pkgName, activity.name, iconPackPackage)
                    } else null
                    val defaultIcon = if (customIcon == null && packIcon == null) {
                        try {
                            if (isWork) {
                                activity.getBadgedIcon(0)
                            } else {
                                activity.getIcon(0) ?: activity.getBadgedIcon(0)
                            }
                        } catch (_: Exception) {
                            runCatching { activity.getBadgedIcon(0) }.getOrNull()
                        }
                    } else null

                    val chosenDrawable = customIcon ?: packIcon ?: defaultIcon
                    val rasterized = rasterizeDrawable(chosenDrawable)
                    rasterized?.let { iconCache.put(cacheKey, it) }
                }

                appsList.add(
                    AppInfo(
                        label = label,
                        packageName = pkgName,
                        activityName = activity.name,
                        icon = null,
                        bitmap = null,
                        iconBitmap = cachedImageBitmap,
                        userSerialNumber = userSerial,
                        isWorkProfile = isWork
                    )
                )
            }
        }

        // Carrega PWAs e atalhos fixados do PinnedShortcutManager
        val pinnedManager = PinnedShortcutManager.getInstance(context)
        val pinnedShortcuts = pinnedManager.getPinnedShortcuts()
        for (shortcut in pinnedShortcuts) {
            val cachedBitmap = pinnedManager.getShortcutIcon(shortcut.iconFileName)
            appsList.add(
                AppInfo(
                    label = shortcut.label,
                    packageName = shortcut.packageName,
                    activityName = "",
                    icon = null,
                    bitmap = null,
                    iconBitmap = cachedBitmap?.takeIf { !it.isRecycled }?.asImageBitmap(),
                    isShortcut = true,
                    shortcutId = shortcut.id,
                    shortcutIntentUri = shortcut.intentUri
                )
            )
        }

        // Sincroniza com atalhos fixados do sistema via LauncherApps se disponíveis
        if (launcherApps?.hasShortcutHostPermission() == true) {
            try {
                val query = LauncherApps.ShortcutQuery().apply {
                    setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
                }
                for (profile in profiles) {
                    val userSerial = userManager?.getSerialNumberForUser(profile) ?: 0L
                    val isWork = profile != myUser
                    val systemPinned = launcherApps.getShortcuts(query, profile) ?: emptyList()
                    for (shortcut in systemPinned) {
                        val id = shortcut.id
                        val pkg = shortcut.activity?.packageName ?: shortcut.`package`
                        if (appsList.none { it.isShortcut && it.shortcutId == id && it.packageName == pkg }) {
                            val label = shortcut.shortLabel?.toString() ?: shortcut.longLabel?.toString() ?: id
                            val iconDrawable = try {
                                launcherApps.getShortcutBadgedIconDrawable(shortcut, context.resources.displayMetrics.densityDpi)
                                    ?: launcherApps.getShortcutIconDrawable(shortcut, context.resources.displayMetrics.densityDpi)
                            } catch (_: Exception) {
                                null
                            }
                            val iconBitmap = rasterizeDrawable(iconDrawable)
                            val savedIconName = iconBitmap?.let { bmp ->
                                pinnedManager.saveShortcutIcon(id, bmp)
                            }
                            val isPwa = pkg in PinnedShortcutManager.BROWSER_PACKAGES
                            pinnedManager.saveShortcutMetadataOnly(
                                PinnedShortcutInfo(
                                    id = id,
                                    packageName = pkg,
                                    label = label,
                                    iconFileName = savedIconName,
                                    isPwa = isPwa
                                )
                            )
                            appsList.add(
                                AppInfo(
                                    label = label,
                                    packageName = pkg,
                                    activityName = "",
                                    icon = null,
                                    bitmap = null,
                                    iconBitmap = iconBitmap?.takeIf { !it.isRecycled }?.asImageBitmap(),
                                    userSerialNumber = userSerial,
                                    isWorkProfile = isWork,
                                    isShortcut = true,
                                    shortcutId = id
                                )
                            )
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        val collator = Collator.getInstance(Locale.getDefault()).apply {
            strength = Collator.PRIMARY
        }
        appsList.distinctBy { it.uniqueKey }
            .sortedWith { a, b ->
                val aIsLetter = a.firstLetter in 'A'..'Z'
                val bIsLetter = b.firstLetter in 'A'..'Z'
                when {
                    aIsLetter && !bIsLetter -> -1
                    !aIsLetter && bIsLetter -> 1
                    else -> collator.compare(a.label, b.label)
                }
            }
    }

    fun observeApps(
        getIconPackPackage: () -> String?,
        getCustomIcons: () -> Map<String, String> = { emptyMap() },
        getHiddenPackages: () -> Set<String> = { emptySet() }
    ): Flow<List<AppInfo>> = callbackFlow {
        suspend fun fetchCurrentApps(): List<AppInfo> {
            val pack = getIconPackPackage()
            val custom = getCustomIcons()
            return loadApps(pack, custom, getHiddenPackages())
        }

        launch(ioDispatcher) {
            trySend(fetchCurrentApps())
        }

        val shortcutChangeReceiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                launch(ioDispatcher) {
                    trySend(fetchCurrentApps())
                }
            }
        }

        val shortcutFilter = IntentFilter().apply {
            addAction(PinnedShortcutManager.ACTION_SHORTCUTS_CHANGED)
        }

        ContextCompat.registerReceiver(
            context,
            shortcutChangeReceiver,
            shortcutFilter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        var launcherAppsCallback: LauncherApps.Callback? = null
        val cb = object : LauncherApps.Callback() {
            override fun onPackageAdded(packageName: String?, user: UserHandle?) {
                launch(ioDispatcher) { trySend(fetchCurrentApps()) }
            }

            override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
                launch(ioDispatcher) { trySend(fetchCurrentApps()) }
            }

            override fun onPackageChanged(packageName: String?, user: UserHandle?) {
                val currentPack = getIconPackPackage()
                if (packageName != null && packageName == currentPack) {
                    iconPackHelper.invalidateCache()
                    iconCache.clearAll()
                }
                launch(ioDispatcher) { trySend(fetchCurrentApps()) }
            }

            override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
                launch(ioDispatcher) { trySend(fetchCurrentApps()) }
            }

            override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
                launch(ioDispatcher) { trySend(fetchCurrentApps()) }
            }

            override fun onShortcutsChanged(packageName: String, shortcuts: MutableList<android.content.pm.ShortcutInfo>, user: UserHandle) {
                launch(ioDispatcher) { trySend(fetchCurrentApps()) }
            }
        }

        try {
            launcherApps?.registerCallback(cb)
            launcherAppsCallback = cb
        } catch (_: Exception) {
        }

        awaitClose {
            try {
                context.unregisterReceiver(shortcutChangeReceiver)
            } catch (_: IllegalArgumentException) {
            }
            if (launcherAppsCallback != null) {
                try {
                    launcherApps?.unregisterCallback(launcherAppsCallback)
                } catch (_: Exception) {
                }
            }
        }
    }.flowOn(ioDispatcher)

    fun observeApps(
        iconPackPackage: String? = null,
        customIcons: Map<String, String> = emptyMap(),
        hiddenPackages: Set<String> = emptySet()
    ): Flow<List<AppInfo>> = observeApps(
        getIconPackPackage = { iconPackPackage },
        getCustomIcons = { customIcons },
        getHiddenPackages = { hiddenPackages }
    )

    fun launchApp(app: AppInfo): Result<Unit> = runCatching {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val targetHandle = userManager?.getUserForSerialNumber(app.userSerialNumber) ?: Process.myUserHandle()

        if (launcherApps != null && app.activityName.isNotBlank()) {
            launcherApps.startMainActivity(
                ComponentName(app.packageName, app.activityName),
                targetHandle,
                null,
                null
            )
            return@runCatching
        }
        launchApp(app.packageName).getOrThrow()
    }

    fun launchApp(packageName: String): Result<Unit> = runCatching {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        } ?: throw IllegalStateException("Não foi possível inicializar o aplicativo: $packageName")

        context.startActivity(launchIntent)
    }

    /**
     * Sanitiza intents `intent://` contra ataques de Confused Deputy (remoção de flags de URI
     * grant, selector e componentes internos do próprio launcher).
     */
    fun launchShortcutIntent(intentUri: String): Result<Unit> = runCatching {
        val intent = Intent.parseUri(intentUri, Intent.URI_INTENT_SCHEME).apply {
            selector = null
            clipData = null
            removeFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
            )
            if (component?.packageName == context.packageName) {
                component = null
            }
            if (component == null) {
                addCategory(Intent.CATEGORY_BROWSABLE)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun getAppShortcuts(packageName: String, userSerialNumber: Long = 0L): List<AppShortcutItem> {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps ?: return emptyList()
        if (!launcherApps.hasShortcutHostPermission()) return emptyList()
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val targetHandle = if (userSerialNumber != 0L) {
            userManager?.getUserForSerialNumber(userSerialNumber) ?: Process.myUserHandle()
        } else {
            Process.myUserHandle()
        }

        return try {
            val query = LauncherApps.ShortcutQuery().apply {
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
                )
                setPackage(packageName)
            }
            val shortcuts = launcherApps.getShortcuts(query, targetHandle) ?: emptyList()
            shortcuts.map { shortcut ->
                val iconDrawable = try {
                    launcherApps.getShortcutIconDrawable(shortcut, context.resources.displayMetrics.densityDpi)
                } catch (_: Exception) {
                    null
                }
                AppShortcutItem(
                    id = shortcut.id,
                    packageName = shortcut.activity?.packageName ?: packageName,
                    shortLabel = shortcut.shortLabel?.toString() ?: "",
                    longLabel = shortcut.longLabel?.toString(),
                    icon = iconDrawable
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun launchShortcut(packageName: String, shortcutId: String, userSerialNumber: Long = 0L): Result<Unit> = runCatching {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            ?: throw IllegalStateException("LauncherApps indisponível")
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val targetHandle = if (userSerialNumber != 0L) {
            userManager?.getUserForSerialNumber(userSerialNumber) ?: Process.myUserHandle()
        } else {
            Process.myUserHandle()
        }
        launcherApps.startShortcut(packageName, shortcutId, null, null, targetHandle)
    }
}
