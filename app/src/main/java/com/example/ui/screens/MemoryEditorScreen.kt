package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.media.AudioPlaybackState
import com.example.data.media.MediaStorageManager
import com.example.data.media.VoiceRecorderController
import com.example.data.model.AttachmentType
import com.example.data.model.MemoryAttachment
import com.example.data.model.MemoryCategory
import com.example.data.model.MemoryItem
import com.example.ui.components.AnimatedFavoriteHeart
import com.example.ui.components.AudioAttachmentPlayerCard
import com.example.ui.components.CategoryVisuals
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPrimaryButton
import com.example.ui.components.VideoThumbnailView
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.MonoMetricsFamily
import com.example.util.VaultDate
import com.example.util.VaultFormatters
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoryEditorScreen(
    existingMemory: MemoryItem?,
    initialDateEpochDay: Long?,
    mediaStorageManager: MediaStorageManager,
    audioPlaybackState: AudioPlaybackState,
    onToggleAudioPlayback: (String) -> Unit,
    onSeekAudio: (String, Long) -> Unit,
    onStopAudio: () -> Unit,
    onSave: (
        existingId: Long?,
        title: String,
        description: String,
        dateEpochDay: Long,
        category: MemoryCategory,
        isFavorite: Boolean,
        attachments: List<MemoryAttachment>
    ) -> Unit,
    onShowMessage: (String, Boolean) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val glass = LocalLiquidGlass.current

    val isEditing = existingMemory != null
    var title by remember(existingMemory?.id) { mutableStateOf(existingMemory?.title ?: "") }
    var description by remember(existingMemory?.id) { mutableStateOf(existingMemory?.description ?: "") }
    var dateEpochDay by remember(existingMemory?.id, initialDateEpochDay) {
        mutableLongStateOf(
            existingMemory?.dateEpochDay
                ?: initialDateEpochDay
                ?: VaultDate.today().toEpochDay()
        )
    }
    var selectedCategory by remember(existingMemory?.id) {
        mutableStateOf(existingMemory?.category ?: MemoryCategory.PERSONAL)
    }
    var isFavorite by remember(existingMemory?.id) {
        mutableStateOf(existingMemory?.isFavorite ?: false)
    }
    val attachments = remember(existingMemory?.id) {
        mutableStateListOf<MemoryAttachment>().apply {
            if (existingMemory != null) addAll(existingMemory.attachments)
        }
    }

    var titleError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var isImportingMedia by remember { mutableStateOf(false) }

    val voiceRecorder = remember { VoiceRecorderController(context, mediaStorageManager) }
    val recordingState by voiceRecorder.state.collectAsStateWithLifecycle()

    LaunchedEffect(recordingState.error) {
        recordingState.error?.let { onShowMessage(it, true) }
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceRecorder.stopAndDiscard()
            onStopAudio()
        }
    }

    // Zero-permission Android Photo Picker for Photos
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                isImportingMedia = true
                var added = 0
                uris.forEach { uri ->
                    mediaStorageManager.importFromUri(uri, AttachmentType.PHOTO)
                        .onSuccess {
                            attachments.add(it)
                            added++
                        }
                        .onFailure {
                            onShowMessage("Failed to attach photo: ${it.localizedMessage ?: "error"}", true)
                        }
                }
                isImportingMedia = false
                if (added > 0) onShowMessage("Attached $added photo${if (added > 1) "s" else ""}", false)
            }
        }
    }

    // Zero-permission Android Photo Picker for Videos
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isImportingMedia = true
                mediaStorageManager.importFromUri(uri, AttachmentType.VIDEO)
                    .onSuccess {
                        attachments.add(it)
                        onShowMessage("Video attached", false)
                    }
                    .onFailure {
                        onShowMessage("Failed to attach video: ${it.localizedMessage ?: "error"}", true)
                    }
                isImportingMedia = false
            }
        }
    }

    // Zero-permission Storage Access Framework picker for Audio files
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isImportingMedia = true
                mediaStorageManager.importFromUri(uri, AttachmentType.AUDIO)
                    .onSuccess {
                        attachments.add(it)
                        onShowMessage("Audio file attached", false)
                    }
                    .onFailure {
                        onShowMessage("Failed to attach audio: ${it.localizedMessage ?: "error"}", true)
                    }
                isImportingMedia = false
            }
        }
    }

    // Runtime permission requested ONLY when user explicitly taps "Record Voice"
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceRecorder.startRecording(scope)
        } else {
            onShowMessage("Microphone permission is needed to record voice notes.", true)
        }
    }

    val emptyTitleMsg = stringResource(R.string.editor_error_empty_title)

    fun handleSave() {
        if (recordingState.isRecording) {
            voiceRecorder.stopAndSave()?.let { attachments.add(it) }
        }
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            titleError = emptyTitleMsg
            return
        }
        onSave(
            existingMemory?.id,
            cleanTitle,
            description.trim(),
            dateEpochDay,
            selectedCategory,
            isFavorite,
            attachments.toList()
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LiquidGlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        onClick = onNavigateBack,
                        testTag = "editor_back_button"
                    )
                    Text(
                        text = stringResource(if (isEditing) R.string.editor_edit_title else R.string.editor_new_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedFavoriteHeart(
                        isFavorite = isFavorite,
                        onToggle = { isFavorite = !isFavorite },
                        testTag = "editor_favorite_toggle"
                    )
                    LiquidGlassIconButton(
                        icon = Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.editor_save),
                        onClick = { handleSave() },
                        tint = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.primary,
                        testTag = "editor_save_icon_button"
                    )
                }
            }

            // Scrollable Editor Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Title & Story Card
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = {
                                title = it
                                if (titleError != null && it.isNotBlank()) titleError = null
                            },
                            label = { Text(stringResource(R.string.editor_title_label)) },
                            placeholder = { Text(stringResource(R.string.editor_title_hint)) },
                            isError = titleError != null,
                            supportingText = titleError?.let { err -> { Text(err) } },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleLarge,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = glass.borderMid,
                                focusedContainerColor = glass.glassSubtleFill,
                                unfocusedContainerColor = glass.glassSubtleFill
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_title_input")
                        )

                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text(stringResource(R.string.editor_description_label)) },
                            placeholder = { Text(stringResource(R.string.editor_description_hint)) },
                            minLines = 5,
                            maxLines = 12,
                            textStyle = MaterialTheme.typography.bodyLarge,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = glass.borderMid,
                                focusedContainerColor = glass.glassSubtleFill,
                                unfocusedContainerColor = glass.glassSubtleFill
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_description_input")
                        )
                    }
                }

                // Date Selector Card
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_date_picker_card"),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(16.dp),
                    onClick = { showDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.editor_date_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.mutedText
                                )
                                Text(
                                    text = VaultFormatters.formatDateFull(dateEpochDay),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Text(
                            text = "Change",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Category Selector
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.editor_category_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MemoryCategory.entries, key = { it.name }) { category ->
                            LiquidGlassChip(
                                label = category.label,
                                selected = selectedCategory == category,
                                onClick = { selectedCategory = category },
                                icon = CategoryVisuals.icon(category),
                                accentColor = CategoryVisuals.accentColor(category),
                                testTag = "editor_category_${category.name.lowercase()}"
                            )
                        }
                    }
                }

                // Media & Attachments Section
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.editor_attachments_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isImportingMedia) {
                            Text(
                                text = "Importing…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // 4 Attachment Action Tiles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AttachmentActionTile(
                            label = stringResource(R.string.editor_attach_photo),
                            icon = Icons.Rounded.PhotoLibrary,
                            accent = MaterialTheme.colorScheme.primary,
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            testTag = "editor_attach_photo_button",
                            modifier = Modifier.weight(1f)
                        )
                        AttachmentActionTile(
                            label = stringResource(R.string.editor_attach_video),
                            icon = Icons.Rounded.Videocam,
                            accent = MaterialTheme.colorScheme.secondary,
                            onClick = {
                                videoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            testTag = "editor_attach_video_button",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AttachmentActionTile(
                            label = stringResource(R.string.editor_attach_audio),
                            icon = Icons.Rounded.AudioFile,
                            accent = MaterialTheme.colorScheme.primary,
                            onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                            testTag = "editor_attach_audio_button",
                            modifier = Modifier.weight(1f)
                        )
                        AttachmentActionTile(
                            label = if (recordingState.isRecording) {
                                stringResource(R.string.editor_stop_recording)
                            } else {
                                stringResource(R.string.editor_record_audio)
                            },
                            icon = if (recordingState.isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            accent = glass.favoriteAccent,
                            onClick = {
                                if (recordingState.isRecording) {
                                    voiceRecorder.stopAndSave()?.let { recorded ->
                                        attachments.add(recorded)
                                        onShowMessage("Voice note recorded", false)
                                    }
                                } else {
                                    val hasMic = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasMic) {
                                        voiceRecorder.startRecording(scope)
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            testTag = "editor_record_audio_button",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Live Voice Recording Waveform Card
                    AnimatedVisibility(visible = recordingState.isRecording) {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            elevated = true,
                            accentBorderColor = glass.favoriteAccent,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(glass.favoriteAccent)
                                        )
                                        Text(
                                            text = "Recording Voice Note",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = VaultFormatters.formatDuration(recordingState.elapsedMs),
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoMetricsFamily),
                                        color = glass.favoriteAccent
                                    )
                                }

                                // Live amplitude waveform bars
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(40.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
                                ) {
                                    val bars = recordingState.amplitudes.ifEmpty { List(24) { 0.15f } }
                                    bars.forEach { amp ->
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height((8 + (amp * 30)).dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(glass.favoriteAccent)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    TextButton(
                                        onClick = { voiceRecorder.stopAndDiscard() },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Discard")
                                    }
                                    LiquidGlassPrimaryButton(
                                        text = "Save Voice Note",
                                        icon = Icons.Rounded.Stop,
                                        onClick = {
                                            voiceRecorder.stopAndSave()?.let { recorded ->
                                                attachments.add(recorded)
                                                onShowMessage("Voice note saved", false)
                                            }
                                        },
                                        modifier = Modifier.weight(1.4f)
                                    )
                                }
                            }
                        }
                    }

                    // Attached Visual Media Preview Strip
                    val visualAttachments = attachments.filter {
                        it.type == AttachmentType.PHOTO || it.type == AttachmentType.VIDEO
                    }
                    if (visualAttachments.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(visualAttachments, key = { it.filePath }) { att ->
                                Box(
                                    modifier = Modifier
                                        .size(116.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .border(1.dp, glass.borderBrush, RoundedCornerShape(18.dp))
                                ) {
                                    if (att.type == AttachmentType.PHOTO) {
                                        AsyncImage(
                                            model = File(att.filePath),
                                            contentDescription = att.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        VideoThumbnailView(
                                            filePath = att.filePath,
                                            mediaStorageManager = mediaStorageManager,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    LiquidGlassIconButton(
                                        icon = Icons.Rounded.Close,
                                        contentDescription = "Remove attachment",
                                        onClick = { attachments.remove(att) },
                                        size = 32.dp,
                                        containerColor = Color.Black.copy(alpha = 0.65f),
                                        tint = Color.White,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Attached Audio List
                    val audioAttachments = attachments.filter { it.type == AttachmentType.AUDIO }
                    audioAttachments.forEach { audio ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AudioAttachmentPlayerCard(
                                attachment = audio,
                                playbackState = audioPlaybackState,
                                onTogglePlay = { onToggleAudioPlayback(audio.filePath) },
                                onSeek = { onSeekAudio(audio.filePath, it) },
                                modifier = Modifier.weight(1f)
                            )
                            LiquidGlassIconButton(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove audio",
                                onClick = {
                                    if (audioPlaybackState.activeFilePath == audio.filePath) {
                                        onStopAudio()
                                    }
                                    attachments.remove(audio)
                                },
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                LiquidGlassPrimaryButton(
                    text = stringResource(R.string.editor_save),
                    icon = Icons.Rounded.Check,
                    onClick = { handleSave() },
                    testTag = "editor_save_button",
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(dateEpochDay) {
            VaultDate.fromEpochDay(dateEpochDay).toUtcMillis()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dateEpochDay = VaultDate.fromUtcMillis(millis).toEpochDay()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun AttachmentActionTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        subtle = true,
        accentBorderColor = accent.copy(alpha = 0.55f),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
