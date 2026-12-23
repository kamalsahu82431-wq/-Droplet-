package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.InventoryItem
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.data.model.UiState
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.util.ProductImageStore
import com.example.viewmodel.ErpViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProductsScreen(viewModel: ErpViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val inventoryState by viewModel.inventoryState.collectAsStateWithLifecycle()

    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showProductDialog by remember { mutableStateOf(false) }
    var imageRefreshTick by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (viewModel.isAdmin) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingProduct = null
                        showProductDialog = true
                    },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("नया उत्पाद") },
                    modifier = Modifier.testTag("add_product_fab")
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "उत्पाद और पैकेजिंग सूची",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "कीमत बदलें, फोटो अपलोड करें, विवरण व नया उत्पाद जोड़ें",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (viewModel.isAdmin) {
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            editingProduct = null
                            showProductDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_product_top_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("नया उत्पाद जोड़ें")
                    }
                }
            }

            when (val state = productsState) {
                is UiState.Loading -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator() }
                }
                is UiState.Error -> item {
                    EmptySectionCard(
                        icon = Icons.Rounded.Inventory2,
                        title = "उत्पाद लोड नहीं हो सके",
                        subtitle = state.message
                    )
                }
                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        item {
                            EmptySectionCard(
                                icon = Icons.Rounded.WaterDrop,
                                title = "अभी कोई उत्पाद नहीं जोड़ा गया",
                                subtitle = "डैशबोर्ड से 'धूमा शाखा सेटअप' चलाएं या 'नया उत्पाद जोड़ें' दबाकर उत्पाद, फोटो और विवरण जोड़ें।"
                            )
                        }
                    } else {
                        items(state.data, key = { it.id }) { product ->
                            ProductCard(
                                product = product,
                                canEdit = viewModel.isAdmin,
                                refreshTick = imageRefreshTick,
                                onEdit = {
                                    editingProduct = product
                                    showProductDialog = true
                                }
                            )
                        }
                    }
                }
            }

            val invList = (inventoryState as? UiState.Success)?.data.orEmpty()
            if (invList.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "प्लांट पैकेजिंग व खाली कैन स्टॉक",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(invList, key = { it.id }) { item ->
                    InventoryRowCard(item)
                }
            }
        }
    }

    if (showProductDialog) {
        ProductEditorDialog(
            initial = editingProduct,
            onDismiss = { showProductDialog = false },
            onSave = { sku, name, nameHi, category, unit, price, deposit, pack, returnable, stock, lowStock, description, active, pickedUri, removeExistingPhoto ->
                viewModel.saveProduct(
                    existingId = editingProduct?.id,
                    sku = sku,
                    name = name,
                    nameHi = nameHi,
                    category = category,
                    unitLabel = unit,
                    priceInr = price,
                    depositInr = deposit,
                    packSize = pack,
                    returnable = returnable,
                    stockQty = stock,
                    lowStockThreshold = lowStock,
                    description = description,
                    imageUrl = editingProduct?.imageUrl.orEmpty(),
                    active = active,
                    onSaved = { savedId ->
                        scope.launch {
                            when {
                                pickedUri != null -> {
                                    ProductImageStore.saveFromUri(context, savedId, pickedUri)
                                        .onFailure {
                                            Toast.makeText(context, "फोटो सहेजी नहीं जा सकी: ${it.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    imageRefreshTick++
                                }
                                removeExistingPhoto -> {
                                    ProductImageStore.deleteImage(context, savedId)
                                    imageRefreshTick++
                                }
                            }
                        }
                    }
                )
                showProductDialog = false
            }
        )
    }
}

@Composable
private fun ProductCard(
    product: Product,
    canEdit: Boolean,
    refreshTick: Int,
    onEdit: () -> Unit
) {
    val context = LocalContext.current
    val isLow = product.stockQty <= product.lowStockThreshold
    val stockRatio = (product.stockQty.toFloat() / maxOf(product.lowStockThreshold * 3f, 1f)).coerceIn(0f, 1f)
    var productBitmap by remember(product.id, refreshTick) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(product.id, refreshTick) {
        productBitmap = ProductImageStore.loadImageBitmap(context, product.id)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isLow) AmberWarning.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (productBitmap != null) {
                    Image(
                        bitmap = productBitmap!!,
                        contentDescription = product.nameHi,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (product.category == ProductCategory.CAN_20L.name) Icons.Rounded.WaterDrop
                            else Icons.Rounded.LocalDrink,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = product.nameHi,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!product.active) {
                            StatusPill(
                                label = "बंद",
                                backgroundColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                    Text(
                        text = "${product.sku} • ${product.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (product.description.isNotBlank()) {
                        Text(
                            text = product.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = formatInr(product.priceInr),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "प्रति ${product.unitLabel} (पैक: ${product.packSize})" +
                            if (product.returnable) " • डिपॉज़िट ${formatInr(product.depositInr)}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    label = if (isLow) "कम स्टॉक: ${product.stockQty}" else "स्टॉक: ${product.stockQty} ${product.unitLabel}",
                    backgroundColor = if (isLow) AmberWarningContainer else SuccessGreenContainer,
                    contentColor = if (isLow) AmberWarning else SuccessGreen
                )
            }

            LinearProgressIndicator(
                progress = { stockRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (isLow) AmberWarning else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            if (canEdit) {
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_product_${product.sku}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("कीमत, फोटो व विवरण बदलें")
                }
            }
        }
    }
}

@Composable
private fun InventoryRowCard(item: InventoryItem) {
    val isLow = item.quantity <= item.lowStockThreshold
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.nameHi,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${item.name} • चेतावनी सीमा: ${item.lowStockThreshold} ${item.unit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(
                label = "${item.quantity} ${item.unit}",
                backgroundColor = if (isLow) AmberWarningContainer else MaterialTheme.colorScheme.primaryContainer,
                contentColor = if (isLow) AmberWarning else MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun ProductEditorDialog(
    initial: Product?,
    onDismiss: () -> Unit,
    onSave: (
        sku: String,
        name: String,
        nameHi: String,
        category: ProductCategory,
        unit: String,
        price: Double,
        deposit: Double,
        pack: Long,
        returnable: Boolean,
        stock: Long,
        lowStock: Long,
        description: String,
        active: Boolean,
        pickedPhotoUri: Uri?,
        removeExistingPhoto: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    var sku by remember { mutableStateOf(initial?.sku ?: "") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var nameHi by remember { mutableStateOf(initial?.nameHi ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var category by remember { mutableStateOf(ProductCategory.fromRaw(initial?.category)) }
    var unit by remember { mutableStateOf(initial?.unitLabel ?: "कैन") }
    var price by remember { mutableStateOf(initial?.priceInr?.toInt()?.toString() ?: "40") }
    var deposit by remember { mutableStateOf(initial?.depositInr?.toInt()?.toString() ?: "0") }
    var packSize by remember { mutableStateOf(initial?.packSize?.toString() ?: "1") }
    var returnable by remember { mutableStateOf(initial?.returnable ?: false) }
    var stock by remember { mutableStateOf(initial?.stockQty?.toString() ?: "0") }
    var lowStock by remember { mutableStateOf(initial?.lowStockThreshold?.toString() ?: "10") }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var removeExistingPhoto by remember { mutableStateOf(false) }
    var existingBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var pickedBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(initial?.id) {
        if (!initial?.id.isNullOrBlank()) {
            existingBitmap = ProductImageStore.loadImageBitmap(context, initial!!.id)
        }
    }

    LaunchedEffect(pickedUri) {
        val uri = pickedUri
        if (uri == null) {
            pickedBitmap = null
            return@LaunchedEffect
        }
        pickedBitmap = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = 4 })?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pickedUri = uri
            removeExistingPhoto = false
        }
    }

    val previewToShow = pickedBitmap ?: if (!removeExistingPhoto) existingBitmap else null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "नया Droplet उत्पाद जोड़ें" else "उत्पाद संपादित करें") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Product Image Picker & Preview
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (previewToShow != null) {
                            Image(
                                bitmap = previewToShow,
                                contentDescription = "उत्पाद फोटो प्रीव्यू",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pick_product_image_button")
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (previewToShow == null) "फोटो अपलोड करें" else "फोटो बदलें", maxLines = 1)
                            }
                            if (previewToShow != null) {
                                TextButton(
                                    onClick = {
                                        pickedUri = null
                                        removeExistingPhoto = true
                                    }
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "फोटो हटाएं", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        Text(
                            text = "फोटो सुरक्षित रूप से इस डिवाइस पर सहेजी जाती है (क्लाउड सिंक हेतु Firebase Storage सक्रिय करें)।",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = nameHi,
                    onValueChange = { nameHi = it },
                    label = { Text("हिंदी नाम") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("product_name_hi_input")
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("English Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(500) },
                    label = { Text("उत्पाद विवरण (जैसे: शुद्ध RO+UV मिनरल वाटर)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("product_description_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sku,
                        onValueChange = { sku = it },
                        label = { Text("SKU कोड") },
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
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProductCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.labelHi) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text("कीमत (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("product_price_input")
                    )
                    OutlinedTextField(
                        value = deposit,
                        onValueChange = { deposit = it },
                        label = { Text("डिपॉज़िट (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stock,
                        onValueChange = { stock = it },
                        label = { Text("स्टॉक") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lowStock,
                        onValueChange = { lowStock = it },
                        label = { Text("अलर्ट सीमा") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = packSize,
                        onValueChange = { packSize = it },
                        label = { Text("पैक") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("खाली कैन वापस लेने योग्य")
                    Switch(checked = returnable, onCheckedChange = { returnable = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ग्राहकों के लिए सक्रिय (Active)")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pVal = price.trim().toDoubleOrNull()
                    val dVal = deposit.trim().toDoubleOrNull() ?: 0.0
                    val sVal = stock.trim().toLongOrNull() ?: -1L
                    val lVal = lowStock.trim().toLongOrNull() ?: 10L
                    val pkVal = packSize.trim().toLongOrNull() ?: 1L
                    when {
                        sku.trim().length < 2 -> errorText = "SKU कम से कम 2 अक्षर का हो।"
                        name.trim().length < 2 -> errorText = "अंग्रेज़ी नाम दर्ज करें।"
                        nameHi.trim().length < 2 -> errorText = "हिंदी नाम दर्ज करें।"
                        pVal == null || pVal <= 0.0 -> errorText = "सही कीमत दर्ज करें।"
                        sVal < 0L -> errorText = "सही स्टॉक संख्या दर्ज करें।"
                        else -> onSave(
                            sku, name, nameHi, category, unit, pVal, dVal, pkVal,
                            returnable, sVal, lVal, description, active, pickedUri, removeExistingPhoto
                        )
                    }
                },
                modifier = Modifier.testTag("save_product_button")
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
