package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.example.data.model.AttachmentType
import com.example.data.model.MemoryAttachment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class MediaStorageManager(private val context: Context) {

    val mediaDirectory: File
        get() = File(context.filesDir, MEDIA_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    suspend fun importFromUri(
        uri: Uri,
        type: AttachmentType
    ): Result<MemoryAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val resolvedMime = resolver.getType(uri) ?: defaultMimeType(type)
            val originalName = queryDisplayName(uri) ?: defaultFileName(type, resolvedMime)
            val extension = extractExtension(originalName, resolvedMime, type)
            val destinationFile = File(mediaDirectory, "${UUID.randomUUID()}.$extension")

            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destinationFile).use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                }
            } ?: error("Unable to read selected media file.")

            val durationMs = if (type == AttachmentType.AUDIO || type == AttachmentType.VIDEO) {
                extractDurationMs(destinationFile.absolutePath)
            } else {
                0L
            }

            MemoryAttachment(
                type = type,
                filePath = destinationFile.absolutePath,
                displayName = originalName,
                mimeType = resolvedMime,
                durationMs = durationMs,
                createdAt = System.currentTimeMillis()
            )
        }
    }

    fun createRecordingOutputFile(): File {
        return File(mediaDirectory, "voice_${UUID.randomUUID()}.m4a")
    }

    fun extractDurationMs(filePath: String): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(filePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun extractVideoThumbnail(filePath: String): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists()) return@withContext null
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(filePath)
            retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun deleteMediaFile(filePath: String) {
        runCatching {
            val file = File(filePath)
            if (file.exists() && file.canonicalPath.startsWith(mediaDirectory.canonicalPath)) {
                file.delete()
            }
        }
    }

    fun calculateStorageBytes(): Long {
        return runCatching {
            val mediaSize = mediaDirectory.walkTopDown()
                .filter { it.isFile }
                .sumOf { it.length() }
            val dbFile = context.getDatabasePath("keepsake_vault.db")
            val dbSize = if (dbFile.exists()) dbFile.length() else 0L
            mediaSize + dbSize
        }.getOrDefault(0L)
    }

    fun copyIntoMediaDir(sourceBytes: ByteArray, preferredExtension: String): File {
        val safeExt = preferredExtension.lowercase().filter { it.isLetterOrDigit() }.ifBlank { "bin" }
        val target = File(mediaDirectory, "${UUID.randomUUID()}.$safeExt")
        target.writeBytes(sourceBytes)
        return target
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }

    private fun extractExtension(name: String, mimeType: String, type: AttachmentType): String {
        val fromName = name.substringAfterLast('.', "").lowercase()
        if (fromName.isNotBlank() && fromName.length <= 5 && fromName.all { it.isLetterOrDigit() }) {
            return fromName
        }
        val fromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
        if (!fromMime.isNullOrBlank()) return fromMime.lowercase()
        return when (type) {
            AttachmentType.PHOTO -> "jpg"
            AttachmentType.VIDEO -> "mp4"
            AttachmentType.AUDIO -> "m4a"
        }
    }

    private fun defaultMimeType(type: AttachmentType): String = when (type) {
        AttachmentType.PHOTO -> "image/jpeg"
        AttachmentType.VIDEO -> "video/mp4"
        AttachmentType.AUDIO -> "audio/mp4"
    }

    private fun defaultFileName(type: AttachmentType, mimeType: String): String {
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
            ?: when (type) {
                AttachmentType.PHOTO -> "jpg"
                AttachmentType.VIDEO -> "mp4"
                AttachmentType.AUDIO -> "m4a"
            }
        val prefix = when (type) {
            AttachmentType.PHOTO -> "Photo"
            AttachmentType.VIDEO -> "Video"
            AttachmentType.AUDIO -> "Audio"
        }
        return "${prefix}_${System.currentTimeMillis()}.$ext"
    }

    companion object {
        const val MEDIA_DIR_NAME = "keepsake_media"
    }
}

data class VoiceRecordingState(
    val isRecording: Boolean = false,
    val elapsedMs: Long = 0L,
    val amplitudes: List<Float> = emptyList(),
    val error: String? = null
)

