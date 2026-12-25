package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.QSTheme
import com.example.ui.theme.tabular
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class BreathPhase { INHALE, HOLD, EXHALE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CravingRescueSheet(
    hapticsEnabled: Boolean,
    onDismiss: () -> Unit,
    onBeatCraving: (trigger: String) -> Unit
) {
    val s = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isRunning by remember { mutableStateOf(true) }
    var remainingSeconds by remember { mutableIntStateOf(300) }
    var phase by remember { mutableStateOf(BreathPhase.INHALE) }
    var phaseSecondsLeft by remember { mutableIntStateOf(4) }
    var selectedTrigger by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    val haloExpansion = remember { Animatable(0f) }

    // 5-minute countdown
    LaunchedEffect(isRunning) {
        while (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
        }
    }

    // 4-7-8 breathing cycle
    LaunchedEffect(isRunning) {
        while (isRunning) {
            phase = BreathPhase.INHALE
            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            haloExpansion.animateTo(1f, tween(4000, easing = FastOutSlowInEasing))

            phase = BreathPhase.HOLD
            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            delay(7000L)

            phase = BreathPhase.EXHALE
            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            haloExpansion.animateTo(0f, tween(8000, easing = FastOutSlowInEasing))
        }
    }

    // Phase seconds display counter
    LaunchedEffect(phase, isRunning) {
        if (!isRunning) return@LaunchedEffect
        val total = when (phase) {
            BreathPhase.INHALE -> 4
            BreathPhase.HOLD -> 7
            BreathPhase.EXHALE -> 8
        }
        phaseSecondsLeft = total
        while (isRunning && phaseSecondsLeft > 1) {
            delay(1000L)
            phaseSecondsLeft -= 1
        }
    }

    val phaseLabel = when (phase) {
        BreathPhase.INHALE -> s.inhale
        BreathPhase.HOLD -> s.hold
        BreathPhase.EXHALE -> s.exhale
    }

    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val formattedTimer = "%d:%02d".format(minutes, seconds)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = s.cravingTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = s.cravingSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = QSTheme.colors.mutedInk,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier.size(204.dp),
                contentAlignment = Alignment.Center
            ) {
                BreathingHaloCanvas(
                    expansion = haloExpansion.value,
                    modifier = Modifier.size(204.dp)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = phaseLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "${phaseSecondsLeft}s",
                        style = MaterialTheme.typography.headlineMedium.tabular(),
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = formattedTimer,
                style = MaterialTheme.typography.displayMedium.tabular(),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = s.cravingResetTimer,
                style = MaterialTheme.typography.labelMedium,
                color = QSTheme.colors.mutedInk
            )

            Spacer(modifier = Modifier.height(18.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = s.triggerOptional,
                    style = MaterialTheme.typography.labelMedium,
                    color = QSTheme.colors.mutedInk
                )
                Spacer(modifier = Modifier.height(8.dp))
                TriggerChipsRow(
                    selectedTriggerId = selectedTrigger,
                    accentColor = QSTheme.colors.emerald,
                    accentTint = QSTheme.colors.emeraldTint,
                    onSelect = { selectedTrigger = it }
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { isRunning = !isRunning },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("toggle_breathing_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(text = if (isRunning) s.pauseBreathing else s.resumeBreathing)
                }

                Button(
                    onClick = {
                        if (isSubmitting) return@Button
                        isSubmitting = true
                        scope.launch {
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                delay(90L)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onBeatCraving(selectedTrigger)
                        }
                    },
                    modifier = Modifier
                        .weight(1.35f)
                        .height(50.dp)
                        .testTag("beat_craving_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = QSTheme.colors.emerald,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(text = s.beatCraving, maxLines = 1)
                }
            }
        }
    }
}
