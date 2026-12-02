package com.example

import android.app.Application
import com.example.data.backup.VaultBackupManager
import com.example.data.local.KeepsakeDatabase
import com.example.data.media.MediaStorageManager
import com.example.data.preferences.SettingsDataStore
import com.example.data.repository.MemoryRepository

class KeepsakeApplication : Application() {

    lateinit var database: KeepsakeDatabase
        private set

    lateinit var mediaStorageManager: MediaStorageManager
        private set

    lateinit var memoryRepository: MemoryRepository
        private set

    lateinit var settingsDataStore: SettingsDataStore
        private set

    lateinit var backupManager: VaultBackupManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = KeepsakeDatabase.getInstance(this)
        mediaStorageManager = MediaStorageManager(this)
        memoryRepository = MemoryRepository(database, mediaStorageManager)
        settingsDataStore = SettingsDataStore(this)
        backupManager = VaultBackupManager(this, memoryRepository, mediaStorageManager)
    }
}
