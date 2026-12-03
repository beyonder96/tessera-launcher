package com.tessera.launcher.data.receiver

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * Receiver mínimo de Administrador do Dispositivo dedicado exclusivamente
 * ao bloqueio rápido da tela (`force-lock`) por gesto, evitando o bloqueio de
 * Configurações Restritas do Android 13-16 em instalações diretas via APK.
 */
class TesseraDeviceAdminReceiver : DeviceAdminReceiver() {

    companion object {
        fun componentName(context: Context): ComponentName =
            ComponentName(context.applicationContext, TesseraDeviceAdminReceiver::class.java)

        fun isAdminActive(context: Context): Boolean {
            return try {
                val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                    ?: return false
                dpm.isAdminActive(componentName(context))
            } catch (_: Exception) {
                false
            }
        }

        fun lockNow(context: Context): Boolean {
            return try {
                val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                    ?: return false
                if (!dpm.isAdminActive(componentName(context))) return false
                dpm.lockNow()
                true
            } catch (_: Exception) {
                false
            }
        }

        fun createActivationIntent(context: Context): Intent {
            return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, componentName(context))
                putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Permite bloquear a tela com dois toques no fundo vazio sem precisar do Serviço de Acessibilidade."
                )
            }
        }

        fun deactivate(context: Context): Boolean {
            return try {
                val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                    ?: return false
                val cn = componentName(context)
                if (!dpm.isAdminActive(cn)) return false
                dpm.removeActiveAdmin(cn)
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}
