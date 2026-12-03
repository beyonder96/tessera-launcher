package com.tessera.launcher

import com.tessera.launcher.data.license.BillingConfig
import com.tessera.launcher.data.license.LicenseActivationResult
import com.tessera.launcher.data.license.LicenseKeyType
import com.tessera.launcher.data.license.LicenseManager
import com.tessera.launcher.data.license.LicenseStorage
import com.tessera.launcher.data.license.LicenseTier
import com.tessera.launcher.data.license.TimeProvider
import com.tessera.launcher.data.license.VaultSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64

class LicenseManagerTest {

    private class FakeTimeProvider(var nowMs: Long, var elapsedMs: Long = 10_000L) : TimeProvider {
        override fun currentTimeMillis(): Long = nowMs
        override fun elapsedRealtimeMillis(): Long = elapsedMs
    }

    private class FakeLicenseStorage : LicenseStorage {
        var snapshot: VaultSnapshot? = null
        var sealValid: Boolean = true
        override fun readSnapshot(): VaultSnapshot? = snapshot
        override fun writeSnapshot(snapshot: VaultSnapshot) {
            this.snapshot = snapshot
            this.sealValid = true
        }
        override fun isSealValid(): Boolean = sealValid
    }

    companion object {
        private val testKeyPair: KeyPair by lazy {
            KeyPairGenerator.getInstance("EC").apply {
                initialize(ECGenParameterSpec("secp256r1"), SecureRandom())
            }.generateKeyPair()
        }

        private val testPublicKeyB64: String by lazy {
            Base64.getEncoder().encodeToString(testKeyPair.public.encoded)
        }

        private val random = SecureRandom()

        private fun derToIeeeP1363(der: ByteArray): ByteArray {
            var idx = if ((der[1].toInt() and 0x80) == 0) 2 else 2 + (der[1].toInt() and 0x7F)
            check(der[idx] == 0x02.toByte())
            val rLen = der[idx + 1].toInt() and 0xFF
            val rRaw = der.copyOfRange(idx + 2, idx + 2 + rLen)
            idx += 2 + rLen
            check(der[idx] == 0x02.toByte())
            val sLen = der[idx + 1].toInt() and 0xFF
            val sRaw = der.copyOfRange(idx + 2, idx + 2 + sLen)

            fun toFixed32(src: ByteArray): ByteArray {
                val out = ByteArray(32)
                var start = 0
                while (start < src.size - 1 && src[start] == 0.toByte()) start++
                val clean = src.copyOfRange(start, src.size)
                System.arraycopy(clean, 0, out, 32 - clean.size, clean.size)
                return out
            }

            return toFixed32(rRaw) + toFixed32(sRaw)
        }

        private fun signTestOfflineKey(
            type: LicenseKeyType,
            customData4: String? = null,
            giftDays: Int = BillingConfig.GIFT_MAX_DAYS,
            keyPair: KeyPair = testKeyPair
        ): String {
            val alphabet = LicenseManager.BASE32_ALPHABET
            val data4 = customData4 ?: buildString(4) {
                if (type == LicenseKeyType.GIFT) {
                    require(giftDays in BillingConfig.GIFT_MIN_DAYS..BillingConfig.GIFT_MAX_DAYS)
                    append(('0'.code + giftDays).toChar())
                } else {
                    append(alphabet[random.nextInt(alphabet.length)])
                }
                while (length < 4) {
                    append(alphabet[random.nextInt(alphabet.length)])
                }
            }
            val msg = "TESS-${type.code}-$data4".toByteArray(Charsets.UTF_8)
            val signer = Signature.getInstance("SHA256withECDSA").apply {
                initSign(keyPair.private)
                update(msg)
            }
            val raw64 = derToIeeeP1363(signer.sign())
            val sigB32 = LicenseManager.encodeBase32Sig64(raw64)
            return "TESS-${type.code}-$data4-$sigB32"
        }

        private fun signTestOnlineToken(
            payloadJson: String,
            keyPair: KeyPair = testKeyPair
        ): String {
            val payloadB64 = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payloadJson.toByteArray(Charsets.UTF_8))
            val signer = Signature.getInstance("SHA256withECDSA").apply {
                initSign(keyPair.private)
                update(payloadB64.toByteArray(Charsets.UTF_8))
            }
            val raw64 = derToIeeeP1363(signer.sign())
            val sigB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(raw64)
            return "$payloadB64.$sigB64"
        }
    }

    private fun newManager(
        storage: LicenseStorage = FakeLicenseStorage(),
        time: TimeProvider = FakeTimeProvider(1_700_000_000_000L)
    ) = LicenseManager(storage, time, publicKeySpkiBase64 = testPublicKeyB64)

    private val dayMs = 24L * 60L * 60L * 1000L

    @Test
    fun `fresh install initializes 3 day trial with pro access and without master AI`() {
        val time = FakeTimeProvider(nowMs = 1_700_000_000_000L)
        val manager = newManager(FakeLicenseStorage(), time)

        val status = manager.getLicenseStatus()
        assertEquals(LicenseTier.TRIAL, status.tier)
        assertTrue(status.hasProAccess)
        assertFalse(status.isMasterAccess)
        assertEquals(3, status.daysRemaining)
        assertTrue(status.isTrialActive)
        assertFalse(status.isTrialExpired)
    }

    @Test
    fun `trial transitions to free soft lock after 72 hours`() {
        val time = FakeTimeProvider(nowMs = 1_700_000_000_000L)
        val manager = newManager(FakeLicenseStorage(), time)

        manager.getLicenseStatus()
        time.nowMs += BillingConfig.TRIAL_DURATION_MS + 1_000L
        time.elapsedMs += BillingConfig.TRIAL_DURATION_MS + 1_000L

        val expired = manager.getLicenseStatus()
        assertEquals(LicenseTier.FREE, expired.tier)
        assertFalse(expired.hasProAccess)
        assertFalse(expired.isMasterAccess)
        assertTrue(expired.isTrialExpired)
    }

    @Test
    fun `ecdsa gift keys strictly accept 3 to 7 days and reject out of bounds`() {
        val time = FakeTimeProvider(nowMs = 1_700_000_000_000L)
        val manager = newManager(FakeLicenseStorage(), time)

        for (days in 3..7) {
            val key = signTestOfflineKey(LicenseKeyType.GIFT, giftDays = days)
            val result = manager.activateKey(key)
            assertTrue("Expected Success for $days days", result is LicenseActivationResult.Success)
            val status = manager.getLicenseStatus()
            assertEquals(LicenseTier.PRO_GIFT, status.tier)
            assertTrue(status.hasProAccess)
            assertFalse(status.isMasterAccess)
        }

        // Mesmo assinando com a chave privada ECDSA real, durações fora de 3..7 dias são rejeitadas
        val outLow = signTestOfflineKey(LicenseKeyType.GIFT, customData4 = "2ABC")
        assertTrue(manager.activateKey(outLow) is LicenseActivationResult.InvalidKey)

        val outHigh = signTestOfflineKey(LicenseKeyType.GIFT, customData4 = "8ABC")
        assertTrue(manager.activateKey(outHigh) is LicenseActivationResult.InvalidKey)
    }

    @Test
    fun `all paid ecdsa tiers unlock pro without master and master unlocks AI`() {
        val time = FakeTimeProvider(nowMs = 1_700_000_000_000L)
        val manager = newManager(FakeLicenseStorage(), time)

        val cases = listOf(
            Triple(LicenseKeyType.MENS, LicenseTier.PRO_MONTHLY, false),
            Triple(LicenseKeyType.SEMS, LicenseTier.PRO_SEMESTRAL, false),
            Triple(LicenseKeyType.ANUL, LicenseTier.PRO_ANNUAL, false),
            Triple(LicenseKeyType.LIFE, LicenseTier.PRO_LIFETIME, false),
            Triple(LicenseKeyType.MSTR, LicenseTier.MASTER, true)
        )

        for ((keyType, expectedTier, expectedMaster) in cases) {
            val key = signTestOfflineKey(keyType)
            val normalizedNoDashes = key.replace("-", "").lowercase()
            val result = manager.activateKey(normalizedNoDashes)
            assertTrue("Expected Success for $keyType", result is LicenseActivationResult.Success)
            val status = manager.getLicenseStatus()
            assertEquals(expectedTier, status.tier)
            assertTrue(status.hasProAccess)
            assertEquals(expectedMaster, status.isMasterAccess)
        }
    }

    @Test
    fun `tampered ecdsa signature or foreign private key is strictly rejected`() {
        val manager = newManager()
        val validKey = signTestOfflineKey(LicenseKeyType.LIFE)
        val lastChar = validKey.last()
        val altChar = if (lastChar == 'A') 'B' else 'A'
        val badKey = validKey.dropLast(1) + altChar
        assertTrue(manager.activateKey(badKey) is LicenseActivationResult.InvalidKey)

        val attackerKeyPair = KeyPairGenerator.getInstance("EC").apply {
            initialize(ECGenParameterSpec("secp256r1"), SecureRandom())
        }.generateKeyPair()
        val attackerKey = signTestOfflineKey(LicenseKeyType.MSTR, keyPair = attackerKeyPair)
        assertTrue(manager.activateKey(attackerKey) is LicenseActivationResult.InvalidKey)
    }

    @Test
    fun `online licenseToken ecdsa verification accepts valid token and rejects forged or expired tokens`() {
        val time = FakeTimeProvider(nowMs = 1_700_000_000_000L)
        val manager = newManager(FakeLicenseStorage(), time)

        val validJson = """{"paymentId":"99123","email":"cliente@tessera.app","planId":"pro_lifetime","activatedAt":1700000000000,"expiresAt":null}"""
        val validToken = signTestOnlineToken(validJson)

        val verified = manager.verifyOnlineToken(validToken, expectedEmail = "cliente@tessera.app")
        assertNotNull(verified)
        assertEquals("pro_lifetime", verified?.planId)
        assertNull(verified?.expiresAtMs)

        // Mismatch de e-mail
        assertNull(manager.verifyOnlineToken(validToken, expectedEmail = "outro@tessera.app"))

        // Adulteração do payload sem a chave privada
        val forgedPayloadB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(
            """{"paymentId":"99123","email":"hacker@tessera.app","planId":"pro_lifetime","activatedAt":1700000000000,"expiresAt":null}""".toByteArray()
        )
        val forgedToken = "$forgedPayloadB64.${validToken.substringAfter('.')}"
        assertNull(manager.verifyOnlineToken(forgedToken))

        // Token expirado
        val expiredJson = """{"paymentId":"99124","email":"cliente@tessera.app","planId":"pro_monthly","activatedAt":1690000000000,"expiresAt":1695000000000}"""
        val expiredToken = signTestOnlineToken(expiredJson)
        assertNull(manager.verifyOnlineToken(expiredToken))
    }

    @Test
    fun `reusing expired temporary key returns ExpiredKey`() {
        val time = FakeTimeProvider(nowMs = 1_700_000_000_000L)
        val manager = newManager(FakeLicenseStorage(), time)

        val giftKey = signTestOfflineKey(LicenseKeyType.GIFT, giftDays = 3)
        assertTrue(manager.activateKey(giftKey) is LicenseActivationResult.Success)

        time.nowMs += 4L * dayMs
        time.elapsedMs += 4L * dayMs
        assertFalse(manager.getLicenseStatus().hasProAccess)

        assertTrue(manager.activateKey(giftKey) is LicenseActivationResult.ExpiredKey)
    }

    @Test
    fun `clock rollback revokes timed access and vault tamper resets to free`() {
        val time = FakeTimeProvider(nowMs = 1_700_000_000_000L)
        val storage = FakeLicenseStorage()
        val manager = newManager(storage, time)

        manager.getLicenseStatus()
        time.nowMs += 2L * dayMs
        time.elapsedMs += 2L * dayMs
        assertTrue(manager.getLicenseStatus().hasProAccess)

        time.nowMs -= 4L * dayMs
        val rolledBack = manager.getLicenseStatus()
        assertFalse(rolledBack.hasProAccess)
        assertTrue(rolledBack.isClockTampered)
        assertEquals(LicenseTier.FREE, rolledBack.tier)

        time.nowMs += 4L * dayMs
        storage.sealValid = false
        val tampered = manager.getLicenseStatus()
        assertFalse(tampered.hasProAccess)
        assertTrue(tampered.isVaultTampered)
        assertEquals(LicenseTier.FREE, tampered.tier)
    }

    @Test
    fun `extractCleanFirstName and resolveAppleProVisuals format greeting and plan details properly`() {
        assertEquals("Lucas", com.tessera.launcher.ui.components.extractCleanFirstName("  Lucas   Mendes "))
        assertEquals(null, com.tessera.launcher.ui.components.extractCleanFirstName("   "))

        val lifetimeStatus = com.tessera.launcher.data.license.LicenseStatus(
            tier = LicenseTier.PRO_LIFETIME,
            hasProAccess = true,
            isMasterAccess = false,
            activationTypeLabel = "Tessera Pro Vitalício"
        )
        val lifetimeVisuals = com.tessera.launcher.ui.components.resolveAppleProVisuals(
            status = lifetimeStatus,
            licenseInfo = com.tessera.launcher.data.model.LicenseInfo()
        )
        assertEquals(BillingConfig.LIFETIME_BADGE, lifetimeVisuals.tierBadge)
        assertEquals("Tessera Pro.", lifetimeVisuals.heroAccentWord)
        assertEquals("Acesso permanente • Sem expiração", lifetimeVisuals.validitySummary)
        assertEquals(null, lifetimeVisuals.progressFraction)
        assertFalse(lifetimeVisuals.isMaster)
    }
}
