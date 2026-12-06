package com.tessera.launcher

import com.tessera.launcher.data.helper.ScreenTimeCalculator
import com.tessera.launcher.data.helper.UsageEventRecord
import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenTimeCalculatorTest {

    private val ownPkg = "com.tessera.launcher"
    private val dayStart = 1_000_000L

    @Test
    fun multiActivityTransition_keepsSessionAliveUntilAllActivitiesPause() {
        val events = sequenceOf(
            UsageEventRecord("com.whatsapp", "MainActivity", 1, dayStart + 10_000L),
            UsageEventRecord("com.whatsapp", "ChatActivity", 1, dayStart + 15_000L),
            UsageEventRecord("com.whatsapp", "MainActivity", 2, dayStart + 15_100L),
            UsageEventRecord("com.whatsapp", "ChatActivity", 2, dayStart + 130_000L)
        )

        val result = ScreenTimeCalculator.calculate(
            events = events,
            dayStartMillis = dayStart,
            endTimeMillis = dayStart + 200_000L,
            ownPackage = ownPkg
        )

        assertEquals(120_000L, result.totalTimeMillis)
        assertEquals(120_000L, result.perPackageMillis["com.whatsapp"])
    }

    @Test
    fun shortSessionsUnder15Seconds_areIncludedInTotal() {
        val events = sequenceOf(
            UsageEventRecord("com.itau", "Home", 1, dayStart + 1_000L),
            UsageEventRecord("com.itau", "Home", 2, dayStart + 9_000L),
            UsageEventRecord("com.android.vending", "AssetBrowser", 1, dayStart + 20_000L),
            UsageEventRecord("com.android.vending", "AssetBrowser", 2, dayStart + 32_000L)
        )

        val result = ScreenTimeCalculator.calculate(
            events = events,
            dayStartMillis = dayStart,
            endTimeMillis = dayStart + 60_000L,
            ownPackage = ownPkg
        )

        assertEquals(20_000L, result.totalTimeMillis)
        assertEquals(8_000L, result.perPackageMillis["com.itau"])
        assertEquals(12_000L, result.perPackageMillis["com.android.vending"])
    }

    @Test
    fun midnightCrossingSession_clipsToTodayStart() {
        val events = sequenceOf(
            UsageEventRecord("com.muse.app", "Reader", 1, dayStart - 300_000L),
            UsageEventRecord("com.muse.app", "Reader", 2, dayStart + 600_000L)
        )

        val result = ScreenTimeCalculator.calculate(
            events = events,
            dayStartMillis = dayStart,
            endTimeMillis = dayStart + 900_000L,
            ownPackage = ownPkg
        )

        assertEquals(600_000L, result.totalTimeMillis)
        assertEquals(600_000L, result.perPackageMillis["com.muse.app"])
    }

    @Test
    fun screenNonInteractive_closesOpenSessionBeforeMidnightAndPreventsOvercount() {
        val events = sequenceOf(
            UsageEventRecord("com.muse.app", "Reader", 1, dayStart - 500_000L),
            UsageEventRecord("android", null, 16, dayStart - 400_000L),
            UsageEventRecord("com.antigravity.app", "Main", 1, dayStart + 100_000L),
            UsageEventRecord("com.antigravity.app", "Main", 2, dayStart + 400_000L)
        )

        val result = ScreenTimeCalculator.calculate(
            events = events,
            dayStartMillis = dayStart,
            endTimeMillis = dayStart + 500_000L,
            ownPackage = ownPkg
        )

        assertEquals(300_000L, result.totalTimeMillis)
        assertEquals(null, result.perPackageMillis["com.muse.app"])
        assertEquals(300_000L, result.perPackageMillis["com.antigravity.app"])
    }

    @Test
    fun overlappingSplitScreenIntervals_doNotDoubleCountTotalScreenTime() {
        val events = sequenceOf(
            UsageEventRecord("com.app.one", "A", 1, dayStart + 10_000L),
            UsageEventRecord("com.app.two", "B", 1, dayStart + 30_000L),
            UsageEventRecord("com.app.one", "A", 2, dayStart + 70_000L),
            UsageEventRecord("com.app.two", "B", 2, dayStart + 90_000L)
        )

        val result = ScreenTimeCalculator.calculate(
            events = events,
            dayStartMillis = dayStart,
            endTimeMillis = dayStart + 100_000L,
            ownPackage = ownPkg
        )

        assertEquals(80_000L, result.totalTimeMillis)
        assertEquals(60_000L, result.perPackageMillis["com.app.one"])
        assertEquals(60_000L, result.perPackageMillis["com.app.two"])
    }
}
