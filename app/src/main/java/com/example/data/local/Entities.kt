package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.data.model.AttachmentType
import com.example.data.model.MemoryAttachment
import com.example.data.model.MemoryCategory
import com.example.data.model.MemoryItem

@Entity(
    tableName = "memories",
    indices = [
        Index(value = ["dateEpochDay"]),
        Index(value = ["isFavorite"]),
        Index(value = ["category"])
    ]
)
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String,
    val dateEpochDay: Long,
    val category: String,
    val isFavorite: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "attachments",
    foreignKeys = [
        ForeignKey(
            entity = MemoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["memoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["memoryId"])]
)
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val memoryId: Long,
    val type: String,
    val filePath: String,
    val displayName: String,
    val mimeType: String,
    val durationMs: Long,
    val createdAt: Long
)

data class MemoryWithAttachments(
    @Embedded val memory: MemoryEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "memoryId"
    )
    val attachments: List<AttachmentEntity>
)

fun MemoryWithAttachments.toDomain(): MemoryItem = MemoryItem(
    id = memory.id,
    title = memory.title,
    description = memory.description,
    dateEpochDay = memory.dateEpochDay,
    category = MemoryCategory.fromString(memory.category),
    isFavorite = memory.isFavorite,
    createdAt = memory.createdAt,
    updatedAt = memory.updatedAt,
    attachments = attachments.sortedBy { it.createdAt }.map { it.toDomain() }
)

fun AttachmentEntity.toDomain(): MemoryAttachment = MemoryAttachment(
    id = id,
    memoryId = memoryId,
    type = AttachmentType.fromString(type),
    filePath = filePath,
    displayName = displayName,
    mimeType = mimeType,
    durationMs = durationMs,
    createdAt = createdAt
)

fun MemoryItem.toEntity(): MemoryEntity = MemoryEntity(
    id = id,
    title = title,
    description = description,
    dateEpochDay = dateEpochDay,
    category = category.name,
    isFavorite = isFavorite,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun MemoryAttachment.toEntity(parentMemoryId: Long): AttachmentEntity = AttachmentEntity(
    id = id,
    memoryId = parentMemoryId,
    type = type.name,
    filePath = filePath,
    displayName = displayName,
    mimeType = mimeType,
    durationMs = durationMs,
    createdAt = createdAt
)
