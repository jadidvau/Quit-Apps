package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.TriggerCatalog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.QSTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TriggerChipsRow(
    selectedTriggerId: String,
    accentColor: Color,
    accentTint: Color,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TriggerCatalog.all.forEach { trigger ->
            val selected = selectedTriggerId == trigger.id
            Surface(
                onClick = { onSelect(if (selected) "" else trigger.id) },
                shape = RoundedCornerShape(99.dp),
                color = if (selected) accentTint else QSTheme.colors.surfaceMuted,
                border = BorderStroke(1.dp, if (selected) accentColor else QSTheme.colors.border),
                modifier = Modifier.testTag("trigger_chip_${trigger.id}")
            ) {
                Text(
                    text = if (s.isBn) trigger.labelBn else trigger.labelEn,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)
                )
            }
        }
    }
}
