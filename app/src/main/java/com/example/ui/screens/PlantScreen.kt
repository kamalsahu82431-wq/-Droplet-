package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Factory
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.InventoryItem
import com.example.data.model.InventoryItemType
import com.example.data.model.Product
import com.example.data.model.ProductionLog
import com.example.data.model.UiState
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatIstTimestamp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.viewmodel.ErpViewModel

@Composable
fun PlantScreen(
    viewModel: ErpViewModel,
    onOpenProducts: () -> Unit
) {
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val inventoryState by viewModel.inventoryState.collectAsStateWithLifecycle()
    val productionState by viewModel.productionState.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()

    var showProductionDialog by remember { mutableStateOf(false) }
    var showInventoryDialog by remember { mutableStateOf(false) }
    var editInventoryItem by remember { mutableStateOf<InventoryItem?>(null) }

    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val inventory = (inventoryState as? UiState.Success)?.data.orEmpty()
    val logs = (productionState as? UiState.Success)?.data.orEmpty()

    val lowProd = products.filter { it.stockQty <= it.lowStockThreshold }
    val lowInv = inventory.filter { it.quantity <= it.lowStockThreshold }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "प्लांट व स्टॉक प्रबंधन",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "दैनिक उत्पादन बैच, वेस्टेज, बोतल/ढक्कन/पाउच रोल व खाली कैन स्टॉक",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        title = "आज उत्पादन",
                        value = "${metrics.todayProducedQty}",
                        subtitle = "तैयार यूनिट",
                        icon = Icons.Rounded.Factory,
                        accentColor = SuccessGreen,
                        containerColor = SuccessGreenContainer,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "आज वेस्टेज",
                        value = "${metrics.todayWastageQty}",
                        subtitle = "खराब यूनिट",
                        icon = Icons.Rounded.ReportProblem,
                        accentColor = AmberWarning,
                        containerColor = AmberWarningContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { showProductionDialog = true },
                        enabled = products.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("plant_add_batch_button")
                    ) {
                        Icon(Icons.Rounded.Factory, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("उत्पादन बैच दर्ज", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenProducts,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("plant_open_products_button")
                    ) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("उत्पाद सूची", maxLines = 1)
                    }
                }
            }

            if (lowProd.isNotEmpty() || lowInv.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = AmberWarningContainer.copy(alpha = 0.55f)),
                        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberWarning)
                                Text("कम स्टॉक अलर्ट (${lowProd.size + lowInv.size})", style = MaterialTheme.typography.titleMedium)
                            }
                            lowProd.forEach { Text("• ${it.nameHi}: ${it.stockQty} ${it.unitLabel}", style = MaterialTheme.typography.bodySmall) }
                            lowInv.forEach { Text("• ${it.nameHi}: ${it.quantity} ${it.unit}", style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }

            // Raw Material / Packaging Inventory
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("कच्चा माल, ढक्कन व खाली कैन", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { editInventoryItem = null; showInventoryDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("नया माल")
                    }
                }
            }

            when (inventoryState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    EmptySectionCard(
                        icon = Icons.Rounded.Inventory2,
                        title = "इन्वेंट्री लोड नहीं हुई",
                        subtitle = (inventoryState as UiState.Error).message
                    )
                }
                is UiState.Success -> {
                    if (inventory.isEmpty()) {
                        item {
                            EmptySectionCard(
                                icon = Icons.Rounded.Inventory2,
                                title = "अभी कच्चा माल दर्ज नहीं है",
                                subtitle = "बोतल, ढक्कन, पाउच रोल या खाली कैन जोड़ने के लिए '+' दबाएं।"
                            )
                        }
                    } else {
                        items(inventory, key = { it.id }) { item ->
                            InventoryItemCard(
                                item = item,
                                onEdit = { editInventoryItem = item; showInventoryDialog = true }
                            )
                        }
                    }
                }
            }

            // Immutable Production History
            item {
                Spacer(Modifier.height(4.dp))
                Text("दैनिक उत्पादन इतिहास (स्थायी रिकॉर्ड)", style = MaterialTheme.typography.titleMedium)
            }

            when (productionState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    Text((productionState as UiState.Error).message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    if (logs.isEmpty()) {
                        item {
                            EmptySectionCard(
                                icon = Icons.Rounded.Factory,
                                title = "अभी कोई उत्पादन बैच नहीं",
                                subtitle = "'उत्पादन बैच दर्ज' दबाकर पहला दैनिक बैच जोड़ें; तैयार स्टॉक अपने आप बढ़ जाएगा।"
                            )
                        }
                    } else {
                        items(logs.take(20), key = { it.id }) { log ->
                            ProductionLogRow(log)
                        }
                    }
                }
            }
        }

        if (viewModel.isAdmin) {
            FloatingActionButton(
                onClick = { editInventoryItem = null; showInventoryDialog = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .testTag("plant_add_inventory_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "कच्चा माल जोड़ें")
            }
        }
    }

    if (showProductionDialog && products.isNotEmpty()) {
        RecordProductionDialog(
            products = products,
            onDismiss = { showProductionDialog = false },
            onSave = { prod, qty, waste, batch, note ->
                viewModel.recordDailyProduction(prod, qty, waste, batch, note)
                showProductionDialog = false
            }
        )
    }

    if (showInventoryDialog) {
        InventoryItemDialog(
            existing = editInventoryItem,
            onDismiss = { showInventoryDialog = false },
            onSave = { name, nameHi, type, unit, qty, low ->
                viewModel.saveInventoryItem(editInventoryItem?.id, name, nameHi, type, unit, qty, low)
                showInventoryDialog = false
            }
        )
    }
}

