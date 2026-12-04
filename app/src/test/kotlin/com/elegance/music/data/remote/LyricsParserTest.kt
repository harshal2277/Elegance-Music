package com.elegance.music.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsParserTest {
    private val repo = LyricsRepository()

    @Test
    fun parseDocument_parsesSyncedLrcLines() {
        val raw =
            """
            [00:12.34]First line
            [01:05.500]Second line
            """.trimIndent()
        val doc = repo.parseDocument(raw, source = "LRCLIB")
        assertTrue(doc.isSynced)
        assertEquals(2, doc.lines.size)
        assertEquals(12_340L, doc.lines[0].timeMs)
        assertEquals("First line", doc.lines[0].text)
        assertEquals(65_500L, doc.lines[1].timeMs)
    }

    @Test
    fun parseDocument_fallsBackToPlainLyrics() {
        val doc = repo.parseDocument("Line one\nLine two", source = "YouTube Music")
        assertFalse(doc.isSynced)
        assertEquals(2, doc.lines.size)
    }
}
