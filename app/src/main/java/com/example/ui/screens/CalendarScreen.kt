package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.media.MediaStorageManager
import com.example.data.model.MemoryItem
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPrimaryButton
import com.example.ui.components.MemoryGlassCard
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.MonoMetricsFamily
import com.example.ui.viewmodel.CalendarUiState
import com.example.util.VaultDate
import com.example.util.VaultFormatters
import com.example.util.VaultYearMonth

private val WEEKDAY_LABELS = listOf("S", "M", "T", "W", "T", "F", "S")

@Composable
fun CalendarScreen(
    calendarState: CalendarUiState,
    mediaStorageManager: MediaStorageManager,
    bottomContentPadding: PaddingValues,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToToday: () -> Unit,
    onSelectDate: (VaultDate) -> Unit,
    onAddMemoryForDate: (Long) -> Unit,
    onOpenMemory: (Long) -> Unit,
    onToggleFavorite: (MemoryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val today = VaultDate.today()

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 740.dp

        if (isWide) {
            // Adaptive two-pane layout for tablets and foldables
            Row(
                modifier = Modifier
                    .widthIn(max = 1040.dp)
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CalendarHeader(
                        currentMonth = calendarState.currentMonth,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth,
                        onJumpToToday = onJumpToToday
                    )
                    MonthlyCalendarGridCard(
                        month = calendarState.currentMonth,
                        selectedDate = calendarState.selectedDate,
                        today = today,
                        memoriesByEpochDay = calendarState.memoriesByEpochDay,
                        onSelectDate = onSelectDate
                    )
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "selected_day_header") {
                        SelectedDayHeader(
                            selectedDate = calendarState.selectedDate,
                            count = calendarState.selectedDateMemories.size,
                            onAddForDate = { onAddMemoryForDate(calendarState.selectedDate.toEpochDay()) }
                        )
                    }
                    if (calendarState.selectedDateMemories.isEmpty()) {
                        item(key = "day_empty") {
                            EmptyDayCard(
                                onAddForDate = { onAddMemoryForDate(calendarState.selectedDate.toEpochDay()) }
                            )
                        }
                    } else {
                        items(calendarState.selectedDateMemories, key = { it.id }) { memory ->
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
        } else {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .testTag("calendar_screen_list"),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 12.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item(key = "calendar_header") {
                    CalendarHeader(
                        currentMonth = calendarState.currentMonth,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth,
                        onJumpToToday = onJumpToToday
                    )
                }

                item(key = "calendar_grid") {
                    MonthlyCalendarGridCard(
                        month = calendarState.currentMonth,
                        selectedDate = calendarState.selectedDate,
                        today = today,
                        memoriesByEpochDay = calendarState.memoriesByEpochDay,
                        onSelectDate = onSelectDate
                    )
                }

                item(key = "selected_day_header") {
                    SelectedDayHeader(
                        selectedDate = calendarState.selectedDate,
                        count = calendarState.selectedDateMemories.size,
                        onAddForDate = { onAddMemoryForDate(calendarState.selectedDate.toEpochDay()) }
                    )
                }

                if (calendarState.selectedDateMemories.isEmpty()) {
                    item(key = "empty_day") {
                        EmptyDayCard(
                            onAddForDate = { onAddMemoryForDate(calendarState.selectedDate.toEpochDay()) }
                        )
                    }
                } else {
                    items(calendarState.selectedDateMemories, key = { it.id }) { memory ->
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
private fun CalendarHeader(
    currentMonth: VaultYearMonth,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToToday: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = stringResource(R.string.nav_calendar),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            AnimatedContent(
                targetState = currentMonth,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "calendar_month_title"
            ) { ym ->
                Text(
                    text = VaultFormatters.formatYearMonth(ym),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TextButton(
                onClick = onJumpToToday,
                modifier = Modifier.testTag("calendar_today_button")
            ) {
                Text(
                    text = stringResource(R.string.calendar_today),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            LiquidGlassIconButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "Previous month",
                onClick = onPreviousMonth,
                testTag = "calendar_prev_month"
            )
            LiquidGlassIconButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Next month",
                onClick = onNextMonth,
                testTag = "calendar_next_month"
            )
        }
    }
}

@Composable
private fun MonthlyCalendarGridCard(
    month: VaultYearMonth,
    selectedDate: VaultDate,
    today: VaultDate,
    memoriesByEpochDay: Map<Long, List<MemoryItem>>,
    onSelectDate: (VaultDate) -> Unit
) {
    val glass = LocalLiquidGlass.current
    val daysInMonth = month.daysInMonth()
    val leadingBlanks = month.firstDayOfWeekOffset()
    val totalCells = leadingBlanks + daysInMonth
    val rows = (totalCells + 6) / 7

    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Weekday labels
            Row(modifier = Modifier.fillMaxWidth()) {
                WEEKDAY_LABELS.forEach { day ->
                    Text(
                        text = day,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = glass.mutedText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Month day grid
            for (rowIndex in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (colIndex in 0..6) {
                        val cellIndex = rowIndex * 7 + colIndex
                        val dayNumber = cellIndex - leadingBlanks + 1
                        if (dayNumber in 1..daysInMonth) {
                            val cellDate = month.atDay(dayNumber)
                            val dayMemories = memoriesByEpochDay[cellDate.toEpochDay()].orEmpty()
                            val isSelected = cellDate == selectedDate
                            val isToday = cellDate == today

                            CalendarDayCell(
                                dayNumber = dayNumber,
                                isSelected = isSelected,
                                isToday = isToday,
                                memoryCount = dayMemories.size,
                                hasFavorite = dayMemories.any { it.isFavorite },
                                onClick = { onSelectDate(cellDate) },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    isSelected: Boolean,
    isToday: Boolean,
    memoryCount: Int,
    hasFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val bgColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.primary
            memoryCount > 0 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            else -> Color.Transparent
        },
        label = "cal_day_bg"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.onPrimary
            isToday -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurface
        },
        label = "cal_day_text"
    )
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .aspectRatio(0.95f)
            .clip(shape)
            .background(bgColor, shape)
            .then(
                if (isToday && !isSelected) {
                    Modifier.border(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), shape)
                } else if (memoryCount > 0 && !isSelected) {
                    Modifier.border(0.75.dp, glass.borderMid, shape)
                } else Modifier
            )
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("calendar_day_$dayNumber"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = dayNumber.toString(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = MonoMetricsFamily,
                    fontWeight = if (isSelected || isToday || memoryCount > 0) FontWeight.Bold else FontWeight.Normal
                ),
                color = textColor
            )
            if (memoryCount > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    val dotCount = memoryCount.coerceAtMost(3)
                    repeat(dotCount) { idx ->
                        val dotColor = when {
                            isSelected -> MaterialTheme.colorScheme.onPrimary
                            idx == 0 && hasFavorite -> glass.favoriteAccent
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(5.dp))
            }
        }
    }
}

@Composable
private fun SelectedDayHeader(
    selectedDate: VaultDate,
    count: Int,
    onAddForDate: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = VaultFormatters.formatDateFull(selectedDate.toEpochDay()),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = when (count) {
                    0 -> "No entries yet"
                    1 -> "1 memory preserved"
                    else -> "$count memories preserved"
                },
                style = MaterialTheme.typography.labelSmall,
                color = glass.mutedText
            )
        }
        LiquidGlassIconButton(
            icon = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.calendar_add_for_date),
            onClick = onAddForDate,
            tint = MaterialTheme.colorScheme.primary,
            testTag = "calendar_add_for_date_button"
        )
    }
}

@Composable
private fun EmptyDayCard(
    onAddForDate: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        subtle = true,
        contentPadding = PaddingValues(22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.EventNote,
                contentDescription = null,
                tint = glass.mutedText,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = stringResource(R.string.calendar_no_memories_day),
                style = MaterialTheme.typography.bodyMedium,
                color = glass.mutedText,
                textAlign = TextAlign.Center
            )
            LiquidGlassPrimaryButton(
                text = stringResource(R.string.calendar_add_for_date),
                icon = Icons.Rounded.Add,
                onClick = onAddForDate,
                testTag = "calendar_empty_add_button"
            )
        }
    }
}
