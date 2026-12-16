package com.elegance.music.data.download

import android.content.Context
import com.elegance.innertube.models.SongItem
import com.elegance.music.data.db.MusicDao
import com.elegance.music.data.db.SongEntity
import com.elegance.music.data.preferences.UserPreferences
import com.elegance.music.data.remote.ResolvedAudioStream
import com.elegance.music.data.remote.StreamResolver
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicLongArray
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import timber.log.Timber

enum class DownloadStatus {
    IDLE,
    DOWNLOADING,
    DOWNLOADED,
    FAILED,
}

data class DownloadProgress(
    val status: DownloadStatus = DownloadStatus.IDLE,
    val progress: Float = 0f,
    val error: String? = null,
) {
    val isDownloaded: Boolean
        get() = status == DownloadStatus.DOWNLOADED

    val isDownloading: Boolean
        get() = status == DownloadStatus.DOWNLOADING

    val isFailed: Boolean
        get() = status == DownloadStatus.FAILED

    companion object {
        fun idle(): DownloadProgress = DownloadProgress(DownloadStatus.IDLE, 0f, null)

        fun downloading(progress: Float): DownloadProgress {
            val normalized = if (progress.isNaN() || progress < 0f) -1f else progress.coerceIn(0f, 1f)
            return DownloadProgress(DownloadStatus.DOWNLOADING, normalized, null)
        }

        fun downloaded(): DownloadProgress = DownloadProgress(DownloadStatus.DOWNLOADED, 1f, null)

        fun failed(error: String?): DownloadProgress =
            DownloadProgress(
                status = DownloadStatus.FAILED,
                progress = 0f,
                error = error?.takeIf { it.isNotBlank() } ?: "Download failed",
            )
    }
}

data class ByteRange(
    val index: Int,
    val start: Long,
    val endInclusive: Long,
) {
    val length: Long
        get() = (endInclusive - start + 1L).coerceAtLeast(0L)
}

internal class HttpDownloadException(
    val statusCode: Int,
    message: String,
) : IOException(message)

