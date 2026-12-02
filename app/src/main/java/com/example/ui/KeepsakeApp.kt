package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.model.MemoryItem
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassBottomNavBar
import com.example.ui.components.LiquidGlassNavRail
import com.example.ui.components.NavDestinationItem
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MemoriesScreen
import com.example.ui.screens.MemoryDetailScreen
import com.example.ui.screens.MemoryEditorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VaultLockScreen
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.viewmodel.VaultViewModel

object KeepsakeRoutes {
    const val HOME = "home"
    const val MEMORIES = "memories"
    const val CALENDAR = "calendar"
    const val SETTINGS = "settings"
    const val MEMORY_DETAIL = "memory_detail/{memoryId}"
    const val MEMORY_EDITOR = "memory_editor?memoryId={memoryId}&dateEpochDay={dateEpochDay}"

    fun detail(memoryId: Long): String = "memory_detail/$memoryId"

    fun editor(memoryId: Long = -1L, dateEpochDay: Long = -1L): String =
        "memory_editor?memoryId=$memoryId&dateEpochDay=$dateEpochDay"
}

@Composable
fun KeepsakeApp(
    viewModel: VaultViewModel,
    onRequestBiometricUnlock: () -> Unit
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val stats by viewModel.vaultStats.collectAsStateWithLifecycle()
    val allMemories by viewModel.allMemories.collectAsStateWithLifecycle()
    val favoriteMemories by viewModel.favoriteMemories.collectAsStateWithLifecycle()
    val recentMemories by viewModel.recentMemories.collectAsStateWithLifecycle()
    val filteredMemories by viewModel.filteredMemories.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val calendarState by viewModel.calendarState.collectAsStateWithLifecycle()
    val audioState by viewModel.audioPlayer.state.collectAsStateWithLifecycle()
    val isVaultLocked by viewModel.isVaultLocked.collectAsStateWithLifecycle()
    val backupBusy by viewModel.backupBusy.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg.text)
        }
    }

    LaunchedEffect(audioState.error) {
        audioState.error?.let { snackbarHostState.showSnackbar(it) }
    }

    val navItems = listOf(
        NavDestinationItem(
            route = KeepsakeRoutes.HOME,
            label = stringResource(R.string.nav_home),
            selectedIcon = Icons.Filled.Home,
            unselectedIcon = Icons.Outlined.Home,
            testTag = "nav_tab_home"
        ),
        NavDestinationItem(
            route = KeepsakeRoutes.MEMORIES,
            label = stringResource(R.string.nav_memories),
            selectedIcon = Icons.Filled.CollectionsBookmark,
            unselectedIcon = Icons.Outlined.CollectionsBookmark,
            testTag = "nav_tab_memories"
        ),
        NavDestinationItem(
            route = KeepsakeRoutes.CALENDAR,
            label = stringResource(R.string.nav_calendar),
            selectedIcon = Icons.Filled.CalendarMonth,
            unselectedIcon = Icons.Outlined.CalendarMonth,
            testTag = "nav_tab_calendar"
        ),
        NavDestinationItem(
            route = KeepsakeRoutes.SETTINGS,
            label = stringResource(R.string.nav_settings),
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            testTag = "nav_tab_settings"
        )
    )

    val topLevelRoutes = remember {
        setOf(
            KeepsakeRoutes.HOME,
            KeepsakeRoutes.MEMORIES,
            KeepsakeRoutes.CALENDAR,
            KeepsakeRoutes.SETTINGS
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in topLevelRoutes

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LiquidGlassBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 700.dp
            val bottomContentPadding = if (showTopLevelNav && !useNavRail) {
                PaddingValues(bottom = 104.dp)
            } else {
                PaddingValues(bottom = 24.dp)
            }

            Row(modifier = Modifier.fillMaxSize()) {
                if (showTopLevelNav && useNavRail) {
                    LiquidGlassNavRail(
                        items = navItems,
                        currentRoute = currentRoute,
                        onSelect = ::navigateTopLevel,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = KeepsakeRoutes.HOME,
                        enterTransition = { fadeIn(tween(240)) },
                        exitTransition = { fadeOut(tween(180)) },
                        popEnterTransition = { fadeIn(tween(220)) },
                        popExitTransition = { fadeOut(tween(180)) },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(KeepsakeRoutes.HOME) {
                            Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
                                HomeScreen(
                                    stats = stats,
                                    favoriteMemories = favoriteMemories,
                                    recentMemories = recentMemories,
                                    isPinEnabled = settings.pinLockEnabled,
                                    mediaStorageManager = viewModel.mediaStorageManager,
                                    bottomContentPadding = bottomContentPadding,
                                    onAddMemory = { navController.navigate(KeepsakeRoutes.editor()) },
                                    onOpenMemory = { id -> navController.navigate(KeepsakeRoutes.detail(id)) },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onOpenAllMemories = { favOnly ->
                                        viewModel.clearFilters()
                                        if (favOnly) viewModel.setFavoritesOnly(true)
                                        navigateTopLevel(KeepsakeRoutes.MEMORIES)
                                    }
                                )
                            }
                        }

                        composable(KeepsakeRoutes.MEMORIES) {
                            Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
                                MemoriesScreen(
                                    memories = filteredMemories,
                                    totalVaultCount = allMemories.size,
                                    filterState = filterState,
                                    mediaStorageManager = viewModel.mediaStorageManager,
                                    bottomContentPadding = bottomContentPadding,
                                    onSearchQueryChange = viewModel::setSearchQuery,
                                    onCategorySelected = viewModel::setSelectedCategory,
                                    onFavoritesOnlyChange = viewModel::setFavoritesOnly,
                                    onSortOrderChange = viewModel::setSortOrder,
                                    onClearFilters = viewModel::clearFilters,
                                    onAddMemory = { navController.navigate(KeepsakeRoutes.editor()) },
                                    onOpenMemory = { id -> navController.navigate(KeepsakeRoutes.detail(id)) },
                                    onToggleFavorite = viewModel::toggleFavorite
                                )
                            }
                        }

                        composable(KeepsakeRoutes.CALENDAR) {
                            Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
                                CalendarScreen(
                                    calendarState = calendarState,
                                    mediaStorageManager = viewModel.mediaStorageManager,
                                    bottomContentPadding = bottomContentPadding,
                                    onPreviousMonth = viewModel::previousCalendarMonth,
                                    onNextMonth = viewModel::nextCalendarMonth,
                                    onJumpToToday = viewModel::jumpCalendarToToday,
                                    onSelectDate = viewModel::selectCalendarDate,
                                    onAddMemoryForDate = { epochDay ->
                                        navController.navigate(KeepsakeRoutes.editor(dateEpochDay = epochDay))
                                    },
                                    onOpenMemory = { id -> navController.navigate(KeepsakeRoutes.detail(id)) },
                                    onToggleFavorite = viewModel::toggleFavorite
                                )
                            }
                        }

                        composable(KeepsakeRoutes.SETTINGS) {
                            Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
                                SettingsScreen(
                                    settings = settings,
                                    stats = stats,
                                    backupBusy = backupBusy,
                                    bottomContentPadding = bottomContentPadding,
                                    onThemeModeChange = viewModel::setThemeMode,
                                    onSavePin = viewModel::enableOrUpdatePin,
                                    onDisablePin = viewModel::disablePin,
                                    onVerifyPin = viewModel::verifyPin,
                                    onBiometricChange = viewModel::setBiometricEnabled,
                                    onLockOnBackgroundChange = viewModel::setLockOnBackground,
                                    onScreenshotProtectionChange = viewModel::setScreenshotProtection,
                                    onCreateZipBackup = viewModel::createZipBackup,
                                    onRestoreZipBackup = viewModel::restoreZipBackup,
                                    onExportJson = viewModel::exportJson,
                                    onImportJson = viewModel::importJson
                                )
                            }
                        }

                        composable(
                            route = KeepsakeRoutes.MEMORY_DETAIL,
                            arguments = listOf(navArgument("memoryId") { type = NavType.LongType }),
                            enterTransition = { slideInHorizontally(tween(260)) { it / 4 } + fadeIn(tween(240)) },
                            exitTransition = { fadeOut(tween(180)) },
                            popEnterTransition = { fadeIn(tween(200)) },
                            popExitTransition = { slideOutHorizontally(tween(220)) { it / 4 } + fadeOut(tween(180)) }
                        ) { entry ->
                            val memoryId = entry.arguments?.getLong("memoryId") ?: -1L
                            val memory by viewModel.observeMemoryById(memoryId)
                                .collectAsStateWithLifecycle(initialValue = null)

                            MemoryDetailScreen(
                                memory = memory,
                                mediaStorageManager = viewModel.mediaStorageManager,
                                audioPlaybackState = audioState,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onEdit = { id -> navController.navigate(KeepsakeRoutes.editor(memoryId = id)) },
                                onDelete = { id ->
                                    viewModel.deleteMemory(id) {
                                        navController.popBackStack()
                                    }
                                },
                                onToggleAudioPlayback = viewModel::toggleAudioPlayback,
                                onSeekAudio = viewModel::seekAudio,
                                onStopAudio = viewModel::stopAudioPlayback,
                                onShowMessage = viewModel::emitMessage,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = KeepsakeRoutes.MEMORY_EDITOR,
                            arguments = listOf(
                                navArgument("memoryId") {
                                    type = NavType.LongType
                                    defaultValue = -1L
                                },
                                navArgument("dateEpochDay") {
                                    type = NavType.LongType
                                    defaultValue = -1L
                                }
                            ),
                            enterTransition = { slideInHorizontally(tween(260)) { it / 4 } + fadeIn(tween(240)) },
                            exitTransition = { fadeOut(tween(180)) },
                            popExitTransition = { slideOutHorizontally(tween(220)) { it / 4 } + fadeOut(tween(180)) }
                        ) { entry ->
                            val memoryId = entry.arguments?.getLong("memoryId") ?: -1L
                            val dateArg = entry.arguments?.getLong("dateEpochDay") ?: -1L
                            var loadedMemory by remember(memoryId) { mutableStateOf<MemoryItem?>(null) }
                            var isReady by remember(memoryId) { mutableStateOf(memoryId <= 0L) }

                            LaunchedEffect(memoryId) {
                                if (memoryId > 0L) {
                                    loadedMemory = viewModel.getMemoryOnce(memoryId)
                                    isReady = true
                                }
                            }

                            if (isReady) {
                                MemoryEditorScreen(
                                    existingMemory = loadedMemory,
                                    initialDateEpochDay = dateArg.takeIf { it >= 0L },
                                    mediaStorageManager = viewModel.mediaStorageManager,
                                    audioPlaybackState = audioState,
                                    onToggleAudioPlayback = viewModel::toggleAudioPlayback,
                                    onSeekAudio = viewModel::seekAudio,
                                    onStopAudio = viewModel::stopAudioPlayback,
                                    onSave = { existingId, title, desc, epochDay, category, fav, atts ->
                                        viewModel.saveMemory(
                                            existingId = existingId,
                                            title = title,
                                            description = desc,
                                            dateEpochDay = epochDay,
                                            category = category,
                                            isFavorite = fav,
                                            attachments = atts
                                        ) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onShowMessage = viewModel::emitMessage,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }

                    // Floating Liquid Glass Bottom Nav Bar (Compact / Phone layouts)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showTopLevelNav && !useNavRail,
                        enter = fadeIn(tween(200)),
                        exit = fadeOut(tween(150)),
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        LiquidGlassBottomNavBar(
                            items = navItems,
                            currentRoute = currentRoute,
                            onSelect = ::navigateTopLevel
                        )
                    }

                    // Liquid Glass Snackbar Host
                    val glass = LocalLiquidGlass.current
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                bottom = if (showTopLevelNav && !useNavRail) 96.dp else 20.dp,
                                start = 16.dp,
                                end = 16.dp
                            )
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = RoundedCornerShape(18.dp),
                            containerColor = glass.glassElevatedFill,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            actionColor = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Full-Screen Vault Lock Overlay when PIN lock is active
            AnimatedVisibility(
                visible = isVaultLocked,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(220))
            ) {
                VaultLockScreen(
                    biometricEnabled = settings.biometricEnabled,
                    onVerifyPin = viewModel::verifyPin,
                    onRequestBiometric = onRequestBiometricUnlock
                )
            }
        }
    }
}
