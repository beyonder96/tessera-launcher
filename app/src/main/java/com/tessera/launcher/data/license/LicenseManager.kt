package com.tessera.launcher.data.license

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.runtime.Immutable
import com.tessera.launcher.data.preference.SecureVaultPreferences
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

@Immutable
enum class LicenseTier {
    TRIAL,
    FREE,
    PRO_GIFT,
    PRO_MONTHLY,
    PRO_SEMESTRAL,
    PRO_ANNUAL,
    PRO_LIFETIME,
    MASTER
}

enum class LicenseKeyType(val code: String, val displayLabel: String, val durationDays: Int?) {
    GIFT("GIFT", "Cortesia", null),
    MENS("MENS", "Pro Mensal", 30),
    SEMS("SEMS", "Pro Semestral", 180),
    ANUL("ANUL", "Pro Anual", 365),
    LIFE("LIFE", "Pro Vitalício", null),
    MSTR("MSTR", "Master Desenvolvedor", null);

    companion object {
        fun fromCode(code: String): LicenseKeyType? = entries.firstOrNull { it.code == code }
    }
}

@Immutable
data class LicenseStatus(
    val tier: LicenseTier = LicenseTier.TRIAL,
    val hasProAccess: Boolean = true,
    val isMasterAccess: Boolean = false,
    val daysRemaining: Int = BillingConfig.TRIAL_DAYS,
    val hoursRemaining: Int = BillingConfig.TRIAL_DAYS * 24,
    val remainingMillis: Long = BillingConfig.TRIAL_DURATION_MS,
    val isClockTampered: Boolean = false,
    val isVaultTampered: Boolean = false,
    val expiresAtMs: Long? = null,
    val activeKeyMasked: String? = null,
    val activationTypeLabel: String = "Trial Pro (3 dias)"
) {
    val isTrialActive: Boolean get() = tier == LicenseTier.TRIAL && hasProAccess
    val isTrialExpired: Boolean get() = tier == LicenseTier.FREE && !hasProAccess
    val isSubscribedPro: Boolean get() = hasProAccess && tier != LicenseTier.TRIAL && tier != LicenseTier.FREE
    val isPermanentPro: Boolean get() = isSubscribedPro && (tier == LicenseTier.PRO_LIFETIME || tier == LicenseTier.MASTER)
}

sealed interface LicenseActivationResult {
    data class Success(val status: LicenseStatus, val message: String) : LicenseActivationResult
    data class InvalidKey(val message: String) : LicenseActivationResult
    data class ExpiredKey(val message: String) : LicenseActivationResult
}

@Immutable
data class VerifiedOnlineToken(
    val paymentId: String,
    val email: String,
    val planId: String,
    val activatedAtMs: Long,
    val expiresAtMs: Long?
)

interface TimeProvider {
    fun currentTimeMillis(): Long
    fun elapsedRealtimeMillis(): Long
}

class SystemTimeProvider : TimeProvider {
    override fun currentTimeMillis(): Long = System.currentTimeMillis()
    override fun elapsedRealtimeMillis(): Long = SystemClock.elapsedRealtime()
}

data class VaultSnapshot(
    val trialStartedAtMs: Long,
    val lastSeenWallMs: Long,
    val lastSeenElapsedMs: Long,
    val activeKey: String?,
    val activatedAtMs: Long?,
    val expiresAtMs: Long?,
    val usedKeyHashes: Set<String>
)

interface LicenseStorage {
    fun readSnapshot(): VaultSnapshot?
    fun writeSnapshot(snapshot: VaultSnapshot)
    fun isSealValid(): Boolean
}

class PrefsLicenseStorage(context: Context) : LicenseStorage {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val secureVault = SecureVaultPreferences(appContext)

    private val deviceBindingId: String = runCatching {
        Settings.Secure.getString(
            appContext.contentResolver,
            Settings.Secure.ANDROID_ID
        )
    }.getOrNull().orEmpty().ifBlank { "tessera-default-device" }

