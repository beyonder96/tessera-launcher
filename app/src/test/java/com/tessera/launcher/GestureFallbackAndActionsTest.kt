package com.tessera.launcher

import com.tessera.launcher.ui.state.LauncherUiState
import com.tessera.launcher.ui.viewmodel.delegates.GestureFallbackResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GestureFallbackAndActionsTest {

    @Test
    fun `default Home state enables clean clock, disables photo widget, and uses zero-permission gestures`() {
        val state = LauncherUiState()
        assertEquals("CUPERTINO_MINIMAL", state.homeClockStyle)
        assertFalse(state.isPhotoWidgetEnabled)
        assertEquals("open_keyboard", state.swipeDownAction)
        assertEquals("standby_mode", state.swipeDownTwoFingersAction)
        assertEquals("toggle_torch", state.swipeUpTwoFingersAction)
        assertTrue(GestureFallbackResolver.isZeroPermissionAction(state.swipeDownAction))
        assertTrue(GestureFallbackResolver.isZeroPermissionAction(state.swipeDownTwoFingersAction))
        assertTrue(GestureFallbackResolver.isZeroPermissionAction(state.swipeUpTwoFingersAction))
        assertTrue(GestureFallbackResolver.isZeroPermissionAction("open_notifications_hub"))
    }

    @Test
    fun `lock_screen resolves Device Admin or needs setup`() {
        assertEquals(
            GestureFallbackResolver.LockResolution.LOCKED_BY_DEVICE_ADMIN,
            GestureFallbackResolver.resolveLockScreen(
                tryDeviceAdminLock = { true }
            )
        )
        assertEquals(
            GestureFallbackResolver.LockResolution.NEEDS_SETUP,
            GestureFallbackResolver.resolveLockScreen(
                tryDeviceAdminLock = { false }
            )
        )
    }

    @Test
    fun `system shade gestures avoid silent failure when legacy reflection does not work`() {
        assertEquals(
            GestureFallbackResolver.SystemShadeResolution.OPENED_BY_LEGACY_REFLECTION,
            GestureFallbackResolver.resolveSystemShade(
                tryLegacyStatusBarReflection = { true }
            )
        )
        assertEquals(
            GestureFallbackResolver.SystemShadeResolution.NEEDS_SETUP,
            GestureFallbackResolver.resolveSystemShade(
                tryLegacyStatusBarReflection = { false }
            )
        )
    }
}
