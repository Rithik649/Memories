package com.example.ui.screens

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.media.AudioPlaybackState
import com.example.data.media.MediaStorageManager
import com.example.data.model.AttachmentType
import com.example.data.model.MemoryAttachment
import com.example.data.model.MemoryItem
import com.example.ui.components.AnimatedFavoriteHeart
import com.example.ui.components.AudioAttachmentPlayerCard
import com.example.ui.components.CategoryBadge
import com.example.ui.components.CategoryVisuals
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.VideoThumbnailView
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.MonoMetricsFamily
import com.example.util.MemoryShareHelper
import com.example.util.VaultFormatters
import java.io.File

@Composable
fun MemoryDetailScreen(
    memory: MemoryItem?,
    mediaStorageManager: MediaStorageManager,
    audioPlaybackState: AudioPlaybackState,
    onToggleFavorite: (MemoryItem) -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onToggleAudioPlayback: (String) -> Unit,
    onSeekAudio: (String, Long) -> Unit,
    onStopAudio: () -> Unit,
    onShowMessage: (String, Boolean) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalLiquidGlass.current

    var showDeleteDialog by remember { mutableStateOf(false) }
    var fullScreenPhotoPath by remember { mutableStateOf<String?>(null) }
    var playingVideoPath by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { onStopAudio() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        contentAlignment = Alignment.TopCenter
    ) {
        if (memory == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Memory not found",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = onNavigateBack) {
                    Text(stringResource(R.string.action_back))
                }
            }
            return@Box
        }

        val accent = CategoryVisuals.accentColor(memory.category)
        val visualMedia = memory.visualMedia
        val audioMedia = memory.audios

        Column(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
        ) {
            // Floating Liquid Glass Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onNavigateBack,
                    testTag = "detail_back_button"
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedFavoriteHeart(
                        isFavorite = memory.isFavorite,
                        onToggle = { onToggleFavorite(memory) },
                        testTag = "detail_favorite_button"
                    )
                    LiquidGlassIconButton(
                        icon = Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.detail_share),
                        onClick = {
                            MemoryShareHelper.shareMemory(context, memory)
                                .onFailure {
                                    onShowMessage("Unable to share memory: ${it.localizedMessage ?: "error"}", true)
                                }
                        },
                        testTag = "detail_share_button"
                    )
                    LiquidGlassIconButton(
                        icon = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.detail_edit),
                        onClick = { onEdit(memory.id) },
                        tint = MaterialTheme.colorScheme.primary,
                        testTag = "detail_edit_button"
                    )
                    LiquidGlassIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.detail_delete),
                        onClick = { showDeleteDialog = true },
                        tint = MaterialTheme.colorScheme.error,
                        testTag = "detail_delete_button"
                    )
                }
            }

            // Full-screen scrollable viewer content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Swipeable Visual Gallery (Photos & Videos)
                if (visualMedia.isNotEmpty()) {
                    VisualMediaPagerSection(
                        media = visualMedia,
                        mediaStorageManager = mediaStorageManager,
                        onOpenPhoto = { fullScreenPhotoPath = it },
                        onOpenVideo = { playingVideoPath = it }
                    )
                }

                // Title, Date & Category Header Card
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CategoryBadge(category = memory.category)

                        Text(
                            text = memory.title,
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("detail_title_text")
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = VaultFormatters.formatDateFull(memory.dateEpochDay),
                                style = MaterialTheme.typography.labelLarge,
                                color = accent
                            )
                        }

                        if (memory.description.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(glass.dividerColor)
                            )
                            Text(
                                text = memory.description,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                                modifier = Modifier.testTag("detail_description_text")
                            )
                        }
                    }
                }

                // Audio Attachments
                if (audioMedia.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Audio & Voice Notes (${audioMedia.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        audioMedia.forEach { audio ->
                            AudioAttachmentPlayerCard(
                                attachment = audio,
                                playbackState = audioPlaybackState,
                                onTogglePlay = { onToggleAudioPlayback(audio.filePath) },
                                onSeek = { onSeekAudio(audio.filePath, it) }
                            )
                        }
                    }
                }

                // Vault Metadata Footer
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    subtle = true,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = glass.mutedText,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Saved ${VaultFormatters.formatTimestamp(memory.createdAt)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoMetricsFamily),
                                color = glass.mutedText
                            )
                        }
                        if (memory.updatedAt > memory.createdAt + 2000L) {
                            Text(
                                text = "Last edited ${VaultFormatters.formatTimestamp(memory.updatedAt)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoMetricsFamily),
                                color = glass.mutedText,
                                modifier = Modifier.padding(start = 23.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Delete Confirmation Dialog
    if (showDeleteDialog && memory != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.detail_delete_confirm_title)) },
            text = { Text(stringResource(R.string.detail_delete_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete(memory.id)
                    },
                    modifier = Modifier.testTag("detail_confirm_delete_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_confirm_delete),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Full-screen pinch-to-zoom Photo Viewer Lightbox
    fullScreenPhotoPath?.let { path ->
        FullScreenPhotoLightbox(
            filePath = path,
            onDismiss = { fullScreenPhotoPath = null }
        )
    }

    // Native Video Player Dialog
    playingVideoPath?.let { path ->
        FullScreenVideoPlayerDialog(
            filePath = path,
            onDismiss = { playingVideoPath = null }
        )
    }
}

@Composable
private fun VisualMediaPagerSection(
    media: List<MemoryAttachment>,
    mediaStorageManager: MediaStorageManager,
    onOpenPhoto: (String) -> Unit,
    onOpenVideo: (String) -> Unit
) {
    val glass = LocalLiquidGlass.current
    val pagerState = rememberPagerState(pageCount = { media.size })

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .clip(RoundedCornerShape(28.dp))
                .border(1.dp, glass.borderBrush, RoundedCornerShape(28.dp))
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val item = media[page]
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable {
                            if (item.type == AttachmentType.PHOTO) {
                                onOpenPhoto(item.filePath)
                            } else {
                                onOpenVideo(item.filePath)
                            }
                        }
                ) {
                    if (item.type == AttachmentType.PHOTO) {
                        AsyncImage(
                            model = File(item.filePath),
                            contentDescription = item.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        VideoThumbnailView(
                            filePath = item.filePath,
                            mediaStorageManager = mediaStorageManager,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.45f)
                                    )
                                )
                            )
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.6f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (item.type == AttachmentType.PHOTO) "Expand" else "Play Video",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }

            if (media.size > 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${media.size}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoMetricsFamily),
                        color = Color.White
                    )
                }
            }
        }

        if (media.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
            ) {
                repeat(media.size) { index ->
                    val active = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (active) 22.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) MaterialTheme.colorScheme.primary
                                else glass.mutedText.copy(alpha = 0.35f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun FullScreenPhotoLightbox(
    filePath: String,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                        scale = nextScale
                        offset = if (nextScale > 1f) offset + pan else Offset.Zero
                    }
                }
        ) {
            AsyncImage(
                model = File(filePath),
                contentDescription = "Full screen memory photo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )
            LiquidGlassIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Close photo viewer",
                onClick = onDismiss,
                containerColor = Color.Black.copy(alpha = 0.65f),
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(16.dp)
            )
        }
    }
}

@Composable
private fun FullScreenVideoPlayerDialog(
    filePath: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        val controller = MediaController(ctx)
                        controller.setAnchorView(this)
                        setMediaController(controller)
                        setVideoURI(Uri.fromFile(File(filePath)))
                        setOnPreparedListener { mp ->
                            mp.isLooping = false
                            start()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
            )
            LiquidGlassIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Close video player",
                onClick = onDismiss,
                containerColor = Color.Black.copy(alpha = 0.65f),
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(16.dp)
            )
        }
    }
}
