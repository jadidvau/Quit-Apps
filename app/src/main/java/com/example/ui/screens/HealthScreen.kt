package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.BadgeKind
import com.example.data.local.BadgeProgressState
import com.example.data.local.DailyTipsData
import com.example.data.local.HealthMilestones
import com.example.share.MilestoneShareData
import com.example.share.MilestoneShareHelper
import com.example.ui.components.AnimatedLungsCanvas
import com.example.ui.components.EditorialCard
import com.example.ui.components.LungRecoveryPulseGlow
import com.example.ui.components.SpringProgressBar
import com.example.ui.components.badgeShimmer
import com.example.ui.components.formatCompactDuration
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.QSTheme
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.QuitSmokeUiState

@Composable
fun HealthScreen(
    state: QuitSmokeUiState,
    onToggleTipBookmark: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val isDark = QSTheme.colors.isDark
    val milestones = HealthMilestones.all
    val streakSec = state.streakSeconds
    val streakDays = streakSec / 86400f
    val activeIndex = milestones.indexOfFirst { streakSec < it.durationSeconds }
        .takeIf { it >= 0 } ?: milestones.lastIndex
    val activeMilestone = milestones[activeIndex]
    val activeProgress = (streakSec.toFloat() / activeMilestone.durationSeconds.toFloat()).coerceIn(0f, 1f)
    val activeRemaining = (activeMilestone.durationSeconds - streakSec).coerceAtLeast(0L)

    var expandedId by remember { mutableStateOf<String?>(activeMilestone.id) }
    var showBookmarks by remember { mutableStateOf(false) }

    val lungStageLabel = when {
        streakDays < 3f -> s.airHazeDay0
        streakDays < 14f -> s.airClearingDay3
        else -> s.airClearDay7
    }

    val badgeRows = remember(state.badges) { state.badges.chunked(2) }
    val unlockedCount = remember(state.badges) { state.badges.count { it.isUnlocked } }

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
                        text = s.healthTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = s.healthSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = QSTheme.colors.mutedInk
                    )
                }
            }

            // Animated Breathing Lungs Recovery Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, QSTheme.colors.border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AnimatedLungsCanvas(
                            streakDays = streakDays,
                            modifier = Modifier.size(116.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.airClarityLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = QSTheme.colors.mutedInk
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = lungStageLabel,
                                style = MaterialTheme.typography.headlineSmall,
                                color = QSTheme.colors.emerald
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (s.isBn) {
                                    "ধূমপানমুক্ত সময় বাড়লে ফুসফুস ধীরে ধীরে সতেজ হয়ে ওঠে।"
                                } else {
                                    "Your lungs shift gently from smoky haze to clear emerald as smoke-free days grow."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = QSTheme.colors.mutedInk
                            )
                        }
                    }
                }
            }

            // Active Recovery Hero Card with Ambient Lung Pulse
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, QSTheme.colors.emerald.copy(alpha = 0.30f))
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        LungRecoveryPulseGlow(modifier = Modifier.matchParentSize())

                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FavoriteBorder,
                                    contentDescription = null,
                                    tint = QSTheme.colors.emerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = s.activeMilestone.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QSTheme.colors.emerald
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (s.isBn) activeMilestone.titleBn else activeMilestone.titleEn,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (s.isBn) activeMilestone.summaryBn else activeMilestone.summaryEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = QSTheme.colors.mutedInk
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            SpringProgressBar(progress = activeProgress, height = 8.dp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${(activeProgress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium.tabular(),
                                    color = QSTheme.colors.emerald
                                )
                                Text(
                                    text = if (activeRemaining == 0L) s.unlocked else
                                        "${formatCompactDuration(activeRemaining, s.daysShort, s.hoursShort, s.minsShort)} ${s.left}",
                                    style = MaterialTheme.typography.labelMedium.tabular(),
                                    color = QSTheme.colors.mutedInk
                                )
                            }
                        }
                    }
                }
            }

            // Achievement Badge Vault Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, start = 2.dp, end = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = s.badgesTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = s.badgesSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = QSTheme.colors.mutedInk
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = QSTheme.colors.emeraldTint,
                        border = BorderStroke(1.dp, QSTheme.colors.emerald.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = "$unlockedCount/${state.badges.size}",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = QSTheme.colors.emerald,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Achievement Badges 2-column grid rows
            items(badgeRows) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { badgeState ->
                        AchievementBadgeCard(
                            badgeState = badgeState,
                            isBn = s.isBn,
                            onShare = {
                                val days = state.streakSeconds / 86400L
                                val hours = (state.streakSeconds % 86400L) / 3600L
                                val label = if (s.isBn) badgeState.badge.titleBn else badgeState.badge.titleEn
                                MilestoneShareHelper.shareMilestoneCard(
                                    context,
                                    MilestoneShareData(
                                        title = label,
                                        streakDays = days,
                                        streakHours = hours,
                                        totalSavedBdt = state.totalMoneySavedBdt,
                                        sticksAvoided = state.totalSticksAvoided,
                                        isDark = isDark,
                                        isBn = s.isBn
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // Daily Insight + Bookmarks Card
            item {
                val tip = state.todayTip
                val isBookmarked = state.bookmarkedTipIndices.contains(tip.index)
                EditorialCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = s.todaysInsight,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (s.isBn) tip.categoryBn else tip.categoryEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = QSTheme.colors.emerald
                            )
                        }
                        IconButton(onClick = { onToggleTipBookmark(tip.index) }) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Bookmark tip",
                                tint = if (isBookmarked) QSTheme.colors.emerald else QSTheme.colors.mutedInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (s.isBn) tip.textBn else tip.textEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        onClick = { showBookmarks = !showBookmarks },
                        shape = RoundedCornerShape(10.dp),
                        color = QSTheme.colors.surfaceMuted,
                        border = BorderStroke(1.dp, QSTheme.colors.border),
                        modifier = Modifier.testTag("toggle_bookmarks_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${s.bookmarkedTips} (${state.bookmarkedTipIndices.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = if (showBookmarks) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = QSTheme.colors.mutedInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = showBookmarks) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (state.bookmarkedTipIndices.isEmpty()) {
                                Text(
                                    text = s.noBookmarksYet,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = QSTheme.colors.mutedInk
                                )
                            } else {
                                state.bookmarkedTipIndices.forEach { idx ->
                                    val savedTip = DailyTipsData.getByIndex(idx)
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.background,
                                        border = BorderStroke(1.dp, QSTheme.colors.border)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Text(
                                                text = if (s.isBn) savedTip.textBn else savedTip.textEn,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(onClick = { onToggleTipBookmark(idx) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Bookmark,
                                                    contentDescription = "Remove bookmark",
                                                    tint = QSTheme.colors.emerald,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Vertical Clinical Recovery Timeline
            itemsIndexed(milestones, key = { _, item -> item.id }) { _, milestone ->
                val done = streakSec >= milestone.durationSeconds
                val progress = (streakSec.toFloat() / milestone.durationSeconds.toFloat()).coerceIn(0f, 1f)
                val remaining = (milestone.durationSeconds - streakSec).coerceAtLeast(0L)
                val isExpanded = expandedId == milestone.id

                EditorialCard(
                    onClick = { expandedId = if (isExpanded) null else milestone.id },
                    borderColor = if (done) QSTheme.colors.emerald.copy(alpha = 0.35f) else QSTheme.colors.border,
                    contentPadding = 16.dp,
                    modifier = Modifier.testTag("milestone_${milestone.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    if (done) QSTheme.colors.emerald else QSTheme.colors.surfaceMuted
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = s.completed,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Text(
                                    text = "${(progress * 100).toInt()}",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = QSTheme.colors.mutedInk
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (s.isBn) milestone.labelBn else milestone.labelEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (done) QSTheme.colors.emerald else QSTheme.colors.mutedInk
                                )
                                Text(
                                    text = if (done) s.completed else
                                        "${formatCompactDuration(remaining, s.daysShort, s.hoursShort, s.minsShort)} ${s.left}",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = if (done) QSTheme.colors.emerald else QSTheme.colors.mutedInk
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (s.isBn) milestone.titleBn else milestone.titleEn,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (s.isBn) milestone.summaryBn else milestone.summaryEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = QSTheme.colors.mutedInk
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            SpringProgressBar(progress = progress, height = 5.dp)

                            AnimatedVisibility(
                                visible = isExpanded,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Text(
                                    text = if (s.isBn) milestone.detailBn else milestone.detailEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                    modifier = Modifier.padding(top = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun AchievementBadgeCard(
    badgeState: BadgeProgressState,
    isBn: Boolean,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val unlocked = badgeState.isUnlocked
    val pct = (badgeState.progress * 100).toInt()
    val icon = when {
        !unlocked -> Icons.Rounded.Lock
        badgeState.badge.kind == BadgeKind.TIME -> Icons.Rounded.Schedule
        else -> Icons.Rounded.Savings
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .badgeShimmer(enabled = unlocked)
            .testTag("badge_${badgeState.badge.id}"),
        shape = RoundedCornerShape(16.dp),
        color = if (unlocked) MaterialTheme.colorScheme.surface else QSTheme.colors.surfaceMuted.copy(alpha = 0.55f),
        border = BorderStroke(
            1.dp,
            if (unlocked) QSTheme.colors.emerald.copy(alpha = 0.36f) else QSTheme.colors.border
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (unlocked) QSTheme.colors.emeraldTint else MaterialTheme.colorScheme.background
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = if (unlocked) s.unlocked else s.locked,
                        tint = if (unlocked) QSTheme.colors.emerald else QSTheme.colors.mutedInk,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("share_badge_${badgeState.badge.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = s.shareMilestone,
                        tint = if (unlocked) QSTheme.colors.emerald else QSTheme.colors.mutedInk.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isBn) badgeState.badge.titleBn else badgeState.badge.titleEn,
                style = MaterialTheme.typography.titleSmall.tabular(),
                color = if (unlocked) MaterialTheme.colorScheme.onSurface else QSTheme.colors.mutedInk,
                maxLines = 1
            )
            Text(
                text = if (isBn) badgeState.badge.subtitleBn else badgeState.badge.subtitleEn,
                style = MaterialTheme.typography.labelSmall,
                color = QSTheme.colors.mutedInk,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            SpringProgressBar(progress = badgeState.progress, height = 4.dp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (unlocked) s.unlocked else "$pct%",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = if (unlocked) QSTheme.colors.emerald else QSTheme.colors.mutedInk
            )
        }
    }
}
