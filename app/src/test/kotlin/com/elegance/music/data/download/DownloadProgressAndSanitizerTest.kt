package com.elegance.music.data.download

import java.io.IOException
import java.net.SocketTimeoutException
import kotlinx.coroutines.CancellationException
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
    fun targetTempAndPartFileNames_produceExpectedExtensions() {
        assertEquals("abc_def.audio", DownloadRepository.targetFileName("abc/def"))
        assertEquals("abc_def.audio.tmp", DownloadRepository.tempFileName("abc/def"))
        assertEquals("abc_def.audio.part", DownloadRepository.partFileName("abc/def"))
        assertEquals("track.audio", DownloadRepository.targetFileName("   "))
    }

    @Test
    fun computeChunkSize_scalesAcrossTrackSizes() {
        assertEquals(DownloadRepository.MIN_CHUNK_SIZE_BYTES, DownloadRepository.computeChunkSize(2L * 1024L * 1024L))
        assertEquals(DownloadRepository.MEDIUM_CHUNK_SIZE_BYTES, DownloadRepository.computeChunkSize(8L * 1024L * 1024L))
        assertEquals(DownloadRepository.LARGE_CHUNK_SIZE_BYTES, DownloadRepository.computeChunkSize(32L * 1024L * 1024L))
    }

    @Test
    fun computeRemainingRanges_coversExactContiguousNonOverlappingBytes() {
        val total = 3_145_728L + 123L // 3 MB + 123 bytes
        val start = DownloadRepository.FIRST_CHUNK_BYTES // 512 KB
        val ranges = DownloadRepository.computeRemainingRanges(total, start, chunkSize = 512L * 1024L)

        assertEquals(6, ranges.size)
        assertEquals(start, ranges.first().start)
        assertEquals(total - 1L, ranges.last().endInclusive)

        for (i in 0 until ranges.lastIndex) {
            assertEquals(ranges[i].endInclusive + 1L, ranges[i + 1].start)
        }
        assertEquals(total - start, ranges.sumOf { it.length })

        assertTrue(DownloadRepository.computeRemainingRanges(total, total).isEmpty())
        assertTrue(DownloadRepository.computeRemainingRanges(0L, 0L).isEmpty())
        assertTrue(DownloadRepository.computeRemainingRanges(1_000L, -1L).isEmpty())
    }

    @Test
    fun parseContentRangeTotal_parsesValidAndRejectsInvalidHeaders() {
        assertEquals(3_842_910L, DownloadRepository.parseContentRangeTotal("bytes 0-524287/3842910"))
        assertEquals(500L, DownloadRepository.parseContentRangeTotal("bytes 100-499/500"))
        assertNull(DownloadRepository.parseContentRangeTotal("bytes 0-524287/*"))
        assertNull(DownloadRepository.parseContentRangeTotal("bytes 0-10/0"))
        assertNull(DownloadRepository.parseContentRangeTotal(null))
        assertNull(DownloadRepository.parseContentRangeTotal("invalid"))
    }

    @Test
    fun retryAndClientExclusionClassification_handlesHttpAndTransientErrors() {
        val forbidden = HttpDownloadException(403, "Forbidden")
        val tooMany = HttpDownloadException(429, "Rate limited")
        val serverErr = HttpDownloadException(503, "Unavailable")
        val notFound = HttpDownloadException(404, "Not found")
        val socketTimeout = SocketTimeoutException("timeout")
        val nonAudio = IOException("Refusing non-audio stream (video/mp4)")
        val cancelled = CancellationException("cancelled")

        assertTrue(DownloadRepository.isRetryableError(forbidden))
        assertTrue(DownloadRepository.isRetryableError(tooMany))
        assertTrue(DownloadRepository.isRetryableError(serverErr))
        assertTrue(DownloadRepository.isRetryableError(socketTimeout))
        assertFalse(DownloadRepository.isRetryableError(notFound))
        assertFalse(DownloadRepository.isRetryableError(nonAudio))
        assertFalse(DownloadRepository.isRetryableError(cancelled))

        assertTrue(DownloadRepository.shouldExcludeClient(forbidden))
        assertTrue(DownloadRepository.shouldExcludeClient(tooMany))
        assertFalse(DownloadRepository.shouldExcludeClient(serverErr))
        assertFalse(DownloadRepository.shouldExcludeClient(socketTimeout))

        assertTrue(DownloadRepository.shouldReResolveStream(forbidden))
        assertTrue(DownloadRepository.shouldReResolveStream(socketTimeout))
        assertFalse(DownloadRepository.shouldReResolveStream(notFound))

        assertTrue(DownloadRepository.computeRetryDelayMs(1, 429) > DownloadRepository.computeRetryDelayMs(1, 403))
        assertTrue(DownloadRepository.computeRetryDelayMs(2, 503) > DownloadRepository.computeRetryDelayMs(1, 503))
    }
}
