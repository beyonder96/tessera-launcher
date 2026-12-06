package com.tessera.launcher

import com.tessera.launcher.ui.components.search.SearchBarStyleCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchBarStyleCatalogTest {

    @Test
    fun `free styles match existing six and pro styles add five new models`() {
        val freeKeys = SearchBarStyleCatalog.freeOptions.map { it.key }.toSet()
        val proKeys = SearchBarStyleCatalog.proOptions.map { it.key }.toSet()

        assertEquals(
            setOf(
                SearchBarStyleCatalog.SPLIT_PILL,
                SearchBarStyleCatalog.PILL,
                SearchBarStyleCatalog.SPLIT_ROUNDED,
                SearchBarStyleCatalog.ROUNDED,
                SearchBarStyleCatalog.SPLIT_SQUARE,
                SearchBarStyleCatalog.SQUARE
            ),
            freeKeys
        )
        assertEquals(
            setOf(
                SearchBarStyleCatalog.MINIMAL_LINE,
                SearchBarStyleCatalog.FLOATING_GLASS,
                SearchBarStyleCatalog.NOTHING_DOT,
                SearchBarStyleCatalog.EDITORIAL_MONO,
                SearchBarStyleCatalog.ACCENT_GLOW
            ),
            proKeys
        )
        assertFalse(SearchBarStyleCatalog.isPro(SearchBarStyleCatalog.SPLIT_PILL))
        assertTrue(SearchBarStyleCatalog.isPro(SearchBarStyleCatalog.ACCENT_GLOW))
    }

    @Test
    fun `normalize handles case and unknown styles gracefully`() {
        assertEquals(SearchBarStyleCatalog.ROUNDED, SearchBarStyleCatalog.normalize("ROUNDED"))
        assertEquals(SearchBarStyleCatalog.MINIMAL_LINE, SearchBarStyleCatalog.normalize(" minimal_line "))
        assertEquals(SearchBarStyleCatalog.DEFAULT, SearchBarStyleCatalog.normalize("non_existent"))
        assertEquals(SearchBarStyleCatalog.DEFAULT, SearchBarStyleCatalog.normalize(null))
    }

    @Test
    fun `expired pro subscription falls back to split_pill while keeping free styles intact`() {
        assertEquals(
            SearchBarStyleCatalog.DEFAULT,
            SearchBarStyleCatalog.effective(SearchBarStyleCatalog.ACCENT_GLOW, hasProAccess = false)
        )
        assertEquals(
            SearchBarStyleCatalog.ACCENT_GLOW,
            SearchBarStyleCatalog.effective(SearchBarStyleCatalog.ACCENT_GLOW, hasProAccess = true)
        )
        assertEquals(
            SearchBarStyleCatalog.SQUARE,
            SearchBarStyleCatalog.effective(SearchBarStyleCatalog.SQUARE, hasProAccess = false)
        )
    }
}
