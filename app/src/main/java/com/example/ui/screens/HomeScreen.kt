package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.QuitPlanMode
import com.example.data.local.TriggerCatalog
import com.example.share.MilestoneShareData
import com.example.share.MilestoneShareHelper
import com.example.ui.components.AnimatedBdtCounter
import com.example.ui.components.ClearingSmokeHeroCanvas
import com.example.ui.components.EditorialCard
import com.example.ui.components.EmeraldBurstOverlay
import com.example.ui.components.HairlineDivider
import com.example.ui.components.SlipEmberOverlay
import com.example.ui.components.SpringProgressBar
import com.example.ui.components.formatBdt
import com.example.ui.components.formatCompactDuration
import com.example.ui.components.rememberTimeOfDayAmbientTint
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.QSTheme
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.QuitSmokeUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    state: QuitSmokeUiState,
    onOpenLogSlip: () -> Unit,
    onOpenCravingRescue: () -> Unit,
    onQuickResisted: () -> Unit,
    onGentleReset: () -> Unit,
    onToggleTipBookmark: (Int) -> Unit,
    onSaveGoal: (String, Double) -> Unit,
    onDeleteSlip: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val showCompactHeader by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 1 ||
                (listState.firstVisibleItemIndex == 1 && listState.firstVisibleItemScrollOffset > 180)
        }
    }

    var selectedMode by remember { mutableIntStateOf(0) } // 0 = Saved, 1 = Smoked
    var showYesterdayTip by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var appeared by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { appeared = true }

    val streakDays = state.streakSeconds / 86400f
    val airLabel = when {
        streakDays < 1.5f -> s.airHazeDay0
        streakDays < 7f -> s.airClearingDay3
        else -> s.airClearDay7
    }
    val isDark = QSTheme.colors.isDark
    val ambientTint = rememberTimeOfDayAmbientTint(isDark)

    val dailyGoal = state.dailyBaselineCostBdt.coerceAtLeast(1.0)
    val weeklyGoal = dailyGoal * 7.0
    val monthlyGoal = dailyGoal * 30.0
    val goalProgress = (state.totalMoneySavedBdt / state.prefs.savingsGoalAmountBdt).toFloat().coerceIn(0f, 1f)
    val goalRemaining = (state.prefs.savingsGoalAmountBdt - state.totalMoneySavedBdt).coerceAtLeast(0.0)

    val shareHeroMilestone: () -> Unit = {
        val days = state.streakSeconds / 86400L
        val hours = (state.streakSeconds % 86400L) / 3600L
        MilestoneShareHelper.shareMilestoneCard(
            context,
            MilestoneShareData(
                title = if (s.isBn) "ধূমপানমুক্ত মাইলফলক" else "Smoke-Free Milestone",
                streakDays = days,
                streakHours = hours,
                totalSavedBdt = state.totalMoneySavedBdt,
                sticksAvoided = state.totalSticksAvoided,
                isDark = isDark,
                isBn = s.isBn
            )
        )
    }

    val shareGoalMilestone: () -> Unit = {
        val days = state.streakSeconds / 86400L
        val hours = (state.streakSeconds % 86400L) / 3600L
        MilestoneShareHelper.shareMilestoneCard(
            context,
            MilestoneShareData(
                title = state.prefs.savingsGoalTitle,
                streakDays = days,
                streakHours = hours,
                totalSavedBdt = state.totalMoneySavedBdt,
                sticksAvoided = state.totalSticksAvoided,
                isDark = isDark,
                isBn = s.isBn
            )
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top subtle editorial header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = s.appName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = state.selectedBrand?.name ?: "Bangladesh",
                            style = MaterialTheme.typography.bodySmall,
                            color = QSTheme.colors.mutedInk
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = QSTheme.colors.emeraldTint,
                        border = BorderStroke(1.dp, QSTheme.colors.emerald.copy(alpha = 0.22f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Air,
                                contentDescription = s.airClarityLabel,
                                tint = QSTheme.colors.emerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = airLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = QSTheme.colors.emerald
                            )
                        }
                    }
                }
            }

            // Hero Card with Clearing Smoke Canvas + Time-of-Day Ambient Tone + Streak + Live Money Saved/Lost
            item {
                AnimatedVisibility(
                    visible = appeared,
                    enter = fadeIn() + slideInVertically { it / 8 }
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, QSTheme.colors.border)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            ClearingSmokeHeroCanvas(
                                streakDays = streakDays,
                                ambientTint = ambientTint,
                                modifier = Modifier.matchParentSize()
                            )
                            SlipEmberOverlay(
                                triggerKey = state.slipAnimTrigger,
                                modifier = Modifier.matchParentSize()
                            )
                            EmeraldBurstOverlay(
                                triggerKey = state.celebrationAnimTrigger,
                                modifier = Modifier.matchParentSize()
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp)
                            ) {
                                // Saved vs Smoked perspective toggle
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = QSTheme.colors.surfaceMuted.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, QSTheme.colors.border)
                                ) {
                                    Row(modifier = Modifier.padding(3.dp)) {
                                        PerspectiveChip(
                                            label = s.modeSaved,
                                            selected = selectedMode == 0,
                                            accentColor = QSTheme.colors.emerald,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("mode_saved_tab"),
                                            onClick = { selectedMode = 0 }
                                        )
                                        PerspectiveChip(
                                            label = s.modeSmoked,
                                            selected = selectedMode == 1,
                                            accentColor = QSTheme.colors.ember,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("mode_smoked_tab"),
                                            onClick = { selectedMode = 1 }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                if (selectedMode == 0) {
                                    Text(
                                        text = s.totalMoneySaved.uppercase(Locale.getDefault()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QSTheme.colors.mutedInk
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    AnimatedBdtCounter(
                                        valueText = formatBdt(state.totalMoneySavedBdt, decimals = 2),
                                        style = MaterialTheme.typography.displayLarge,
                                        color = QSTheme.colors.emerald
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "${s.netToday}: ${formatBdt(state.todayNetSavedBdt, decimals = 2)}",
                                        style = MaterialTheme.typography.bodyMedium.tabular(),
                                        color = if (state.todayNetSavedBdt >= 0) QSTheme.colors.emerald else QSTheme.colors.ember
                                    )
                                } else {
                                    Text(
                                        text = s.moneyLostToday.uppercase(Locale.getDefault()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QSTheme.colors.mutedInk
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    AnimatedBdtCounter(
                                        valueText = formatBdt(state.todayMoneyLostBdt, decimals = 2),
                                        style = MaterialTheme.typography.displayLarge,
                                        color = if (state.todayMoneyLostBdt > 0) QSTheme.colors.ember else MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "${s.smokedToday}: ${state.todaySticksSmoked} ${s.sticksUnit}",
                                        style = MaterialTheme.typography.bodyMedium.tabular(),
                                        color = QSTheme.colors.mutedInk
                                    )
                                }

                                Spacer(modifier = Modifier.height(22.dp))
                                HairlineDivider()
                                Spacer(modifier = Modifier.height(16.dp))

                                // Live Streak Counter row + Share Milestone button
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = s.smokeFreeFor,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = QSTheme.colors.mutedInk
                                        )
                                        Text(
                                            text = formatCompactDuration(
                                                state.streakSeconds,
                                                s.daysShort, s.hoursShort, s.minsShort, s.secsShort
                                            ),
                                            style = MaterialTheme.typography.headlineSmall.tabular(),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = shareHeroMilestone,
                                            modifier = Modifier.testTag("share_hero_milestone_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Share,
                                                contentDescription = s.shareMilestone,
                                                tint = QSTheme.colors.emerald,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { showResetDialog = true },
                                            modifier = Modifier.testTag("gentle_reset_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = s.gentleReset,
                                                tint = QSTheme.colors.mutedInk,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    MiniStatPill(
                                        label = s.bestStreak,
                                        value = formatCompactDuration(
                                            state.bestStreakSeconds,
                                            s.daysShort, s.hoursShort, s.minsShort
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    MiniStatPill(
                                        label = s.avoided,
                                        value = "${state.totalSticksAvoided} ${s.sticksUnit}",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Primary Action Row: Craving Rescue + Discreet Log Cigarette
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (state.prefs.hapticFeedbackEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onOpenCravingRescue()
                            },
                            modifier = Modifier
                                .weight(1.1f)
                                .height(54.dp)
                                .testTag("craving_rescue_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = QSTheme.colors.emerald,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SelfImprovement,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(text = s.cravingRescue, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                if (state.prefs.hapticFeedbackEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onOpenLogSlip()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("log_cigarette_button"),
                            border = BorderStroke(1.dp, QSTheme.colors.ember.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = QSTheme.colors.ember
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(text = s.logCigarette, maxLines = 1)
                        }
                    }

                    // Quick one-tap "I Resisted It" action for instant celebration burst & double haptic
                    Surface(
                        onClick = {
                            scope.launch {
                                if (state.prefs.hapticFeedbackEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    delay(90L)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                onQuickResisted()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = QSTheme.colors.emeraldTint.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, QSTheme.colors.emerald.copy(alpha = 0.26f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_resisted_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircleOutline,
                                contentDescription = null,
                                tint = QSTheme.colors.emerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = "${s.beatCraving}  •  ${state.cravingVictoriesCount}",
                                style = MaterialTheme.typography.labelLarge.tabular(),
                                color = QSTheme.colors.emerald
                            )
                        }
                    }
                }
            }

            // Gradual Quit Mode Daily Allowance Card
            if (state.prefs.quitPlanMode == QuitPlanMode.GRADUAL) {
                item {
                    GradualAllowanceCard(
                        smokedToday = state.todaySticksSmoked,
                        dailyCap = state.effectiveDailyCap,
                        remaining = state.todaySticksRemaining,
                        isUnderCap = state.isUnderCapToday,
                        daysUnderCapThisWeek = state.daysUnderCapThisWeek
                    )
                }
            }

            // Daily / Weekly / Monthly Progress Bars
            item {
                EditorialCard {
                    ProgressRow(
                        label = s.dailyProgress,
                        current = formatBdt(state.todayNetSavedBdt.coerceAtLeast(0.0), decimals = 2),
                        target = formatBdt(dailyGoal, decimals = 2),
                        progress = (state.todayNetSavedBdt / dailyGoal).toFloat().coerceIn(0f, 1f)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    ProgressRow(
                        label = s.weeklyProgress,
                        current = formatBdt(state.weekSavedBdt, decimals = 2),
                        target = formatBdt(weeklyGoal, decimals = 2),
                        progress = (state.weekSavedBdt / weeklyGoal).toFloat().coerceIn(0f, 1f)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    ProgressRow(
                        label = s.monthlyProgress,
                        current = formatBdt(state.monthSavedBdt, decimals = 2),
                        target = formatBdt(monthlyGoal, decimals = 2),
                        progress = (state.monthSavedBdt / monthlyGoal).toFloat().coerceIn(0f, 1f)
                    )
                }
            }

            // Savings Goal Tracker Card (with Share button)
            item {
                EditorialCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(QSTheme.colors.emeraldTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Spa,
                                    contentDescription = null,
                                    tint = QSTheme.colors.emerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = s.savingsGoal,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QSTheme.colors.mutedInk
                                )
                                Text(
                                    text = state.prefs.savingsGoalTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Row {
                            IconButton(
                                onClick = shareGoalMilestone,
                                modifier = Modifier.testTag("share_goal_milestone_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = s.shareMilestone,
                                    tint = QSTheme.colors.emerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { showGoalDialog = true },
                                modifier = Modifier.testTag("edit_goal_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = s.editGoal,
                                    tint = QSTheme.colors.mutedInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    SpringProgressBar(progress = goalProgress, height = 8.dp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${(goalProgress * 100).toInt()}% • ${formatBdt(state.totalMoneySavedBdt, decimals = 2)}",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = QSTheme.colors.emerald
                        )
                        Text(
                            text = if (goalRemaining <= 0.0) s.goalReached else "${formatBdt(goalRemaining, decimals = 2)} ${s.remaining}",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = QSTheme.colors.mutedInk
                        )
                    }
                }
            }

            // Today's Insight Card (with bookmark & yesterday toggle)
            item {
                val activeTip = if (showYesterdayTip) state.yesterdayTip else state.todayTip
                val isBookmarked = state.bookmarkedTipIndices.contains(activeTip.index)
                EditorialCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (showYesterdayTip) s.yesterdaysTip else s.todaysInsight,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (s.isBn) activeTip.categoryBn else activeTip.categoryEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = QSTheme.colors.emerald
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = { showYesterdayTip = !showYesterdayTip },
                                modifier = Modifier.testTag("toggle_yesterday_tip")
                            ) {
                                Text(
                                    text = if (showYesterdayTip) s.backToToday else s.yesterdaysTip,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = QSTheme.colors.mutedInk
                                )
                            }
                            IconButton(
                                onClick = { onToggleTipBookmark(activeTip.index) },
                                modifier = Modifier.testTag("bookmark_tip_button")
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = "Bookmark tip",
                                    tint = if (isBookmarked) QSTheme.colors.emerald else QSTheme.colors.mutedInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (s.isBn) activeTip.textBn else activeTip.textEn,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                    )
                }
            }

            // Today's Log section
            item {
                Text(
                    text = s.todaysSlips,
                    style = MaterialTheme.typography.titleSmall,
                    color = QSTheme.colors.mutedInk,
                    modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                )
            }

            if (state.todayLogs.isEmpty()) {
                item {
                    EditorialCard(contentPadding = 16.dp) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(QSTheme.colors.emerald)
                            )
                            Text(
                                text = s.noSlipsToday,
                                style = MaterialTheme.typography.bodyMedium,
                                color = QSTheme.colors.mutedInk
                            )
                        }
                    }
                }
            } else {
                items(state.todayLogs, key = { it.id }) { log ->
                    val timeStr = remember(log.timestampMs) {
                        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(log.timestampMs))
                    }
                    val triggerLabel = remember(log.trigger, s.isBn) {
                        if (log.trigger.isNotBlank()) TriggerCatalog.labelFor(log.trigger, s.isBn) else ""
                    }
                    EditorialCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${log.quantity}× ${log.brandName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = buildString {
                                        append(timeStr)
                                        if (log.note.isNotBlank()) append(" • ${log.note}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = QSTheme.colors.mutedInk
                                )
                                if (triggerLabel.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = QSTheme.colors.emberTint,
                                        border = BorderStroke(1.dp, QSTheme.colors.ember.copy(alpha = 0.25f))
                                    ) {
                                        Text(
                                            text = triggerLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = QSTheme.colors.ember,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "-${formatBdt(log.totalCostBdt)}",
                                style = MaterialTheme.typography.titleSmall.tabular(),
                                color = QSTheme.colors.ember,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                            IconButton(
                                onClick = { onDeleteSlip(log.id) },
                                modifier = Modifier.testTag("delete_slip_${log.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = s.delete,
                                    tint = QSTheme.colors.mutedInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }

        // Smooth collapsing sticky top bar fading in when scrolled past the hero card
        AnimatedVisibility(
            visible = showCompactHeader,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.appName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = QSTheme.colors.emeraldTint,
                            border = BorderStroke(1.dp, QSTheme.colors.emerald.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = formatBdt(state.totalMoneySavedBdt, decimals = 2),
                                style = MaterialTheme.typography.labelLarge.tabular(),
                                color = QSTheme.colors.emerald,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = QSTheme.colors.border)
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(s.gentleResetConfirmTitle) },
            text = { Text(s.gentleResetConfirmBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onGentleReset()
                    }
                ) {
                    Text(s.confirmReset, color = QSTheme.colors.ember)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(s.cancel)
                }
            }
        )
    }

    if (showGoalDialog) {
        EditGoalDialog(
            currentTitle = state.prefs.savingsGoalTitle,
            currentAmount = state.prefs.savingsGoalAmountBdt,
            onDismiss = { showGoalDialog = false },
            onSave = { title, amount ->
                showGoalDialog = false
                onSaveGoal(title, amount)
            }
        )
    }
}

@Composable
private fun GradualAllowanceCard(
    smokedToday: Int,
    dailyCap: Int,
    remaining: Int,
    isUnderCap: Boolean,
    daysUnderCapThisWeek: Int
) {
    val s = LocalAppStrings.current
    val ringColor = if (isUnderCap) QSTheme.colors.emerald else QSTheme.colors.ember
    val trackColor = QSTheme.colors.surfaceMuted
    val ratio = if (dailyCap <= 0) {
        if (smokedToday == 0) 0f else 1f
    } else {
        (smokedToday.toFloat() / dailyCap.toFloat()).coerceIn(0f, 1f)
    }

    EditorialCard(
        borderColor = ringColor.copy(alpha = 0.28f),
        contentPadding = 16.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(68.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * ratio,
                        useCenter = false,
                        style = stroke
                    )
                }
                Text(
                    text = "$smokedToday/$dailyCap",
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    color = ringColor
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = s.dailyAllowanceTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isUnderCap) {
                        "$remaining ${s.sticksLeftToday}"
                    } else {
                        "${smokedToday - dailyCap} ${s.overCapToday}"
                    },
                    style = MaterialTheme.typography.bodyMedium.tabular(),
                    color = ringColor
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = if (isUnderCap) {
                        "${s.underCapReward} • $daysUnderCapThisWeek/7"
                    } else {
                        "$daysUnderCapThisWeek/7"
                    },
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = QSTheme.colors.mutedInk
                )
            }
        }
    }
}

@Composable
private fun PerspectiveChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(9.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, QSTheme.colors.border) else null
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accentColor else QSTheme.colors.mutedInk
            )
        }
    }
}

@Composable
private fun MiniStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = QSTheme.colors.surfaceMuted.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, QSTheme.colors.border)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = QSTheme.colors.mutedInk
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ProgressRow(
    label: String,
    current: String,
    target: String,
    progress: Float
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$current / $target",
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = QSTheme.colors.mutedInk
            )
        }
        Spacer(modifier = Modifier.height(7.dp))
        SpringProgressBar(progress = progress, height = 6.dp)
    }
}

@Composable
private fun EditGoalDialog(
    currentTitle: String,
    currentAmount: Double,
    onDismiss: () -> Unit,
    onSave: (String, Double) -> Unit
) {
    val s = LocalAppStrings.current
    var title by remember { mutableStateOf(currentTitle) }
    var amountText by remember { mutableStateOf(currentAmount.toInt().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(s.editGoal) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(s.goalTitleLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text(s.goalAmountLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: currentAmount
                    onSave(title, amt.coerceAtLeast(100.0))
                }
            ) {
                Text(s.save, color = QSTheme.colors.emerald)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}
