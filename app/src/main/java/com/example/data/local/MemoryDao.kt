package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryDao {

    @Transaction
    @Query("SELECT * FROM memories ORDER BY dateEpochDay DESC, createdAt DESC")
    fun observeAllMemoriesWithAttachments(): Flow<List<MemoryWithAttachments>>

    @Transaction
    @Query("SELECT * FROM memories WHERE id = :id")
    fun observeMemoryById(id: Long): Flow<MemoryWithAttachments?>

    @Transaction
    @Query("SELECT * FROM memories WHERE id = :id")
    suspend fun getMemoryByIdOnce(id: Long): MemoryWithAttachments?

    @Transaction
    @Query("SELECT * FROM memories ORDER BY dateEpochDay DESC, createdAt DESC")
    suspend fun getAllMemoriesOnce(): List<MemoryWithAttachments>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: MemoryEntity): Long

    @Update
    suspend fun updateMemory(memory: MemoryEntity)

    @Query("UPDATE memories SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateFavorite(id: Long, isFavorite: Boolean, updatedAt: Long)

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteMemoryById(id: Long)

    @Query("DELETE FROM memories")
    suspend fun deleteAllMemories()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachments(attachments: List<AttachmentEntity>)

    @Query("DELETE FROM attachments WHERE memoryId = :memoryId")
    suspend fun deleteAttachmentsForMemory(memoryId: Long)

    @Query("SELECT filePath FROM attachments WHERE memoryId = :memoryId")
    suspend fun getAttachmentPathsForMemory(memoryId: Long): List<String>

    @Query("SELECT filePath FROM attachments")
    suspend fun getAllAttachmentPaths(): List<String>
}
