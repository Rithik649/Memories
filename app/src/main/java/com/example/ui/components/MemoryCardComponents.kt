package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.media.AudioPlaybackState
import com.example.data.media.MediaStorageManager
import com.example.data.model.AttachmentType
import com.example.data.model.MemoryAttachment
import com.example.data.model.MemoryCategory
import com.example.data.model.MemoryItem
import com.example.ui.theme.CategoryCreativeDark
import com.example.ui.theme.CategoryCreativeLight
import com.example.ui.theme.CategoryFamilyDark
import com.example.ui.theme.CategoryFamilyLight
import com.example.ui.theme.CategoryGratitudeDark
import com.example.ui.theme.CategoryGratitudeLight
import com.example.ui.theme.CategoryMilestonesDark
import com.example.ui.theme.CategoryMilestonesLight
import com.example.ui.theme.CategoryOtherDark
import com.example.ui.theme.CategoryOtherLight
import com.example.ui.theme.CategoryPersonalDark
import com.example.ui.theme.CategoryPersonalLight
import com.example.ui.theme.CategoryReflectionsDark
import com.example.ui.theme.CategoryReflectionsLight
import com.example.ui.theme.CategoryTravelDark
import com.example.ui.theme.CategoryTravelLight
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.MonoMetricsFamily
import com.example.util.VaultFormatters
import java.io.File

object CategoryVisuals {
    fun icon(category: MemoryCategory): ImageVector = when (category) {
        MemoryCategory.PERSONAL -> Icons.Rounded.Person
        MemoryCategory.TRAVEL -> Icons.Rounded.FlightTakeoff
        MemoryCategory.FAMILY -> Icons.Rounded.Groups
        MemoryCategory.MILESTONES -> Icons.Rounded.EmojiEvents
        MemoryCategory.CREATIVE -> Icons.Rounded.Brush
        MemoryCategory.REFLECTIONS -> Icons.Rounded.Psychology
        MemoryCategory.GRATITUDE -> Icons.Rounded.VolunteerActivism
        MemoryCategory.OTHER -> Icons.Rounded.AutoAwesome
    }

    @Composable
    fun accentColor(category: MemoryCategory): Color {
        val isDark = LocalLiquidGlass.current.isAmoledDark
        return when (category) {
            MemoryCategory.PERSONAL -> if (isDark) CategoryPersonalDark else CategoryPersonalLight
            MemoryCategory.TRAVEL -> if (isDark) CategoryTravelDark else CategoryTravelLight
            MemoryCategory.FAMILY -> if (isDark) CategoryFamilyDark else CategoryFamilyLight
            MemoryCategory.MILESTONES -> if (isDark) CategoryMilestonesDark else CategoryMilestonesLight
            MemoryCategory.CREATIVE -> if (isDark) CategoryCreativeDark else CategoryCreativeLight
            MemoryCategory.REFLECTIONS -> if (isDark) CategoryReflectionsDark else CategoryReflectionsLight
            MemoryCategory.GRATITUDE -> if (isDark) CategoryGratitudeDark else CategoryGratitudeLight
            MemoryCategory.OTHER -> if (isDark) CategoryOtherDark else CategoryOtherLight
        }
    }
}

@Composable
fun CategoryBadge(
    category: MemoryCategory,
    modifier: Modifier = Modifier
) {
    val accent = CategoryVisuals.accentColor(category)
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(accent.copy(alpha = 0.16f), shape)
            .border(0.75.dp, accent.copy(alpha = 0.45f), shape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = CategoryVisuals.icon(category),
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = category.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = accent,
            maxLines = 1
        )
    }
}

