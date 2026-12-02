package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.media.MediaStorageManager
import com.example.data.model.AttachmentType
import com.example.data.model.MemoryItem
import com.example.data.model.VaultStats
import com.example.ui.components.CategoryBadge
import com.example.ui.components.CategoryVisuals
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPrimaryButton
import com.example.ui.components.MemoryGlassCard
import com.example.ui.components.VideoThumbnailView
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.MonoMetricsFamily
import com.example.util.VaultFormatters
import java.io.File

@Composable
fun HomeScreen(
    stats: VaultStats,
    favoriteMemories: List<MemoryItem>,
    recentMemories: List<MemoryItem>,
    isPinEnabled: Boolean,
    mediaStorageManager: MediaStorageManager,
    bottomContentPadding: PaddingValues,
    onAddMemory: () -> Unit,
    onOpenMemory: (Long) -> Unit,
    onToggleFavorite: (MemoryItem) -> Unit,
    onOpenAllMemories: (favoritesOnly: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .testTag("home_screen_list"),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Liquid Glass Hero Welcome Dashboard
            item(key = "hero_banner") {
                HomeHeroBanner(
                    isPinEnabled = isPinEnabled,
                    onAddMemory = onAddMemory
                )
            }

            // 2. Vault Stats Bento Grid
            item(key = "vault_stats") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatGlassTile(
                        title = stringResource(R.string.home_total_memories),
                        value = stats.totalMemories.toString(),
                        icon = Icons.Rounded.CollectionsBookmark,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = { onOpenAllMemories(false) },
                        testTag = "stat_total_memories",
                        modifier = Modifier.weight(1f)
                    )
                    StatGlassTile(
                        title = stringResource(R.string.home_favourite_memories),
                        value = stats.favoriteMemories.toString(),
                        icon = Icons.Rounded.Favorite,
                        accent = glass.favoriteAccent,
                        onClick = { onOpenAllMemories(true) },
                        testTag = "stat_favorite_memories",
                        modifier = Modifier.weight(1f)
                    )
                    StatGlassTile(
                        title = stringResource(R.string.home_media_items),
                        value = stats.totalAttachments.toString(),
                        icon = Icons.Rounded.PermMedia,
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = { onOpenAllMemories(false) },
                        testTag = "stat_media_files",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. Empty Vault Welcome State (zero dummy data)
            if (stats.totalMemories == 0) {
                item(key = "empty_vault") {
                    EmptyVaultWelcomeCard(onAddMemory = onAddMemory)
                }
            } else {
                // 4. Favourite Keepsakes Carousel
                if (favoriteMemories.isNotEmpty()) {
                    item(key = "favourites_header") {
                        SectionHeaderRow(
                            title = stringResource(R.string.home_section_favourites),
                            actionLabel = "See all",
                            onAction = { onOpenAllMemories(true) }
                        )
                    }
                    item(key = "favourites_carousel") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp)
                        ) {
                            items(favoriteMemories.take(10), key = { "fav_${it.id}" }) { memory ->
                                FavoriteSpotlightCard(
                                    memory = memory,
                                    mediaStorageManager = mediaStorageManager,
                                    onClick = { onOpenMemory(memory.id) }
                                )
                            }
                        }
                    }
                }

                // 5. Recently Added Memories
                item(key = "recent_header") {
                    SectionHeaderRow(
                        title = stringResource(R.string.home_section_recent),
                        actionLabel = "Browse all",
                        onAction = { onOpenAllMemories(false) }
                    )
                }

                items(recentMemories, key = { "recent_${it.id}" }) { memory ->
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn() + slideInVertically { it / 6 }
                    ) {
                        MemoryGlassCard(
                            memory = memory,
                            mediaStorageManager = mediaStorageManager,
                            onClick = { onOpenMemory(memory.id) },
                            onToggleFavorite = { onToggleFavorite(memory) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeroBanner(
    isPinEnabled: Boolean,
    onAddMemory: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val shape = RoundedCornerShape(30.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(glass.glassElevatedFill, shape)
            .border(width = 1.dp, brush = glass.borderBrush, shape = shape)
    ) {
        // Liquid glass refractive hero art
        Image(
            painter = painterResource(id = R.drawable.img_vault_hero_dark_1796189051619),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .alpha(if (glass.isAmoledDark) 0.58f else 0.16f)
        )

        // Adaptive readability scrim
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (glass.isAmoledDark) {
                            listOf(
                                Color(0x55000000),
                                Color(0xAA05070D),
                                Color(0xE6080B12)
                            )
                        } else {
                            listOf(
                                Color(0x88FFFFFF),
                                Color(0xCCFFFFFF),
                                Color(0xEBF4F7FC)
                            )
                        }
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = VaultFormatters.timeOfDayGreeting().uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(glass.glassSubtleFill)
                        .border(0.75.dp, glass.borderMid, RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (isPinEnabled) Icons.Rounded.Lock else Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (isPinEnabled) "PIN Protected" else "Private Vault",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.mutedText
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            LiquidGlassPrimaryButton(
                text = stringResource(R.string.home_add_memory),
                icon = Icons.Rounded.Add,
                onClick = onAddMemory,
                testTag = "home_add_memory_button",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun StatGlassTile(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    LiquidGlassCard(
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .border(0.75.dp, accent.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = MonoMetricsFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily
                ),
                color = glass.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyVaultWelcomeCard(
    onAddMemory: () -> Unit
) {
    val glass = LocalLiquidGlass.current

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_empty_vault_card"),
        shape = RoundedCornerShape(28.dp),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .clip(CircleShape)
                    .border(1.dp, glass.borderBrush, CircleShape)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_vault_1796189053590),
                    contentDescription = "Empty Keepsake vault crystal",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Text(
                text = stringResource(R.string.home_empty_title),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.home_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = glass.mutedText,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            LiquidGlassPrimaryButton(
                text = stringResource(R.string.home_capture_first),
                icon = Icons.Rounded.AutoAwesome,
                onClick = onAddMemory,
                testTag = "home_capture_first_button"
            )
        }
    }
}

@Composable
private fun FavoriteSpotlightCard(
    memory: MemoryItem,
    mediaStorageManager: MediaStorageManager,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val leadVisual = memory.visualMedia.firstOrNull()
    val accent = CategoryVisuals.accentColor(memory.category)

    LiquidGlassCard(
        modifier = Modifier
            .width(236.dp)
            .testTag("home_fav_card_${memory.id}"),
        shape = RoundedCornerShape(24.dp),
        accentBorderColor = glass.favoriteAccent.copy(alpha = 0.7f),
        contentPadding = PaddingValues(12.dp),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (leadVisual != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .clip(RoundedCornerShape(16.dp))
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
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Favourite",
                            tint = glass.favoriteAccent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    accent.copy(alpha = 0.25f),
                                    glass.favoriteAccent.copy(alpha = 0.16f)
                                )
                            )
                        )
                        .padding(12.dp)
                ) {
                    CategoryBadge(
                        category = memory.category,
                        modifier = Modifier.align(Alignment.TopStart)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Favourite",
                        tint = glass.favoriteAccent,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(18.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = memory.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = VaultFormatters.formatDateMedium(memory.dateEpochDay),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        TextButton(onClick = onAction) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
