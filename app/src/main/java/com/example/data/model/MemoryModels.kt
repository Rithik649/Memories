package com.example.data.model

enum class MemoryCategory(val label: String) {
    PERSONAL("Personal"),
    TRAVEL("Travel"),
    FAMILY("Family"),
    MILESTONES("Milestones"),
    CREATIVE("Creative"),
    REFLECTIONS("Reflections"),
    GRATITUDE("Gratitude"),
    OTHER("Other");

    companion object {
        fun fromString(value: String?): MemoryCategory {
            if (value.isNullOrBlank()) return PERSONAL
            return entries.firstOrNull {
                it.name.equals(value, ignoreCase = true) ||
                    it.label.equals(value, ignoreCase = true)
            } ?: OTHER
        }
    }
}

enum class AttachmentType {
    PHOTO,
    VIDEO,
    AUDIO;

    companion object {
        fun fromString(value: String?): AttachmentType {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PHOTO
        }
    }
}

enum class MemorySortOrder(val label: String) {
    DATE_DESC("Newest Date"),
    DATE_ASC("Oldest Date"),
    UPDATED_DESC("Recently Edited")
}

enum class AppThemeMode(val label: String) {
    AMOLED_DARK("AMOLED Black"),
    FROSTED_LIGHT("Frosted Glass Light");

    companion object {
        fun fromString(value: String?): AppThemeMode {
            return entries.firstOrNull { it.name == value } ?: AMOLED_DARK
        }
    }
}

data class MemoryAttachment(
    val id: Long = 0L,
    val memoryId: Long = 0L,
    val type: AttachmentType,
    val filePath: String,
    val displayName: String,
    val mimeType: String,
    val durationMs: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

data class MemoryItem(
    val id: Long = 0L,
    val title: String,
    val description: String,
    val dateEpochDay: Long,
    val category: MemoryCategory,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val attachments: List<MemoryAttachment> = emptyList()
) {
    val photos: List<MemoryAttachment>
        get() = attachments.filter { it.type == AttachmentType.PHOTO }

    val videos: List<MemoryAttachment>
        get() = attachments.filter { it.type == AttachmentType.VIDEO }

    val audios: List<MemoryAttachment>
        get() = attachments.filter { it.type == AttachmentType.AUDIO }

    val visualMedia: List<MemoryAttachment>
        get() = attachments.filter { it.type == AttachmentType.PHOTO || it.type == AttachmentType.VIDEO }
}

data class VaultStats(
    val totalMemories: Int = 0,
    val favoriteMemories: Int = 0,
    val totalAttachments: Int = 0,
    val photoCount: Int = 0,
    val videoCount: Int = 0,
    val audioCount: Int = 0,
    val storageBytes: Long = 0L
)
