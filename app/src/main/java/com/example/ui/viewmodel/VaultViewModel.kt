package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.backup.VaultBackupManager
import com.example.data.media.AudioPlayerController
import com.example.data.media.MediaStorageManager
import com.example.data.model.AppThemeMode
import com.example.data.model.AttachmentType
import com.example.data.model.MemoryAttachment
import com.example.data.model.MemoryCategory
import com.example.data.model.MemoryItem
import com.example.data.model.MemorySortOrder
import com.example.data.model.VaultStats
import com.example.data.preferences.SettingsDataStore
import com.example.data.preferences.VaultSettings
import com.example.data.repository.MemoryRepository
import com.example.util.VaultDate
import com.example.util.VaultYearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class VaultUiMessage(
    val text: String,
    val isError: Boolean = false
)

data class MemoriesFilterState(
    val searchQuery: String = "",
    val selectedCategory: MemoryCategory? = null,
    val favoritesOnly: Boolean = false,
    val sortOrder: MemorySortOrder = MemorySortOrder.DATE_DESC
)

data class CalendarUiState(
    val currentMonth: VaultYearMonth = VaultYearMonth.current(),
    val selectedDate: VaultDate = VaultDate.today(),
    val memoriesByEpochDay: Map<Long, List<MemoryItem>> = emptyMap(),
    val selectedDateMemories: List<MemoryItem> = emptyList()
)

