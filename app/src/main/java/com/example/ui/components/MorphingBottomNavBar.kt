package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.QuitSmokeTab
import com.example.ui.theme.QSTheme

/**
 * Editorial bottom navigation bar with a spring-driven morphing indicator pill
 * that glides smoothly between tabs while respecting navigation bar insets.
 */
@Composable
fun MorphingBottomNavBar(
    tabs: List<QuitSmokeTab>,
    selectedTab: QuitSmokeTab,
    labelFor: (QuitSmokeTab) -> String,
    onSelectTab: (QuitSmokeTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val reducedMotion = rememberReducedMotion()

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = QSTheme.colors.border)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(68.dp)
                    .padding(horizontal = 8.dp)
            ) {
                val slotWidth = maxWidth / tabs.size.toFloat()
                val pillWidth = (slotWidth - 16.dp).coerceAtLeast(48.dp).coerceAtMost(64.dp)
                val targetOffset = slotWidth * selectedIndex + (slotWidth - pillWidth) / 2f
                val animatedOffset by animateDpAsState(
                    targetValue = targetOffset,
                    animationSpec = if (reducedMotion) {
                        spring(stiffness = Spring.StiffnessHigh)
                    } else {
                        spring(
                            dampingRatio = 0.72f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    },
                    label = "nav_pill_slide"
                )

                // Sliding emerald indicator pill
                Box(
                    modifier = Modifier
                        .offset(x = animatedOffset, y = 8.dp)
                        .width(pillWidth)
                        .height(30.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(QSTheme.colors.emeraldTint)
                )

                Row(
                    modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val selected = tab == selectedTab
                        val tint by animateColorAsState(
                            targetValue = if (selected) QSTheme.colors.emerald else QSTheme.colors.mutedInk,
                            label = "nav_item_tint"
                        )
                        val interaction = remember { MutableInteractionSource() }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    onClick = { onSelectTab(tab) }
                                )
                                .testTag("nav_${tab.route}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = labelFor(tab),
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = labelFor(tab),
                                style = MaterialTheme.typography.labelSmall,
                                color = tint,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
