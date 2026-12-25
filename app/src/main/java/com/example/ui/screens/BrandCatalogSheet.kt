package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.CigaretteBrandEntity
import com.example.ui.components.formatBdt
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.QSTheme
import com.example.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrandCatalogSheet(
    brands: List<CigaretteBrandEntity>,
    selectedBrandId: Long,
    onSelectBrand: (Long) -> Unit,
    onAddBrand: (name: String, tier: String, pricePerStick: Double, packSize: Int) -> Unit,
    onUpdateBrand: (CigaretteBrandEntity) -> Unit,
    onDeleteBrand: (CigaretteBrandEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    var editingBrand by remember { mutableStateOf<CigaretteBrandEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(brands, search) {
        if (search.isBlank()) brands
        else brands.filter { it.name.contains(search, ignoreCase = true) || it.tier.contains(search, ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.manageBrands,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = QSTheme.colors.emerald,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("add_custom_brand_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(s.add)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(s.searchBrands) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("brand_search_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { brand ->
                    val isSelected = brand.id == selectedBrandId
                    Surface(
                        onClick = { onSelectBrand(brand.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) QSTheme.colors.emeraldTint else MaterialTheme.colorScheme.background,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) QSTheme.colors.emerald else QSTheme.colors.border
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = brand.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = QSTheme.colors.emerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${formatBdt(brand.pricePerStickBdt)} ${s.perStick} • ${formatBdt(brand.pricePerStickBdt * brand.packSize)} / ${brand.packSize}",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = QSTheme.colors.mutedInk
                                )
                            }
                            Row {
                                IconButton(onClick = { editingBrand = brand }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = s.edit,
                                        tint = QSTheme.colors.mutedInk,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (brand.isCustom) {
                                    IconButton(onClick = { onDeleteBrand(brand) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = s.delete,
                                            tint = QSTheme.colors.ember,
                                            modifier = Modifier.size(18.dp)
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

    if (showAddDialog) {
        BrandEditorDialog(
            title = s.addCustomBrand,
            initialName = "",
            initialPrice = 18.0,
            initialPack = 20,
            onDismiss = { showAddDialog = false },
            onSave = { name, price, pack ->
                showAddDialog = false
                onAddBrand(name, "CUSTOM", price, pack)
            }
        )
    }

    editingBrand?.let { brand ->
        BrandEditorDialog(
            title = s.edit,
            initialName = brand.name,
            initialPrice = brand.pricePerStickBdt,
            initialPack = brand.packSize,
            onDismiss = { editingBrand = null },
            onSave = { name, price, pack ->
                editingBrand = null
                onUpdateBrand(
                    brand.copy(
                        name = name,
                        pricePerStickBdt = price,
                        packSize = pack
                    )
                )
            }
        )
    }
}

@Composable
private fun BrandEditorDialog(
    title: String,
    initialName: String,
    initialPrice: Double,
    initialPack: Int,
    onDismiss: () -> Unit,
    onSave: (name: String, pricePerStick: Double, packSize: Int) -> Unit
) {
    val s = LocalAppStrings.current
    var name by remember { mutableStateOf(initialName) }
    var priceText by remember { mutableStateOf(initialPrice.toString()) }
    var packText by remember { mutableStateOf(initialPack.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(s.brandName) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(s.stickPriceBdt) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = packText,
                    onValueChange = { packText = it.filter(Char::isDigit) },
                    label = { Text(s.packSize) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cleanName = name.trim()
                    val price = priceText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: initialPrice
                    val pack = packText.toIntOrNull()?.coerceIn(1, 50) ?: initialPack
                    if (cleanName.isNotEmpty()) {
                        onSave(cleanName, price, pack)
                    }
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
