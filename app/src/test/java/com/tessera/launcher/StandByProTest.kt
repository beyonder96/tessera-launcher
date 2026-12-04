package com.tessera.launcher

import android.app.NotificationManager
import android.os.Build
import androidx.compose.ui.graphics.Color
import com.tessera.launcher.data.service.computeStandByQuietPolicyValues
import com.tessera.launcher.ui.components.DashboardCardKind
import com.tessera.launcher.ui.components.StandByClockStyle
import com.tessera.launcher.ui.components.StandByColorPreset
import com.tessera.launcher.ui.components.StandByViewMode
import com.tessera.launcher.ui.components.dashboardCardPortraitHeightDp
import com.tessera.launcher.ui.components.dashboardCardWeight
import com.tessera.launcher.ui.components.nextDashboardCardIndex
import com.tessera.launcher.ui.components.rotateDashboardCardsForward
import com.tessera.launcher.ui.components.rotatedDashboardCards
import com.tessera.launcher.ui.components.swapDashboardCardWithTop
import com.tessera.launcher.ui.state.LauncherUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StandByProTest {

    @Test
    fun testStandByViewModeResolutionAndOrder() {
        assertEquals(5, StandByViewMode.entries.size)
        assertEquals(StandByViewMode.CLOCK_TALL, StandByViewMode.entries[0])
        assertEquals(StandByViewMode.DASHBOARD, StandByViewMode.entries[1])
        assertEquals(StandByViewMode.FULL_MUSIC, StandByViewMode.entries[2])
        assertEquals(StandByViewMode.AGENDA, StandByViewMode.entries[3])
        assertEquals(StandByViewMode.PHOTO, StandByViewMode.entries[4])

        assertEquals(StandByViewMode.CLOCK_TALL, StandByViewMode.fromKey("CLOCK_TALL"))
        assertEquals(StandByViewMode.DASHBOARD, StandByViewMode.fromKey("dashboard"))
        assertEquals(StandByViewMode.FULL_MUSIC, StandByViewMode.fromKey("full_music"))
        assertEquals(StandByViewMode.AGENDA, StandByViewMode.fromKey("AGENDA"))
        assertEquals(StandByViewMode.PHOTO, StandByViewMode.fromKey("photo"))

        // Retrocompatibilidade com chaves de versões anteriores
        assertEquals(StandByViewMode.DASHBOARD, StandByViewMode.fromKey("DUAL"))
        assertEquals(StandByViewMode.FULL_MUSIC, StandByViewMode.fromKey("music"))
        assertEquals(StandByViewMode.AGENDA, StandByViewMode.fromKey("EVENTS"))
        assertEquals(StandByViewMode.CLOCK_TALL, StandByViewMode.fromKey("PASTEL_MUSIC"))
        assertEquals(StandByViewMode.CLOCK_TALL, StandByViewMode.fromKey("pomodoro"))
        assertEquals(StandByViewMode.CLOCK_TALL, StandByViewMode.fromKey("UNKNOWN"))
    }

    @Test
    fun testStandByClockStyleCycle() {
        assertEquals(StandByClockStyle.EDITORIAL, StandByClockStyle.FLIP.next())
        assertEquals(StandByClockStyle.MINIMAL, StandByClockStyle.EDITORIAL.next())
        assertEquals(StandByClockStyle.FLIP, StandByClockStyle.MINIMAL.next())
        assertEquals(StandByClockStyle.MINIMAL, StandByClockStyle.fromKey("minimal"))
        assertEquals(StandByClockStyle.FLIP, StandByClockStyle.fromKey("invalid"))
    }

    @Test
    fun testStandByColorPresetResolutionAndCycle() {
        val accent = Color(0xFFFF5500)
        assertEquals(Color.White, StandByColorPreset.WHITE.resolveColor(accent))
        assertEquals(accent, StandByColorPreset.ACCENT.resolveColor(accent))
        assertEquals(Color(0xFFFFB040), StandByColorPreset.AMBER.resolveColor(accent))
        assertEquals(Color(0xFF34D399), StandByColorPreset.EMERALD.resolveColor(accent))
        assertEquals(Color(0xFF38BDF8), StandByColorPreset.CYAN.resolveColor(accent))

        assertEquals(StandByColorPreset.ACCENT, StandByColorPreset.WHITE.next())
        assertEquals(StandByColorPreset.WHITE, StandByColorPreset.CYAN.next())
        assertEquals(StandByColorPreset.CYAN, StandByColorPreset.WHITE.previous())
        assertEquals(StandByColorPreset.EMERALD, StandByColorPreset.CYAN.previous())
    }

    @Test
    fun testDashboardCardsRotationOrder() {
        assertEquals(
            listOf(DashboardCardKind.WEATHER, DashboardCardKind.EVENT, DashboardCardKind.MEDIA, DashboardCardKind.BATTERY),
            rotatedDashboardCards(0)
        )
        assertEquals(
            listOf(DashboardCardKind.EVENT, DashboardCardKind.MEDIA, DashboardCardKind.BATTERY, DashboardCardKind.WEATHER),
            rotatedDashboardCards(1)
        )
        assertEquals(
            listOf(DashboardCardKind.MEDIA, DashboardCardKind.BATTERY, DashboardCardKind.WEATHER, DashboardCardKind.EVENT),
            rotatedDashboardCards(2)
        )
        assertEquals(
            listOf(DashboardCardKind.BATTERY, DashboardCardKind.WEATHER, DashboardCardKind.EVENT, DashboardCardKind.MEDIA),
            rotatedDashboardCards(3)
        )
        assertEquals(rotatedDashboardCards(0), rotatedDashboardCards(4))
    }

    @Test
    fun testDashboardCardSwapWithTopAndForwardRotation() {
        val initial = DashboardCardKind.entries.toList()

        // Tapping the bottom card (BATTERY) swaps it directly with the top card (WEATHER)
        val swappedWithBattery = swapDashboardCardWithTop(initial, DashboardCardKind.BATTERY)
        assertEquals(
            listOf(DashboardCardKind.BATTERY, DashboardCardKind.EVENT, DashboardCardKind.MEDIA, DashboardCardKind.WEATHER),
            swappedWithBattery
        )

        // Tapping the current top card is a no-op
        assertEquals(swappedWithBattery, swapDashboardCardWithTop(swappedWithBattery, DashboardCardKind.BATTERY))

        // Forward rotation moves the next card (EVENT) to top and old top (BATTERY) to bottom
        val rotated = rotateDashboardCardsForward(swappedWithBattery)
        assertEquals(
            listOf(DashboardCardKind.EVENT, DashboardCardKind.MEDIA, DashboardCardKind.WEATHER, DashboardCardKind.BATTERY),
            rotated
        )
    }

    @Test
    fun testDashboardCardExpansionAlternationAndSmoothWeightConservation() {
        assertEquals(1, nextDashboardCardIndex(0))
        assertEquals(2, nextDashboardCardIndex(1))
        assertEquals(3, nextDashboardCardIndex(2))
        assertEquals(0, nextDashboardCardIndex(3))

        // Endpoints
        assertEquals(0.64f, dashboardCardWeight(0f), 0.0001f)
        assertEquals(2.08f, dashboardCardWeight(1f), 0.0001f)
        assertEquals(60f, dashboardCardPortraitHeightDp(0f), 0.0001f)
        assertEquals(174f, dashboardCardPortraitHeightDp(1f), 0.0001f)

        // During smooth transition from one card to another (t + (1 - t) = 1),
        // total weight across all 4 cards remains constant at 4.00f
        listOf(0f, 0.15f, 0.35f, 0.5f, 0.78f, 1f).forEach { t ->
            val totalWeight = dashboardCardWeight(t) +
                dashboardCardWeight(1f - t) +
                dashboardCardWeight(0f) +
                dashboardCardWeight(0f)
            assertEquals(4.0f, totalWeight, 0.0001f)
        }
    }

    @Test
    fun testStandByQuietPeekPolicyCalculation() {
        val existingCats = NotificationManager.Policy.PRIORITY_CATEGORY_MESSAGES or
            NotificationManager.Policy.PRIORITY_CATEGORY_CONVERSATIONS or
            NotificationManager.Policy.PRIORITY_CATEGORY_EVENTS or
            NotificationManager.Policy.PRIORITY_CATEGORY_REMINDERS or
            NotificationManager.Policy.PRIORITY_CATEGORY_MEDIA

        val result = computeStandByQuietPolicyValues(
            existingPriorityCategories = existingCats,
            existingCallSenders = NotificationManager.Policy.PRIORITY_SENDERS_CONTACTS,
            existingSuppressedVisualEffects = 0,
            sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        )

        // Messages, conversations, events, and reminders must be intercepted so system peek is suppressed
        assertEquals(0, result.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_MESSAGES)
        assertEquals(0, result.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_CONVERSATIONS)
        assertEquals(0, result.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_EVENTS)
        assertEquals(0, result.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_REMINDERS)

        // Alarms, calls, and existing media stay allowed
        assertTrue((result.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS) != 0)
        assertTrue((result.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_CALLS) != 0)
        assertTrue((result.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_MEDIA) != 0)

        // Heads-up peek must be suppressed, while notification list remains intact
        assertTrue((result.suppressedVisualEffects and NotificationManager.Policy.SUPPRESSED_EFFECT_PEEK) != 0)
        assertEquals(0, result.suppressedVisualEffects and NotificationManager.Policy.SUPPRESSED_EFFECT_NOTIFICATION_LIST)
        assertEquals(NotificationManager.Policy.CONVERSATION_SENDERS_NONE, result.priorityConversationSenders)
        assertEquals(NotificationManager.Policy.PRIORITY_SENDERS_CONTACTS, result.priorityCallSenders)
    }

    @Test
    fun testLauncherUiStateStandByDefaults() {
        val state = LauncherUiState()
        assertEquals("CLOCK_TALL", state.standByViewMode)
        assertEquals("FLIP", state.standByClockStyle)
        assertEquals("WHITE", state.standByColorPreset)
        assertFalse(state.isStandByNotificationPrivacyEnabled)
        assertFalse(state.isPhotoStandByOpen)
    }
}
