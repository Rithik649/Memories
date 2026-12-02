package com.example

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppThemeMode
import com.example.ui.KeepsakeApp
import com.example.ui.theme.KeepsakeTheme
import com.example.ui.viewmodel.VaultViewModel

class MainActivity : FragmentActivity() {

    private val vaultViewModel: VaultViewModel by viewModels {
        val app = application as KeepsakeApplication
        VaultViewModel.Factory(
            repository = app.memoryRepository,
            settingsDataStore = app.settingsDataStore,
            backupManager = app.backupManager,
            mediaStorageManager = app.mediaStorageManager
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            val settings by vaultViewModel.settings.collectAsStateWithLifecycle()

            LaunchedEffect(settings.themeMode) {
                val isDark = settings.themeMode == AppThemeMode.AMOLED_DARK
                if (isDark) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    )
                }
            }

            LaunchedEffect(settings.screenshotProtection) {
                if (settings.screenshotProtection) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            KeepsakeTheme(themeMode = settings.themeMode) {
                KeepsakeApp(
                    viewModel = vaultViewModel,
                    onRequestBiometricUnlock = ::launchBiometricPrompt
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            vaultViewModel.onAppBackgrounded()
        }
    }

    private fun launchBiometricPrompt() {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val canAuth = BiometricManager.from(this).canAuthenticate(authenticators)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            vaultViewModel.emitMessage("Biometric authentication is not set up on this device.", isError = true)
            return
        }

        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    vaultViewModel.unlockViaBiometric()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_CANCELED
                    ) {
                        vaultViewModel.emitMessage(errString.toString(), isError = true)
                    }
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Keepsake Vault")
            .setSubtitle("Verify your identity to access your private memories")
            .setAllowedAuthenticators(authenticators)
            .build()

        runCatching { prompt.authenticate(promptInfo) }
            .onFailure {
                vaultViewModel.emitMessage("Unable to open biometric prompt. Use your PIN.", isError = true)
            }
    }
}