class VaultViewModel(
    private val repository: MemoryRepository,
    private val settingsDataStore: SettingsDataStore,
    private val backupManager: VaultBackupManager,
    val mediaStorageManager: MediaStorageManager
) : ViewModel() {

    val audioPlayer = AudioPlayerController()

    private val _filterState = MutableStateFlow(MemoriesFilterState())
    val filterState: StateFlow<MemoriesFilterState> = _filterState.asStateFlow()

    private val _calendarMonth = MutableStateFlow(VaultYearMonth.current())
    private val _selectedCalendarDate = MutableStateFlow(VaultDate.today())

    private val _isVaultLocked = MutableStateFlow(false)
    val isVaultLocked: StateFlow<Boolean> = _isVaultLocked.asStateFlow()

    private val _backupBusy = MutableStateFlow(false)
    val backupBusy: StateFlow<Boolean> = _backupBusy.asStateFlow()

    private val _messages = MutableSharedFlow<VaultUiMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<VaultUiMessage> = _messages.asSharedFlow()

    val settings: StateFlow<VaultSettings> = settingsDataStore.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = VaultSettings()
        )

    val allMemories: StateFlow<List<MemoryItem>> = repository.observeAllMemories()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val favoriteMemories: StateFlow<List<MemoryItem>> = allMemories
        .map { list -> list.filter { it.isFavorite } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val recentMemories: StateFlow<List<MemoryItem>> = allMemories
        .map { list -> list.sortedByDescending { it.createdAt }.take(8) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val vaultStats: StateFlow<VaultStats> = allMemories
        .map { list ->
            val storageBytes = withContext(Dispatchers.IO) {
                repository.calculateVaultStorageBytes()
            }
            val attachments = list.flatMap { it.attachments }
            VaultStats(
                totalMemories = list.size,
                favoriteMemories = list.count { it.isFavorite },
                totalAttachments = attachments.size,
                photoCount = attachments.count { it.type == AttachmentType.PHOTO },
                videoCount = attachments.count { it.type == AttachmentType.VIDEO },
                audioCount = attachments.count { it.type == AttachmentType.AUDIO },
                storageBytes = storageBytes
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = VaultStats()
        )

    val filteredMemories: StateFlow<List<MemoryItem>> = combine(
        allMemories,
        _filterState
    ) { memories, filter ->
        val query = filter.searchQuery.trim()
        val filtered = memories.filter { item ->
            val matchesFav = !filter.favoritesOnly || item.isFavorite
            val matchesCat = filter.selectedCategory == null || item.category == filter.selectedCategory
            val matchesQuery = query.isEmpty() ||
                item.title.contains(query, ignoreCase = true) ||
                item.description.contains(query, ignoreCase = true) ||
                item.category.label.contains(query, ignoreCase = true)
            matchesFav && matchesCat && matchesQuery
        }
        when (filter.sortOrder) {
            MemorySortOrder.DATE_DESC -> filtered.sortedWith(
                compareByDescending<MemoryItem> { it.dateEpochDay }.thenByDescending { it.createdAt }
            )
            MemorySortOrder.DATE_ASC -> filtered.sortedWith(
                compareBy<MemoryItem> { it.dateEpochDay }.thenBy { it.createdAt }
            )
            MemorySortOrder.UPDATED_DESC -> filtered.sortedByDescending { it.updatedAt }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val calendarState: StateFlow<CalendarUiState> = combine(
        allMemories,
        _calendarMonth,
        _selectedCalendarDate
    ) { memories, month, selectedDate ->
        val grouped = memories.groupBy { it.dateEpochDay }
        val selectedKey = selectedDate.toEpochDay()
        CalendarUiState(
            currentMonth = month,
            selectedDate = selectedDate,
            memoriesByEpochDay = grouped,
            selectedDateMemories = grouped[selectedKey].orEmpty()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalendarUiState()
    )

    init {
        viewModelScope.launch {
            val initialSettings = settingsDataStore.settingsFlow.first()
            if (initialSettings.pinLockEnabled) {
                _isVaultLocked.value = true
            }
        }
    }

    fun observeMemoryById(id: Long): Flow<MemoryItem?> = repository.observeMemoryById(id)

    suspend fun getMemoryOnce(id: Long): MemoryItem? = repository.getMemoryByIdOnce(id)

    fun setSearchQuery(query: String) {
        _filterState.value = _filterState.value.copy(searchQuery = query)
    }

    fun setSelectedCategory(category: MemoryCategory?) {
        _filterState.value = _filterState.value.copy(selectedCategory = category)
    }

    fun setFavoritesOnly(enabled: Boolean) {
        _filterState.value = _filterState.value.copy(favoritesOnly = enabled)
    }

    fun setSortOrder(order: MemorySortOrder) {
        _filterState.value = _filterState.value.copy(sortOrder = order)
    }

    fun clearFilters() {
        _filterState.value = MemoriesFilterState()
    }

    fun previousCalendarMonth() {
        _calendarMonth.value = _calendarMonth.value.previousMonth()
    }

    fun nextCalendarMonth() {
        _calendarMonth.value = _calendarMonth.value.nextMonth()
    }

    fun jumpCalendarToToday() {
        val today = VaultDate.today()
        _calendarMonth.value = VaultYearMonth(today.year, today.month)
        _selectedCalendarDate.value = today
    }

    fun selectCalendarDate(date: VaultDate) {
        _selectedCalendarDate.value = date
        if (_calendarMonth.value.year != date.year || _calendarMonth.value.month != date.month) {
            _calendarMonth.value = VaultYearMonth(date.year, date.month)
        }
    }

    fun saveMemory(
        existingId: Long?,
        title: String,
        description: String,
        dateEpochDay: Long,
        category: MemoryCategory,
        isFavorite: Boolean,
        attachments: List<MemoryAttachment>,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val savedId = repository.saveMemory(
                    existingId = existingId,
                    title = title,
                    description = description,
                    dateEpochDay = dateEpochDay,
                    category = category,
                    isFavorite = isFavorite,
                    attachments = attachments
                )
                onSaved(savedId)
                emitMessage(
                    if (existingId != null && existingId > 0L) "Memory updated" else "Memory saved to vault"
                )
            } catch (e: Exception) {
                emitMessage("Could not save memory: ${e.localizedMessage ?: "unknown error"}", isError = true)
            }
        }
    }

    fun toggleFavorite(memory: MemoryItem) {
        viewModelScope.launch {
            try {
                repository.toggleFavorite(memory.id, !memory.isFavorite)
            } catch (e: Exception) {
                emitMessage("Unable to update favourite: ${e.localizedMessage ?: "error"}", isError = true)
            }
        }
    }

    fun deleteMemory(memoryId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                audioPlayer.stop()
                repository.deleteMemory(memoryId)
                onDeleted()
                emitMessage("Memory removed from vault")
            } catch (e: Exception) {
                emitMessage("Could not delete memory: ${e.localizedMessage ?: "error"}", isError = true)
            }
        }
    }

    fun toggleAudioPlayback(filePath: String) {
        audioPlayer.togglePlay(filePath, viewModelScope)
    }

    fun seekAudio(filePath: String, targetMs: Long) {
        audioPlayer.seekTo(filePath, targetMs)
    }

    fun stopAudioPlayback() {
        audioPlayer.stop()
    }

    // Settings & Security
    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            settingsDataStore.setThemeMode(mode)
        }
    }

    fun enableOrUpdatePin(pin: String) {
        viewModelScope.launch {
            settingsDataStore.setPin(pin)
            emitMessage("Vault PIN saved securely")
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            settingsDataStore.disablePin()
            _isVaultLocked.value = false
            emitMessage("Vault PIN lock disabled")
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val valid = settingsDataStore.verifyPin(pin)
        if (valid) {
            _isVaultLocked.value = false
        }
        return valid
    }

    fun unlockViaBiometric() {
        _isVaultLocked.value = false
    }

    fun onAppBackgrounded() {
        val current = settings.value
        if (current.pinLockEnabled && current.lockOnBackground) {
            _isVaultLocked.value = true
        }
        audioPlayer.stop()
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setBiometricEnabled(enabled)
        }
    }

    fun setLockOnBackground(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setLockOnBackground(enabled)
        }
    }

    fun setScreenshotProtection(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setScreenshotProtection(enabled)
        }
    }

    // Backup, Restore, Export, Import
    fun createZipBackup(uri: Uri) {
        if (_backupBusy.value) return
        viewModelScope.launch {
            _backupBusy.value = true
            backupManager.createZipBackup(uri)
                .onSuccess { res ->
                    emitMessage("Backup created: ${res.memoryCount} memories & ${res.attachmentCount} media files")
                }
                .onFailure { err ->
                    emitMessage("Backup failed: ${err.localizedMessage ?: "unknown error"}", isError = true)
                }
            _backupBusy.value = false
        }
    }

    fun restoreZipBackup(uri: Uri, replaceExisting: Boolean) {
        if (_backupBusy.value) return
        viewModelScope.launch {
            _backupBusy.value = true
            backupManager.restoreZipBackup(uri, replaceExisting)
                .onSuccess { res ->
                    emitMessage("Restored ${res.memoryCount} memories & ${res.attachmentCount} media files")
                }
                .onFailure { err ->
                    emitMessage("Restore failed: ${err.localizedMessage ?: "invalid backup"}", isError = true)
                }
            _backupBusy.value = false
        }
    }

    fun exportJson(uri: Uri) {
        if (_backupBusy.value) return
        viewModelScope.launch {
            _backupBusy.value = true
            backupManager.exportToJson(uri)
                .onSuccess { res ->
                    emitMessage("Exported ${res.memoryCount} memories to JSON")
                }
                .onFailure { err ->
                    emitMessage("Export failed: ${err.localizedMessage ?: "unknown error"}", isError = true)
                }
            _backupBusy.value = false
        }
    }

    fun importJson(uri: Uri, replaceExisting: Boolean) {
        if (_backupBusy.value) return
        viewModelScope.launch {
            _backupBusy.value = true
            backupManager.importFromJson(uri, replaceExisting)
                .onSuccess { res ->
                    emitMessage("Imported ${res.memoryCount} memories from JSON")
                }
                .onFailure { err ->
                    emitMessage("Import failed: ${err.localizedMessage ?: "invalid JSON"}", isError = true)
                }
            _backupBusy.value = false
        }
    }

    fun emitMessage(text: String, isError: Boolean = false) {
        _messages.tryEmit(VaultUiMessage(text = text, isError = isError))
    }

    override fun onCleared() {
        audioPlayer.stop()
        super.onCleared()
    }

    class Factory(
        private val repository: MemoryRepository,
        private val settingsDataStore: SettingsDataStore,
        private val backupManager: VaultBackupManager,
        private val mediaStorageManager: MediaStorageManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return VaultViewModel(
                repository = repository,
                settingsDataStore = settingsDataStore,
                backupManager = backupManager,
                mediaStorageManager = mediaStorageManager
            ) as T
        }
    }
}
