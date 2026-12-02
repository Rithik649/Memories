package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.media.MediaStorageManager
import com.example.data.model.MemoryCategory
import com.example.data.model.MemoryItem
import com.example.data.model.MemorySortOrder
import com.example.ui.components.CategoryVisuals
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPrimaryButton
import com.example.ui.components.MemoryGlassCard
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.MonoMetricsFamily
import com.example.ui.viewmodel.MemoriesFilterState

@Composable
fun MemoriesScreen(
    memories: List<MemoryItem>,
    totalVaultCount: Int,
    filterState: MemoriesFilterState,
    mediaStorageManager: MediaStorageManager,
    bottomContentPadding: PaddingValues,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelected: (MemoryCategory?) -> Unit,
    onFavoritesOnlyChange: (Boolean) -> Unit,
    onSortOrderChange: (MemorySortOrder) -> Unit,
    onClearFilters: () -> Unit,
    onAddMemory: () -> Unit,
    onOpenMemory: (Long) -> Unit,
    onToggleFavorite: (MemoryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    var sortMenuExpanded by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 680.dp

        Column(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxSize()
        ) {
            // Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.nav_memories),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${memories.size} of $totalVaultCount saved",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoMetricsFamily),
                        color = glass.mutedText
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        LiquidGlassIconButton(
                            icon = Icons.Rounded.Sort,
                            contentDescription = "Sort memories",
                            onClick = { sortMenuExpanded = true },
                            testTag = "memories_sort_button"
                        )
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            MemorySortOrder.entries.forEach { order ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = order.label,
                                            color = if (filterState.sortOrder == order) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    },
                                    onClick = {
                                        onSortOrderChange(order)
                                        sortMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    LiquidGlassIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.home_add_memory),
                        onClick = onAddMemory,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.primary,
                        testTag = "memories_add_button"
                    )
                }
            }

            // Liquid Glass Search Bar
            val searchShape = RoundedCornerShape(20.dp)
            OutlinedTextField(
                value = filterState.searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(searchShape)
                    .background(glass.glassFill, searchShape)
                    .border(1.dp, glass.borderBrush, searchShape)
                    .testTag("memories_search_input"),
                placeholder = {
                    Text(
                        text = stringResource(R.string.memories_search_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.mutedText
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (filterState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = glass.mutedText
                            )
                        }
                    }
                },
                singleLine = true,
                shape = searchShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    cursorColor = MaterialTheme.colorScheme.primary,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Filter Chips Row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "chip_all") {
                    LiquidGlassChip(
                        label = stringResource(R.string.memories_filter_all),
                        selected = filterState.selectedCategory == null && !filterState.favoritesOnly,
                        onClick = {
                            onCategorySelected(null)
                            onFavoritesOnlyChange(false)
                        },
                        testTag = "filter_chip_all"
                    )
                }
                item(key = "chip_favs") {
                    LiquidGlassChip(
                        label = stringResource(R.string.memories_filter_favourites),
                        selected = filterState.favoritesOnly,
                        onClick = { onFavoritesOnlyChange(!filterState.favoritesOnly) },
                        icon = Icons.Rounded.Favorite,
                        accentColor = glass.favoriteAccent,
                        testTag = "filter_chip_favourites"
                    )
                }
                items(MemoryCategory.entries, key = { "cat_${it.name}" }) { category ->
                    LiquidGlassChip(
                        label = category.label,
                        selected = filterState.selectedCategory == category,
                        onClick = {
                            if (filterState.selectedCategory == category) {
                                onCategorySelected(null)
                            } else {
                                onCategorySelected(category)
                            }
                        },
                        icon = CategoryVisuals.icon(category),
                        accentColor = CategoryVisuals.accentColor(category),
                        testTag = "filter_chip_${category.name.lowercase()}"
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Memories List / Responsive Grid
            if (memories.isEmpty()) {
                val hasActiveFilters = filterState.searchQuery.isNotBlank() ||
                    filterState.selectedCategory != null ||
                    filterState.favoritesOnly

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = 20.dp,
                            end = 20.dp,
                            bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp),
                        contentPadding = PaddingValues(28.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (hasActiveFilters) Icons.Rounded.SearchOff else Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = if (hasActiveFilters) {
                                    stringResource(R.string.memories_empty_search)
                                } else {
                                    stringResource(R.string.memories_empty_vault)
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            if (hasActiveFilters) {
                                TextButton(onClick = onClearFilters) {
                                    Text("Reset Filters")
                                }
                            } else {
                                Text(
                                    text = "Tap below to preserve your first photo, voice note, or story.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.mutedText,
                                    textAlign = TextAlign.Center
                                )
                                LiquidGlassPrimaryButton(
                                    text = stringResource(R.string.home_add_memory),
                                    icon = Icons.Rounded.Add,
                                    onClick = onAddMemory,
                                    testTag = "memories_empty_add_button"
                                )
                            }
                        }
                    }
                }
            } else if (isWide) {
                val rows = remember(memories) { memories.chunked(2) }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("memories_list"),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 4.dp,
                        bottom = bottomContentPadding.calculateBottomPadding() + 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(rows, key = { row -> row.joinToString("_") { it.id.toString() } }) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            pair.forEach { memory ->
                                MemoryGlassCard(
                                    memory = memory,
                                    mediaStorageManager = mediaStorageManager,
                                    onClick = { onOpenMemory(memory.id) },
                                    onToggleFavorite = { onToggleFavorite(memory) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("memories_list"),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 4.dp,
                        bottom = bottomContentPadding.calculateBottomPadding() + 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(memories, key = { it.id }) { memory ->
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
