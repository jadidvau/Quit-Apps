package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.CravingRescueSheet
import com.example.ui.components.LogCigaretteSheet
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.HealthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.QSTheme
import com.example.ui.theme.QuitSmokeTheme
import com.example.ui.viewmodel.MainViewModel

enum class QuitSmokeTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", Icons.Rounded.Home, Icons.Outlined.Home),
    HEALTH("health", Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder),
    ANALYTICS("analytics", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    SETTINGS("settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as QuitSmokeApp
        val factory = MainViewModel.Factory(app, app.container.repository)

        setContent {
            val viewModel: MainViewModel = viewModel(factory = factory)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val strings = remember(state.prefs.language) { stringsFor(state.prefs.language) }

            QuitSmokeTheme(themeMode = state.prefs.themeMode) {
                CompositionLocalProvider(LocalAppStrings provides strings) {
                    QuitSmokeRoot(viewModel = viewModel, state = state)
                }
            }
        }
    }
}

@Composable
private fun QuitSmokeRoot(
    viewModel: MainViewModel,
    state: com.example.ui.viewmodel.QuitSmokeUiState
) {
    val s = LocalAppStrings.current
    var currentTab by remember { mutableStateOf(QuitSmokeTab.HOME) }
    var showLogSheet by remember { mutableStateOf(false) }
    var showCravingSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val tabLabel: (QuitSmokeTab) -> String = { tab ->
        when (tab) {
            QuitSmokeTab.HOME -> s.navHome
            QuitSmokeTab.HEALTH -> s.navHealth
            QuitSmokeTab.ANALYTICS -> s.navAnalytics
            QuitSmokeTab.SETTINGS -> s.navSettings
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.dp, Color.Transparent)
                    ) {
                        Box {
                            HorizontalDivider(thickness = 1.dp, color = QSTheme.colors.border)
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                QuitSmokeTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        modifier = Modifier.testTag("nav_${tab.route}"),
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tabLabel(tab)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tabLabel(tab),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = QSTheme.colors.emerald,
                                            selectedTextColor = QSTheme.colors.emerald,
                                            indicatorColor = QSTheme.colors.emeraldTint,
                                            unselectedIconColor = QSTheme.colors.mutedInk,
                                            unselectedTextColor = QSTheme.colors.mutedInk
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        QuitSmokeTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                modifier = Modifier.testTag("rail_${tab.route}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel(tab),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = QSTheme.colors.emerald,
                                    selectedTextColor = QSTheme.colors.emerald,
                                    indicatorColor = QSTheme.colors.emeraldTint,
                                    unselectedIconColor = QSTheme.colors.mutedInk,
                                    unselectedTextColor = QSTheme.colors.mutedInk
                                )
                            )
                        }
                    }
                    VerticalDivider(thickness = 1.dp, color = QSTheme.colors.border)
                }

                Crossfade(
                    targetState = currentTab,
                    animationSpec = tween(220),
                    modifier = Modifier.weight(1f),
                    label = "tab_crossfade"
                ) { tab ->
                    when (tab) {
                        QuitSmokeTab.HOME -> HomeScreen(
                            state = state,
                            onOpenLogSlip = { showLogSheet = true },
                            onOpenCravingRescue = { showCravingSheet = true },
                            onGentleReset = { viewModel.gentleResetStreak() },
                            onToggleTipBookmark = { viewModel.toggleTipBookmark(it) },
                            onSaveGoal = { title, amount -> viewModel.setSavingsGoal(title, amount) },
                            onDeleteSlip = { viewModel.deleteSmokeLog(it) }
                        )
                        QuitSmokeTab.HEALTH -> HealthScreen(
                            state = state,
                            onToggleTipBookmark = { viewModel.toggleTipBookmark(it) }
                        )
                        QuitSmokeTab.ANALYTICS -> AnalyticsScreen(state = state)
                        QuitSmokeTab.SETTINGS -> SettingsScreen(
                            state = state,
                            onSelectBrand = { viewModel.selectDefaultBrand(it) },
                            onAddBrand = { name, tier, price, pack ->
                                viewModel.addCustomBrand(name, tier, price, pack)
                            },
                            onUpdateBrand = { viewModel.updateBrand(it) },
                            onDeleteBrand = { viewModel.deleteBrand(it) },
                            onBaselineChanged = { viewModel.setDailyBaselineSticks(it) },
                            onQuitStartChanged = { viewModel.setQuitStartMs(it) },
                            onThemeChanged = { viewModel.setThemeMode(it) },
                            onLanguageChanged = { viewModel.setLanguage(it) },
                            onHapticsChanged = { viewModel.setHapticsEnabled(it) },
                            onMorningReminderChanged = { viewModel.setMorningReminder(it) },
                            onEveningReminderChanged = { viewModel.setEveningReminder(it) },
                            onExportJson = { viewModel.exportBackupJson() },
                            onImportJson = { json, ok, err -> viewModel.importBackupJson(json, ok, err) },
                            onCheckUpdates = { viewModel.checkForUpdates() },
                            onOpenUpdateDialog = { viewModel.reopenUpdateDialog() },
                            onDismissUpdateDialog = { viewModel.dismissUpdateDialog() },
                            onDownloadUpdate = { viewModel.downloadAndInstallUpdate() },
                            onInstallUpdate = { viewModel.installDownloadedApk() },
                            onToast = { viewModel.showToast(it) }
                        )
                    }
                }
            }
        }
    }

    if (showLogSheet) {
        LogCigaretteSheet(
            brands = state.brands,
            defaultBrand = state.selectedBrand,
            onDismiss = { showLogSheet = false },
            onConfirm = { brand, qty, note ->
                showLogSheet = false
                viewModel.logCigarette(brand, qty, note)
                viewModel.showToast(s.slipLoggedMsg)
            }
        )
    }

    if (showCravingSheet) {
        CravingRescueSheet(
            hapticsEnabled = state.prefs.hapticFeedbackEnabled,
            onDismiss = { showCravingSheet = false },
            onBeatCraving = {
                showCravingSheet = false
                viewModel.recordCravingVictory()
                viewModel.showToast(s.cravingVictoryMsg)
            }
        )
    }
}
