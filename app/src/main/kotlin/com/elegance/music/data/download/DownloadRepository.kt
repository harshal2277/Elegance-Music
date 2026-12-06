package com.elegance.music.data.download

import android.content.Context
import com.elegance.innertube.models.SongItem
import com.elegance.music.data.db.MusicDao
import com.elegance.music.data.db.SongEntity
import com.elegance.music.data.preferences.UserPreferences
import com.elegance.music.data.remote.StreamResolver
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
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

    private val _downloadStates = MutableStateFlow<Map<String, DownloadProgress>>(emptyMap())
    val downloadStates: StateFlow<Map<String, DownloadProgress>> = _downloadStates.asStateFlow()

    init {
        scope.launch {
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

            lateinit var job: Job
            job =
                scope.launch(start = CoroutineStart.LAZY) {
                    try {
                        if (getPlayableLocalFile(song.id) != null) {
                            updateState(song.id, DownloadProgress.downloaded())
                            return@launch
                        }
                        downloadSemaphore.withPermit {
                            downloadSongInternal(song)
                        }
                    } catch (ce: CancellationException) {
                        cleanupTempFile(song.id)
                        val isSameJob = synchronized(jobsLock) { activeJobs[song.id] === job }
                        if (isSameJob) {
                            removeState(song.id)
                        }
                        throw ce
                    } catch (t: Throwable) {
                        currentCoroutineContext().ensureActive()
                        Timber.w(t, "Failed to download song ${song.id}")
                        cleanupTempFile(song.id)
                        updateState(song.id, DownloadProgress.failed(t.message))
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
        songs.distinctBy { it.id }.forEach { enqueueDownload(it) }
    }

    suspend fun removeDownload(songId: String) {
        if (songId.isBlank()) return
        val jobToCancel = synchronized(jobsLock) { activeJobs.remove(songId) }
        jobToCancel?.cancelAndJoin()
        withContext(Dispatchers.IO) {
            val entity = dao.getSong(songId)
            entity?.localFilePath?.takeIf { it.isNotBlank() }?.let { path ->
                runCatching { File(path).delete() }
            }
            runCatching { targetFileFor(songId).delete() }
            runCatching { tempFileFor(songId).delete() }
            dao.clearDownload(songId)
        }
        removeState(songId)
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

    private suspend fun downloadSongInternal(song: SongItem) {
        val settings = userPreferences.settingsFlow.first()
        val resolved =
            streamResolver.resolve(song.id, settings.audioQuality).getOrElse { err ->
                throw err
            }
        val resolvedMime = resolved.mimeType.trim().ifBlank { "audio/webm" }
        if (resolvedMime.substringBefore(';').trim().startsWith("video/", ignoreCase = true)) {
            throw IOException("Refusing non-audio stream ($resolvedMime) for ${song.id}")
        }

        val targetFile = targetFileFor(song.id)
        val tmpFile = tempFileFor(song.id)
        if (tmpFile.exists()) tmpFile.delete()

        val headers = resolved.headers.ifEmpty { streamResolver.headersFor(resolved.url) }
        val requestBuilder = Request.Builder().url(resolved.url)
        headers.forEach { (key, value) ->
            requestBuilder.header(key, value)
        }

        val call = okHttpClient.newCall(requestBuilder.build())
        val completionHandle =
            currentCoroutineContext()[Job]?.invokeOnCompletion { cause ->
                if (cause != null) call.cancel()
            }

        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("HTTP ${response.code} downloading ${song.id}")
                }
                val responseContentType = response.header("Content-Type")?.substringBefore(';')?.trim()
                if (responseContentType != null && responseContentType.startsWith("video/", ignoreCase = true)) {
                    throw IOException("Unexpected video content type ($responseContentType) for ${song.id}")
                }
                val body = response.body
                val contentLength = body.contentLength()
                if (contentLength <= 0L) {
                    updateState(song.id, DownloadProgress.downloading(-1f))
                } else {
                    updateState(song.id, DownloadProgress.downloading(0f))
                }

                var totalBytes = 0L
                var lastProgress = -1f
                var lastEmitNs = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buffer = ByteArray(BUFFER_SIZE_BYTES)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val bytesRead = input.read(buffer)
                            if (bytesRead == -1) break
                            output.write(buffer, 0, bytesRead)
                            totalBytes += bytesRead

                            if (contentLength > 0L) {
                                val progress = (totalBytes.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
                                val nowNs = System.nanoTime()
                                if (
                                    progress - lastProgress >= 0.02f ||
                                    progress >= 1f ||
                                    nowNs - lastEmitNs >= PROGRESS_EMIT_INTERVAL_NS
                                ) {
                                    lastProgress = progress
                                    lastEmitNs = nowNs
                                    updateState(song.id, DownloadProgress.downloading(progress))
                                }
                            }
                        }
                        output.flush()
                        runCatching { output.fd.sync() }
                    }
                }

                currentCoroutineContext().ensureActive()

                if (!tmpFile.exists() || tmpFile.length() <= 0L) {
                    throw IOException("Downloaded audio file is empty for ${song.id}")
                }
                if (contentLength > 0L && totalBytes < contentLength) {
                    throw IOException("Incomplete download ($totalBytes/$contentLength bytes)")
                }
                if (targetFile.exists()) {
                    targetFile.delete()
                }
                if (!tmpFile.renameTo(targetFile)) {
                    tmpFile.copyTo(targetFile, overwrite = true)
                    tmpFile.delete()
                }
            }
        } finally {
            completionHandle?.dispose()
        }

        dao.upsertSongMetadata(SongEntity.fromSongItem(song))
        dao.markDownloaded(
            songId = song.id,
            localFilePath = targetFile.absolutePath,
            downloadedAt = System.currentTimeMillis(),
            audioMimeType = resolvedMime,
            fileSizeBytes = targetFile.length(),
        )
        updateState(song.id, DownloadProgress.downloaded())
    }

    private fun ensureDownloadsDir(): File =
        File(context.filesDir, DOWNLOADS_DIR).apply { mkdirs() }

    private fun targetFileFor(songId: String): File =
        File(ensureDownloadsDir(), targetFileName(songId))

    private fun tempFileFor(songId: String): File =
        File(ensureDownloadsDir(), tempFileName(songId))

    private fun cleanupTempFile(songId: String) {
        runCatching { tempFileFor(songId).delete() }
    }

    private fun updateState(songId: String, progress: DownloadProgress) {
        _downloadStates.update { it + (songId to progress) }
    }

    private fun removeState(songId: String) {
        _downloadStates.update { it - songId }
    }

    companion object {
        private const val DOWNLOADS_DIR = "downloads"
        private const val MAX_CONCURRENT_DOWNLOADS = 3
        private const val BUFFER_SIZE_BYTES = 16 * 1024
        private const val PROGRESS_EMIT_INTERVAL_NS = 150_000_000L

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
    }
}
