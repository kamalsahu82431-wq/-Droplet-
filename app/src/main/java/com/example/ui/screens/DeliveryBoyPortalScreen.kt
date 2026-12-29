package com.example.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.DeliveryStaff
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMode
import com.example.data.model.PaymentStatus
import com.example.data.model.UiState
import com.example.ui.components.DropletLogoBadge
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.FeedbackBanner
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatIstTimestamp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.viewmodel.ErpViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun DeliveryBoyPortalScreen(
    viewModel: ErpViewModel,
    activeStaffId: String,
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit,
    onSwitchRole: () -> Unit
) {
    val context = LocalContext.current
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val customersState by viewModel.customersState.collectAsStateWithLifecycle()
    val staffState by viewModel.staffState.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var deliverTarget by remember { mutableStateOf<Order?>(null) }

    val staffList = (staffState as? UiState.Success)?.data.orEmpty()
    val activeStaff: DeliveryStaff? = staffList.firstOrNull { it.id == activeStaffId }
    val customersById = ((customersState as? UiState.Success)?.data.orEmpty()).associateBy { it.id }

    val allOrders = (ordersState as? UiState.Success)?.data.orEmpty()
    val myOrders = if (activeStaff != null) {
        allOrders.filter {
            it.assignedStaffId == activeStaff.id ||
                (it.assignedStaffId.isBlank() && it.assignedStaffName.equals(activeStaff.name, ignoreCase = true))
        }
    } else emptyList()

    val pendingOrders = myOrders.filter {
        OrderStatus.fromRaw(it.status) in setOf(OrderStatus.PLACED, OrderStatus.ASSIGNED, OrderStatus.OUT_FOR_DELIVERY)
    }
    val completedOrders = myOrders.filter { OrderStatus.fromRaw(it.status) == OrderStatus.DELIVERED }
    val cashCollected = completedOrders
        .filter { it.paymentStatus == PaymentStatus.PAID.name && it.paymentMode == PaymentMode.COD.name }
        .sumOf { it.totalAmountInr }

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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            DropletLogoBadge(size = 42.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Droplet डिलीवरी बॉय",
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = activeStaff?.name ?: "स्टाफ पोर्टल",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = onToggleTheme) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = stringResource(R.string.cd_theme_toggle)
                            )
                        }
                        IconButton(
                            onClick = onSwitchRole,
                            modifier = Modifier.testTag("delivery_boy_switch_role")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = "रोल बदलें",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().height(126.dp)) {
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
                                    label = "4-अंक PIN सत्यापित",
                                    backgroundColor = Color.White.copy(alpha = 0.22f),
                                    contentColor = Color.White
                                )
                                Column {
                                    Text(
                                        text = "नमस्ते, ${activeStaff?.name ?: "साथी"}!",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "वाहन: ${activeStaff?.vehicleNumber?.ifBlank { "धूमा रूट" } ?: "धूमा रूट"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricCard(
                            title = "बाकी डिलीवरी",
                            value = "${pendingOrders.size}",
                            subtitle = "पूर्ण: ${completedOrders.size}",
                            icon = Icons.Rounded.LocalShipping,
                            accentColor = AmberWarning,
                            containerColor = AmberWarningContainer,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            title = "कैश कलेक्शन",
                            value = formatInr(cashCollected),
                            subtitle = "COD प्राप्त",
                            icon = Icons.Rounded.CheckCircle,
                            accentColor = SuccessGreen,
                            containerColor = SuccessGreenContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (activeStaff == null) {
                    item {
                        EmptySectionCard(
                            icon = Icons.Rounded.LocalShipping,
                            title = "डिलीवरी स्टाफ सत्र उपलब्ध नहीं",
                            subtitle = "कृपया रोल बदलकर अपना नाम व 4-अंक PIN फिर से दर्ज करें।",
                            actionContent = {
                                Button(onClick = onSwitchRole) { Text("रोल चुनें") }
                            }
                        )
                    }
                } else if (pendingOrders.isEmpty()) {
                    item {
                        EmptySectionCard(
                            icon = Icons.Rounded.CheckCircle,
                            title = "सभी डिलीवरी पूर्ण!",
                            subtitle = "अभी आपके लिए कोई लंबित ऑर्डर असाइन नहीं है।"
                        )
                    }
                } else {
                    item {
                        Text(
                            text = "मेरी लंबित डिलीवरी (${pendingOrders.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    items(pendingOrders, key = { it.id }) { order ->
                        val cust = customersById[order.customerId]
                        val status = OrderStatus.fromRaw(order.status)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(order.customerName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    StatusPill(
                                        label = status.labelHi,
                                        backgroundColor = if (status == OrderStatus.OUT_FOR_DELIVERY) MaterialTheme.colorScheme.secondaryContainer else AmberWarningContainer,
                                        contentColor = if (status == OrderStatus.OUT_FOR_DELIVERY) MaterialTheme.colorScheme.secondary else AmberWarning
                                    )
                                }
                                Text(
                                    text = "${order.quantity} × ${order.productNameHi}  •  ${formatInr(order.totalAmountInr)} (${PaymentMode.fromRaw(order.paymentMode).labelHi})",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                )
                                if (cust != null) {
                                    Text(
                                        text = "पता: ${listOf(cust.address, cust.area).filter { it.isNotBlank() }.joinToString(", ")}  •  ${cust.phone}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val query = listOfNotNull(
                                                cust?.address?.takeIf { it.isNotBlank() },
                                                cust?.area?.takeIf { it.isNotBlank() },
                                                "Dhuma Madhya Pradesh"
                                            ).joinToString(", ")
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(query)}"))
                                            runCatching { context.startActivity(intent) }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("मैप", maxLines = 1)
                                    }
                                    if (!cust?.phone.isNullOrBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${cust!!.phone}"))
                                                runCatching { context.startActivity(dial) }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f).testTag("driver_call_${order.id}")
                                        ) {
                                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("कॉल", maxLines = 1)
                                        }
                                    }
                                    if (status != OrderStatus.OUT_FOR_DELIVERY) {
                                        OutlinedButton(
                                            onClick = { viewModel.updateOrderStatus(order, OrderStatus.OUT_FOR_DELIVERY) },
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("निकल गए", maxLines = 1)
                                        }
                                    }
                                }
                                Button(
                                    onClick = { deliverTarget = order },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("driver_complete_${order.id}")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("डिलीवरी पूर्ण व स्टॉक अपडेट")
                                }
                            }
                        }
                    }
                }

                if (completedOrders.isNotEmpty()) {
                    item {
                        Text(
                            text = "पूर्ण डिलीवरी (${completedOrders.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    items(completedOrders.take(10), key = { it.id }) { ord ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ord.customerName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${ord.quantity} × ${ord.productNameHi} • ${formatIstTimestamp(ord.updatedAt ?: ord.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(label = formatInr(ord.totalAmountInr), backgroundColor = SuccessGreenContainer, contentColor = SuccessGreen)
                            }
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = onSwitchRole,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("रोल बदलें / लॉक करें")
                    }
                }
            }
        }
    }

    deliverTarget?.let { order ->
        DriverCompleteDialog(
            order = order,
            onDismiss = { deliverTarget = null },
            onConfirm = { markPaid, emptyReturned, proofNote ->
                viewModel.updateOrderStatus(order, OrderStatus.DELIVERED, markPaid, emptyReturned, proofNote)
                deliverTarget = null
            }
        )
    }
}

