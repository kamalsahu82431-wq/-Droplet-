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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Customer
import com.example.data.model.DeliveryStaff
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMode
import com.example.data.model.PaymentStatus
import com.example.data.model.UiState
import com.example.ui.components.EmptySectionCard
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
fun DeliveryScreen(viewModel: ErpViewModel) {
    val context = LocalContext.current
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val customersState by viewModel.customersState.collectAsStateWithLifecycle()
    val staffState by viewModel.staffState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var assignTarget by remember { mutableStateOf<Order?>(null) }
    var deliverTarget by remember { mutableStateOf<Order?>(null) }
    var showAddStaffDialog by remember { mutableStateOf(false) }
    var verifyPinTarget by remember { mutableStateOf<DeliveryStaff?>(null) }
    var resetPinTarget by remember { mutableStateOf<DeliveryStaff?>(null) }

    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val staffList = (staffState as? UiState.Success)?.data.orEmpty()
    val customersById = remember(customers) { customers.associateBy { it.id } }

    val pendingOrders = orders.filter {
        OrderStatus.fromRaw(it.status) in setOf(OrderStatus.PLACED, OrderStatus.ASSIGNED, OrderStatus.OUT_FOR_DELIVERY)
    }
    val completedOrders = orders.filter { OrderStatus.fromRaw(it.status) == OrderStatus.DELIVERED }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "डिलीवरी प्रबंधन",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "स्टाफ असाइनमेंट, 4-अंक PIN सत्यापन, Google Maps नेविगेशन व कैश रिपोर्ट",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("delivery_tab_orders")
                        ) { Text("डिलीवरी ऑर्डर (${pendingOrders.size})") }
                        SegmentedButton(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("delivery_tab_staff")
                        ) { Text("स्टाफ व कैश (${staffList.size})") }
                    }
                }
            }

            if (selectedTab == 0) {
                if (pendingOrders.isNotEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = AmberWarningContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberWarning)
                                Text(
                                    text = "अलर्ट: ${pendingOrders.size} ऑर्डर डिलीवरी के लिए लंबित हैं।",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                when (ordersState) {
                    is UiState.Loading -> item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> item {
                        EmptySectionCard(
                            icon = Icons.Rounded.LocalShipping,
                            title = "डिलीवरी ऑर्डर लोड नहीं हो सके",
                            subtitle = (ordersState as UiState.Error).message
                        )
                    }
                    is UiState.Success -> {
                        if (pendingOrders.isEmpty() && completedOrders.isEmpty()) {
                            item {
                                EmptySectionCard(
                                    icon = Icons.Rounded.LocalShipping,
                                    title = "अभी कोई डिलीवरी ऑर्डर नहीं",
                                    subtitle = "'ऑर्डर' टैब से नया ऑर्डर बनाते ही वह यहाँ डिलीवरी व मैप नेविगेशन के लिए दिखेगा।"
                                )
                            }
                        } else {
                            if (pendingOrders.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "सक्रिय डिलीवरी",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                items(pendingOrders, key = { it.id }) { order ->
                                    DeliveryOrderCard(
                                        order = order,
                                        customer = customersById[order.customerId],
                                        isBusy = isBusy,
                                        onAssignClick = { assignTarget = order },
                                        onStartDispatch = {
                                            viewModel.updateOrderStatus(order, OrderStatus.OUT_FOR_DELIVERY)
                                        },
                                        onCompleteClick = { deliverTarget = order },
                                        onNavigateMaps = {
                                            val cust = customersById[order.customerId]
                                            val query = listOfNotNull(
                                                cust?.address?.takeIf { it.isNotBlank() },
                                                cust?.area?.takeIf { it.isNotBlank() },
                                                "Dhuma Madhya Pradesh"
                                            ).joinToString(", ")
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(query)}"))
                                            runCatching { context.startActivity(intent) }
                                        },
                                        onCallCustomer = {
                                            val phone = customersById[order.customerId]?.phone.orEmpty()
                                            if (phone.isNotBlank()) {
                                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                                                runCatching { context.startActivity(dialIntent) }
                                            }
                                        }
                                    )
                                }
                            }

                            if (completedOrders.isNotEmpty()) {
                                item {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "पूर्ण डिलीवरी (${completedOrders.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                items(completedOrders.take(15), key = { it.id }) { order ->
                                    CompletedDeliveryRow(order)
                                }
                            }
                        }
                    }
                }
            } else {
                // Cash collection overview
                item {
                    val cashCollected = orders.filter {
                        it.paymentStatus == PaymentStatus.PAID.name && it.paymentMode == PaymentMode.COD.name
                    }.sumOf { it.totalAmountInr }
                    val upiCollected = orders.filter {
                        it.paymentStatus == PaymentStatus.PAID.name && it.paymentMode in setOf(PaymentMode.UPI.name, PaymentMode.BANK_TRANSFER.name)
                    }.sumOf { it.totalAmountInr }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KpiMetricCard(
                            title = "कुल कैश कलेक्शन",
                            value = formatInr(cashCollected),
                            subtitle = "COD भुगतान पूर्ण",
                            icon = Icons.Rounded.CheckCircle,
                            accentColor = SuccessGreen,
                            containerColor = SuccessGreenContainer,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            title = "ऑनलाइन कलेक्शन",
                            value = formatInr(upiCollected),
                            subtitle = "UPI / बैंक ट्रांसफर",
                            icon = Icons.Rounded.VerifiedUser,
                            accentColor = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                when (staffState) {
                    is UiState.Loading -> item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> item {
                        EmptySectionCard(
                            icon = Icons.Rounded.Badge,
                            title = "स्टाफ सूची लोड नहीं हुई",
                            subtitle = (staffState as UiState.Error).message
                        )
                    }
                    is UiState.Success -> {
                        if (staffList.isEmpty()) {
                            item {
                                EmptySectionCard(
                                    icon = Icons.Rounded.PersonAdd,
                                    title = "अभी कोई डिलीवरी स्टाफ नहीं",
                                    subtitle = "नीचे '+' बटन दबाकर सुरक्षित 4-अंक PIN के साथ डिलीवरी स्टाफ जोड़ें।",
                                    actionContent = {
                                        Button(onClick = { showAddStaffDialog = true }) {
                                            Text("पहला स्टाफ जोड़ें")
                                        }
                                    }
                                )
                            }
                        } else {
                            items(staffList, key = { it.id }) { staff ->
                                val staffOrders = orders.filter { it.assignedStaffId == staff.id || (it.assignedStaffId.isBlank() && it.assignedStaffName.equals(staff.name, ignoreCase = true)) }
                                val staffCash = staffOrders.filter { it.paymentStatus == PaymentStatus.PAID.name && it.paymentMode == PaymentMode.COD.name }.sumOf { it.totalAmountInr }
                                val staffDelivered = staffOrders.count { OrderStatus.fromRaw(it.status) == OrderStatus.DELIVERED }
                                val staffPending = staffOrders.count { OrderStatus.fromRaw(it.status) in setOf(OrderStatus.PLACED, OrderStatus.ASSIGNED, OrderStatus.OUT_FOR_DELIVERY) }
                                DeliveryStaffCard(
                                    staff = staff,
                                    deliveredCount = staffDelivered,
                                    pendingCount = staffPending,
                                    cashCollectedInr = staffCash,
                                    onVerifyPinClick = { verifyPinTarget = staff },
                                    onResetPinClick = { resetPinTarget = staff }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (viewModel.isAdmin && selectedTab == 1) {
            FloatingActionButton(
                onClick = { showAddStaffDialog = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .testTag("add_delivery_staff_fab")
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = "नया डिलीवरी स्टाफ जोड़ें")
            }
        }
    }

    assignTarget?.let { order ->
        AssignStaffDialog(
            order = order,
            staffList = staffList,
            onDismiss = { assignTarget = null },
            onAssign = { staff ->
                viewModel.assignOrder(order, staff)
                assignTarget = null
            }
        )
    }

    deliverTarget?.let { order ->
        CompleteDeliveryProofDialog(
            order = order,
            onDismiss = { deliverTarget = null },
            onConfirm = { markPaid, emptyReturned, proofNote ->
                viewModel.updateOrderStatus(order, OrderStatus.DELIVERED, markPaid, emptyReturned, proofNote)
                deliverTarget = null
            }
        )
    }

    if (showAddStaffDialog) {
        AddStaffDialog(
            onDismiss = { showAddStaffDialog = false },
            onSave = { name, phone, vehicle, pin ->
                viewModel.addDeliveryStaff(name, phone, vehicle, pin)
                showAddStaffDialog = false
            }
        )
    }

    verifyPinTarget?.let { staff ->
        VerifyStaffPinDialog(
            staff = staff,
            onDismiss = { verifyPinTarget = null },
            onVerify = { pin -> viewModel.verifyStaffPin(staff, pin) }
        )
    }

    resetPinTarget?.let { staff ->
        ResetStaffPinDialog(
            staff = staff,
            onDismiss = { resetPinTarget = null },
            onReset = { newPin ->
                viewModel.resetStaffPin(staff, newPin)
                resetPinTarget = null
            }
        )
    }
}

@Composable
private fun DeliveryOrderCard(
    order: Order,
    customer: Customer?,
    isBusy: Boolean,
    onAssignClick: () -> Unit,
    onStartDispatch: () -> Unit,
    onCompleteClick: () -> Unit,
    onNavigateMaps: () -> Unit,
    onCallCustomer: () -> Unit
) {
    val status = OrderStatus.fromRaw(order.status)
    val payMode = PaymentMode.fromRaw(order.paymentMode)
    val payStatus = PaymentStatus.fromRaw(order.paymentStatus)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(order.customerName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${order.orderNumber} • ${formatIstTimestamp(order.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    label = status.labelHi,
                    backgroundColor = if (status == OrderStatus.OUT_FOR_DELIVERY) MaterialTheme.colorScheme.secondaryContainer else AmberWarningContainer,
                    contentColor = if (status == OrderStatus.OUT_FOR_DELIVERY) MaterialTheme.colorScheme.secondary else AmberWarning
                )
            }

            Text(
                text = "${order.quantity} × ${order.productNameHi}  •  ${formatInr(order.totalAmountInr)} (${payMode.labelHi})",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
            )
            if (customer != null && (customer.address.isNotBlank() || customer.area.isNotBlank())) {
                Text(
                    text = "पता: ${listOf(customer.address, customer.area).filter { it.isNotBlank() }.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (order.assignedStaffName.isNotBlank()) {
                Text(
                    text = "स्टाफ: ${order.assignedStaffName} • भुगतान: ${payStatus.labelHi}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (order.deliveryNote.isNotBlank()) {
                Text(
                    text = "नोट: ${order.deliveryNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onNavigateMaps,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("delivery_maps_${order.id}")
                ) {
                    Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("मैप", maxLines = 1)
                }
                if (!customer?.phone.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = onCallCustomer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("delivery_call_${order.id}")
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("कॉल", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onAssignClick,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("delivery_assign_${order.id}")
                ) {
                    Text(if (order.assignedStaffName.isBlank()) "स्टाफ" else "बदलें", maxLines = 1)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (status != OrderStatus.OUT_FOR_DELIVERY) {
                    OutlinedButton(
                        onClick = onStartDispatch,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("रास्ते में", maxLines = 1)
                    }
                }
                Button(
                    onClick = onCompleteClick,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("delivery_complete_${order.id}")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("डिलीवरी पूर्ण", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun CompletedDeliveryRow(order: Order) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(order.customerName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                StatusPill(label = "डिलीवर पूर्ण", backgroundColor = SuccessGreenContainer, contentColor = SuccessGreen)
            }
            Text(
                text = "${order.quantity} × ${order.productNameHi} • ${formatInr(order.totalAmountInr)} • खाली कैन वापस: ${order.emptyCansReturned}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (order.proofNote.isNotBlank()) {
                Text(
                    text = "प्रमाण: ${order.proofNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun DeliveryStaffCard(
    staff: DeliveryStaff,
    deliveredCount: Int,
    pendingCount: Int,
    cashCollectedInr: Double,
    onVerifyPinClick: () -> Unit,
    onResetPinClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(staff.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${staff.phone}" + if (staff.vehicleNumber.isNotBlank()) " • ${staff.vehicleNumber}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPill(
                    label = "PIN सुरक्षित",
                    backgroundColor = SuccessGreenContainer,
                    contentColor = SuccessGreen
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$deliveredCount", style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold))
                        Text("डिलीवर", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$pendingCount", style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold))
                        Text("लंबित", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(shape = RoundedCornerShape(10.dp), color = SuccessGreenContainer.copy(alpha = 0.6f), modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(formatInr(cashCollectedInr), style = MaterialTheme.typography.titleSmall.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold), color = SuccessGreen)
                        Text("कैश", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onVerifyPinClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("verify_pin_${staff.id}")
                ) {
                    Icon(Icons.Rounded.Pin, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PIN जांचें", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onResetPinClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("reset_pin_${staff.id}")
                ) {
                    Icon(Icons.Rounded.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PIN रीसेट", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun AssignStaffDialog(
    order: Order,
    staffList: List<DeliveryStaff>,
    onDismiss: () -> Unit,
    onAssign: (DeliveryStaff) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("डिलीवरी स्टाफ चुनें") },
        text = {
            if (staffList.isEmpty()) {
                Text("पहले 'स्टाफ व कैश' टैब में जाकर कम से कम एक डिलीवरी स्टाफ जोड़ें।")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${order.orderNumber} — ${order.customerName}", style = MaterialTheme.typography.bodyMedium)
                    staffList.forEach { staff ->
                        Surface(
                            onClick = { onAssign(staff) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(staff.name, style = MaterialTheme.typography.titleSmall)
                                    Text(staff.phone, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("चुनें", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

@Composable
private fun CompleteDeliveryProofDialog(
    order: Order,
    onDismiss: () -> Unit,
    onConfirm: (markPaid: Boolean, emptyCansReturned: Long, proofNote: String) -> Unit
) {
    val context = LocalContext.current
    var markPaid by remember { mutableStateOf(order.paymentMode != PaymentMode.CREDIT.name) }
    var emptyCansText by remember { mutableStateOf("0") }
    var proofNote by remember { mutableStateOf("") }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var previewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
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
                    val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                    BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("डिलीवरी पुष्टि व प्रमाण") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${order.customerName} — ${order.quantity} × ${order.productNameHi}", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = markPaid, onClick = { markPaid = true }, label = { Text("भुगतान मिला") })
                    FilterChip(selected = !markPaid, onClick = { markPaid = false }, label = { Text("उधार / बाकी") })
                }
                OutlinedTextField(
                    value = emptyCansText,
                    onValueChange = { emptyCansText = it.filter(Char::isDigit) },
                    label = { Text("वापस आए खाली कैन") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = proofNote,
                    onValueChange = { proofNote = it },
                    label = { Text("पुष्टि नोट (वैकल्पिक)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("pick_proof_photo")
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (selectedPhotoUri == null) "प्रूफ फोटो चुनें (लोकल प्रीव्यू)" else "दूसरी फोटो चुनें")
                }
                previewBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp,
                        contentDescription = "डिलीवरी प्रूफ फोटो प्रीव्यू",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(12.dp))
                    )
                    Text(
                        text = "नोट: क्लाउड फोटो अपलोड के लिए Firebase Storage सक्रिय करें; अभी लोकल प्रीव्यू व टाइमस्टैम्प प्रमाण सहेजा जाएगा।",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val emptyCans = emptyCansText.toLongOrNull() ?: 0L
                    val stamp = SimpleDateFormat("dd MMM hh:mm a", Locale("en", "IN")).apply {
                        timeZone = TimeZone.getTimeZone("Asia/Kolkata")
                    }.format(Date())
                    val finalProof = buildString {
                        if (selectedPhotoUri != null) append("फोटो चयनित ($stamp)")
                        if (proofNote.isNotBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append(proofNote.trim())
                        }
                        if (isEmpty()) append("ग्राहक पुष्टि ($stamp)")
                    }
                    onConfirm(markPaid, emptyCans, finalProof)
                }
            ) { Text("डिलीवरी पूर्ण करें") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

@Composable
private fun AddStaffDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, vehicle: String, pin: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var vehicle by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("नया डिलीवरी स्टाफ जोड़ें") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("स्टाफ का नाम") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(13) },
                    label = { Text("मोबाइल नंबर") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = vehicle, onValueChange = { vehicle = it }, label = { Text("वाहन नंबर (वैकल्पिक)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter(Char::isDigit).take(4) },
                    label = { Text("4-अंक सुरक्षित PIN") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!err.isNullOrBlank()) {
                    Text(err.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        name.trim().length < 2 -> err = "सही नाम दर्ज करें।"
                        phone.trim().length < 8 -> err = "सही मोबाइल नंबर दर्ज करें।"
                        pin.length != 4 -> err = "पूरे 4-अंक का PIN दर्ज करें।"
                        else -> onSave(name.trim(), phone.trim(), vehicle.trim(), pin)
                    }
                }
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

@Composable
private fun VerifyStaffPinDialog(
    staff: DeliveryStaff,
    onDismiss: () -> Unit,
    onVerify: (String) -> Boolean
) {
    var pin by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var verified by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${staff.name} — PIN सत्यापन") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter(Char::isDigit).take(4)
                        statusMsg = null
                    },
                    label = { Text("4-अंक PIN दर्ज करें") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                statusMsg?.let { msg ->
                    Text(
                        text = msg,
                        color = if (verified) SuccessGreen else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ok = onVerify(pin)
                    verified = ok
                    statusMsg = if (ok) "PIN सत्यापित! स्टाफ पहचान सही है।" else "गलत PIN! कृपया पुनः जांचें।"
                }
            ) { Text("सत्यापित करें") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("बंद करें") } }
    )
}

@Composable
private fun ResetStaffPinDialog(
    staff: DeliveryStaff,
    onDismiss: () -> Unit,
    onReset: (String) -> Unit
) {
    var newPin by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${staff.name} — नया PIN सेट करें") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "सुरक्षा के लिए नया PIN salted SHA-256 हैश के रूप में सहेजा जाएगा।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = {
                        newPin = it.filter(Char::isDigit).take(4)
                        err = null
                    },
                    label = { Text("नया 4-अंक PIN") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                err?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newPin.length != 4) {
                        err = "कृपया पूरे 4 अंक का नया PIN दर्ज करें।"
                    } else {
                        onReset(newPin)
                    }
                }
            ) { Text("PIN रीसेट करें") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}
