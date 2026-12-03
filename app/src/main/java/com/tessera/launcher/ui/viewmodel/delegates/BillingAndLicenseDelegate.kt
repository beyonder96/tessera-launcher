package com.tessera.launcher.ui.viewmodel.delegates

import com.tessera.launcher.data.helper.PaymentServiceClient
import com.tessera.launcher.data.license.LicenseActivationResult
import com.tessera.launcher.data.license.LicenseManager
import com.tessera.launcher.data.license.LicenseStatus
import com.tessera.launcher.data.license.LicenseTier
import com.tessera.launcher.data.model.CheckoutSession
import com.tessera.launcher.data.model.LicenseInfo
import com.tessera.launcher.data.model.PaymentStatusResult
import com.tessera.launcher.data.model.PlanOption
import com.tessera.launcher.data.preference.LauncherPreferences

/**
 * Delegado de domínio para avaliação de licença ECDSA + online token,
 * checkout Pix/Cartão e restauração autenticada.
 */
class BillingAndLicenseDelegate(
    private val licenseManager: LicenseManager,
    private val preferences: LauncherPreferences,
    private val paymentClient: PaymentServiceClient = PaymentServiceClient()
) {
    fun resolveEffectiveLicenseStatus(): LicenseStatus {
        val offlineStatus = licenseManager.getLicenseStatus()
        if (offlineStatus.isMasterAccess) return offlineStatus
        val hasPaidOfflineKey = offlineStatus.hasProAccess && offlineStatus.tier != LicenseTier.TRIAL
        if (hasPaidOfflineKey) return offlineStatus

        val online = preferences.getLicenseInfo()
        val verifiedToken = if (online.isCurrentlyValid()) {
            licenseManager.verifyOnlineToken(online.licenseToken, online.licensedEmail)
        } else null

        if (verifiedToken != null) {
            val isLifetime = verifiedToken.planId == "pro_lifetime" || verifiedToken.expiresAtMs == null
            val remaining = if (isLifetime) {
                Long.MAX_VALUE
            } else {
                (verifiedToken.expiresAtMs!! - System.currentTimeMillis()).coerceAtLeast(0L)
            }
            val dayMs = 24L * 60L * 60L * 1000L
            val hourMs = 60L * 60L * 1000L
            val tier = when (verifiedToken.planId) {
                "pro_lifetime" -> LicenseTier.PRO_LIFETIME
                "pro_annual" -> LicenseTier.PRO_ANNUAL
                "pro_semestral" -> LicenseTier.PRO_SEMESTRAL
                else -> LicenseTier.PRO_MONTHLY
            }
            return LicenseStatus(
                tier = tier,
                hasProAccess = true,
                isMasterAccess = false,
                daysRemaining = if (isLifetime) Int.MAX_VALUE else (remaining / dayMs).toInt(),
                hoursRemaining = if (isLifetime) Int.MAX_VALUE else ((remaining % dayMs) / hourMs).toInt(),
                remainingMillis = remaining,
                isClockTampered = false,
                isVaultTampered = false,
                expiresAtMs = verifiedToken.expiresAtMs,
                activeKeyMasked = verifiedToken.email,
                activationTypeLabel = online.copy(activePlanId = verifiedToken.planId).planDisplayName()
            )
        }
        return offlineStatus
    }

    fun activateOfflineKey(rawKey: String): LicenseActivationResult = licenseManager.activateKey(rawKey)

    suspend fun fetchPlans(): Result<List<PlanOption>> = paymentClient.fetchPlans()

    suspend fun createCheckout(planId: String, email: String, method: String): Result<CheckoutSession> =
        paymentClient.createCheckout(planId, email, method)

    suspend fun checkPaymentStatus(paymentId: String) = paymentClient.checkPaymentStatus(paymentId)

    suspend fun requestRestoreOtp(email: String) = paymentClient.requestRestoreOtp(email)

    suspend fun verifyRestoreOtp(email: String, code: String): Result<PaymentStatusResult> =
        paymentClient.verifyRestoreOtp(email, code)

    suspend fun restorePurchasesByEmail(email: String): Result<PaymentStatusResult> =
        paymentClient.restorePurchasesByEmail(email)

    suspend fun authenticateWithGoogle(idToken: String) =
        paymentClient.authenticateWithGoogle(idToken)

    fun saveValidLicense(info: LicenseInfo) {
        preferences.saveLicenseInfo(info)
    }

    fun clearLocalLicense() {
        preferences.clearLicenseInfo()
    }
}
