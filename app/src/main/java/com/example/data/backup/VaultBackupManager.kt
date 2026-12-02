package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.media.MediaStorageManager
import com.example.data.model.AttachmentType
import com.example.data.model.MemoryAttachment
import com.example.data.model.MemoryCategory
import com.example.data.model.MemoryItem
import com.example.data.repository.MemoryRepository
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@JsonClass(generateAdapter = true)
data class VaultExportAttachmentDto(
    val type: String,
    val displayName: String,
    val mimeType: String,
    val durationMs: Long,
    val createdAt: Long,
    val archiveEntryName: String? = null,
    val localPath: String? = null
)

@JsonClass(generateAdapter = true)
data class VaultExportMemoryDto(
    val title: String,
    val description: String,
    val dateEpochDay: Long,
    val category: String,
    val isFavorite: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val attachments: List<VaultExportAttachmentDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class VaultExportPayload(
    val format: String = "KEEPSAKE_VAULT",
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val memories: List<VaultExportMemoryDto> = emptyList()
)

data class BackupOperationResult(
    val memoryCount: Int,
    val attachmentCount: Int
)

class VaultBackupManager(
    private val context: Context,
    private val repository: MemoryRepository,
    private val mediaStorageManager: MediaStorageManager
) {
    private val moshi: Moshi = Moshi.Builder().build()
    private val payloadAdapter = moshi.adapter(VaultExportPayload::class.java).indent("  ")

    /**
     * Exports all memories and attachment metadata to a portable human-readable JSON file via SAF.
     */
    suspend fun exportToJson(uri: Uri): Result<BackupOperationResult> = withContext(Dispatchers.IO) {
        runCatching {
            val memories = repository.getAllMemoriesOnce()
            val payload = VaultExportPayload(
                exportedAt = System.currentTimeMillis(),
                memories = memories.map { mem ->
                    VaultExportMemoryDto(
                        title = mem.title,
                        description = mem.description,
                        dateEpochDay = mem.dateEpochDay,
                        category = mem.category.name,
                        isFavorite = mem.isFavorite,
                        createdAt = mem.createdAt,
                        updatedAt = mem.updatedAt,
                        attachments = mem.attachments.map { att ->
                            VaultExportAttachmentDto(
                                type = att.type.name,
                                displayName = att.displayName,
                                mimeType = att.mimeType,
                                durationMs = att.durationMs,
                                createdAt = att.createdAt,
                                localPath = att.filePath
                            )
                        }
                    )
                }
            )
            val json = payloadAdapter.toJson(payload)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Unable to open destination file for export.")

            BackupOperationResult(
                memoryCount = memories.size,
                attachmentCount = memories.sumOf { it.attachments.size }
            )
        }
    }

    /**
     * Imports memories from a Keepsake JSON file. Preserves attachment references if the media file
     * already exists locally on this device.
     */
    suspend fun importFromJson(
        uri: Uri,
        replaceExisting: Boolean
    ): Result<BackupOperationResult> = withContext(Dispatchers.IO) {
        runCatching {
            val rawJson = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Unable to read selected JSON file.")

            val payload = payloadAdapter.fromJson(rawJson)
                ?: error("Selected file is not a valid Keepsake JSON export.")
            if (payload.format != "KEEPSAKE_VAULT") {
                error("Unrecognized export format.")
            }

            var linkedAttachments = 0
            val domainMemories = payload.memories.map { dto ->
                val validAttachments = dto.attachments.mapNotNull { att ->
                    val path = att.localPath
                    if (!path.isNullOrBlank() && File(path).exists()) {
                        linkedAttachments++
                        MemoryAttachment(
                            type = AttachmentType.fromString(att.type),
                            filePath = path,
                            displayName = att.displayName,
                            mimeType = att.mimeType,
                            durationMs = att.durationMs,
                            createdAt = att.createdAt
                        )
                    } else null
                }
                MemoryItem(
                    title = dto.title.ifBlank { "Untitled Memory" },
                    description = dto.description,
                    dateEpochDay = dto.dateEpochDay,
                    category = MemoryCategory.fromString(dto.category),
                    isFavorite = dto.isFavorite,
                    createdAt = dto.createdAt,
                    updatedAt = dto.updatedAt,
                    attachments = validAttachments
                )
            }

            val inserted = repository.importMemories(domainMemories, replaceExisting)
            BackupOperationResult(memoryCount = inserted, attachmentCount = linkedAttachments)
        }
    }

    /**
     * Creates a complete portable ZIP archive containing vault_manifest.json and all saved media files.
     */
    suspend fun createZipBackup(uri: Uri): Result<BackupOperationResult> = withContext(Dispatchers.IO) {
        runCatching {
            val memories = repository.getAllMemoriesOnce()
            val mediaFilesToPack = mutableListOf<Pair<String, File>>()
            var fileCounter = 0

            val exportDtos = memories.map { mem ->
                VaultExportMemoryDto(
                    title = mem.title,
                    description = mem.description,
                    dateEpochDay = mem.dateEpochDay,
                    category = mem.category.name,
                    isFavorite = mem.isFavorite,
                    createdAt = mem.createdAt,
                    updatedAt = mem.updatedAt,
                    attachments = mem.attachments.mapNotNull { att ->
                        val file = File(att.filePath)
                        if (file.exists()) {
                            fileCounter++
                            val ext = file.extension.ifBlank { "bin" }
                            val entryName = "media/att_${fileCounter}.$ext"
                            mediaFilesToPack += entryName to file
                            VaultExportAttachmentDto(
                                type = att.type.name,
                                displayName = att.displayName,
                                mimeType = att.mimeType,
                                durationMs = att.durationMs,
                                createdAt = att.createdAt,
                                archiveEntryName = entryName
                            )
                        } else null
                    }
                )
            }

            val payload = VaultExportPayload(
                exportedAt = System.currentTimeMillis(),
                memories = exportDtos
            )
            val manifestBytes = payloadAdapter.toJson(payload).toByteArray(Charsets.UTF_8)

            context.contentResolver.openOutputStream(uri)?.use { rawOut ->
                ZipOutputStream(rawOut).use { zip ->
                    zip.putNextEntry(ZipEntry(MANIFEST_ENTRY))
                    zip.write(manifestBytes)
                    zip.closeEntry()

                    for ((entryName, file) in mediaFilesToPack) {
                        zip.putNextEntry(ZipEntry(entryName))
                        file.inputStream().use { it.copyTo(zip, bufferSize = 16 * 1024) }
                        zip.closeEntry()
                    }
                    zip.finish()
                }
            } ?: error("Unable to open destination file for vault backup.")

            BackupOperationResult(
                memoryCount = memories.size,
                attachmentCount = mediaFilesToPack.size
            )
        }
    }

    /**
     * Restores a complete Keepsake ZIP archive, unpacking media files into permanent private storage
     * and restoring all memories into Room.
     */
    suspend fun restoreZipBackup(
        uri: Uri,
        replaceExisting: Boolean
    ): Result<BackupOperationResult> = withContext(Dispatchers.IO) {
        runCatching {
            var manifestJson: String? = null
            val restoredMediaMap = mutableMapOf<String, String>()

            context.contentResolver.openInputStream(uri)?.use { rawIn ->
                ZipInputStream(rawIn).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        val name = entry.name
                        // Guard against zip-slip path traversal
                        if (!entry.isDirectory && !name.contains("..") && !name.startsWith("/")) {
                            val bytes = readZipEntryBounded(zip)
                            if (name == MANIFEST_ENTRY) {
                                manifestJson = bytes.toString(Charsets.UTF_8)
                            } else if (name.startsWith("media/")) {
                                val ext = name.substringAfterLast('.', "bin")
                                val savedFile = mediaStorageManager.copyIntoMediaDir(bytes, ext)
                                restoredMediaMap[name] = savedFile.absolutePath
                            }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            } ?: error("Unable to open selected backup archive.")

            val rawManifest = manifestJson
                ?: error("Backup archive is missing vault manifest.")
            val payload = payloadAdapter.fromJson(rawManifest)
                ?: error("Backup manifest could not be parsed.")
            if (payload.format != "KEEPSAKE_VAULT") {
                error("This archive is not a Keepsake vault backup.")
            }

            var totalAttachments = 0
            val domainMemories = payload.memories.map { dto ->
                val attachments = dto.attachments.mapNotNull { att ->
                    val restoredPath = att.archiveEntryName?.let { restoredMediaMap[it] }
                    if (restoredPath != null) {
                        totalAttachments++
                        MemoryAttachment(
                            type = AttachmentType.fromString(att.type),
                            filePath = restoredPath,
                            displayName = att.displayName,
                            mimeType = att.mimeType,
                            durationMs = att.durationMs,
                            createdAt = att.createdAt
                        )
                    } else null
                }
                MemoryItem(
                    title = dto.title.ifBlank { "Untitled Memory" },
                    description = dto.description,
                    dateEpochDay = dto.dateEpochDay,
                    category = MemoryCategory.fromString(dto.category),
                    isFavorite = dto.isFavorite,
                    createdAt = dto.createdAt,
                    updatedAt = dto.updatedAt,
                    attachments = attachments
                )
            }

            val inserted = repository.importMemories(domainMemories, replaceExisting)
            BackupOperationResult(memoryCount = inserted, attachmentCount = totalAttachments)
        }
    }

    private fun readZipEntryBounded(zip: ZipInputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val read = zip.read(buffer)
            if (read <= 0) break
            total += read
            if (total > MAX_ENTRY_BYTES) {
                error("Backup entry exceeds maximum supported file size (100 MB).")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    companion object {
        private const val MANIFEST_ENTRY = "vault_manifest.json"
        private const val MAX_ENTRY_BYTES = 100L * 1024L * 1024L
    }
}
