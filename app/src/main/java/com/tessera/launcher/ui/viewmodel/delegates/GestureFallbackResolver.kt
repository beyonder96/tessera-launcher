package com.tessera.launcher.ui.viewmodel.delegates

/**
 * Resolvedor puro de fallback de ações de gestos para manter previsibilidade 120Hz
 * usando Administrador do Dispositivo e fallback compatível da barra de status.
 */
object GestureFallbackResolver {

    enum class LockResolution {
        LOCKED_BY_DEVICE_ADMIN,
        NEEDS_SETUP
    }

    enum class SystemShadeResolution {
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
        tryDeviceAdminLock: () -> Boolean
    ): LockResolution {
        if (tryDeviceAdminLock()) return LockResolution.LOCKED_BY_DEVICE_ADMIN
        return LockResolution.NEEDS_SETUP
    }

    fun resolveSystemShade(
        tryLegacyStatusBarReflection: () -> Boolean
    ): SystemShadeResolution {
        if (tryLegacyStatusBarReflection()) return SystemShadeResolution.OPENED_BY_LEGACY_REFLECTION
        return SystemShadeResolution.NEEDS_SETUP
    }
}