    override fun readSnapshot(): VaultSnapshot? {
        if (!prefs.contains(KEY_TRIAL_STARTED_AT)) return null
        val trialStarted = prefs.getLong(KEY_TRIAL_STARTED_AT, 0L)
        val lastSeenWall = prefs.getLong(KEY_LAST_SEEN_WALL, trialStarted)
        val lastSeenElapsed = prefs.getLong(KEY_LAST_SEEN_ELAPSED, 0L)
        val activeKey = prefs.getString(KEY_ACTIVE_KEY, null)
        val activatedAt = if (prefs.contains(KEY_ACTIVATED_AT)) prefs.getLong(KEY_ACTIVATED_AT, 0L) else null
        val expiresRaw = prefs.getLong(KEY_EXPIRES_AT, NO_EXPIRY)
        val expiresAt = if (expiresRaw == NO_EXPIRY) null else expiresRaw
        val usedHashes = prefs.getStringSet(KEY_USED_KEY_HASHES, emptySet())?.toSet() ?: emptySet()
        return VaultSnapshot(
            trialStartedAtMs = trialStarted,
            lastSeenWallMs = lastSeenWall,
            lastSeenElapsedMs = lastSeenElapsed,
            activeKey = activeKey,
            activatedAtMs = activatedAt,
            expiresAtMs = expiresAt,
            usedKeyHashes = usedHashes
        )
    }

    override fun writeSnapshot(snapshot: VaultSnapshot) {
        val seal = computeSeal(snapshot)
        prefs.edit().apply {
            putLong(KEY_TRIAL_STARTED_AT, snapshot.trialStartedAtMs)
            putLong(KEY_LAST_SEEN_WALL, snapshot.lastSeenWallMs)
            putLong(KEY_LAST_SEEN_ELAPSED, snapshot.lastSeenElapsedMs)
            if (snapshot.activeKey != null) putString(KEY_ACTIVE_KEY, snapshot.activeKey) else remove(KEY_ACTIVE_KEY)
            if (snapshot.activatedAtMs != null) putLong(KEY_ACTIVATED_AT, snapshot.activatedAtMs) else remove(KEY_ACTIVATED_AT)
            putLong(KEY_EXPIRES_AT, snapshot.expiresAtMs ?: NO_EXPIRY)
            putStringSet(KEY_USED_KEY_HASHES, snapshot.usedKeyHashes)
            putString(KEY_VAULT_SEAL, seal)
        }.apply()
    }

    override fun isSealValid(): Boolean {
        val snapshot = readSnapshot() ?: return true
        val storedSeal = prefs.getString(KEY_VAULT_SEAL, null) ?: return false
        val expectedSeal = computeSeal(snapshot)
        return MessageDigest.isEqual(
            storedSeal.toByteArray(Charsets.UTF_8),
            expectedSeal.toByteArray(Charsets.UTF_8)
        )
    }

    private fun computeSeal(snapshot: VaultSnapshot): String {
        val sortedHashes = snapshot.usedKeyHashes.sorted().joinToString(",")
        val payload = buildString {
            append("v2|").append(deviceBindingId)
            append('|').append(snapshot.trialStartedAtMs)
            append('|').append(snapshot.lastSeenWallMs)
            append('|').append(snapshot.lastSeenElapsedMs)
            append('|').append(snapshot.activeKey.orEmpty())
            append('|').append(snapshot.activatedAtMs ?: -1L)
            append('|').append(snapshot.expiresAtMs ?: NO_EXPIRY)
            append('|').append(sortedHashes)
        }
        // Usa chave HMAC hardware-backed do Android Keystore (não exportável)
        return secureVault.computeDeviceHmacHex(payload)
            ?: LicenseManager.sha256Hex("$deviceBindingId|$payload")
    }

