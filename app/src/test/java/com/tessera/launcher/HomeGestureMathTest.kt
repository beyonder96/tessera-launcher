package com.tessera.launcher

import com.tessera.launcher.ui.state.LauncherUiState
import com.tessera.launcher.ui.viewmodel.delegates.HomeGestureMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeGestureMathTest {

    @Test
    fun `resting home state allows starting gestures cleanly`() {
        val state = LauncherUiState(isOnboardingCompleted = true)
        assertTrue(
            HomeGestureMath.canStartHomeGesture(
                state = state,
                hasFolderOpen = false,
                hasAppMenuOpen = false,
                hasPopUpWidgetOpen = false
            )
        )
    }

    @Test
    fun `gesture start is blocked only when drawer search settings feed onboarding or dialogs are open`() {
        val base = LauncherUiState(isOnboardingCompleted = true)

        assertFalse(HomeGestureMath.canStartHomeGesture(base.copy(isDrawerOpen = true), false, false, false))
        assertFalse(HomeGestureMath.canStartHomeGesture(base.copy(isSearchExpanded = true), false, false, false))
        assertFalse(HomeGestureMath.canStartHomeGesture(base.copy(isSettingsOpen = true), false, false, false))
        assertFalse(HomeGestureMath.canStartHomeGesture(base.copy(isFeedOpen = true), false, false, false))
        assertFalse(HomeGestureMath.canStartHomeGesture(base.copy(searchQuery = "zap"), false, false, false))
        assertFalse(HomeGestureMath.canStartHomeGesture(base.copy(isOnboardingCompleted = false), false, false, false))
        assertFalse(HomeGestureMath.canStartHomeGesture(base.copy(isLockGestureSetupDialogOpen = true), false, false, false))
        assertFalse(HomeGestureMath.canStartHomeGesture(base, hasFolderOpen = true, false, false))
        assertFalse(HomeGestureMath.canStartHomeGesture(base, false, hasAppMenuOpen = true, false))
        assertFalse(HomeGestureMath.canStartHomeGesture(base, false, false, hasPopUpWidgetOpen = true))
    }

    @Test
    fun `drawer progress and clock fade behave monotonically without freezing at partial drag`() {
        assertEquals(0f, HomeGestureMath.computeDrawerProgress(0f, 300f), 0.001f)
        assertEquals(0.5f, HomeGestureMath.computeDrawerProgress(-150f, 300f), 0.001f)
        assertEquals(1f, HomeGestureMath.computeDrawerProgress(-500f, 300f), 0.001f)

        assertEquals(1f, HomeGestureMath.computeClockFadeAlpha(0f), 0.001f)
        assertTrue(HomeGestureMath.computeClockFadeAlpha(0.10f) > 0.7f)
        assertEquals(0f, HomeGestureMath.computeClockFadeAlpha(0.45f), 0.001f)
    }

    @Test
    fun `empty search alone dims lightly instead of turning screen pitch black`() {
        assertEquals(0f, HomeGestureMath.computeBackdropBaseAlpha(isDrawerActive = false, isSearchExpanded = false, drawerProgress = 0f), 0.001f)
        assertEquals(0.38f, HomeGestureMath.computeBackdropBaseAlpha(isDrawerActive = false, isSearchExpanded = true, drawerProgress = 0f), 0.001f)
        assertEquals(0.65f, HomeGestureMath.computeBackdropBaseAlpha(isDrawerActive = true, isSearchExpanded = true, drawerProgress = 0.65f), 0.001f)
    }

    @Test
    fun `drawer opens on modest drag distance or upward fling`() {
        assertTrue(HomeGestureMath.shouldOpenDrawerOnRelease(0.20f, 0f))
        assertTrue(HomeGestureMath.shouldOpenDrawerOnRelease(0.05f, -500f))
        assertFalse(HomeGestureMath.shouldOpenDrawerOnRelease(0.10f, -100f))
    }
}
