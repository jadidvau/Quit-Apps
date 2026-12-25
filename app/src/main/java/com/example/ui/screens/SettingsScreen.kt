package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.AppLanguage
import com.example.data.local.CigaretteBrandEntity
import com.example.data.local.QuitPlanMode
import com.example.data.local.ThemeMode
import com.example.data.local.ThemePalette
import com.example.notifications.ReminderWorker
import com.example.ui.components.EditorialCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.formatBdt
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.QSTheme
import com.example.ui.theme.paletteSpec
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.QuitSmokeUiState
import com.example.ui.viewmodel.UpdateUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val DEVELOPER_URL = "https://jadidmollikiub.netlify.app"

@Composable
fun SettingsScreen(
    state: QuitSmokeUiState,
    onSelectBrand: (Long) -> Unit,
    onAddBrand: (String, String, Double, Int) -> Unit,
    onUpdateBrand: (CigaretteBrandEntity) -> Unit,
    onDeleteBrand: (CigaretteBrandEntity) -> Unit,
    onBaselineChanged: (Int) -> Unit,
    onQuitStartChanged: (Long) -> Unit,
    onQuitPlanModeChanged: (QuitPlanMode) -> Unit,
    onGradualDailyCapChanged: (Int) -> Unit,
    onGradualWeeklyStepDownChanged: (Int) -> Unit,
    onThemeChanged: (ThemeMode) -> Unit,
    onPaletteChanged: (ThemePalette) -> Unit,
    onLanguageChanged: (AppLanguage) -> Unit,
    onHapticsChanged: (Boolean) -> Unit,
    onMorningReminderChanged: (Boolean) -> Unit,
    onEveningReminderChanged: (Boolean) -> Unit,
    onHighRiskReminderChanged: (Int, Boolean, Int, Int) -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String, String, String) -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onDismissUpdateDialog: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showBrandSheet by remember { mutableStateOf(false) }
    var pendingReminderToggle by remember { mutableStateOf<String?>(null) }

    // Runtime notification permission launcher (Android 13+)
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            when (pendingReminderToggle) {
                "morning" -> onMorningReminderChanged(true)
                "evening" -> onEveningReminderChanged(true)
                "highRisk1" -> onHighRiskReminderChanged(
                    1, true, state.prefs.highRisk1Hour, state.prefs.highRisk1Minute
                )
                "highRisk2" -> onHighRiskReminderChanged(
                    2, true, state.prefs.highRisk2Hour, state.prefs.highRisk2Minute
                )
            }
        } else {
            onToast(s.notifPermissionNeeded)
        }
        pendingReminderToggle = null
    }

    // SAF JSON Export (zero storage permission)
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onExportJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                }.onSuccess {
                    onToast(s.exportSuccess)
                }.onFailure {
                    onToast(s.importFailed)
                }
            }
        }
    }

    // SAF JSON Import (zero storage permission)
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (!json.isNullOrBlank()) {
                    onImportJson(json, s.importSuccess, s.importFailed)
                } else {
                    onToast(s.importFailed)
                }
            }
        }
    }

    val quitDateLabel = remember(state.prefs.quitStartMs) {
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(state.prefs.quitStartMs))
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text(
                        text = s.settingsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = s.settingsSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = QSTheme.colors.mutedInk
                    )
                }
            }

            // Habit & Bangladesh Brand Catalog
            item {
                SectionLabel(s.sectionHabit)
                EditorialCard(contentPadding = 0.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showBrandSheet = true }
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                            .testTag("open_brand_catalog"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.defaultBrand,
                                style = MaterialTheme.typography.labelSmall,
                                color = QSTheme.colors.mutedInk
                            )
                            Text(
                                text = state.selectedBrand?.name ?: "-",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            state.selectedBrand?.let {
                                Text(
                                    text = "${formatBdt(it.pricePerStickBdt)} ${s.perStick} • ${formatBdt(it.pricePerStickBdt * state.prefs.dailyBaselineSticks)} ${s.perDay}",
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = QSTheme.colors.emerald
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = QSTheme.colors.mutedInk
                        )
                    }

                    HairlineDivider()

                    // Baseline sticks/day stepper
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = s.dailyBaseline,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${state.prefs.dailyBaselineSticks} ${s.sticksUnit} ${s.perDay}",
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = QSTheme.colors.mutedInk
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (state.prefs.dailyBaselineSticks > 1) {
                                        onBaselineChanged(state.prefs.dailyBaselineSticks - 1)
                                    }
                                },
                                modifier = Modifier.testTag("baseline_minus")
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease baseline", modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = state.prefs.dailyBaselineSticks.toString(),
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            IconButton(
                                onClick = {
                                    if (state.prefs.dailyBaselineSticks < 100) {
                                        onBaselineChanged(state.prefs.dailyBaselineSticks + 1)
                                    }
                                },
                                modifier = Modifier.testTag("baseline_plus")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase baseline", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    HairlineDivider()

                    // Quit start date picker
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val cal = Calendar.getInstance().apply { timeInMillis = state.prefs.quitStartMs }
                                DatePickerDialog(
                                    context,
                                    { _, year, month, day ->
                                        val picked = Calendar.getInstance().apply {
                                            set(year, month, day, 0, 0, 0)
                                            set(Calendar.MILLISECOND, 0)
                                        }.timeInMillis
                                        onQuitStartChanged(minOf(picked, System.currentTimeMillis()))
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).apply {
                                    datePicker.maxDate = System.currentTimeMillis()
                                }.show()
                            }
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                            .testTag("change_quit_date"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = s.quitDateLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = quitDateLabel,
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = QSTheme.colors.mutedInk
                            )
                        }
                        Text(
                            text = s.change,
                            style = MaterialTheme.typography.labelLarge,
                            color = QSTheme.colors.emerald
                        )
                    }

                    HairlineDivider()

                    // Quit plan mode: Cold Turkey vs Gradual Reduction
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = s.quitPlanLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OptionChip(
                                label = s.coldTurkey,
                                selected = state.prefs.quitPlanMode == QuitPlanMode.COLD_TURKEY,
                                modifier = Modifier.weight(1f).testTag("plan_cold_turkey_chip"),
                                onClick = { onQuitPlanModeChanged(QuitPlanMode.COLD_TURKEY) }
                            )
                            OptionChip(
                                label = s.gradualReduction,
                                selected = state.prefs.quitPlanMode == QuitPlanMode.GRADUAL,
                                modifier = Modifier.weight(1f).testTag("plan_gradual_chip"),
                                onClick = { onQuitPlanModeChanged(QuitPlanMode.GRADUAL) }
                            )
                        }

                        AnimatedVisibility(visible = state.prefs.quitPlanMode == QuitPlanMode.GRADUAL) {
                            Column(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = s.dailyCapLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${state.effectiveDailyCap} ${s.sticksUnit} ${s.perDay}",
                                            style = MaterialTheme.typography.bodySmall.tabular(),
                                            color = QSTheme.colors.emerald
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                if (state.prefs.gradualDailyCap > 0) {
                                                    onGradualDailyCapChanged(state.prefs.gradualDailyCap - 1)
                                                }
                                            },
                                            modifier = Modifier.testTag("gradual_cap_minus")
                                        ) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease daily cap", modifier = Modifier.size(18.dp))
                                        }
                                        Text(
                                            text = state.prefs.gradualDailyCap.toString(),
                                            style = MaterialTheme.typography.titleMedium.tabular(),
                                            modifier = Modifier.padding(horizontal = 6.dp)
                                        )
                                        IconButton(
                                            onClick = {
                                                if (state.prefs.gradualDailyCap < 60) {
                                                    onGradualDailyCapChanged(state.prefs.gradualDailyCap + 1)
                                                }
                                            },
                                            modifier = Modifier.testTag("gradual_cap_plus")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Increase daily cap", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = s.weeklyStepDownLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                if (state.prefs.gradualWeeklyStepDown > 0) {
                                                    onGradualWeeklyStepDownChanged(state.prefs.gradualWeeklyStepDown - 1)
                                                }
                                            },
                                            modifier = Modifier.testTag("step_down_minus")
                                        ) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease step-down", modifier = Modifier.size(18.dp))
                                        }
                                        Text(
                                            text = state.prefs.gradualWeeklyStepDown.toString(),
                                            style = MaterialTheme.typography.titleMedium.tabular(),
                                            modifier = Modifier.padding(horizontal = 6.dp)
                                        )
                                        IconButton(
                                            onClick = {
                                                if (state.prefs.gradualWeeklyStepDown < 10) {
                                                    onGradualWeeklyStepDownChanged(state.prefs.gradualWeeklyStepDown + 1)
                                                }
                                            },
                                            modifier = Modifier.testTag("step_down_plus")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Increase step-down", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Appearance & Language
            item {
                SectionLabel(s.sectionAppearance)
                EditorialCard {
                    Text(
                        text = s.themeLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OptionChip(
                            label = s.themeLight,
                            selected = state.prefs.themeMode == ThemeMode.LIGHT,
                            modifier = Modifier.weight(1f).testTag("theme_light_chip"),
                            onClick = { onThemeChanged(ThemeMode.LIGHT) }
                        )
                        OptionChip(
                            label = s.themeDark,
                            selected = state.prefs.themeMode == ThemeMode.DARK,
                            modifier = Modifier.weight(1f).testTag("theme_dark_chip"),
                            onClick = { onThemeChanged(ThemeMode.DARK) }
                        )
                        OptionChip(
                            label = s.themeSystem,
                            selected = state.prefs.themeMode == ThemeMode.SYSTEM,
                            modifier = Modifier.weight(1f).testTag("theme_system_chip"),
                            onClick = { onThemeChanged(ThemeMode.SYSTEM) }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HairlineDivider()
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = s.paletteLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePalette.entries.forEach { palette ->
                            PaletteSwatchCard(
                                palette = palette,
                                selected = state.prefs.themePalette == palette,
                                isDarkPreview = QSTheme.colors.isDark,
                                isBn = s.isBn,
                                onClick = { onPaletteChanged(palette) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HairlineDivider()
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = s.languageLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OptionChip(
                            label = "English",
                            selected = state.prefs.language == AppLanguage.EN,
                            modifier = Modifier.weight(1f).testTag("lang_en_chip"),
                            onClick = { onLanguageChanged(AppLanguage.EN) }
                        )
                        OptionChip(
                            label = "বাংলা (Bengali)",
                            selected = state.prefs.language == AppLanguage.BN,
                            modifier = Modifier.weight(1f).testTag("lang_bn_chip"),
                            onClick = { onLanguageChanged(AppLanguage.BN) }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HairlineDivider()
                    Spacer(modifier = Modifier.height(6.dp))

                    ToggleRow(
                        title = s.hapticsLabel,
                        subtitle = null,
                        checked = state.prefs.hapticFeedbackEnabled,
                        onCheckedChange = onHapticsChanged
                    )
                }
            }

            // Local Reminders
            item {
                SectionLabel(s.sectionReminders)
                EditorialCard {
                    ToggleRow(
                        title = s.morningReminder,
                        subtitle = s.reminderMorningDesc,
                        checked = state.prefs.morningReminderEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !ReminderWorker.hasNotificationPermission(context)
                            ) {
                                pendingReminderToggle = "morning"
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onMorningReminderChanged(enable)
                            }
                        }
                    )
                    HairlineDivider(modifier = Modifier.padding(vertical = 4.dp))
                    ToggleRow(
                        title = s.eveningReminder,
                        subtitle = s.reminderEveningDesc,
                        checked = state.prefs.eveningReminderEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !ReminderWorker.hasNotificationPermission(context)
                            ) {
                                pendingReminderToggle = "evening"
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onEveningReminderChanged(enable)
                            }
                        }
                    )

                    HairlineDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text(
                        text = s.highRiskTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = QSTheme.colors.emerald
                    )
                    Text(
                        text = s.highRiskDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = QSTheme.colors.mutedInk
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    HighRiskReminderRow(
                        label = s.highRiskSlot1,
                        hour = state.prefs.highRisk1Hour,
                        minute = state.prefs.highRisk1Minute,
                        enabled = state.prefs.highRisk1Enabled,
                        onPickTime = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    onHighRiskReminderChanged(1, state.prefs.highRisk1Enabled, h, m)
                                },
                                state.prefs.highRisk1Hour,
                                state.prefs.highRisk1Minute,
                                false
                            ).show()
                        },
                        onToggle = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !ReminderWorker.hasNotificationPermission(context)
                            ) {
                                pendingReminderToggle = "highRisk1"
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onHighRiskReminderChanged(
                                    1, enable, state.prefs.highRisk1Hour, state.prefs.highRisk1Minute
                                )
                            }
                        }
                    )

                    HairlineDivider(modifier = Modifier.padding(vertical = 4.dp))

                    HighRiskReminderRow(
                        label = s.highRiskSlot2,
                        hour = state.prefs.highRisk2Hour,
                        minute = state.prefs.highRisk2Minute,
                        enabled = state.prefs.highRisk2Enabled,
                        onPickTime = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    onHighRiskReminderChanged(2, state.prefs.highRisk2Enabled, h, m)
                                },
                                state.prefs.highRisk2Hour,
                                state.prefs.highRisk2Minute,
                                false
                            ).show()
                        },
                        onToggle = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !ReminderWorker.hasNotificationPermission(context)
                            ) {
                                pendingReminderToggle = "highRisk2"
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onHighRiskReminderChanged(
                                    2, enable, state.prefs.highRisk2Hour, state.prefs.highRisk2Minute
                                )
                            }
                        }
                    )
                }
            }

            // Offline JSON Export/Import Backup
            item {
                SectionLabel(s.sectionBackup)
                EditorialCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                                exportLauncher.launch("quitsmoke_backup_$stamp.json")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_json_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(s.exportBackup, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("import_json_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(s.importBackup, maxLines = 1)
                        }
                    }
                }
            }

            // About & Developer Branding Card (Jadid Mollik)
            item {
                SectionLabel(s.sectionAbout)
                EditorialCard {
                    Text(
                        text = s.craftedBy,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${s.versionPrefix} ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = QSTheme.colors.mutedInk
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HairlineDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { openUrlWithCustomTabs(context, DEVELOPER_URL) }
                            .padding(vertical = 14.dp)
                            .testTag("developer_profile_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = s.developerProfile,
                                style = MaterialTheme.typography.titleSmall,
                                color = QSTheme.colors.emerald
                            )
                            Text(
                                text = s.developerSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = QSTheme.colors.mutedInk
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Open Developer Profile",
                            tint = QSTheme.colors.emerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    HairlineDivider()
                    Spacer(modifier = Modifier.height(14.dp))

                    when (val up = state.updateState) {
                        UpdateUiState.Checking -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = QSTheme.colors.emerald
                                )
                                Text(
                                    text = s.checkingUpdates,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = QSTheme.colors.mutedInk
                                )
                            }
                        }
                        is UpdateUiState.UpToDate -> {
                            Text(
                                text = "You're on the latest version (v${up.version})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = QSTheme.colors.emerald,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        UpdateUiState.NoReleaseYet -> {
                            Text(
                                text = "No published release yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = QSTheme.colors.mutedInk,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        is UpdateUiState.Available -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "${s.updateAvailable} v${up.result.latestVersion}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = QSTheme.colors.emerald
                                )
                                Button(
                                    onClick = onOpenUpdateDialog,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = QSTheme.colors.emerald,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("open_update_dialog_button")
                                ) {
                                    Text(if (up.downloadedApk != null) "Install Update" else "Update Now")
                                }
                            }
                        }
                        is UpdateUiState.Error -> {
                            Text(
                                text = up.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = QSTheme.colors.ember,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        UpdateUiState.Idle -> Unit
                    }

                    if (state.updateState !is UpdateUiState.Available && state.updateState !is UpdateUiState.Checking) {
                        OutlinedButton(
                            onClick = onCheckUpdates,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("check_updates_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(s.checkUpdates)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }

    val availableUpdate = state.updateState as? UpdateUiState.Available
    if (availableUpdate != null && availableUpdate.showDialog) {
        UpdateAvailableDialog(
            state = availableUpdate,
            onDismiss = onDismissUpdateDialog,
            onDownload = onDownloadUpdate,
            onInstall = onInstallUpdate,
            onOpenInBrowser = { openUrlWithCustomTabs(context, availableUpdate.result.releaseUrl) }
        )
    }

    if (showBrandSheet) {
        BrandCatalogSheet(
            brands = state.brands,
            selectedBrandId = state.prefs.selectedBrandId,
            onSelectBrand = { id ->
                onSelectBrand(id)
                showBrandSheet = false
            },
            onAddBrand = onAddBrand,
            onUpdateBrand = onUpdateBrand,
            onDeleteBrand = onDeleteBrand,
            onDismiss = { showBrandSheet = false }
        )
    }
}

@Composable
private fun UpdateAvailableDialog(
    state: UpdateUiState.Available,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpenInBrowser: () -> Unit
) {
    val sizeMb = if (state.result.apkSizeBytes > 0L) {
        String.format(Locale.US, " • %.1f MB", state.result.apkSizeBytes / (1024.0 * 1024.0))
    } else ""

    AlertDialog(
        onDismissRequest = { if (!state.isDownloading) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Update Available — v${state.result.latestVersion}",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Installed: v${state.result.currentVersion}$sizeMb",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = QSTheme.colors.mutedInk
                )
                Text(
                    text = state.result.releaseNotes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (state.isDownloading) {
                    Spacer(modifier = Modifier.height(4.dp))
                    if (state.downloadProgress >= 0f) {
                        LinearProgressIndicator(
                            progress = { state.downloadProgress },
                            modifier = Modifier.fillMaxWidth(),
                            color = QSTheme.colors.emerald,
                            trackColor = QSTheme.colors.surfaceMuted
                        )
                        Text(
                            text = "Downloading… ${(state.downloadProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = QSTheme.colors.emerald
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = QSTheme.colors.emerald,
                            trackColor = QSTheme.colors.surfaceMuted
                        )
                        Text(
                            text = "Downloading…",
                            style = MaterialTheme.typography.labelMedium,
                            color = QSTheme.colors.emerald
                        )
                    }
                }
                state.downloadError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = QSTheme.colors.ember
                    )
                }
                Text(
                    text = "Direct GitHub release signed by Jadid Mollik. If Play Protect asks, tap More details → Install anyway.",
                    style = MaterialTheme.typography.bodySmall,
                    color = QSTheme.colors.mutedInk
                )
            }
        },
        confirmButton = {
            when {
                state.downloadedApk != null -> {
                    Button(
                        onClick = onInstall,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QSTheme.colors.emerald,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Install Update")
                    }
                }
                state.result.apkDownloadUrl != null -> {
                    Button(
                        onClick = onDownload,
                        enabled = !state.isDownloading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QSTheme.colors.emerald,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(if (state.isDownloading) "Downloading..." else "Download & Install")
                    }
                }
                else -> {
                    Button(
                        onClick = onOpenInBrowser,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QSTheme.colors.emerald,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Open Release")
                    }
                }
            }
        },
        dismissButton = {
            if (!state.isDownloading) {
                TextButton(onClick = onDismiss) { Text("Later") }
            }
        }
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(Locale.getDefault()),
        style = MaterialTheme.typography.labelSmall,
        color = QSTheme.colors.mutedInk,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun PaletteSwatchCard(
    palette: ThemePalette,
    selected: Boolean,
    isDarkPreview: Boolean,
    isBn: Boolean,
    onClick: () -> Unit
) {
    val preview = paletteSpec(palette, isDarkPreview)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) QSTheme.colors.emeraldTint else QSTheme.colors.surfaceMuted.copy(alpha = 0.55f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) QSTheme.colors.emerald else QSTheme.colors.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("palette_${palette.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Miniature editorial palette swatch preview
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = preview.bg,
                    border = BorderStroke(1.dp, preview.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = preview.accent,
                            modifier = Modifier.size(14.dp)
                        ) {}
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = preview.loss,
                            modifier = Modifier.size(11.dp)
                        ) {}
                        if (palette == ThemePalette.OBSIDIAN_MINT) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = preview.highlight,
                                modifier = Modifier.size(11.dp)
                            ) {}
                        }
                    }
                }
                Text(
                    text = if (isBn) palette.displayNameBn else palette.displayNameEn,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) QSTheme.colors.emerald else MaterialTheme.colorScheme.onSurface
                )
            }
            if (selected) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = QSTheme.colors.emerald
                ) {
                    Text(
                        text = if (isBn) "সক্রিয়" else "Active",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) QSTheme.colors.emeraldTint else QSTheme.colors.surfaceMuted,
        border = BorderStroke(1.dp, if (selected) QSTheme.colors.emerald else QSTheme.colors.border)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) QSTheme.colors.emerald else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = QSTheme.colors.mutedInk
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = QSTheme.colors.emerald
            )
        )
    }
}

@Composable
private fun HighRiskReminderRow(
    label: String,
    hour: Int,
    minute: Int,
    enabled: Boolean,
    onPickTime: () -> Unit,
    onToggle: (Boolean) -> Unit
) {
    val formattedTime = remember(hour, minute) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
        }
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                onClick = onPickTime,
                shape = RoundedCornerShape(8.dp),
                color = QSTheme.colors.surfaceMuted,
                border = BorderStroke(1.dp, QSTheme.colors.border)
            ) {
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = if (enabled) QSTheme.colors.emerald else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
        Switch(
            checked = enabled,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = QSTheme.colors.emerald
            )
        )
    }
}

private fun openUrlWithCustomTabs(context: Context, url: String) {
    val uri = Uri.parse(url)
    runCatching {
        CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
            .launchUrl(context, uri)
    }.onFailure {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
