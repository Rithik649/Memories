package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AppThemeMode
import com.example.data.model.VaultStats
import com.example.data.preferences.VaultSettings
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.MonoMetricsFamily
import com.example.util.VaultFormatters
import kotlinx.coroutines.launch

private enum class PinDialogMode {
    CREATE,
    CHANGE,
    DISABLE
}

private enum class PendingImportKind {
    ZIP_BACKUP,
    JSON_EXPORT
}

@Composable
fun SettingsScreen(
    settings: VaultSettings,
    stats: VaultStats,
    backupBusy: Boolean,
    bottomContentPadding: PaddingValues,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onSavePin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onVerifyPin: suspend (String) -> Boolean,
    onBiometricChange: (Boolean) -> Unit,
    onLockOnBackgroundChange: (Boolean) -> Unit,
    onScreenshotProtectionChange: (Boolean) -> Unit,
    onCreateZipBackup: (Uri) -> Unit,
    onRestoreZipBackup: (Uri, Boolean) -> Unit,
    onExportJson: (Uri) -> Unit,
    onImportJson: (Uri, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalLiquidGlass.current

    var pinDialogMode by remember { mutableStateOf<PinDialogMode?>(null) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var pendingImportKind by remember { mutableStateOf<PendingImportKind?>(null) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val biometricAvailable = remember(context) {
        val manager = BiometricManager.from(context)
        val status = manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        status == BiometricManager.BIOMETRIC_SUCCESS
    }

    // SAF Launchers (Zero Storage Permissions Required)
    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) onCreateZipBackup(uri)
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
            pendingImportKind = PendingImportKind.ZIP_BACKUP
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportJson(uri)
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
            pendingImportKind = PendingImportKind.JSON_EXPORT
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .testTag("settings_screen_list"),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "settings_header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Personalize your Liquid Glass vault and safeguard your memories",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.mutedText
                    )
                }
            }

            // 1. Appearance Section
            item(key = "appearance_section") {
                SettingsSectionGroup(title = stringResource(R.string.settings_section_appearance)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ThemeChoiceCard(
                            title = stringResource(R.string.settings_theme_amoled),
                            subtitle = "Pure pitch black",
                            icon = Icons.Rounded.DarkMode,
                            selected = settings.themeMode == AppThemeMode.AMOLED_DARK,
                            previewGradient = listOf(Color(0xFF000000), Color(0xFF131926)),
                            onClick = { onThemeModeChange(AppThemeMode.AMOLED_DARK) },
                            testTag = "theme_amoled_option",
                            modifier = Modifier.weight(1f)
                        )
                        ThemeChoiceCard(
                            title = stringResource(R.string.settings_theme_frosted),
                            subtitle = "Translucent frost",
                            icon = Icons.Rounded.LightMode,
                            selected = settings.themeMode == AppThemeMode.FROSTED_LIGHT,
                            previewGradient = listOf(Color(0xFFEBF2FC), Color(0xFFFFFFFF)),
                            onClick = { onThemeModeChange(AppThemeMode.FROSTED_LIGHT) },
                            testTag = "theme_frosted_option",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 2. App Security Section
            item(key = "security_section") {
                SettingsSectionGroup(title = stringResource(R.string.settings_section_security)) {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(vertical = 6.dp, horizontal = 16.dp)
                    ) {
                        Column {
                            SettingsToggleRow(
                                icon = Icons.Rounded.Lock,
                                title = stringResource(R.string.settings_pin_lock),
                                subtitle = if (settings.pinLockEnabled) "4-digit salted SHA-256 PIN active" else "Lock vault with a 4-digit PIN",
                                checked = settings.pinLockEnabled,
                                onCheckedChange = { wantEnable ->
                                    pinDialogMode = if (wantEnable) PinDialogMode.CREATE else PinDialogMode.DISABLE
                                },
                                testTag = "settings_pin_switch"
                            )

                            if (settings.pinLockEnabled) {
                                SettingsDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.Key,
                                    title = stringResource(R.string.settings_change_pin),
                                    subtitle = "Update your 4-digit vault PIN",
                                    onClick = { pinDialogMode = PinDialogMode.CHANGE },
                                    testTag = "settings_change_pin_row"
                                )

                                SettingsDivider()
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Fingerprint,
                                    title = stringResource(R.string.settings_biometric_lock),
                                    subtitle = if (biometricAvailable) {
                                        "Unlock with fingerprint, face, or device lock"
                                    } else {
                                        "Set up device biometrics or screen lock in Android Settings"
                                    },
                                    checked = settings.biometricEnabled && biometricAvailable,
                                    enabled = biometricAvailable,
                                    onCheckedChange = onBiometricChange,
                                    testTag = "settings_biometric_switch"
                                )

                                SettingsDivider()
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Timer,
                                    title = stringResource(R.string.settings_lock_on_background),
                                    subtitle = "Automatically lock when leaving Keepsake",
                                    checked = settings.lockOnBackground,
                                    onCheckedChange = onLockOnBackgroundChange,
                                    testTag = "settings_autolock_switch"
                                )
                            }

                            SettingsDivider()
                            SettingsToggleRow(
                                icon = Icons.Rounded.ScreenshotMonitor,
                                title = stringResource(R.string.settings_screenshot_protection),
                                subtitle = "Block screenshots and recents preview thumbnails",
                                checked = settings.screenshotProtection,
                                onCheckedChange = onScreenshotProtectionChange,
                                testTag = "settings_screenshot_switch"
                            )
                        }
                    }
                }
            }

            // 3. Backup & Restore Section
            item(key = "backup_section") {
                SettingsSectionGroup(title = stringResource(R.string.settings_section_backup)) {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(vertical = 6.dp, horizontal = 16.dp)
                    ) {
                        Column {
                            SettingsActionRow(
                                icon = Icons.Rounded.Archive,
                                title = stringResource(R.string.settings_create_backup),
                                subtitle = "Packages all memories + photos, videos & voice notes",
                                trailingBusy = backupBusy,
                                onClick = {
                                    if (!backupBusy) {
                                        createBackupLauncher.launch(
                                            "keepsake_backup_${VaultFormatters.formatFileTimestamp()}.zip"
                                        )
                                    }
                                },
                                testTag = "settings_create_backup_row"
                            )
                            SettingsDivider()
                            SettingsActionRow(
                                icon = Icons.Rounded.Restore,
                                title = stringResource(R.string.settings_restore_backup),
                                subtitle = "Restore memories & media from a Keepsake .zip backup",
                                trailingBusy = backupBusy,
                                onClick = {
                                    if (!backupBusy) {
                                        restoreBackupLauncher.launch(
                                            arrayOf("application/zip", "application/octet-stream", "*/*")
                                        )
                                    }
                                },
                                testTag = "settings_restore_backup_row"
                            )
                        }
                    }
                }
            }

            // 4. Export & Import Data Section
            item(key = "export_section") {
                SettingsSectionGroup(title = stringResource(R.string.settings_section_export)) {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(vertical = 6.dp, horizontal = 16.dp)
                    ) {
                        Column {
                            SettingsActionRow(
                                icon = Icons.Rounded.FileUpload,
                                title = stringResource(R.string.settings_export_json),
                                subtitle = "Save portable JSON archive of all entries",
                                trailingBusy = backupBusy,
                                onClick = {
                                    if (!backupBusy) {
                                        exportJsonLauncher.launch(
                                            "keepsake_export_${VaultFormatters.formatFileTimestamp()}.json"
                                        )
                                    }
                                },
                                testTag = "settings_export_json_row"
                            )
                            SettingsDivider()
                            SettingsActionRow(
                                icon = Icons.Rounded.FileDownload,
                                title = stringResource(R.string.settings_import_json),
                                subtitle = "Import entries from a Keepsake .json file",
                                trailingBusy = backupBusy,
                                onClick = {
                                    if (!backupBusy) {
                                        importJsonLauncher.launch(
                                            arrayOf("application/json", "text/plain", "*/*")
                                        )
                                    }
                                },
                                testTag = "settings_import_json_row"
                            )
                        }
                    }
                }
            }

            // 5. About Application Section
            item(key = "about_section") {
                SettingsSectionGroup(title = stringResource(R.string.settings_section_about)) {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_about_card"),
                        shape = RoundedCornerShape(26.dp),
                        contentPadding = PaddingValues(18.dp),
                        onClick = { showAboutDialog = true }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.keepsake_app_icon_1796189050213),
                                    contentDescription = "Keepsake app emblem",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(1.dp, glass.borderBrush, RoundedCornerShape(16.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${stringResource(R.string.app_tagline)} · v${BuildConfig.VERSION_NAME}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoMetricsFamily),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = "About details",
                                    tint = glass.mutedText
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(glass.glassSubtleFill)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.settings_privacy_pledge),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "On-Device Storage Used",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.mutedText
                                )
                                Text(
                                    text = "${VaultFormatters.formatBytes(stats.storageBytes)} · ${stats.totalMemories} entries",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoMetricsFamily),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // PIN Configuration Dialog
    pinDialogMode?.let { mode ->
        PinConfigurationDialog(
            mode = mode,
            onVerifyCurrentPin = onVerifyPin,
            onSaveNewPin = { newPin ->
                onSavePin(newPin)
                pinDialogMode = null
            },
            onDisablePin = {
                onDisablePin()
                pinDialogMode = null
            },
            onDismiss = { pinDialogMode = null }
        )
    }

    // Merge vs Replace Confirmation Dialog for Restore / Import
    if (pendingImportUri != null && pendingImportKind != null) {
        val uri = pendingImportUri!!
        val kind = pendingImportKind!!
        val label = if (kind == PendingImportKind.ZIP_BACKUP) "Vault Backup" else "JSON Data"
        AlertDialog(
            onDismissRequest = {
                pendingImportUri = null
                pendingImportKind = null
            },
            title = { Text("Restore $label") },
            text = {
                Text(
                    "Choose whether to merge the imported entries alongside your existing vault or replace all current memories."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingImportUri = null
                        pendingImportKind = null
                        if (kind == PendingImportKind.ZIP_BACKUP) {
                            onRestoreZipBackup(uri, false)
                        } else {
                            onImportJson(uri, false)
                        }
                    }
                ) {
                    Text("Merge")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            pendingImportUri = null
                            pendingImportKind = null
                        }
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    TextButton(
                        onClick = {
                            pendingImportUri = null
                            pendingImportKind = null
                            if (kind == PendingImportKind.ZIP_BACKUP) {
                                onRestoreZipBackup(uri, true)
                            } else {
                                onImportJson(uri, true)
                            }
                        }
                    ) {
                        Text(
                            text = "Replace Vault",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        )
    }

    // About Keepsake Detail Dialog
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DataObject,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("About Keepsake") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Keepsake is a private, offline-first personal memory vault engineered with Kotlin, Jetpack Compose, Material 3, and Room SQLite persistence.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Version: ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        text = "Vault Breakdown: ${stats.totalMemories} memories · ${stats.photoCount} photos · ${stats.videoCount} videos · ${stats.audioCount} audio notes (${VaultFormatters.formatBytes(stats.storageBytes)}).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Privacy Architecture: All memories and media remain strictly on your device. No analytics, no background location tracking, and zero broad storage permissions.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionGroup(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp)
        )
        content()
    }
}

