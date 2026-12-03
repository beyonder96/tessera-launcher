package com.tessera.launcher.ui.viewmodel.delegates

/**
 * Contrato de armazenamento para coordenação de Modo de Segurança pré-renderização.
 */
interface SafeModeStorage {
    fun isSafeModePending(): Boolean
    fun getLastCrashSummary(): String?
    fun resetAppearanceAndWidgets()
    fun clearSafeModePending()
}

data class SafeModeInitialState(
    val isSafeModeActive: Boolean,
    val lastCrashSummary: String?,
    val blockCustomAssetsAndWidgets: Boolean
)

/**
 * Coordena o bloqueio preventivo de widgets externos, wallpapers e fontes customizadas
 * antes da primeira renderização quando uma falha consecutiva acionar o Modo de Segurança.
 */
class SafeModeCoordinator(
    private val storage: SafeModeStorage
) {
    fun inspectStartup(): SafeModeInitialState {
        val pending = storage.isSafeModePending()
        return SafeModeInitialState(
            isSafeModeActive = pending,
            lastCrashSummary = storage.getLastCrashSummary(),
            blockCustomAssetsAndWidgets = pending
        )
    }

    fun dismissWithoutReset() {
        storage.clearSafeModePending()
    }

    fun applySafeReset() {
        storage.resetAppearanceAndWidgets()
        storage.clearSafeModePending()
    }
}
