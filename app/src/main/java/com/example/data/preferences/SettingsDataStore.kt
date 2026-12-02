package com.example.data.preferences

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.keepsakeSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "keepsake_vault_prefs"
)

data class VaultSettings(
    val themeMode: AppThemeMode = AppThemeMode.AMOLED_DARK,
    val pinLockEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val lockOnBackground: Boolean = true,
    val screenshotProtection: Boolean = false
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val LOCK_ON_BACKGROUND = booleanPreferencesKey("lock_on_background")
        val SCREENSHOT_PROTECTION = booleanPreferencesKey("screenshot_protection")
    }

    val settingsFlow: Flow<VaultSettings> = context.keepsakeSettingsDataStore.data.map { prefs ->
        VaultSettings(
            themeMode = AppThemeMode.fromString(prefs[Keys.THEME_MODE]),
            pinLockEnabled = prefs[Keys.PIN_ENABLED] == true && !prefs[Keys.PIN_HASH].isNullOrBlank(),
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] == true,
            lockOnBackground = prefs[Keys.LOCK_ON_BACKGROUND] ?: true,
            screenshotProtection = prefs[Keys.SCREENSHOT_PROTECTION] == true
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.keepsakeSettingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setPin(pin: String) {
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltBase64 = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hashBase64 = hashPin(pin, saltBytes)
        context.keepsakeSettingsDataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = saltBase64
            prefs[Keys.PIN_HASH] = hashBase64
            prefs[Keys.PIN_ENABLED] = true
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.keepsakeSettingsDataStore.data.first()
        val storedSalt = prefs[Keys.PIN_SALT] ?: return false
        val storedHash = prefs[Keys.PIN_HASH] ?: return false
        return try {
            val saltBytes = Base64.decode(storedSalt, Base64.NO_WRAP)
            val expectedHashBytes = Base64.decode(storedHash, Base64.NO_WRAP)
            val candidateHashBytes = hashPinBytes(pin, saltBytes)
            MessageDigest.isEqual(expectedHashBytes, candidateHashBytes)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun disablePin() {
        context.keepsakeSettingsDataStore.edit { prefs ->
            prefs[Keys.PIN_ENABLED] = false
            prefs[Keys.BIOMETRIC_ENABLED] = false
            prefs.remove(Keys.PIN_HASH)
            prefs.remove(Keys.PIN_SALT)
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.keepsakeSettingsDataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun setLockOnBackground(enabled: Boolean) {
        context.keepsakeSettingsDataStore.edit { prefs ->
            prefs[Keys.LOCK_ON_BACKGROUND] = enabled
        }
    }

    suspend fun setScreenshotProtection(enabled: Boolean) {
        context.keepsakeSettingsDataStore.edit { prefs ->
            prefs[Keys.SCREENSHOT_PROTECTION] = enabled
        }
    }

    private fun hashPin(pin: String, salt: ByteArray): String {
        return Base64.encodeToString(hashPinBytes(pin, salt), Base64.NO_WRAP)
    }

    private fun hashPinBytes(pin: String, salt: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        digest.update(pin.toByteArray(Charsets.UTF_8))
        return digest.digest()
    }
}