@Composable
private fun ThemeChoiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    previewGradient: List<Color>,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    LiquidGlassCard(
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(22.dp),
        elevated = selected,
        accentBorderColor = if (selected) MaterialTheme.colorScheme.primary else null,
        borderWidth = if (selected) 1.5.dp else 1.dp,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(previewGradient))
                    .border(0.75.dp, glass.borderMid, RoundedCornerShape(14.dp))
                    .padding(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (previewGradient.first() == Color(0xFF000000)) Color.White else Color(0xFF0F172A),
                    modifier = Modifier.align(Alignment.CenterStart)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected theme",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(18.dp)
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.mutedText
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    testTag: String
) {
    val glass = LocalLiquidGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = glass.mutedText
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailingBusy: Boolean = false,
    testTag: String
) {
    val glass = LocalLiquidGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(enabled = !trailingBusy, onClick = onClick)
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = glass.mutedText
            )
        }

        if (trailingBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp
            )
        }
    }
}

@Composable
private fun SettingsDivider() {
    val glass = LocalLiquidGlass.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(glass.dividerColor)
    )
}

@Composable
private fun PinConfigurationDialog(
    mode: PinDialogMode,
    onVerifyCurrentPin: suspend (String) -> Boolean,
    onSaveNewPin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val title = when (mode) {
        PinDialogMode.CREATE -> "Create 4-Digit Vault PIN"
        PinDialogMode.CHANGE -> "Change Vault PIN"
        PinDialogMode.DISABLE -> "Disable PIN Lock"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (mode == PinDialogMode.CHANGE || mode == PinDialogMode.DISABLE) {
                    OutlinedTextField(
                        value = currentPin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) currentPin = it },
                        label = { Text("Current 4-digit PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (mode == PinDialogMode.CREATE || mode == PinDialogMode.CHANGE) {
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) newPin = it },
                        label = { Text("New 4-digit PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) confirmPin = it },
                        label = { Text("Confirm 4-digit PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    scope.launch {
                        errorMessage = null
                        when (mode) {
                            PinDialogMode.CREATE -> {
                                when {
                                    newPin.length != 4 -> errorMessage = "PIN must be exactly 4 digits."
                                    newPin != confirmPin -> errorMessage = "PIN entries do not match."
                                    else -> onSaveNewPin(newPin)
                                }
                            }
                            PinDialogMode.CHANGE -> {
                                if (!onVerifyCurrentPin(currentPin)) {
                                    errorMessage = "Current PIN is incorrect."
                                } else if (newPin.length != 4) {
                                    errorMessage = "New PIN must be exactly 4 digits."
                                } else if (newPin != confirmPin) {
                                    errorMessage = "New PIN entries do not match."
                                } else {
                                    onSaveNewPin(newPin)
                                }
                            }
                            PinDialogMode.DISABLE -> {
                                if (onVerifyCurrentPin(currentPin)) {
                                    onDisablePin()
                                } else {
                                    errorMessage = "Incorrect PIN."
                                }
                            }
                        }
                    }
                }
            ) {
                Text(if (mode == PinDialogMode.DISABLE) "Disable" else "Save PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