    companion object {
        private const val PREFS_NAME = "tessera_license_vault"
        private const val KEY_TRIAL_STARTED_AT = "trial_started_at"
        private const val KEY_LAST_SEEN_WALL = "last_seen_wall_ms"
        private const val KEY_LAST_SEEN_ELAPSED = "last_seen_elapsed_ms"
        private const val KEY_ACTIVE_KEY = "active_key"
        private const val KEY_ACTIVATED_AT = "activated_at_ms"
        private const val KEY_EXPIRES_AT = "expires_at_ms"
        private const val KEY_USED_KEY_HASHES = "used_key_hashes"
        private const val KEY_VAULT_SEAL = "vault_seal"
        private const val NO_EXPIRY = -1L
    }
}

/**
 * Gerenciador Criptográfico Assimétrico (ECDSA P-256 / SHA256withECDSA) do Tessera Launcher.
 *
 * O APK contém EXCLUSIVAMENTE a Chave Pública X.509 P-256 — nenhuma chave privada ou segredo
 * simétrico existe no aplicativo cliente, impossibilitando a criação de keygens a partir do APK.
 */
class LicenseManager(
    private val storage: LicenseStorage,
    private val timeProvider: TimeProvider = SystemTimeProvider(),
    private val publicKeySpkiBase64: String = PUBLIC_KEY_SPKI_B64
) {
    constructor(context: Context) : this(
        storage = PrefsLicenseStorage(context.applicationContext),
        timeProvider = SystemTimeProvider(),
        publicKeySpkiBase64 = PUBLIC_KEY_SPKI_B64
    )

    private val resolvedPublicKey: PublicKey? by lazy {
        decodePublicKey(publicKeySpkiBase64)
    }

    companion object {
        internal const val BASE32_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        internal const val ECDSA_SIG_BASE32_LEN = 103
        private const val COMPACT_TOTAL_ALNUM_LEN = 4 + 4 + 4 + ECDSA_SIG_BASE32_LEN // 115 chars
        private const val KEY_PREFIX = "TESS"
        private const val DAY_MS = 24L * 60L * 60L * 1000L
        private const val HOUR_MS = 60L * 60L * 1000L
        private const val CLOCK_ROLLBACK_TOLERANCE_MS = 5L * 60L * 1000L

        /**
         * Chave Pública Oficial X.509 SubjectPublicKeyInfo (ECDSA prime256v1 / P-256).
         * A chave privada correspondente reside apenas no Cloudflare Worker Secret e no ferramental admin.
         */
        const val PUBLIC_KEY_SPKI_B64 =
            "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAE5XowBhqkxRpiPdi+sXOy2j9bq9/hLBfzImwVPZu3zl5vWlqtgUzvg1NNPeOJGbkCSFKoSTY8tKL3cbZhds4M+w=="

        fun normalizeKeyInput(raw: String): String {
            val cleaned = raw.uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "")
            return if (cleaned.length == COMPACT_TOTAL_ALNUM_LEN && cleaned.startsWith(KEY_PREFIX)) {
                "${cleaned.substring(0, 4)}-${cleaned.substring(4, 8)}-${cleaned.substring(8, 12)}-${cleaned.substring(12)}"
            } else {
                raw.trim().uppercase(Locale.US)
            }
        }

        fun maskKey(normalizedKey: String): String {
            val parts = normalizedKey.split("-")
            return if (parts.size == 4 && parts[3].length >= 4) {
                "${parts[0]}-${parts[1]}-••••-${parts[3].takeLast(4)}"
            } else {
                "TESS-••••"
            }
        }

        internal fun sha256Hex(message: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(message.toByteArray(Charsets.UTF_8))
            val sb = StringBuilder(digest.size * 2)
            for (b in digest) {
                sb.append(String.format(Locale.US, "%02x", b.toInt() and 0xFF))
            }
            return sb.toString()
        }

        internal fun hmacSha256Hex(secret: String, message: String): String {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
            val bytes = mac.doFinal(message.toByteArray(Charsets.UTF_8))
            val sb = StringBuilder(bytes.size * 2)
            for (b in bytes) {
                sb.append(String.format(Locale.US, "%02x", b.toInt() and 0xFF))
            }
            return sb.toString()
        }

        internal fun encodeBase32Sig64(bytes64: ByteArray): String {
            require(bytes64.size == 64) { "Assinatura IEEE P1363 P-256 deve ter 64 bytes." }
            val sb = StringBuilder(ECDSA_SIG_BASE32_LEN)
            var bitBuffer = 0
            var bitsInBuffer = 0
            for (b in bytes64) {
                bitBuffer = (bitBuffer shl 8) or (b.toInt() and 0xFF)
                bitsInBuffer += 8
                while (bitsInBuffer >= 5) {
                    bitsInBuffer -= 5
                    sb.append(BASE32_ALPHABET[(bitBuffer ushr bitsInBuffer) and 0x1F])
                }
            }
            if (bitsInBuffer > 0) {
                sb.append(BASE32_ALPHABET[(bitBuffer shl (5 - bitsInBuffer)) and 0x1F])
            }
            return sb.toString()
        }

        internal fun decodeBase32Sig64(sigBase32: String): ByteArray? {
            if (sigBase32.length != ECDSA_SIG_BASE32_LEN) return null
            val out = ByteArray(64)
            var bitBuffer = 0
            var bitsInBuffer = 0
            var outIdx = 0
            for (ch in sigBase32) {
                val idx = BASE32_ALPHABET.indexOf(ch)
                if (idx < 0) return null
                bitBuffer = (bitBuffer shl 5) or idx
                bitsInBuffer += 5
                while (bitsInBuffer >= 8 && outIdx < 64) {
                    bitsInBuffer -= 8
                    out[outIdx++] = ((bitBuffer ushr bitsInBuffer) and 0xFF).toByte()
                }
            }
            // Os 3 bits finais de padding devem ser zero canônico
            if (outIdx != 64 || (bitBuffer and 0x07) != 0) return null
            return out
        }

        /**
         * Converte assinatura ECDSA P-256 compacta IEEE P1363 (64 bytes = r[32] || s[32])
         * para ASN.1 DER (`SEQUENCE { INTEGER r, INTEGER s }`) aceito por `SHA256withECDSA`.
         */
        internal fun ieeeP1363ToDer(raw64: ByteArray): ByteArray? {
            if (raw64.size != 64) return null
            fun encodePositiveInt(slice: ByteArray): ByteArray {
                var firstNonZero = 0
                while (firstNonZero < slice.size - 1 && slice[firstNonZero] == 0.toByte()) {
                    firstNonZero++
                }
                val trimmed = slice.copyOfRange(firstNonZero, slice.size)
                return if ((trimmed[0].toInt() and 0x80) != 0) {
                    ByteArray(trimmed.size + 1).also {
                        it[0] = 0
                        System.arraycopy(trimmed, 0, it, 1, trimmed.size)
                    }
                } else {
                    trimmed
                }
            }
            val r = encodePositiveInt(raw64.copyOfRange(0, 32))
            val s = encodePositiveInt(raw64.copyOfRange(32, 64))
            if (r.all { it == 0.toByte() } || s.all { it == 0.toByte() }) return null
            val seqLen = 2 + r.size + 2 + s.size
            val out = ByteArray(2 + seqLen)
            var p = 0
            out[p++] = 0x30
            out[p++] = seqLen.toByte()
            out[p++] = 0x02
            out[p++] = r.size.toByte()
            System.arraycopy(r, 0, out, p, r.size)
            p += r.size
            out[p++] = 0x02
            out[p++] = s.size.toByte()
            System.arraycopy(s, 0, out, p, s.size)
            return out
        }

        internal fun decodePublicKey(spkiB64: String): PublicKey? {
            return runCatching {
                val clean = spkiB64
                    .replace("-----BEGIN PUBLIC KEY-----", "")
                    .replace("-----END PUBLIC KEY-----", "")
                    .replace("\\s+".toRegex(), "")
                val keyBytes = Base64.getDecoder().decode(clean)
                KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(keyBytes))
            }.getOrNull()
        }

        internal fun verifyEcdsaP1363(
            publicKey: PublicKey,
            messageBytes: ByteArray,
            rawSignature64: ByteArray
        ): Boolean {
            val derSig = ieeeP1363ToDer(rawSignature64) ?: return false
            return runCatching {
                val verifier = Signature.getInstance("SHA256withECDSA")
                verifier.initVerify(publicKey)
                verifier.update(messageBytes)
                verifier.verify(derSig)
            }.getOrDefault(false)
        }
    }

    data class ParsedKey(
        val normalizedKey: String,
        val type: LicenseKeyType,
        val data4: String,
        val durationDays: Int?
    )

    fun parseAndVerifyKey(rawKey: String): ParsedKey? {
        val pubKey = resolvedPublicKey ?: return null
        val normalized = normalizeKeyInput(rawKey)
        val parts = normalized.split("-")
        if (parts.size != 4 || parts[0] != KEY_PREFIX) return null

        val keyType = LicenseKeyType.fromCode(parts[1]) ?: return null
        val data4 = parts[2]
        val sigB32 = parts[3]
        if (data4.length != 4 || sigB32.length != ECDSA_SIG_BASE32_LEN) return null
        if (data4.any { it !in BASE32_ALPHABET }) return null

        val rawSig64 = decodeBase32Sig64(sigB32) ?: return null
        val signedMessage = "$KEY_PREFIX-${keyType.code}-$data4".toByteArray(Charsets.UTF_8)
        if (!verifyEcdsaP1363(pubKey, signedMessage, rawSig64)) return null

        val durationDays = when (keyType) {
            LicenseKeyType.GIFT -> {
                val daysChar = data4[0]
                if (daysChar !in '3'..'7') return null
                val days = daysChar.digitToInt()
                if (days !in BillingConfig.GIFT_MIN_DAYS..BillingConfig.GIFT_MAX_DAYS) return null
                days
            }
            LicenseKeyType.MENS -> keyType.durationDays
            LicenseKeyType.SEMS -> keyType.durationDays
            LicenseKeyType.ANUL -> keyType.durationDays
            LicenseKeyType.LIFE, LicenseKeyType.MSTR -> null
        }

        return ParsedKey(
            normalizedKey = normalized,
            type = keyType,
            data4 = data4,
            durationDays = durationDays
        )
    }

    /**
     * Verifica criptograficamente o `licenseToken` (`{payloadB64Url}.{sigB64Url}`) emitido pelo
     * Cloudflare Worker com assinatura ECDSA P-256 (`SHA256withECDSA`).
     */
    fun verifyOnlineToken(token: String?, expectedEmail: String? = null): VerifiedOnlineToken? {
        if (token.isNullOrBlank()) return null
        val pubKey = resolvedPublicKey ?: return null
        val dotIdx = token.indexOf('.')
        if (dotIdx <= 0 || dotIdx >= token.length - 1 || token.indexOf('.', dotIdx + 1) != -1) {
            return null
        }

        val payloadB64 = token.substring(0, dotIdx)
        val sigB64 = token.substring(dotIdx + 1)
        val rawSig64 = runCatching { Base64.getUrlDecoder().decode(sigB64) }.getOrNull() ?: return null
        if (!verifyEcdsaP1363(pubKey, payloadB64.toByteArray(Charsets.UTF_8), rawSig64)) {
            return null
        }

        val payloadJson = runCatching {
            String(Base64.getUrlDecoder().decode(payloadB64), Charsets.UTF_8)
        }.getOrNull() ?: return null

        return parseVerifiedPayloadJson(payloadJson, expectedEmail)
    }

    private fun parseVerifiedPayloadJson(jsonStr: String, expectedEmail: String?): VerifiedOnlineToken? {
        val paymentId = extractJsonString(jsonStr, "paymentId") ?: return null
        val email = extractJsonString(jsonStr, "email")?.trim()?.lowercase(Locale.US) ?: return null
        val planId = extractJsonString(jsonStr, "planId") ?: return null
        val activatedAt = extractJsonLong(jsonStr, "activatedAt") ?: return null
        val expiresAtRaw = extractJsonLong(jsonStr, "expiresAt")
        val expiresAt = expiresAtRaw?.takeIf { it > 0L }

        if (!expectedEmail.isNullOrBlank() && !email.equals(expectedEmail.trim(), ignoreCase = true)) {
            return null
        }

        val now = timeProvider.currentTimeMillis()
        if (expiresAt != null && expiresAt <= now) {
            return null
        }

        return VerifiedOnlineToken(
            paymentId = paymentId,
            email = email,
            planId = planId,
            activatedAtMs = activatedAt,
            expiresAtMs = expiresAt
        )
    }

    private fun extractJsonString(json: String, field: String): String? {
        val regex = Regex("\"${Regex.escape(field)}\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"")
        return regex.find(json)?.groupValues?.getOrNull(1)?.replace("\\\"", "\"")?.replace("\\\\", "\\")
    }

    private fun extractJsonLong(json: String, field: String): Long? {
        val regex = Regex("\"${Regex.escape(field)}\"\\s*:\\s*(-?\\d+)")
        return regex.find(json)?.groupValues?.getOrNull(1)?.toLongOrNull()
    }

    fun hasExistingVault(): Boolean = storage.readSnapshot() != null

    fun getLicenseStatus(): LicenseStatus {
        val nowWall = timeProvider.currentTimeMillis()
        val nowElapsed = timeProvider.elapsedRealtimeMillis()

        if (!storage.isSealValid()) {
            val existingHashes = storage.readSnapshot()?.usedKeyHashes ?: emptySet()
            storage.writeSnapshot(
                VaultSnapshot(
                    trialStartedAtMs = nowWall - BillingConfig.TRIAL_DURATION_MS - DAY_MS,
                    lastSeenWallMs = nowWall,
                    lastSeenElapsedMs = nowElapsed,
                    activeKey = null,
                    activatedAtMs = null,
                    expiresAtMs = nowWall - 1L,
                    usedKeyHashes = existingHashes
                )
            )
            return LicenseStatus(
                tier = LicenseTier.FREE,
                hasProAccess = false,
                isMasterAccess = false,
                daysRemaining = 0,
                hoursRemaining = 0,
                remainingMillis = 0L,
                isClockTampered = false,
                isVaultTampered = true,
                expiresAtMs = null,
                activeKeyMasked = null,
                activationTypeLabel = "Tessera Free (Verificação necessária)"
            )
        }

        val current = storage.readSnapshot()
        val snapshot = if (current == null) {
            VaultSnapshot(
                trialStartedAtMs = nowWall,
                lastSeenWallMs = nowWall,
                lastSeenElapsedMs = nowElapsed,
                activeKey = null,
                activatedAtMs = null,
                expiresAtMs = null,
                usedKeyHashes = emptySet()
            ).also { storage.writeSnapshot(it) }
        } else {
            val highWaterWall = maxOf(current.lastSeenWallMs, nowWall)
            val updated = current.copy(
                lastSeenWallMs = highWaterWall,
                lastSeenElapsedMs = maxOf(current.lastSeenElapsedMs, nowElapsed)
            )
            if (updated != current) {
                storage.writeSnapshot(updated)
            }
            current
        }

        val clockTampered = nowWall < (snapshot.lastSeenWallMs - CLOCK_ROLLBACK_TOLERANCE_MS) ||
            nowWall < (snapshot.trialStartedAtMs - CLOCK_ROLLBACK_TOLERANCE_MS)

        val activeParsed = snapshot.activeKey?.let { parseAndVerifyKey(it) }
        if (activeParsed != null) {
            return when (activeParsed.type) {
                LicenseKeyType.MSTR -> LicenseStatus(
                    tier = LicenseTier.MASTER,
                    hasProAccess = true,
                    isMasterAccess = true,
                    daysRemaining = Int.MAX_VALUE,
                    hoursRemaining = Int.MAX_VALUE,
                    remainingMillis = Long.MAX_VALUE,
                    isClockTampered = false,
                    isVaultTampered = false,
                    expiresAtMs = null,
                    activeKeyMasked = maskKey(activeParsed.normalizedKey),
                    activationTypeLabel = "Master Desenvolvedor"
                )
                LicenseKeyType.LIFE -> LicenseStatus(
                    tier = LicenseTier.PRO_LIFETIME,
                    hasProAccess = true,
                    isMasterAccess = false,
                    daysRemaining = Int.MAX_VALUE,
                    hoursRemaining = Int.MAX_VALUE,
                    remainingMillis = Long.MAX_VALUE,
                    isClockTampered = false,
                    isVaultTampered = false,
                    expiresAtMs = null,
                    activeKeyMasked = maskKey(activeParsed.normalizedKey),
                    activationTypeLabel = "Tessera Pro Vitalício"
                )
                LicenseKeyType.GIFT, LicenseKeyType.MENS, LicenseKeyType.SEMS, LicenseKeyType.ANUL -> {
                    val tier = when (activeParsed.type) {
                        LicenseKeyType.GIFT -> LicenseTier.PRO_GIFT
                        LicenseKeyType.MENS -> LicenseTier.PRO_MONTHLY
                        LicenseKeyType.SEMS -> LicenseTier.PRO_SEMESTRAL
                        LicenseKeyType.ANUL -> LicenseTier.PRO_ANNUAL
                        else -> LicenseTier.PRO_GIFT
                    }
                    val expiry = snapshot.expiresAtMs
                        ?: ((snapshot.activatedAtMs ?: nowWall) + (activeParsed.durationDays ?: 7) * DAY_MS)
                    val remaining = if (clockTampered) 0L else (expiry - nowWall).coerceAtLeast(0L)
                    if (!clockTampered && remaining > 0L) {
                        val days = (remaining / DAY_MS).toInt()
                        val hours = ((remaining % DAY_MS) / HOUR_MS).toInt()
                        val label = if (activeParsed.type == LicenseKeyType.GIFT) {
                            "Cortesia (${activeParsed.durationDays} dias)"
                        } else {
                            activeParsed.type.displayLabel
                        }
                        LicenseStatus(
                            tier = tier,
                            hasProAccess = true,
                            isMasterAccess = false,
                            daysRemaining = days,
                            hoursRemaining = hours,
                            remainingMillis = remaining,
                            isClockTampered = false,
                            isVaultTampered = false,
                            expiresAtMs = expiry,
                            activeKeyMasked = maskKey(activeParsed.normalizedKey),
                            activationTypeLabel = label
                        )
                    } else {
                        LicenseStatus(
                            tier = LicenseTier.FREE,
                            hasProAccess = false,
                            isMasterAccess = false,
                            daysRemaining = 0,
                            hoursRemaining = 0,
                            remainingMillis = 0L,
                            isClockTampered = clockTampered,
                            isVaultTampered = false,
                            expiresAtMs = expiry,
                            activeKeyMasked = maskKey(activeParsed.normalizedKey),
                            activationTypeLabel = if (clockTampered) "Relógio adulterado" else "Tessera Free"
                        )
                    }
                }
            }
        }

        // Sem chave ativa: avalia Trial automático de 3 dias (72h)
        val trialEnd = snapshot.trialStartedAtMs + BillingConfig.TRIAL_DURATION_MS
        val trialRemaining = if (clockTampered) 0L else (trialEnd - nowWall).coerceAtLeast(0L)
        return if (!clockTampered && trialRemaining > 0L) {
            val days = (trialRemaining / DAY_MS).toInt()
            val hours = ((trialRemaining % DAY_MS) / HOUR_MS).toInt()
            LicenseStatus(
                tier = LicenseTier.TRIAL,
                hasProAccess = true,
                isMasterAccess = false,
                daysRemaining = days,
                hoursRemaining = hours,
                remainingMillis = trialRemaining,
                isClockTampered = false,
                isVaultTampered = false,
                expiresAtMs = trialEnd,
                activeKeyMasked = null,
                activationTypeLabel = "Trial Pro (3 dias)"
            )
        } else {
            LicenseStatus(
                tier = LicenseTier.FREE,
                hasProAccess = false,
                isMasterAccess = false,
                daysRemaining = 0,
                hoursRemaining = 0,
                remainingMillis = 0L,
                isClockTampered = clockTampered,
                isVaultTampered = false,
                expiresAtMs = trialEnd,
                activeKeyMasked = null,
                activationTypeLabel = if (clockTampered) "Relógio adulterado" else "Tessera Free"
            )
        }
    }

    fun activateKey(rawKey: String): LicenseActivationResult {
        val parsed = parseAndVerifyKey(rawKey)
            ?: return LicenseActivationResult.InvalidKey(
                "Código inválido ou assinatura digital ECDSA não reconhecida."
            )

        val nowWall = timeProvider.currentTimeMillis()
        val nowElapsed = timeProvider.elapsedRealtimeMillis()

        val sealValid = storage.isSealValid()
        val current = if (sealValid) storage.readSnapshot() else null
        val keyHash = sha256Hex(parsed.normalizedKey)

        val existingHashes = current?.usedKeyHashes ?: emptySet()
        val isLifetimeOrMaster = parsed.type == LicenseKeyType.LIFE || parsed.type == LicenseKeyType.MSTR
        val isSameStillActiveKey = current?.activeKey == parsed.normalizedKey &&
            (current.expiresAtMs == null || nowWall < current.expiresAtMs)

        if (!isLifetimeOrMaster && existingHashes.contains(keyHash) && !isSameStillActiveKey) {
            return LicenseActivationResult.ExpiredKey(
                "Este código temporário já foi utilizado ou expirou neste dispositivo."
            )
        }

        if (isSameStillActiveKey && current != null) {
            val status = getLicenseStatus()
            return LicenseActivationResult.Success(
                status = status,
                message = "${status.activationTypeLabel} já está ativo."
            )
        }

        val durationDays = parsed.durationDays
        val newExpiresAt = if (durationDays != null) {
            nowWall + (durationDays * DAY_MS)
        } else {
            null
        }

        val updatedHashes = if (isLifetimeOrMaster) existingHashes else (existingHashes + keyHash)
        val baseTrialStart = current?.trialStartedAtMs ?: nowWall

        storage.writeSnapshot(
            VaultSnapshot(
                trialStartedAtMs = baseTrialStart,
                lastSeenWallMs = nowWall,
                lastSeenElapsedMs = nowElapsed,
                activeKey = parsed.normalizedKey,
                activatedAtMs = nowWall,
                expiresAtMs = newExpiresAt,
                usedKeyHashes = updatedHashes
            )
        )

        val newStatus = getLicenseStatus()
        val successMsg = when (parsed.type) {
            LicenseKeyType.MSTR -> "Licença Master ativada! Recursos avançados desbloqueados."
            LicenseKeyType.LIFE -> "Tessera Pro Vitalício ativado com sucesso!"
            LicenseKeyType.GIFT -> "Cortesia de ${parsed.durationDays} dias ativada!"
            else -> "${parsed.type.displayLabel} ativado com sucesso!"
        }
        return LicenseActivationResult.Success(status = newStatus, message = successMsg)
    }
}