@Singleton
class DownloadRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: MusicDao,
    private val streamResolver: StreamResolver,
    private val userPreferences: UserPreferences,
    private val okHttpClient: OkHttpClient,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val downloadSemaphore = Semaphore(permits = MAX_CONCURRENT_DOWNLOADS)
    private val jobsLock = Any()
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val activeRemovals = ConcurrentHashMap<String, Job>()
    private val latestOpId = ConcurrentHashMap<String, Long>()
    private val activePartFiles = ConcurrentHashMap.newKeySet<String>()
    private val opSequence = AtomicLong(0L)

    private val _downloadStates = MutableStateFlow<Map<String, DownloadProgress>>(emptyMap())
    val downloadStates: StateFlow<Map<String, DownloadProgress>> = _downloadStates.asStateFlow()

    init {
        scope.launch {
            cleanupOrphanedTempFiles()
            dao.observeDownloadedSongs().collect { entities ->
                val validIds = mutableSetOf<String>()
                val staleIds = mutableListOf<String>()

                for (entity in entities) {
                    val file = entity.localFilePath?.takeIf { it.isNotBlank() }?.let(::File)
                    if (file != null && file.exists() && file.isFile && file.length() > 0L) {
                        validIds += entity.id
                    } else {
                        staleIds += entity.id
                    }
                }

                staleIds.forEach { staleId ->
                    runCatching { dao.clearDownload(staleId) }
                }

                _downloadStates.update { current ->
                    buildMap {
                        current.forEach { (id, state) ->
                            when (state.status) {
                                DownloadStatus.DOWNLOADING,
                                DownloadStatus.FAILED -> if (id !in validIds) put(id, state)
                                DownloadStatus.DOWNLOADED -> if (id in validIds) put(id, state)
                                DownloadStatus.IDLE -> Unit
                            }
                        }
                        validIds.forEach { id ->
                            put(id, DownloadProgress.downloaded())
                        }
                    }
                }
            }
        }
    }

    fun enqueueDownload(song: SongItem) {
        if (song.id.isBlank()) return
        synchronized(jobsLock) {
            if (_downloadStates.value[song.id]?.status == DownloadStatus.DOWNLOADED) return
            if (activeJobs[song.id]?.isActive == true) return

            val opId = opSequence.incrementAndGet()
            latestOpId[song.id] = opId

            lateinit var job: Job
            job =
                scope.launch(start = CoroutineStart.LAZY) {
                    try {
                        activeRemovals[song.id]?.join()
                        if (latestOpId[song.id] != opId) return@launch

                        if (getPlayableLocalFile(song.id) != null) {
                            updateStateIfCurrent(song.id, opId, DownloadProgress.downloaded())
                            return@launch
                        }

                        downloadSemaphore.withPermit {
                            currentCoroutineContext().ensureActive()
                            if (latestOpId[song.id] != opId) return@withPermit
                            downloadSongWithRetries(song, opId)
                        }
                    } catch (ce: CancellationException) {
                        if (latestOpId[song.id] == opId) {
                            removeState(song.id)
                        }
                        throw ce
                    } catch (t: Throwable) {
                        currentCoroutineContext().ensureActive()
                        Timber.w(t, "Failed to download song ${song.id}")
                        if (latestOpId[song.id] == opId) {
                            updateState(song.id, DownloadProgress.failed(t.message))
                        }
                    } finally {
                        synchronized(jobsLock) {
                            activeJobs.remove(song.id, job)
                        }
                    }
                }
            activeJobs[song.id] = job
            updateState(song.id, DownloadProgress.downloading(-1f))
            job.start()
        }
    }

    fun enqueueDownloads(songs: List<SongItem>) {
        songs
            .asSequence()
            .filter { it.id.isNotBlank() }
            .distinctBy { it.id }
            .forEach { enqueueDownload(it) }
    }

    suspend fun removeDownload(songId: String) {
        if (songId.isBlank()) return
        val removalJob =
            synchronized(jobsLock) {
                val opId = opSequence.incrementAndGet()
                latestOpId[songId] = opId
                val downloadJob = activeJobs.remove(songId)
                val previousRemoval = activeRemovals[songId]

                lateinit var job: Job
                job =
                    scope.launch(start = CoroutineStart.LAZY) {
                        downloadJob?.cancelAndJoin()
                        previousRemoval?.join()
                        val entity = dao.getSong(songId)
                        entity?.localFilePath?.takeIf { it.isNotBlank() }?.let { path ->
                            runCatching { File(path).delete() }
                        }
                        runCatching { targetFileFor(songId).delete() }
                        runCatching { deletePartFilesForSong(songId) }
                        dao.clearDownload(songId)
                        if (latestOpId[songId] == opId) {
                            removeState(songId)
                        }
                    }
                activeRemovals[songId] = job
                job.start()
                job
            }
        removalJob.join()
        synchronized(jobsLock) {
            activeRemovals.remove(songId, removalJob)
        }
    }

    fun toggleDownload(song: SongItem) {
        if (song.id.isBlank()) return
        when (_downloadStates.value[song.id]?.status) {
            DownloadStatus.DOWNLOADED,
            DownloadStatus.DOWNLOADING -> {
                scope.launch { removeDownload(song.id) }
            }
            DownloadStatus.IDLE,
            DownloadStatus.FAILED,
            null -> enqueueDownload(song)
        }
    }

    suspend fun getPlayableLocalFile(songId: String): File? =
        withContext(Dispatchers.IO) {
            if (songId.isBlank()) return@withContext null
            val entity = dao.getSong(songId) ?: return@withContext null
            val path = entity.localFilePath?.takeIf { it.isNotBlank() } ?: return@withContext null
            val file = File(path)
            if (file.exists() && file.isFile && file.canRead() && file.length() > 0L) {
                file
            } else {
                runCatching { dao.clearDownload(songId) }
                null
            }
        }

    private suspend fun downloadSongWithRetries(song: SongItem, opId: Long) {
        var lastError: Throwable? = null
        for (attempt in 1..MAX_DOWNLOAD_ATTEMPTS) {
            currentCoroutineContext().ensureActive()
            if (latestOpId[song.id] != opId) return

            val settings = userPreferences.settingsFlow.first()
            val resolved =
                try {
                    streamResolver.resolve(song.id, settings.audioQuality).getOrThrow()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (err: Throwable) {
                    lastError = err
                    if (attempt >= MAX_DOWNLOAD_ATTEMPTS || !isRetryableError(err)) throw err
                    delay(computeRetryDelayMs(attempt, (err as? HttpDownloadException)?.statusCode))
                    continue
                }

            val resolvedMime = resolved.mimeType.trim().ifBlank { "audio/webm" }
            if (resolvedMime.substringBefore(';').trim().startsWith("video/", ignoreCase = true)) {
                throw IOException("Refusing non-audio stream ($resolvedMime) for ${song.id}")
            }

            val partFile = createUniquePartFile(song.id, attempt)
            activePartFiles += partFile.name
            try {
                executeDownloadAttempt(
                    song = song,
                    opId = opId,
                    resolved = resolved,
                    resolvedMime = resolvedMime,
                    partFile = partFile,
                )
                return
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                currentCoroutineContext().ensureActive()
                lastError = t
                val statusCode = (t as? HttpDownloadException)?.statusCode
                if (shouldExcludeClient(t)) {
                    streamResolver.reportStreamFailure(song.id, resolved.clientName)
                }
                if (attempt >= MAX_DOWNLOAD_ATTEMPTS || !isRetryableError(t)) {
                    throw t
                }
                val backoffMs = computeRetryDelayMs(attempt, statusCode)
                Timber.w(t, "Download attempt $attempt failed for ${song.id} (client=${resolved.clientName}); retrying in ${backoffMs}ms")
                delay(backoffMs)
            } finally {
                activePartFiles -= partFile.name
                runCatching {
                    if (partFile.exists()) partFile.delete()
                }
            }
        }
        throw lastError ?: IOException("Failed to download ${song.id}")
    }

    private suspend fun executeDownloadAttempt(
        song: SongItem,
        opId: Long,
        resolved: ResolvedAudioStream,
        resolvedMime: String,
        partFile: File,
    ) {
        val headers = resolved.headers.ifEmpty { streamResolver.headersFor(resolved.url) }
        val targetFile = targetFileFor(song.id)

        val firstRangeEnd =
            resolved.contentLength
                ?.takeIf { it > 0L }
                ?.let { minOf(FIRST_CHUNK_BYTES - 1L, it - 1L) }
                ?: (FIRST_CHUNK_BYTES - 1L)

        val firstRequest = buildRequest(resolved.url, headers, rangeHeader = "bytes=0-$firstRangeEnd")
        executeCancellableCall(firstRequest) { response ->
            when {
                response.code == 416 -> {
                    response.close()
                    downloadSingleStreamFallback(song, opId, resolved, headers, partFile)
                }
                !response.isSuccessful -> {
                    throw HttpDownloadException(
                        statusCode = response.code,
                        message = "HTTP ${response.code} downloading ${song.id}",
                    )
                }
                else -> {
                    verifyAudioContentType(response, song.id)
                    if (response.code == 206) {
                        val contentRangeHeader = response.header("Content-Range")
                        val totalLength =
                            parseContentRangeTotal(contentRangeHeader)
                                ?: resolved.contentLength?.takeIf { it > 0L }
                        if (totalLength != null && totalLength > 0L) {
                            downloadRangedParallel(
                                song = song,
                                opId = opId,
                                firstResponse = response,
                                totalLength = totalLength,
                                url = resolved.url,
                                headers = headers,
                                partFile = partFile,
                            )
                        } else {
                            // 206 with unknown total length: close and stream full body
                            response.close()
                            downloadSingleStreamFallback(song, opId, resolved, headers, partFile)
                        }
                    } else {
                        // Server ignored Range and returned 200 OK full stream
                        streamFullBody(song, opId, response, partFile)
                    }
                }
            }
        }

        currentCoroutineContext().ensureActive()
        if (latestOpId[song.id] != opId) {
            throw CancellationException("Superseded download operation for ${song.id}")
        }
        if (!partFile.exists() || partFile.length() <= 0L) {
            throw IOException("Downloaded audio file is empty for ${song.id}")
        }

        if (targetFile.exists()) {
            targetFile.delete()
        }
        if (!partFile.renameTo(targetFile)) {
            partFile.copyTo(targetFile, overwrite = true)
            partFile.delete()
        }

        dao.upsertSongMetadata(SongEntity.fromSongItem(song))
        dao.markDownloaded(
            songId = song.id,
            localFilePath = targetFile.absolutePath,
            downloadedAt = System.currentTimeMillis(),
            audioMimeType = resolvedMime,
            fileSizeBytes = targetFile.length(),
        )
        updateStateIfCurrent(song.id, opId, DownloadProgress.downloaded())
    }

    private suspend fun downloadRangedParallel(
        song: SongItem,
        opId: Long,
        firstResponse: Response,
        totalLength: Long,
        url: String,
        headers: Map<String, String>,
        partFile: File,
    ) {
        RandomAccessFile(partFile, "rw").use { raf ->
            raf.setLength(totalLength)
            val channel = raf.channel
            val progressEmitter = ProgressEmitter(song.id, opId, totalLength)

            // Write chunk 0 already opened in firstResponse
            var chunk0Bytes = 0L
            firstResponse.body.byteStream().use { input ->
                val buffer = ByteArray(BUFFER_SIZE_BYTES)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = input.read(buffer)
                    if (read == -1) break
                    writeFullyAt(channel, buffer, read, chunk0Bytes)
                    chunk0Bytes += read
                    progressEmitter.onChunkDelta(0, chunk0Bytes)
                }
            }
            firstResponse.close()

            if (chunk0Bytes <= 0L) {
                throw IOException("Initial range chunk returned 0 bytes for ${song.id}")
            }

            val adaptiveChunkSize =
                if (chunk0Bytes < FIRST_CHUNK_BYTES && chunk0Bytes < totalLength) {
                    chunk0Bytes.coerceAtLeast(64L * 1024L)
                } else {
                    computeChunkSize(totalLength)
                }
            val remainingRanges =
                computeRemainingRanges(
                    totalLength = totalLength,
                    startOffset = chunk0Bytes,
                    chunkSize = adaptiveChunkSize,
                )

            if (remainingRanges.isNotEmpty()) {
                val chunkBytes = AtomicLongArray(remainingRanges.size + 1)
                chunkBytes.set(0, chunk0Bytes)
                progressEmitter.attachArray(chunkBytes)

                val rangeQueue = Channel<ByteRange>(Channel.UNLIMITED)
                for (range in remainingRanges) {
                    rangeQueue.trySend(range)
                }
                rangeQueue.close()

                val workerCount = minOf(RANGE_WORKERS_PER_SONG, remainingRanges.size)
                coroutineScope {
                    repeat(workerCount) {
                        launch {
                            val buffer = ByteArray(BUFFER_SIZE_BYTES)
                            for (range in rangeQueue) {
                                downloadSingleRangeWithRetry(
                                    songId = song.id,
                                    url = url,
                                    headers = headers,
                                    range = range,
                                    channel = channel,
                                    buffer = buffer,
                                    chunkBytes = chunkBytes,
                                    progressEmitter = progressEmitter,
                                )
                            }
                        }
                    }
                }

                val totalWritten = (0 until chunkBytes.length()).sumOf { chunkBytes.get(it) }
                if (totalWritten != totalLength) {
                    throw IOException("Incomplete ranged download ($totalWritten/$totalLength bytes) for ${song.id}")
                }
            } else if (chunk0Bytes != totalLength) {
                throw IOException("Incomplete single-chunk download ($chunk0Bytes/$totalLength bytes) for ${song.id}")
            }

            channel.force(true)
        }
    }

    private suspend fun downloadSingleRangeWithRetry(
        songId: String,
        url: String,
        headers: Map<String, String>,
        range: ByteRange,
        channel: FileChannel,
        buffer: ByteArray,
        chunkBytes: AtomicLongArray,
        progressEmitter: ProgressEmitter,
    ) {
        var lastError: Throwable? = null
        for (chunkAttempt in 1..MAX_CHUNK_RETRIES) {
            currentCoroutineContext().ensureActive()
            val expectedLength = range.length
            var chunkWritten = 0L
            chunkBytes.set(range.index + 1, 0L)
            try {
                val request =
                    buildRequest(
                        url = url,
                        headers = headers,
                        rangeHeader = "bytes=${range.start}-${range.endInclusive}",
                    )
                executeCancellableCall(request) { response ->
                    if (!response.isSuccessful) {
                        throw HttpDownloadException(
                            statusCode = response.code,
                            message = "HTTP ${response.code} fetching chunk ${range.index} for $songId",
                        )
                    }
                    verifyAudioContentType(response, songId)
                    if (response.code != 206) {
                        throw HttpDownloadException(
                            statusCode = response.code,
                            message = "Expected 206 Partial Content for chunk ${range.index}, got ${response.code}",
                        )
                    }
                    response.body.byteStream().use { input ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            val remaining = expectedLength - chunkWritten
                            val toWrite = minOf(read.toLong(), remaining).toInt()
                            if (toWrite > 0) {
                                writeFullyAt(channel, buffer, toWrite, range.start + chunkWritten)
                                chunkWritten += toWrite
                                chunkBytes.set(range.index + 1, chunkWritten)
                                progressEmitter.onArrayUpdated()
                            }
                            if (chunkWritten >= expectedLength) break
                        }
                    }
                }
                if (chunkWritten != expectedLength) {
                    throw IOException("Incomplete chunk ${range.index} ($chunkWritten/$expectedLength bytes)")
                }
                return
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                currentCoroutineContext().ensureActive()
                lastError = t
                val code = (t as? HttpDownloadException)?.statusCode
                if (code != null && code in setOf(403, 410, 416, 429)) {
                    throw t
                }
                if (chunkAttempt >= MAX_CHUNK_RETRIES || !isRetryableError(t)) {
                    throw t
                }
                delay(200L * chunkAttempt)
            }
        }
        throw lastError ?: IOException("Chunk ${range.index} failed for $songId")
    }

    private suspend fun downloadSingleStreamFallback(
        song: SongItem,
        opId: Long,
        resolved: ResolvedAudioStream,
        headers: Map<String, String>,
        partFile: File,
    ) {
        val request = buildRequest(resolved.url, headers, rangeHeader = null)
        executeCancellableCall(request) { response ->
            if (!response.isSuccessful) {
                throw HttpDownloadException(
                    statusCode = response.code,
                    message = "HTTP ${response.code} downloading ${song.id}",
                )
            }
            verifyAudioContentType(response, song.id)
            streamFullBody(song, opId, response, partFile)
        }
    }

    private suspend fun streamFullBody(
        song: SongItem,
        opId: Long,
        response: Response,
        partFile: File,
    ) {
        val body = response.body
        val contentLength = body.contentLength()
        val emitter = ProgressEmitter(song.id, opId, contentLength)
        if (contentLength <= 0L) {
            updateStateIfCurrent(song.id, opId, DownloadProgress.downloading(-1f))
        } else {
            updateStateIfCurrent(song.id, opId, DownloadProgress.downloading(0f))
        }

        var totalBytes = 0L
        body.byteStream().use { input ->
            FileOutputStream(partFile).use { output ->
                val buffer = ByteArray(BUFFER_SIZE_BYTES)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val bytesRead = input.read(buffer)
                    if (bytesRead == -1) break
                    output.write(buffer, 0, bytesRead)
                    totalBytes += bytesRead
                    if (contentLength > 0L) {
                        emitter.onAbsoluteTotal(totalBytes)
                    }
                }
                output.flush()
                runCatching { output.fd.sync() }
            }
        }

        currentCoroutineContext().ensureActive()
        if (totalBytes <= 0L) {
            throw IOException("Downloaded audio file is empty for ${song.id}")
        }
        if (contentLength > 0L && totalBytes < contentLength) {
            throw IOException("Incomplete download ($totalBytes/$contentLength bytes)")
        }
    }

    private fun buildRequest(
        url: String,
        headers: Map<String, String>,
        rangeHeader: String?,
    ): Request {
        val builder = Request.Builder().url(url)
        headers.forEach { (key, value) ->
            builder.header(key, value)
        }
        if (!rangeHeader.isNullOrBlank()) {
            builder.header("Range", rangeHeader)
        }
        return builder.build()
    }

    private suspend fun <T> executeCancellableCall(
        request: Request,
        block: suspend (Response) -> T,
    ): T {
        val call = okHttpClient.newCall(request)
        val completionHandle =
            currentCoroutineContext()[Job]?.invokeOnCompletion { cause ->
                if (cause != null) call.cancel()
            }
        return try {
            call.execute().use { response -> block(response) }
        } finally {
            completionHandle?.dispose()
        }
    }

    private fun verifyAudioContentType(response: Response, songId: String) {
        val responseContentType = response.header("Content-Type")?.substringBefore(';')?.trim()
        if (responseContentType != null && responseContentType.startsWith("video/", ignoreCase = true)) {
            throw IOException("Unexpected video content type ($responseContentType) for $songId")
        }
    }

    private fun writeFullyAt(
        channel: FileChannel,
        buffer: ByteArray,
        length: Int,
        position: Long,
    ) {
        val byteBuffer = ByteBuffer.wrap(buffer, 0, length)
        var offset = position
        while (byteBuffer.hasRemaining()) {
            offset += channel.write(byteBuffer, offset)
        }
    }

    private inner class ProgressEmitter(
        private val songId: String,
        private val opId: Long,
        private val totalLength: Long,
    ) {
        private val lastProgressBits = AtomicInteger((-1f).toRawBits())
        private val lastEmitNs = AtomicLong(0L)
        @Volatile
        private var chunkArray: AtomicLongArray? = null

        fun attachArray(array: AtomicLongArray) {
            chunkArray = array
        }

        fun onChunkDelta(index: Int, absoluteChunk0: Long) {
            if (totalLength <= 0L) return
            if (index == 0) {
                onAbsoluteTotal(absoluteChunk0)
            }
        }

        fun onArrayUpdated() {
            val array = chunkArray ?: return
            val sum = (0 until array.length()).sumOf { array.get(it) }
            onAbsoluteTotal(sum)
        }

        fun onAbsoluteTotal(totalBytes: Long) {
            if (totalLength <= 0L) return
            val progress = (totalBytes.toFloat() / totalLength.toFloat()).coerceIn(0f, 1f)
            val nowNs = System.nanoTime()
            val prevBits = lastProgressBits.get()
            val prevProgress = Float.fromBits(prevBits)
            val prevNs = lastEmitNs.get()
            if (
                progress - prevProgress >= 0.02f ||
                progress >= 1f ||
                nowNs - prevNs >= PROGRESS_EMIT_INTERVAL_NS
            ) {
                if (lastProgressBits.compareAndSet(prevBits, progress.toRawBits())) {
                    lastEmitNs.set(nowNs)
                    updateStateIfCurrent(songId, opId, DownloadProgress.downloading(progress))
                }
            }
        }
    }

    private fun ensureDownloadsDir(): File =
        File(context.filesDir, DOWNLOADS_DIR).apply { mkdirs() }

    private fun targetFileFor(songId: String): File =
        File(ensureDownloadsDir(), targetFileName(songId))

    private fun createUniquePartFile(songId: String, attempt: Int): File =
        File(ensureDownloadsDir(), "${sanitizeFileName(songId)}.a${attempt}_${System.nanoTime()}.part")

    private fun deletePartFilesForSong(songId: String) {
        val safeId = sanitizeFileName(songId)
        val pattern = Regex("^" + Regex.escape(safeId) + "\\.(a\\d+_\\d+\\.part|audio\\.(part|tmp))$")
        ensureDownloadsDir().listFiles()?.forEach { file ->
            if (file.isFile && pattern.matches(file.name)) {
                runCatching { file.delete() }
            }
        }
    }

    private fun cleanupOrphanedTempFiles() {
        ensureDownloadsDir().listFiles()?.forEach { file ->
            if (file.isFile &&
                (file.name.endsWith(".part") || file.name.endsWith(".tmp")) &&
                file.name !in activePartFiles
            ) {
                runCatching { file.delete() }
            }
        }
    }

    private fun updateState(songId: String, progress: DownloadProgress) {
        _downloadStates.update { it + (songId to progress) }
    }

    private fun updateStateIfCurrent(songId: String, opId: Long, progress: DownloadProgress) {
        if (latestOpId[songId] == opId) {
            updateState(songId, progress)
        }
    }

    private fun removeState(songId: String) {
        _downloadStates.update { it - songId }
    }

    companion object {
        private const val DOWNLOADS_DIR = "downloads"
        private const val MAX_CONCURRENT_DOWNLOADS = 3
        private const val RANGE_WORKERS_PER_SONG = 3
        private const val MAX_DOWNLOAD_ATTEMPTS = 3
        private const val MAX_CHUNK_RETRIES = 2
        private const val BUFFER_SIZE_BYTES = 128 * 1024
        private const val PROGRESS_EMIT_INTERVAL_NS = 150_000_000L

        const val FIRST_CHUNK_BYTES = 512L * 1024L
        const val MIN_CHUNK_SIZE_BYTES = 512L * 1024L
        const val MEDIUM_CHUNK_SIZE_BYTES = 1024L * 1024L
        const val LARGE_CHUNK_SIZE_BYTES = 2L * 1024L * 1024L

        fun sanitizeFileName(songId: String): String {
            val trimmed = songId.trim()
            if (trimmed.isEmpty()) return "track"
            val replaced = trimmed.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val collapsedDots = replaced.replace(Regex("\\.{2,}"), "_")
            val stripped = collapsedDots.trim('.')
            return stripped.ifEmpty { "track" }
        }

        fun targetFileName(songId: String): String = "${sanitizeFileName(songId)}.audio"

        fun tempFileName(songId: String): String = "${sanitizeFileName(songId)}.audio.tmp"

        fun partFileName(songId: String): String = "${sanitizeFileName(songId)}.audio.part"

        fun computeChunkSize(totalLength: Long): Long =
            when {
                totalLength <= 4L * 1024L * 1024L -> MIN_CHUNK_SIZE_BYTES
                totalLength <= 16L * 1024L * 1024L -> MEDIUM_CHUNK_SIZE_BYTES
                else -> LARGE_CHUNK_SIZE_BYTES
            }

        fun computeRemainingRanges(
            totalLength: Long,
            startOffset: Long,
            chunkSize: Long = computeChunkSize(totalLength),
        ): List<ByteRange> {
            if (totalLength <= 0L || startOffset < 0L || startOffset >= totalLength) return emptyList()
            val safeChunkSize = chunkSize.coerceAtLeast(1L)
            val ranges = mutableListOf<ByteRange>()
            var cursor = startOffset
            var index = 0
            while (cursor < totalLength) {
                val end = minOf(cursor + safeChunkSize - 1L, totalLength - 1L)
                ranges += ByteRange(index = index, start = cursor, endInclusive = end)
                cursor = end + 1L
                index++
            }
            return ranges
        }

        fun parseContentRangeTotal(contentRange: String?): Long? {
            val raw = contentRange?.trim() ?: return null
            val slashIdx = raw.lastIndexOf('/')
            if (slashIdx == -1 || slashIdx == raw.lastIndex) return null
            val totalPart = raw.substring(slashIdx + 1).trim()
            if (totalPart == "*") return null
            return totalPart.toLongOrNull()?.takeIf { it > 0L }
        }

        fun isRetryableError(error: Throwable): Boolean =
            when (error) {
                is CancellationException -> false
                is HttpDownloadException ->
                    error.statusCode in setOf(403, 408, 410, 416, 429) || error.statusCode in 500..599
                is IOException ->
                    error.message?.contains("non-audio", ignoreCase = true) != true &&
                        error.message?.contains("video content type", ignoreCase = true) != true
                else -> false
            }

        fun shouldReResolveStream(error: Throwable): Boolean =
            when (error) {
                is HttpDownloadException -> error.statusCode in setOf(403, 410, 416, 429)
                is IOException -> true
                else -> false
            }

        fun shouldExcludeClient(error: Throwable): Boolean =
            error is HttpDownloadException && error.statusCode in setOf(403, 410, 416, 429)

        fun computeRetryDelayMs(attempt: Int, statusCode: Int?): Long {
            val safeAttempt = attempt.coerceAtLeast(1)
            return when (statusCode) {
                429 -> 1_200L * safeAttempt
                in 500..599 -> 700L * safeAttempt
                403, 410, 416 -> 250L * safeAttempt
                else -> 400L * safeAttempt
            }
        }
    }
}
