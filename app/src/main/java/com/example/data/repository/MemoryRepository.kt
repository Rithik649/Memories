package com.example.data.repository

import com.example.data.local.KeepsakeDatabase
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.media.MediaStorageManager
import com.example.data.model.MemoryAttachment
import com.example.data.model.MemoryCategory
import com.example.data.model.MemoryItem
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class MemoryRepository(
    private val database: KeepsakeDatabase,
    private val mediaStorageManager: MediaStorageManager
) {
    private val dao = database.memoryDao()

    fun observeAllMemories(): Flow<List<MemoryItem>> =
        dao.observeAllMemoriesWithAttachments().map { list ->
            list.map { it.toDomain() }
        }

    fun observeMemoryById(id: Long): Flow<MemoryItem?> =
        dao.observeMemoryById(id).map { it?.toDomain() }

    suspend fun getMemoryByIdOnce(id: Long): MemoryItem? = withContext(Dispatchers.IO) {
        dao.getMemoryByIdOnce(id)?.toDomain()
    }

    suspend fun getAllMemoriesOnce(): List<MemoryItem> = withContext(Dispatchers.IO) {
        dao.getAllMemoriesOnce().map { it.toDomain() }
    }

    suspend fun saveMemory(
        existingId: Long?,
        title: String,
        description: String,
        dateEpochDay: Long,
        category: MemoryCategory,
        isFavorite: Boolean,
        attachments: List<MemoryAttachment>
    ): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        var pathsToDelete = emptyList<String>()

        val savedId = database.withTransaction {
            if (existingId != null && existingId > 0L) {
                val existing = dao.getMemoryByIdOnce(existingId)
                val oldPaths = existing?.attachments?.map { it.filePath }?.toSet().orEmpty()
                val newPaths = attachments.map { it.filePath }.toSet()
                pathsToDelete = (oldPaths - newPaths).toList()

                val entity = MemoryItem(
                    id = existingId,
                    title = title.trim(),
                    description = description.trim(),
                    dateEpochDay = dateEpochDay,
                    category = category,
                    isFavorite = isFavorite,
                    createdAt = existing?.memory?.createdAt ?: now,
                    updatedAt = now
                ).toEntity()

                dao.updateMemory(entity)
                dao.deleteAttachmentsForMemory(existingId)
                if (attachments.isNotEmpty()) {
                    dao.insertAttachments(
                        attachments.map { it.copy(id = 0L).toEntity(existingId) }
                    )
                }
                existingId
            } else {
                val entity = MemoryItem(
                    id = 0L,
                    title = title.trim(),
                    description = description.trim(),
                    dateEpochDay = dateEpochDay,
                    category = category,
                    isFavorite = isFavorite,
                    createdAt = now,
                    updatedAt = now
                ).toEntity()
                val newId = dao.insertMemory(entity)
                if (attachments.isNotEmpty()) {
                    dao.insertAttachments(
                        attachments.map { it.copy(id = 0L).toEntity(newId) }
                    )
                }
                newId
            }
        }

        // Remove orphaned media files no longer referenced by this memory
        pathsToDelete.forEach { mediaStorageManager.deleteMediaFile(it) }
        savedId
    }

    suspend fun toggleFavorite(memoryId: Long, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        dao.updateFavorite(
            id = memoryId,
            isFavorite = isFavorite,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun deleteMemory(memoryId: Long) = withContext(Dispatchers.IO) {
        val paths = dao.getAttachmentPathsForMemory(memoryId)
        dao.deleteMemoryById(memoryId)
        paths.forEach { mediaStorageManager.deleteMediaFile(it) }
    }

    suspend fun importMemories(
        items: List<MemoryItem>,
        replaceExisting: Boolean
    ): Int = withContext(Dispatchers.IO) {
        var oldPathsToCleanup = emptyList<String>()
        database.withTransaction {
            if (replaceExisting) {
                oldPathsToCleanup = dao.getAllAttachmentPaths()
                dao.deleteAllMemories()
            }
            for (item in items) {
                val newId = dao.insertMemory(
                    item.copy(id = 0L).toEntity()
                )
                if (item.attachments.isNotEmpty()) {
                    dao.insertAttachments(
                        item.attachments.map { it.copy(id = 0L).toEntity(newId) }
                    )
                }
            }
        }
        if (replaceExisting) {
            val retainedPaths = dao.getAllAttachmentPaths().toSet()
            oldPathsToCleanup.filterNot { it in retainedPaths }
                .forEach { mediaStorageManager.deleteMediaFile(it) }
        }
        items.size
    }

    fun calculateVaultStorageBytes(): Long = mediaStorageManager.calculateStorageBytes()
}
