package com.tessera.launcher

import com.tessera.launcher.data.helper.AppUpdateInfo
import com.tessera.launcher.data.helper.TesseraUpdateManager
import com.tessera.launcher.data.helper.runSuspendCatching
import com.tessera.launcher.ui.state.AppUpdateProgressState
import com.tessera.launcher.ui.state.AppUpdateStage
import com.tessera.launcher.ui.viewmodel.delegates.SafeModeCoordinator
import com.tessera.launcher.ui.viewmodel.delegates.SafeModeStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoroutineCancellationSafetyTest {

    @Test
    fun `runSuspendCatching converts standard exceptions to Failure and propagates CancellationException`() = runTest {
        val ok = runSuspendCatching { 42 }
        assertTrue(ok.isSuccess)
        assertEquals(42, ok.getOrNull())

        val recoverable = runSuspendCatching { throw IllegalStateException("network timeout") }
        assertTrue(recoverable.isFailure)

        var cancellationRethrown = false
        try {
            runSuspendCatching { throw CancellationException("scope cancelled") }
        } catch (_: CancellationException) {
            cancellationRethrown = true
        }
        assertTrue(cancellationRethrown)
    }

    @Test
    fun `update manager enforces github https allowlist and prerelease semver ordering`() {
        assertTrue(
            TesseraUpdateManager.isAllowedDownloadUrl(
                "https://github.com/beyonder96/tessera-launcher/releases/download/v4.2.0/tessera-launcher-release.apk"
            )
        )
        assertTrue(
            TesseraUpdateManager.isAllowedDownloadUrl(
                "https://objects.githubusercontent.com/github-production-release-asset/12345"
            )
        )
        assertTrue(
            TesseraUpdateManager.isAllowedDownloadUrl(
                "https://release-assets.githubusercontent.com/github-production-release-asset/12345"
            )
        )
        assertFalse(TesseraUpdateManager.isAllowedDownloadUrl("http://github.com/beyonder96/tessera-launcher/releases"))
        assertFalse(TesseraUpdateManager.isAllowedDownloadUrl("https://evil.example.com/tessera.apk"))

        assertTrue(TesseraUpdateManager.isNewerVersion("4.2.0", "4.1.5"))
        assertTrue(TesseraUpdateManager.isNewerVersion("v4.2.0", "4.2.0-beta.1"))
        assertFalse(TesseraUpdateManager.isNewerVersion("4.2.0-rc.1", "4.2.0"))
        assertFalse(TesseraUpdateManager.isNewerVersion("4.2.0", "4.2.0"))

        val sampleSha = "a1b2c3d4e5f60718293a4b5c6d7e8f90123456789abcdef0123456789abcdef0"
        assertEquals(sampleSha, TesseraUpdateManager.parseSha256Hex("$sampleSha  tessera-launcher-release.apk\n"))
        assertNull(TesseraUpdateManager.parseSha256Hex("not-a-valid-sha"))

        val directApkInfo = AppUpdateInfo(
            hasUpdate = true,
            remoteVersion = "4.3.2",
            releaseNotes = "Notes",
            downloadUrl = "https://github.com/beyonder96/tessera-launcher/releases/download/v4.3.2/tessera-launcher-release.apk",
            releaseUrl = "https://github.com/beyonder96/tessera-launcher/releases/tag/v4.3.2"
        )
        assertTrue(directApkInfo.hasDirectApk)

        val fallbackPageInfo = directApkInfo.copy(
            downloadUrl = "https://github.com/beyonder96/tessera-launcher/releases/tag/v4.3.2"
        )
        assertFalse(fallbackPageInfo.hasDirectApk)

        val progress = AppUpdateProgressState(
            stage = AppUpdateStage.DOWNLOADING,
            bytesDownloaded = 500L,
            totalBytes = 1000L
        )
        assertEquals(0.5f, progress.progressFraction ?: 0f, 0.0001f)
        assertNull(progress.copy(totalBytes = -1L).progressFraction)
    }

    @Test
    fun `safeModeCoordinator blocks external assets on crash boot and supports dismiss or reset`() {
        val fakeStorage = object : SafeModeStorage {
            var pending = true
            var crash = "NullPointerException: RemoteViews inflation failed"
            var resetCalled = false
            override fun isSafeModePending(): Boolean = pending
            override fun getLastCrashSummary(): String? = crash
            override fun resetAppearanceAndWidgets() {
                resetCalled = true
            }
            override fun clearSafeModePending() {
                pending = false
            }
        }

        val coordinator = SafeModeCoordinator(fakeStorage)
        val startup = coordinator.inspectStartup()
        assertTrue(startup.isSafeModeActive)
        assertTrue(startup.blockCustomAssetsAndWidgets)
        assertTrue(startup.lastCrashSummary?.contains("RemoteViews") == true)

        coordinator.applySafeReset()
        assertTrue(fakeStorage.resetCalled)
        assertFalse(fakeStorage.pending)
    }
}
