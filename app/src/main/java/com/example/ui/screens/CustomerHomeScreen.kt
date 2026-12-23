package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.util.ProductImageStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Product
import com.example.data.model.UiState
import com.example.ui.components.DropletLogoBadge
import com.example.ui.components.FeedbackBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatIstTimestamp
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.viewmodel.ErpViewModel

@Composable
fun CustomerHomeScreen(
    viewModel: ErpViewModel,
    customerName: String,
    customerPhone: String,
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit,
    onSwitchRole: () -> Unit
) {
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val requestsState by viewModel.customerRequestsState.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()

    var requestProduct by remember { mutableStateOf<Product?>(null) }

    val products = (productsState as? UiState.Success)?.data.orEmpty().filter { it.active }
    val requests = (requestsState as? UiState.Success)?.data.orEmpty()

    val catalogPreview = if (products.isNotEmpty()) products else listOf(
        Product(id = "preview-can", nameHi = "20 लीटर वाटर कैन", name = "20 Litre Water Can", unitLabel = "कैन", priceInr = 40.0, depositInr = 150.0, returnable = true),
        Product(id = "preview-200", nameHi = "200 ml बोतल (पेटी)", name = "200 ml Bottle Box", unitLabel = "पेटी", priceInr = 160.0),
        Product(id = "preview-500", nameHi = "500 ml बोतल (पेटी)", name = "500 ml Bottle Box", unitLabel = "पेटी", priceInr = 190.0),
        Product(id = "preview-1l", nameHi = "1 लीटर बोतल (पेटी)", name = "1 Litre Bottle Box", unitLabel = "पेटी", priceInr = 220.0),
        Product(id = "preview-pouch", nameHi = "वाटर पाउच बंडल", name = "Water Pouch Bundle", unitLabel = "बंडल", priceInr = 65.0)
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            FeedbackBanner(
                message = actionMessage,
                error = actionError,
                onDismiss = { viewModel.clearBanners() }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DropletLogoBadge(size = 42.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Droplet",
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.brand_company),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row {
                            IconButton(onClick = onToggleTheme) {
                                Icon(
                                    imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = stringResource(R.string.cd_theme_toggle)
                                )
                            }
                            IconButton(
                                onClick = onSwitchRole,
                                modifier = Modifier.testTag("customer_switch_role")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = "रोल बदलें / एडमिन लॉग इन",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().height(142.dp)) {
                            Image(
                                painter = painterResource(id = R.drawable.img_droplet_banner),
                                contentDescription = stringResource(R.string.cd_hero_banner),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier.fillMaxSize().background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF002F5C).copy(alpha = 0.88f), Color(0xFF007B8A).copy(alpha = 0.58f))
                                    )
                                )
                            )
                            Column(
                                modifier = Modifier.fillMaxSize().padding(18.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                StatusPill(
                                    label = "ग्राहक खाता सहेजा गया (बिना OTP)",
                                    backgroundColor = Color.White.copy(alpha = 0.22f),
                                    contentColor = Color.White
                                )
                                Column {
                                    Text(
                                        text = "नमस्ते, $customerName!",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "+91 $customerPhone",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.92f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Droplet उत्पाद सूची",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "किसी भी उत्पाद पर 'ऑर्डर करें' दबाकर पानी डिलीवरी का अनुरोध भेजें।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(catalogPreview, key = { it.id }) { prod ->
                    val ctx = LocalContext.current
                    var thumb by remember(prod.id) { mutableStateOf<ImageBitmap?>(null) }
                    LaunchedEffect(prod.id) {
                        thumb = ProductImageStore.loadImageBitmap(ctx, prod.id)
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    if (thumb != null) {
                                        Image(
                                            bitmap = thumb!!,
                                            contentDescription = prod.nameHi,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.WaterDrop,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(prod.nameHi, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = prod.name + if (prod.returnable) " • डिपॉज़िट ${formatInr(prod.depositInr)}" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (prod.description.isNotBlank()) {
                                            Text(
                                                text = prod.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${formatInr(prod.priceInr)} / ${prod.unitLabel}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Button(
                                onClick = { requestProduct = prod },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("customer_order_${prod.id}")
                            ) {
                                Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ऑर्डर अनुरोध भेजें")
                            }
                        }
                    }
                }

                // My Submitted Requests History
                item {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text("मेरे ऑर्डर अनुरोध (${requests.size})", style = MaterialTheme.typography.titleMedium)
                    }
                }

                if (requests.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = "अभी आपने कोई ऑर्डर अनुरोध नहीं भेजा है।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    items(requests, key = { it.id }) { req ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${req.quantity} × ${req.productNameHi}", style = MaterialTheme.typography.titleSmall)
                                    StatusPill(
                                        label = if (req.status == "REQUESTED") "अनुरोध दर्ज" else req.status,
                                        backgroundColor = SuccessGreenContainer,
                                        contentColor = SuccessGreen
                                    )
                                }
                                Text(
                                    text = "${req.paymentPreference} • पता: ${req.address} • ${formatIstTimestamp(req.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = onSwitchRole,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("एडमिन लॉग इन / रोल बदलें")
                    }
                }
            }
        }
    }

    requestProduct?.let { prod ->
        CustomerRequestDialog(
            product = prod,
            onDismiss = { requestProduct = null },
            onSubmit = { qty, address, payPref ->
                viewModel.submitCustomerRequest(
                    name = customerName,
                    phone = customerPhone,
                    productNameHi = prod.nameHi,
                    quantity = qty,
                    address = address,
                    paymentPreference = payPref
                )
                requestProduct = null
            }
        )
    }
}

@Composable
private fun CustomerRequestDialog(
    product: Product,
    onDismiss: () -> Unit,
    onSubmit: (Long, String, String) -> Unit
) {
    var qtyText by remember { mutableStateOf("1") }
    var address by remember { mutableStateOf("धूमा") }
    var payPref by remember { mutableStateOf("COD") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${product.nameHi} ऑर्डर करें") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "दर: ${formatInr(product.priceInr)} / ${product.unitLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter(Char::isDigit) },
                    label = { Text("मात्रा (${product.unitLabel})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("डिलीवरी पता (धूमा / क्षेत्र)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = payPref == "COD", onClick = { payPref = "COD" }, label = { Text("कैश / COD") })
                    FilterChip(selected = payPref == "UPI", onClick = { payPref = "UPI" }, label = { Text("UPI पसंद") })
                }
                Text(
                    text = "नोट: अभी रियल ऑनलाइन पेमेंट गेटवे सक्रिय नहीं है; डिलीवरी पर भुगतान करें।",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = qtyText.toLongOrNull() ?: 0L
                    when {
                        qty !in 1L..500L -> err = "मात्रा 1 से 500 के बीच दर्ज करें।"
                        address.trim().length < 3 -> err = "सही डिलीवरी पता लिखें।"
                        else -> onSubmit(qty, address.trim(), payPref)
                    }
                }
            ) { Text("अनुरोध भेजें") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}
