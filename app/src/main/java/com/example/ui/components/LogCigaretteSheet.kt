package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.CigaretteBrandEntity
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.QSTheme
import com.example.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogCigaretteSheet(
    brands: List<CigaretteBrandEntity>,
    defaultBrand: CigaretteBrandEntity?,
    onDismiss: () -> Unit,
    onConfirm: (brand: CigaretteBrandEntity, quantity: Int, note: String, trigger: String) -> Unit
) {
    val s = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedBrand by remember(defaultBrand, brands) {
        mutableStateOf(defaultBrand ?: brands.firstOrNull())
    }
    var quantity by remember { mutableIntStateOf(1) }
    var note by remember { mutableStateOf("") }
    var selectedTrigger by remember { mutableStateOf("") }

    val cost = (selectedBrand?.pricePerStickBdt ?: 0.0) * quantity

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
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = s.logSlipTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = s.logSlipSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = QSTheme.colors.mutedInk
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = s.selectBrand,
                style = MaterialTheme.typography.labelMedium,
                color = QSTheme.colors.mutedInk
            )
            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 12.dp)
            ) {
                items(brands, key = { it.id }) { brand ->
                    val isSelected = selectedBrand?.id == brand.id
                    Surface(
                        onClick = { selectedBrand = brand },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) QSTheme.colors.emberTint else QSTheme.colors.surfaceMuted,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) QSTheme.colors.ember else QSTheme.colors.border
                        ),
                        modifier = Modifier.testTag("slip_brand_${brand.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = brand.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSelected) QSTheme.colors.ember else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = "${formatBdt(brand.pricePerStickBdt)} ${s.perStick}",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = QSTheme.colors.mutedInk
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Quantity stepper with 48dp accessible IconButtons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.quantity,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = QSTheme.colors.surfaceMuted,
                    border = BorderStroke(1.dp, QSTheme.colors.border)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (quantity > 1) quantity-- },
                            modifier = Modifier.testTag("qty_minus")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Decrease quantity",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = quantity.toString(),
                            style = MaterialTheme.typography.titleMedium.tabular(),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                        IconButton(
                            onClick = { if (quantity < 40) quantity++ },
                            modifier = Modifier.testTag("qty_plus")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Increase quantity",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = s.triggerOptional,
                style = MaterialTheme.typography.labelMedium,
                color = QSTheme.colors.mutedInk
            )
            Spacer(modifier = Modifier.height(8.dp))
            TriggerChipsRow(
                selectedTriggerId = selectedTrigger,
                accentColor = QSTheme.colors.ember,
                accentTint = QSTheme.colors.emberTint,
                onSelect = { selectedTrigger = it }
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(s.noteOptional) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("slip_note_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = QSTheme.colors.emberTint,
                border = BorderStroke(1.dp, QSTheme.colors.ember.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.estimatedCost,
                        style = MaterialTheme.typography.bodyMedium,
                        color = QSTheme.colors.ember
                    )
                    Text(
                        text = formatBdt(cost),
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        color = QSTheme.colors.ember
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    val b = selectedBrand ?: return@Button
                    onConfirm(b, quantity, note, selectedTrigger)
                },
                enabled = selectedBrand != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_log_slip_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = QSTheme.colors.ember,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(text = s.recordSlip)
            }
        }
    }
}
