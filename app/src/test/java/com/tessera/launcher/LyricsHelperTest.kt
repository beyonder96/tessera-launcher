package com.tessera.launcher

import com.tessera.launcher.data.helper.LyricsHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsHelperTest {

    @Test
    fun parseLrc_parsesTimestampsAndSortsLines() {
        val raw = """
            [00:10.50]Segunda linha
            [00:02.00]Primeira linha
            [01:05.250]Terceira linha
        """.trimIndent()

        val lines = LyricsHelper.parseLrc(raw)
        assertEquals(3, lines.size)
        assertEquals(2_000L, lines[0].timestampMs)
        assertEquals("Primeira linha", lines[0].text)
        assertEquals(10_500L, lines[1].timestampMs)
        assertEquals("Segunda linha", lines[1].text)
        assertEquals(65_250L, lines[2].timestampMs)
        assertEquals("Terceira linha", lines[2].text)
    }

    @Test
    fun parseLrc_expandsMultipleTimestampsAndStripsEnhancedWordTags() {
        val raw = "[00:12.00][00:48.00]<00:12.10>Olá <00:12.40>mundo"
        val lines = LyricsHelper.parseLrc(raw)
        assertEquals(2, lines.size)
        assertEquals(12_000L, lines[0].timestampMs)
        assertEquals("Olá mundo", lines[0].text)
        assertEquals(48_000L, lines[1].timestampMs)
        assertEquals("Olá mundo", lines[1].text)
    }

    @Test
    fun parseLrc_keepsOnlyLongInstrumentalGaps() {
        val raw = """
            [00:01.00]Linha A
            [00:04.00]
            [00:12.00]Linha B
            [00:14.00]
            [00:16.00]Linha C
        """.trimIndent()

        val lines = LyricsHelper.parseLrc(raw)
        assertEquals(4, lines.size)
        assertTrue(lines[1].isInstrumental)
        assertEquals("•••", lines[1].text)
        assertEquals("Linha B", lines[2].text)
        assertEquals("Linha C", lines[3].text)
    }

    @Test
    fun findActiveLyricIndex_returnsExpectedLine() {
        val lines = LyricsHelper.parseLrc(
            """
            [00:05.00]Verso 1
            [00:10.00]Verso 2
            [00:20.00]Verso 3
            """.trimIndent()
        )
        assertEquals(-1, LyricsHelper.findActiveLyricIndex(lines, 1_500L))
        assertEquals(0, LyricsHelper.findActiveLyricIndex(lines, 5_000L))
        assertEquals(0, LyricsHelper.findActiveLyricIndex(lines, 9_999L))
        assertEquals(1, LyricsHelper.findActiveLyricIndex(lines, 10_000L))
        assertEquals(2, LyricsHelper.findActiveLyricIndex(lines, 25_000L))
    }

    @Test
    fun cleanTrackTitle_andArtist_stripNoisySuffixes() {
        assertEquals("Tempo Perdido", LyricsHelper.cleanTrackTitle("Tempo Perdido (Remastered 2020)"))
        assertEquals("Tempo Perdido", LyricsHelper.cleanTrackTitle("Tempo Perdido - Live"))
        assertEquals("Legião Urbana", LyricsHelper.cleanArtistName("Legião Urbana, Dado Villa-Lobos"))
    }
}
