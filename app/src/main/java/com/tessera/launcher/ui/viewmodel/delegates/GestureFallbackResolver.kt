package com.tessera.launcher.ui.viewmodel.delegates

/**
 * Resolvedor puro de fallback de ações de gestos para manter previsibilidade 120Hz
 * e evitar redirecionamentos forçados para telas de Acessibilidade bloqueadas no Android 13+.
 */
object GestureFallbackResolver {

    enum class LockResolution {
        LOCKED_BY_ACCESSIBILITY,
        LOCKED_BY_DEVICE_ADMIN,
        NEEDS_SETUP
    }

    enum class SystemShadeResolution {
        OPENED_BY_ACCESSIBILITY,
        OPENED_BY_LEGACY_REFLECTION,
        NEEDS_SETUP
    }

    val ZERO_PERMISSION_ACTIONS = setOf(
        "launcher_settings",
        "system_settings",
        "open_keyboard",
        "open_widgets",
        "open_feed",
        "standby_mode",
        "toggle_torch",
        "open_notifications_hub"
    )

    fun isZeroPermissionAction(actionKey: String): Boolean {
        return actionKey in ZERO_PERMISSION_ACTIONS ||
            actionKey.startsWith("app:") ||
            actionKey.startsWith("shortcut:") ||
            actionKey == "ai_search"
    }

    fun resolveLockScreen(
        tryAccessibilityLock: () -> Boolean,
        tryDeviceAdminLock: () -> Boolean
    ): LockResolution {
        if (tryAccessibilityLock()) return LockResolution.LOCKED_BY_ACCESSIBILITY
        if (tryDeviceAdminLock()) return LockResolution.LOCKED_BY_DEVICE_ADMIN
        return LockResolution.NEEDS_SETUP
    }

    fun resolveSystemShade(
        tryAccessibilityShade: () -> Boolean,
        tryLegacyStatusBarReflection: () -> Boolean
    ): SystemShadeResolution {
        if (tryAccessibilityShade()) return SystemShadeResolution.OPENED_BY_ACCESSIBILITY
        if (tryLegacyStatusBarReflection()) return SystemShadeResolution.OPENED_BY_LEGACY_REFLECTION
        return SystemShadeResolution.NEEDS_SETUP
    }
}