@Composable
fun VideoThumbnailView(
    filePath: String,
    mediaStorageManager: MediaStorageManager,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(filePath) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(filePath) {
        bitmap = mediaStorageManager.extractVideoThumbnail(filePath)
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = "Video preview thumbnail",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f))
        )
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Video attachment",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun MemoryGlassCard(
    memory: MemoryItem,
    mediaStorageManager: MediaStorageManager,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val leadVisual = memory.visualMedia.firstOrNull()
    val accent = CategoryVisuals.accentColor(memory.category)

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("memory_card_${memory.id}"),
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (leadVisual != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(0.75.dp, glass.borderMid, RoundedCornerShape(18.dp))
                ) {
                    if (leadVisual.type == AttachmentType.PHOTO) {
                        AsyncImage(
                            model = File(leadVisual.filePath),
                            contentDescription = memory.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        VideoThumbnailView(
                            filePath = leadVisual.filePath,
                            mediaStorageManager = mediaStorageManager,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Bottom gradient scrim for readability of floating media badges
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.55f)
                                    )
                                )
                            )
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CategoryBadge(category = memory.category)
                    }

                    if (memory.attachments.size > 1) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.65f))
                                .border(0.75.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "+${memory.attachments.size - 1} more",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (leadVisual == null) {
                        CategoryBadge(category = memory.category)
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                    Text(
                        text = memory.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = VaultFormatters.formatDateMedium(memory.dateEpochDay),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                AnimatedFavoriteHeart(
                    isFavorite = memory.isFavorite,
                    onToggle = onToggleFavorite,
                    testTag = "favorite_toggle_${memory.id}"
                )
            }

            if (memory.description.isNotBlank()) {
                Text(
                    text = memory.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.mutedText,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (memory.attachments.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (memory.photos.isNotEmpty()) {
                        AttachmentCountBadge(
                            icon = Icons.Rounded.PhotoLibrary,
                            count = memory.photos.size
                        )
                    }
                    if (memory.videos.isNotEmpty()) {
                        AttachmentCountBadge(
                            icon = Icons.Rounded.Videocam,
                            count = memory.videos.size
                        )
                    }
                    if (memory.audios.isNotEmpty()) {
                        AttachmentCountBadge(
                            icon = Icons.Rounded.Mic,
                            count = memory.audios.size
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentCountBadge(
    icon: ImageVector,
    count: Int
) {
    val glass = LocalLiquidGlass.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = glass.mutedText,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall,
            color = glass.mutedText
        )
    }
}

@Composable
fun AudioAttachmentPlayerCard(
    attachment: MemoryAttachment,
    playbackState: AudioPlaybackState,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val isThisActive = playbackState.activeFilePath == attachment.filePath
    val isPlaying = isThisActive && playbackState.isPlaying
    val totalMs = if (isThisActive && playbackState.durationMs > 0L) {
        playbackState.durationMs
    } else {
        attachment.durationMs.coerceAtLeast(1000L)
    }
    val currentPos = if (isThisActive) playbackState.positionMs else 0L

    val pulseTransition = rememberInfiniteTransition(label = "audio_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_pulse"
    )

    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        subtle = !isPlaying,
        elevated = isPlaying,
        accentBorderColor = if (isPlaying) MaterialTheme.colorScheme.primary else null,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiquidGlassIconButton(
                    icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause audio" else "Play audio",
                    onClick = onTogglePlay,
                    tint = MaterialTheme.colorScheme.primary,
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    testTag = "audio_play_${attachment.id}"
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = attachment.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${VaultFormatters.formatDuration(currentPos)} / ${VaultFormatters.formatDuration(totalMs)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoMetricsFamily),
                        color = glass.mutedText
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = if (isPlaying) {
                        MaterialTheme.colorScheme.primary.copy(alpha = pulse)
                    } else {
                        glass.mutedText.copy(alpha = 0.55f)
                    },
                    modifier = Modifier.size(22.dp)
                )
            }

            Slider(
                value = (currentPos.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f),
                onValueChange = { fraction ->
                    if (isThisActive) {
                        onSeek((fraction * totalMs).toLong())
                    }
                },
                enabled = isThisActive,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = glass.dividerColor
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
