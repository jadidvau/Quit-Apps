package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.TriggerCatalog
import com.example.ui.components.EditorialCard
import com.example.ui.components.formatBdt
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.QSTheme
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.DailyChartPoint
import com.example.ui.viewmodel.QuitSmokeUiState
import com.example.ui.viewmodel.TriggerStat

@Composable
fun AnalyticsScreen(
    state: QuitSmokeUiState,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var selectedRange by remember { mutableIntStateOf(0) } // 0 = 7 days, 1 = 30 days
    val points = if (selectedRange == 0) state.last7DaysChart else state.last30DaysChart

    val rangeSaved = points.sumOf { it.savedBdt }
    val rangeLost = points.sumOf { it.lostBdt }
    val rangeNet = (rangeSaved - rangeLost).coerceAtLeast(0.0)
    val rangeSlips = points.sumOf { it.sticksSmoked }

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
                        text = s.analyticsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = s.analyticsSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = QSTheme.colors.mutedInk
                    )
                }
            }

            // Range switcher
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = QSTheme.colors.surfaceMuted,
                    border = BorderStroke(1.dp, QSTheme.colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        RangeChip(
                            label = s.days7,
                            selected = selectedRange == 0,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("analytics_7d_tab"),
                            onClick = { selectedRange = 0 }
                        )
                        RangeChip(
                            label = s.days30,
                            selected = selectedRange == 1,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("analytics_30d_tab"),
                            onClick = { selectedRange = 1 }
                        )
                    }
                }
            }

            // Summary KPIs grid (2 x 2)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiCard(
                            label = s.netSavedLabel,
                            value = formatBdt(rangeNet, decimals = 2),
                            valueColor = QSTheme.colors.emerald,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            label = s.moneyLostToday.replace("Today", "").replace("আজ ", "").trim(),
                            value = formatBdt(rangeLost, decimals = 2),
                            valueColor = if (rangeLost > 0) QSTheme.colors.ember else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiCard(
                            label = s.totalAvoidedLabel,
                            value = "${state.totalSticksAvoided}",
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            label = s.cravingsBeatenLabel,
                            value = "${state.cravingVictoriesCount}",
                            valueColor = QSTheme.colors.emerald,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Interactive Scrubbing Bar Chart Card
            item {
                EditorialCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.savedVsLost,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            LegendDot(label = s.modeSaved, color = QSTheme.colors.emerald)
                            LegendDot(label = s.modeSmoked, color = QSTheme.colors.ember)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    SavedVsLostBarChart(
                        points = points,
                        isWeekly = selectedRange == 0,
                        hapticsEnabled = state.prefs.hapticFeedbackEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(238.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = s.scrubHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = QSTheme.colors.mutedInk
                    )
                }
            }

            // Top Triggers Card
            item {
                TopTriggersCard(triggers = state.topTriggers)
            }

            // Daily Baseline Breakdown
            item {
                EditorialCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = s.avgDailySpendLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = QSTheme.colors.mutedInk
                            )
                            Text(
                                text = "${formatBdt(state.dailyBaselineCostBdt)} ${s.perDay}",
                                style = MaterialTheme.typography.headlineSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = QSTheme.colors.surfaceMuted,
                            border = BorderStroke(1.dp, QSTheme.colors.border)
                        ) {
                            Text(
                                text = "$rangeSlips ${s.slipCountLabel}",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = if (rangeSlips > 0) QSTheme.colors.ember else QSTheme.colors.emerald,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${formatBdt(state.dailyBaselineCostBdt * 30)} ${s.perMonth} • ${formatBdt(state.dailyBaselineCostBdt * 365)} / yr",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = QSTheme.colors.mutedInk
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun TopTriggersCard(triggers: List<TriggerStat>) {
    val s = LocalAppStrings.current
    val maxTotal = triggers.maxOfOrNull { it.total }?.coerceAtLeast(1) ?: 1

    EditorialCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = s.topTriggers,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (triggers.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LegendDot(label = if (s.isBn) "স্লিপ" else "Slip", color = QSTheme.colors.ember)
                    LegendDot(label = if (s.isBn) "জয়ী" else "Resisted", color = QSTheme.colors.emerald)
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (triggers.isEmpty()) {
            Text(
                text = s.noTriggersYet,
                style = MaterialTheme.typography.bodySmall,
                color = QSTheme.colors.mutedInk
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                triggers.take(5).forEach { stat ->
                    val label = TriggerCatalog.labelFor(stat.triggerId, s.isBn)
                    val totalFrac = stat.total.toFloat() / maxTotal.toFloat()
                    val slipShare = if (stat.total > 0) stat.slipCount.toFloat() / stat.total.toFloat() else 0f

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${stat.slipCount} / ${stat.victoryCount}",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = QSTheme.colors.mutedInk
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(QSTheme.colors.surfaceMuted)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth(totalFrac.coerceIn(0.04f, 1f))
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(99.dp))
                            ) {
                                if (stat.slipCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .weight(slipShare.coerceAtLeast(0.01f))
                                            .height(7.dp)
                                            .background(QSTheme.colors.ember)
                                    )
                                }
                                if (stat.victoryCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .weight((1f - slipShare).coerceAtLeast(0.01f))
                                            .height(7.dp)
                                            .background(QSTheme.colors.emerald)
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

@Composable
private fun RangeChip(
    label: String,
    selected: Boolean,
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
                color = if (selected) MaterialTheme.colorScheme.onSurface else QSTheme.colors.mutedInk
            )
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    EditorialCard(
        modifier = modifier,
        contentPadding = 16.dp
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = QSTheme.colors.mutedInk,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.tabular(),
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = QSTheme.colors.mutedInk
        )
    }
}

@Composable
private fun SavedVsLostBarChart(
    points: List<DailyChartPoint>,
    isWeekly: Boolean,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    val emerald = QSTheme.colors.emerald
    val ember = QSTheme.colors.ember
    val guideColor = QSTheme.colors.border
    val highlightBg = QSTheme.colors.emeraldTint.copy(alpha = 0.55f)

    var scrubbedIndex by remember(points) { mutableStateOf<Int?>(null) }

    val maxVal = remember(points) {
        points.maxOfOrNull { maxOf(it.savedBdt, it.lostBdt) }?.coerceAtLeast(50.0) ?: 100.0
    }
    val reveal by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
        label = "chart_reveal"
    )

    val activePoint = scrubbedIndex?.let { points.getOrNull(it) }

    Column(modifier = modifier) {
        // Floating editorial tooltip pill when scrubbing/tapping a bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = activePoint != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                activePoint?.let { pt ->
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = QSTheme.colors.surfaceMuted,
                        border = BorderStroke(1.dp, QSTheme.colors.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = pt.displayDate,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "+${formatBdt(pt.savedBdt, decimals = 2)}",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = emerald
                            )
                            Text(
                                text = "-${formatBdt(pt.lostBdt, decimals = 2)}",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = if (pt.lostBdt > 0) ember else QSTheme.colors.mutedInk
                            )
                        }
                    }
                }
            }
            if (activePoint == null) {
                Text(
                    text = if (s.isBn) "দিনটি নির্বাচন করতে ট্যাপ করুন" else "Tap or slide over bars",
                    style = MaterialTheme.typography.labelSmall,
                    color = QSTheme.colors.mutedInk.copy(alpha = 0.72f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(points) {
                    if (points.isEmpty()) return@pointerInput
                    detectTapGestures { offset ->
                        val idx = ((offset.x / size.width.toFloat()) * points.size)
                            .toInt()
                            .coerceIn(0, points.lastIndex)
                        scrubbedIndex = if (scrubbedIndex == idx) null else {
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            idx
                        }
                    }
                }
                .pointerInput(points) {
                    if (points.isEmpty()) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = { },
                        onDragCancel = { },
                        onHorizontalDrag = { change, _ ->
                            val idx = ((change.position.x / size.width.toFloat()) * points.size)
                                .toInt()
                                .coerceIn(0, points.lastIndex)
                            if (idx != scrubbedIndex) {
                                scrubbedIndex = idx
                                if (hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                            change.consume()
                        }
                    )
                }
        ) {
            val w = size.width
            val h = size.height
            for (line in 0..2) {
                val y = h * (line / 2f)
                drawLine(
                    color = guideColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
            }

            if (points.isEmpty()) return@Canvas
            val groupW = w / points.size.toFloat()
            val barGap = if (isWeekly) 6f else 2f
            val barW = ((groupW * 0.64f) - barGap) / 2f

            points.forEachIndexed { i, point ->
                val groupCenter = i * groupW + groupW / 2f
                val isSelected = scrubbedIndex == i
                val dimAlpha = if (scrubbedIndex != null && !isSelected) 0.34f else 1f

                if (isSelected) {
                    drawRoundRect(
                        color = highlightBg,
                        topLeft = Offset(i * groupW + 1f, 0f),
                        size = Size((groupW - 2f).coerceAtLeast(4f), h),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }

                val savedH = ((point.savedBdt / maxVal).toFloat() * h * reveal)
                    .coerceAtLeast(if (point.savedBdt > 0) 6f else 2f)
                val lostH = ((point.lostBdt / maxVal).toFloat() * h * reveal)
                    .coerceAtLeast(if (point.lostBdt > 0) 6f else 0f)

                drawRoundRect(
                    color = emerald.copy(alpha = dimAlpha),
                    topLeft = Offset(groupCenter - barW - barGap / 2f, h - savedH),
                    size = Size(barW.coerceAtLeast(3f), savedH),
                    cornerRadius = CornerRadius(6f, 6f)
                )

                if (lostH > 0f) {
                    drawRoundRect(
                        color = ember.copy(alpha = dimAlpha),
                        topLeft = Offset(groupCenter + barGap / 2f, h - lostH),
                        size = Size(barW.coerceAtLeast(3f), lostH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            val step = if (isWeekly) 1 else 5
            points.forEachIndexed { idx, p ->
                val show = isWeekly || idx == 0 || idx == points.lastIndex || idx % step == 0
                val isSelected = scrubbedIndex == idx
                Text(
                    text = if (show || isSelected) p.label else "",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = if (isSelected) QSTheme.colors.emerald else QSTheme.colors.mutedInk,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