@Composable
private fun InventoryItemCard(item: InventoryItem, onEdit: () -> Unit) {
    val isLow = item.quantity <= item.lowStockThreshold
    val type = InventoryItemType.fromRaw(item.itemType)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isLow) AmberWarning.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.nameHi, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${type.labelHi} • न्यूनतम सीमा: ${item.lowStockThreshold} ${item.unit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusPill(
                    label = "${item.quantity} ${item.unit}",
                    backgroundColor = if (isLow) AmberWarningContainer else SuccessGreenContainer,
                    contentColor = if (isLow) AmberWarning else SuccessGreen
                )
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "स्टॉक अपडेट करें", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun ProductionLogRow(log: ProductionLog) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(log.productNameHi, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                StatusPill(
                    label = "बैच ${log.batchCode}",
                    backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Text(
                text = "उत्पादन: +${log.producedQty}  •  वेस्टेज: ${log.wastageQty}  •  ${formatIstTimestamp(log.createdAt)}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (log.note.isNotBlank()) {
                Text(log.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RecordProductionDialog(
    products: List<Product>,
    onDismiss: () -> Unit,
    onSave: (Product, Long, Long, String, String) -> Unit
) {
    var selectedProduct by remember { mutableStateOf(products.first()) }
    var producedText by remember { mutableStateOf("") }
    var wastageText by remember { mutableStateOf("0") }
    var batchCode by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("दैनिक उत्पादन बैच दर्ज करें") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("उत्पाद चुनें:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(products, key = { it.id }) { prod ->
                        FilterChip(
                            selected = selectedProduct.id == prod.id,
                            onClick = { selectedProduct = prod },
                            label = { Text(prod.nameHi, maxLines = 1) }
                        )
                    }
                }
                OutlinedTextField(
                    value = producedText,
                    onValueChange = { producedText = it.filter(Char::isDigit) },
                    label = { Text("तैयार मात्रा (${selectedProduct.unitLabel})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = wastageText,
                    onValueChange = { wastageText = it.filter(Char::isDigit) },
                    label = { Text("वेस्टेज / खराब मात्रा") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = batchCode,
                    onValueChange = { batchCode = it },
                    label = { Text("बैच कोड (वैकल्पिक)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("नोट (वैकल्पिक)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = producedText.toLongOrNull() ?: 0L
                    val waste = wastageText.toLongOrNull() ?: 0L
                    if (qty <= 0L) {
                        err = "उत्पादन मात्रा 1 से अधिक रखें।"
                    } else {
                        onSave(selectedProduct, qty, waste, batchCode, note)
                    }
                }
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

@Composable
private fun InventoryItemDialog(
    existing: InventoryItem?,
    onDismiss: () -> Unit,
    onSave: (name: String, nameHi: String, type: InventoryItemType, unit: String, qty: Long, low: Long) -> Unit
) {
    var nameHi by remember { mutableStateOf(existing?.nameHi.orEmpty()) }
    var nameEn by remember { mutableStateOf(existing?.name.orEmpty()) }
    var selectedType by remember { mutableStateOf(InventoryItemType.fromRaw(existing?.itemType)) }
    var unit by remember { mutableStateOf(existing?.unit ?: "पीस") }
    var qtyText by remember { mutableStateOf(existing?.quantity?.toString().orEmpty()) }
    var lowText by remember { mutableStateOf(existing?.lowStockThreshold?.toString() ?: "20") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "नया कच्चा माल जोड़ें" else "स्टॉक अपडेट करें") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = nameHi, onValueChange = { nameHi = it }, label = { Text("नाम (हिंदी)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("नाम (अंग्रेज़ी - वैकल्पिक)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(InventoryItemType.entries) { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type.labelHi) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter(Char::isDigit) },
                        label = { Text("वर्तमान मात्रा") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("इकाई") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = lowText,
                    onValueChange = { lowText = it.filter(Char::isDigit) },
                    label = { Text("कम स्टॉक चेतावनी सीमा") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = qtyText.toLongOrNull()
                    val low = lowText.toLongOrNull() ?: 10L
                    if (nameHi.trim().length < 2) {
                        err = "सही नाम दर्ज करें।"
                    } else if (qty == null || qty < 0L) {
                        err = "सही मात्रा दर्ज करें।"
                    } else {
                        onSave(nameEn.ifBlank { nameHi }, nameHi, selectedType, unit.ifBlank { "पीस" }, qty, low)
                    }
                }
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}