class VoiceRecorderController(
    private val context: Context,
    private val mediaStorageManager: MediaStorageManager
) {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var startTimeMs: Long = 0L
    private var meterJob: Job? = null

    private val _state = MutableStateFlow(VoiceRecordingState())
    val state: StateFlow<VoiceRecordingState> = _state.asStateFlow()

    fun startRecording(scope: CoroutineScope): Boolean {
        stopAndDiscard()
        return try {
            val file = mediaStorageManager.createRecordingOutputFile()
            currentFile = file
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            startTimeMs = System.currentTimeMillis()
            _state.value = VoiceRecordingState(isRecording = true, elapsedMs = 0L, amplitudes = emptyList())

            meterJob = scope.launch(Dispatchers.Main) {
                while (isActive && recorder != null) {
                    val rawAmp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                    val normalized = (rawAmp / 18000f).coerceIn(0.08f, 1f)
                    val elapsed = System.currentTimeMillis() - startTimeMs
                    val updatedBars = (_state.value.amplitudes + normalized).takeLast(36)
                    _state.value = _state.value.copy(
                        elapsedMs = elapsed,
                        amplitudes = updatedBars
                    )
                    delay(100L)
                }
            }
            true
        } catch (e: Exception) {
            stopAndDiscard()
            _state.value = VoiceRecordingState(
                isRecording = false,
                error = "Could not start recording: ${e.localizedMessage ?: "microphone unavailable"}"
            )
            false
        }
    }

    fun stopAndSave(): MemoryAttachment? {
        meterJob?.cancel()
        meterJob = null
        val file = currentFile
        val elapsed = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L)
        return try {
            recorder?.apply {
                stop()
                release()
            }
            recorder = null
            currentFile = null
            _state.value = VoiceRecordingState()

            if (file != null && file.exists() && file.length() > 0L) {
                val measuredDuration = mediaStorageManager.extractDurationMs(file.absolutePath)
                    .takeIf { it > 0L } ?: elapsed
                MemoryAttachment(
                    type = AttachmentType.AUDIO,
                    filePath = file.absolutePath,
                    displayName = "Voice Note",
                    mimeType = "audio/mp4",
                    durationMs = measuredDuration,
                    createdAt = System.currentTimeMillis()
                )
            } else {
                file?.delete()
                null
            }
        } catch (_: Exception) {
            runCatching { recorder?.release() }
            recorder = null
            file?.delete()
            currentFile = null
            _state.value = VoiceRecordingState(error = "Recording was too short to save.")
            null
        }
    }

    fun stopAndDiscard() {
        meterJob?.cancel()
        meterJob = null
        runCatching {
            recorder?.stop()
        }
        runCatching {
            recorder?.release()
        }
        recorder = null
        currentFile?.delete()
        currentFile = null
        _state.value = VoiceRecordingState()
    }
}

data class AudioPlaybackState(
    val activeFilePath: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val error: String? = null
)

class AudioPlayerController {
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    fun togglePlay(filePath: String, scope: CoroutineScope) {
        val current = _state.value
        if (current.activeFilePath == filePath && mediaPlayer != null) {
            if (current.isPlaying) {
                runCatching { mediaPlayer?.pause() }
                progressJob?.cancel()
                _state.value = current.copy(isPlaying = false)
            } else {
                runCatching { mediaPlayer?.start() }
                _state.value = current.copy(isPlaying = true)
                startProgressUpdates(scope)
            }
            return
        }

        stop()
        val file = File(filePath)
        if (!file.exists()) {
            _state.value = AudioPlaybackState(error = "Audio file is no longer available.")
            return
        }

        try {
            val player = MediaPlayer().apply {
                setDataSource(filePath)
                prepare()
                setOnCompletionListener {
                    progressJob?.cancel()
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        positionMs = 0L
                    )
                    runCatching { seekTo(0) }
                }
                start()
            }
            mediaPlayer = player
            _state.value = AudioPlaybackState(
                activeFilePath = filePath,
                isPlaying = true,
                positionMs = 0L,
                durationMs = player.duration.toLong().coerceAtLeast(1L)
            )
            startProgressUpdates(scope)
        } catch (e: Exception) {
            stop()
            _state.value = AudioPlaybackState(
                error = "Unable to play audio: ${e.localizedMessage ?: "unsupported format"}"
            )
        }
    }

    fun seekTo(filePath: String, targetMs: Long) {
        if (_state.value.activeFilePath == filePath) {
            runCatching {
                mediaPlayer?.seekTo(targetMs.toInt())
                _state.value = _state.value.copy(positionMs = targetMs)
            }
        }
    }

    private fun startProgressUpdates(scope: CoroutineScope) {
        progressJob?.cancel()
        progressJob = scope.launch(Dispatchers.Main) {
            while (isActive && mediaPlayer != null && _state.value.isPlaying) {
                val pos = runCatching { mediaPlayer?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)
                _state.value = _state.value.copy(positionMs = pos)
                delay(120L)
            }
        }
    }

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        _state.value = AudioPlaybackState()
    }
}
