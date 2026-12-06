package com.elegance.music.data.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadProgressAndSanitizerTest {

    @Test
    fun downloadProgress_defaultIsIdle() {
        val progress = DownloadProgress()
        assertEquals(DownloadStatus.IDLE, progress.status)
        assertEquals(0f, progress.progress, 0.0001f)
        assertNull(progress.error)
        assertFalse(progress.isDownloading)
        assertFalse(progress.isDownloaded)
        assertFalse(progress.isFailed)
    }

    @Test
    fun downloadProgress_stateTransitionsCoverAllStatuses() {
        val queued = DownloadProgress.downloading(0f)
        assertEquals(DownloadStatus.DOWNLOADING, queued.status)
        assertEquals(0f, queued.progress, 0.0001f)
        assertTrue(queued.isDownloading)
        assertNull(queued.error)

        val mid = DownloadProgress.downloading(0.42f)
        assertEquals(0.42f, mid.progress, 0.0001f)

        val clampedHigh = DownloadProgress.downloading(1.8f)
        assertEquals(1.0f, clampedHigh.progress, 0.0001f)

        val indeterminate = DownloadProgress.downloading(-1f)
        assertEquals(DownloadStatus.DOWNLOADING, indeterminate.status)
        assertEquals(-1f, indeterminate.progress, 0.0001f)

        val nanProgress = DownloadProgress.downloading(Float.NaN)
        assertEquals(-1f, nanProgress.progress, 0.0001f)

        val done = DownloadProgress.downloaded()
        assertEquals(DownloadStatus.DOWNLOADED, done.status)
        assertEquals(1f, done.progress, 0.0001f)
        assertTrue(done.isDownloaded)
        assertNull(done.error)

        val failedWithMsg = DownloadProgress.failed("HTTP 403")
        assertEquals(DownloadStatus.FAILED, failedWithMsg.status)
        assertEquals(0f, failedWithMsg.progress, 0.0001f)
        assertTrue(failedWithMsg.isFailed)
        assertEquals("HTTP 403", failedWithMsg.error)

        val failedBlank = DownloadProgress.failed("   ")
        assertEquals("Download failed", failedBlank.error)

        val reset = DownloadProgress.idle()
        assertEquals(DownloadStatus.IDLE, reset.status)
        assertEquals(0f, reset.progress, 0.0001f)
        assertNull(reset.error)
    }

    @Test
    fun sanitizeFileName_preservesStandardYoutubeIds() {
        assertEquals("dQw4w9WgXcQ", DownloadRepository.sanitizeFileName("dQw4w9WgXcQ"))
        assertEquals("-_aB123_xyZ", DownloadRepository.sanitizeFileName("-_aB123_xyZ"))
    }

    @Test
    fun sanitizeFileName_neutralizesPathTraversalAndUnsafeCharacters() {
        val traversal = DownloadRepository.sanitizeFileName("../../etc/passwd")
        assertFalse(traversal.contains("/"))
        assertFalse(traversal.contains(".."))
        assertTrue(traversal.isNotBlank())

        val backslashTraversal = DownloadRepository.sanitizeFileName("..\\..\\windows\\system32")
        assertFalse(backslashTraversal.contains("\\"))
        assertFalse(backslashTraversal.contains(".."))
        assertTrue(backslashTraversal.isNotBlank())

        val specialChars = DownloadRepository.sanitizeFileName("song:id?foo=bar&x=1")
        assertEquals("song_id_foo_bar_x_1", specialChars)

        assertEquals("track", DownloadRepository.sanitizeFileName(""))
        assertEquals("track", DownloadRepository.sanitizeFileName("   "))
        assertEquals("track", DownloadRepository.sanitizeFileName("."))
        assertFalse(DownloadRepository.sanitizeFileName("..").contains(".."))
    }

    @Test
    fun targetAndTempFileNames_produceExpectedExtensions() {
        assertEquals("abc_def.audio", DownloadRepository.targetFileName("abc/def"))
        assertEquals("abc_def.audio.tmp", DownloadRepository.tempFileName("abc/def"))
        assertEquals("track.audio", DownloadRepository.targetFileName("   "))
    }
}
