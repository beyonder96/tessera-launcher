package com.tessera.launcher

import com.tessera.launcher.ui.components.clock.HomeClockCatalog
import com.tessera.launcher.ui.components.clock.WordClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeClockCatalogTest {

    @Test
    fun `free styles include existing catalog and pro styles include nothing dot plus six new models`() {
        val freeKeys = HomeClockCatalog.freeOptions.map { it.key }.toSet()
        val proKeys = HomeClockCatalog.proOptions.map { it.key }.toSet()

        assertEquals(
            setOf(
                HomeClockCatalog.NONE,
                HomeClockCatalog.CUPERTINO_MINIMAL,
                HomeClockCatalog.EDITORIAL_ELEGANCE,
                HomeClockCatalog.INLINE_GLANCE
            ),
            freeKeys
        )
        assertEquals(
            setOf(
                HomeClockCatalog.NOTHING_DOT,
                HomeClockCatalog.ANALOG_HALO,
                HomeClockCatalog.WORD_CLOCK,
                HomeClockCatalog.MONOLITH,
                HomeClockCatalog.DAY_ARC,
                HomeClockCatalog.FLIP,
                HomeClockCatalog.OUTLINE_GIANT
            ),
            proKeys
        )
        assertTrue(HomeClockCatalog.isPro(HomeClockCatalog.NOTHING_DOT))
        assertFalse(HomeClockCatalog.isPro(HomeClockCatalog.CUPERTINO_MINIMAL))
    }

    @Test
    fun `legacy aliases normalize to canonical keys`() {
        assertEquals(HomeClockCatalog.CUPERTINO_MINIMAL, HomeClockCatalog.normalize("MINIMAL"))
        assertEquals(HomeClockCatalog.CUPERTINO_MINIMAL, HomeClockCatalog.normalize("clean_minimal"))
        assertEquals(HomeClockCatalog.EDITORIAL_ELEGANCE, HomeClockCatalog.normalize("STACKED_BOLD"))
        assertEquals(HomeClockCatalog.INLINE_GLANCE, HomeClockCatalog.normalize("OVERSIZED_THIN"))
        assertEquals(HomeClockCatalog.CUPERTINO_MINIMAL, HomeClockCatalog.normalize("UNKNOWN_XYZ"))
    }

    @Test
    fun `expired pro subscription falls back to default while keeping free styles intact`() {
        assertEquals(
            HomeClockCatalog.DEFAULT,
            HomeClockCatalog.effective(HomeClockCatalog.MONOLITH, hasProAccess = false)
        )
        assertEquals(
            HomeClockCatalog.MONOLITH,
            HomeClockCatalog.effective(HomeClockCatalog.MONOLITH, hasProAccess = true)
        )
        assertEquals(
            HomeClockCatalog.EDITORIAL_ELEGANCE,
            HomeClockCatalog.effective(HomeClockCatalog.EDITORIAL_ELEGANCE, hasProAccess = false)
        )
        assertEquals(
            HomeClockCatalog.NONE,
            HomeClockCatalog.effective(HomeClockCatalog.NONE, hasProAccess = false)
        )
    }

    @Test
    fun `word clock renders natural portuguese times and 5-minute rounding`() {
        assertEquals(listOf("meia-noite"), WordClock.toWords(0, 0).lines)
        assertEquals(listOf("meio-dia", "e meia"), WordClock.toWords(12, 30).lines)
        assertEquals(listOf("quinze para", "as três"), WordClock.toWords(14, 45).lines)
        assertEquals(listOf("cinco para", "a meia-noite"), WordClock.toWords(23, 55).lines)
        assertEquals(listOf("nove", "e cinco"), WordClock.toWords(9, 7).lines)
        assertEquals(listOf("dez", "em ponto"), WordClock.toWords(9, 58).lines)
    }
}