@Composable
private fun DriverCompleteDialog(
    order: Order,
    onDismiss: () -> Unit,
    onConfirm: (markPaid: Boolean, emptyCansReturned: Long, proofNote: String) -> Unit
) {
    val context = LocalContext.current
    var markPaid by remember { mutableStateOf(order.paymentMode != PaymentMode.CREDIT.name) }
    var emptyText by remember { mutableStateOf("0") }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var previewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        selectedPhotoUri = uri
    }

    LaunchedEffect(selectedPhotoUri) {
        val uri = selectedPhotoUri
        if (uri == null) {
            previewBitmap = null
            return@LaunchedEffect
        }
        previewBitmap = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = 4 })?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("डिलीवरी पुष्टि") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${order.customerName} — ${order.quantity} × ${order.productNameHi}", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = markPaid, onClick = { markPaid = true }, label = { Text("भुगतान मिला") })
                    FilterChip(selected = !markPaid, onClick = { markPaid = false }, label = { Text("उधार / बाकी") })
                }
                OutlinedTextField(
                    value = emptyText,
                    onValueChange = { emptyText = it.filter(Char::isDigit) },
                    label = { Text("वापस आए खाली कैन") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (selectedPhotoUri == null) "प्रूफ फोटो चुनें (वैकल्पिक)" else "दूसरी फोटो चुनें")
                }
                previewBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp,
                        contentDescription = "डिलीवरी प्रूफ प्रीव्यू",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(10.dp))
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val empty = emptyText.toLongOrNull() ?: 0L
                    val stamp = SimpleDateFormat("dd MMM hh:mm a", Locale("en", "IN")).apply {
                        timeZone = TimeZone.getTimeZone("Asia/Kolkata")
                    }.format(Date())
                    val proof = if (selectedPhotoUri != null) "ड्राइवर फोटो ($stamp)" else "ड्राइवर पुष्टि ($stamp)"
                    onConfirm(markPaid, empty, proof)
                }
            ) { Text("पूर्ण करें") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}
