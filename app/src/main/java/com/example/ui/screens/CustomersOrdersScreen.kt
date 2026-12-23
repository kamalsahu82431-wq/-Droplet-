package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Customer
import com.example.data.model.CustomerType
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMode
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.UiState
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatIstTimestamp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.viewmodel.ErpViewModel

@Composable
fun CustomersOrdersScreen(viewModel: ErpViewModel) {
    val customersState by viewModel.customersState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Orders, 1 = Customers
    var orderFilter by remember { mutableStateOf("ALL") }
    var customerSearch by remember { mutableStateOf("") }
    var showAddCustomer by remember { mutableStateOf(false) }
    var showCreateOrder by remember { mutableStateOf(false) }

    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val products = (productsState as? UiState.Success)?.data.orEmpty()

    val filteredOrders = remember(orders, orderFilter) {
        when (orderFilter) {
            "PENDING" -> orders.filter {
                OrderStatus.fromRaw(it.status) in setOf(
                    OrderStatus.PLACED, OrderStatus.ASSIGNED, OrderStatus.OUT_FOR_DELIVERY
                )
            }
            "DELIVERED" -> orders.filter { OrderStatus.fromRaw(it.status) == OrderStatus.DELIVERED }
            else -> orders
        }
    }

    val filteredCustomers = remember(customers, customerSearch) {
        val q = customerSearch.trim().lowercase()
        if (q.isEmpty()) customers
        else customers.filter {
            it.name.lowercase().contains(q) || it.area.lowercase().contains(q) || it.phone.contains(q)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (viewModel.isAdmin) {
                ExtendedFloatingActionButton(
                    onClick = {
                        if (selectedTab == 0) showCreateOrder = true else showAddCustomer = true
                    },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 0) Icons.Rounded.Add else Icons.Rounded.PersonAdd,
                            contentDescription = null
                        )
                    },
                    text = { Text(if (selectedTab == 0) "नया ऑर्डर" else "नया ग्राहक") },
                    modifier = Modifier.testTag(if (selectedTab == 0) "create_order_fab" else "add_customer_fab")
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
                Text(
                    text = "ऑर्डर और ग्राहक प्रबंधन",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("ऑर्डर (${orders.size})", "ग्राहक (${customers.size})").forEachIndexed { idx, label ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(idx, 2),
                            onClick = { selectedTab = idx },
                            selected = selectedTab == idx,
                            modifier = Modifier.testTag("ops_tab_$idx")
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("ALL" to "सभी", "PENDING" to "लंबित", "DELIVERED" to "डिलीवर").forEach { (key, label) ->
                            FilterChip(
                                selected = orderFilter == key,
                                onClick = { orderFilter = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                if (filteredOrders.isEmpty()) {
                    item {
                        EmptySectionCard(
                            icon = Icons.Rounded.ReceiptLong,
                            title = "कोई ऑर्डर नहीं मिला",
                            subtitle = if (customers.isEmpty() || products.isEmpty())
                                "ऑर्डर बनाने से पहले कम से कम एक ग्राहक और एक उत्पाद जोड़ें।"
                            else "'+ नया ऑर्डर' बटन से नया ऑर्डर दर्ज करें।"
                        )
                    }
                } else {
                    items(filteredOrders, key = { it.id }) { order ->
                        OrderCard(
                            order = order,
                            canManage = viewModel.isAdmin,
                            onAdvance = { status, markPaid ->
                                viewModel.updateOrderStatus(order, status, markPaid)
                            }
                        )
                    }
                }
            } else {
                item {
                    OutlinedTextField(
                        value = customerSearch,
                        onValueChange = { customerSearch = it },
                        placeholder = { Text("नाम, क्षेत्र या मोबाइल से खोजें...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (filteredCustomers.isEmpty()) {
                    item {
                        EmptySectionCard(
                            icon = Icons.Rounded.People,
                            title = "कोई ग्राहक दर्ज नहीं है",
                            subtitle = "'+ नया ग्राहक' दबाकर पहला ग्राहक जोड़ें और खाली कैन व बकाया ट्रैक करें।"
                        )
                    }
                } else {
                    items(filteredCustomers, key = { it.id }) { customer ->
                        CustomerCard(customer)
                    }
                }
            }
        }
    }

    if (showAddCustomer) {
        AddCustomerDialog(
            onDismiss = { showAddCustomer = false },
            onSave = { name, phone, address, area, type, due, emptyCans, monthly ->
                viewModel.addCustomer(name, phone, address, area, type, due, emptyCans, monthly)
                showAddCustomer = false
            }
        )
    }

    if (showCreateOrder) {
        CreateOrderDialog(
            customers = customers,
            products = products,
            onDismiss = { showCreateOrder = false },
            onCreate = { customer, product, qty, mode, note, staff ->
                viewModel.createOrder(customer, product, qty, mode, note, staff)
                showCreateOrder = false
            }
        )
    }
}

@Composable
private fun OrderCard(
    order: Order,
    canManage: Boolean,
    onAdvance: (OrderStatus, Boolean) -> Unit
) {
    val status = OrderStatus.fromRaw(order.status)
    val payStatus = PaymentStatus.fromRaw(order.paymentStatus)
    val (bgColor, fgColor) = when (status) {
        OrderStatus.DELIVERED -> SuccessGreenContainer to SuccessGreen
        OrderStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
        OrderStatus.OUT_FOR_DELIVERY -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        else -> AmberWarningContainer to AmberWarning
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = order.orderNumber,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = DisplayFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
                StatusPill(label = status.labelHi, backgroundColor = bgColor, contentColor = fgColor)
            }
            Text(
                text = order.customerName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${order.quantity} × ${order.productNameHi}  •  ${PaymentMode.fromRaw(order.paymentMode).labelHi}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatInr(order.totalAmountInr),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                StatusPill(
                    label = payStatus.labelHi,
                    backgroundColor = if (payStatus == PaymentStatus.PAID) SuccessGreenContainer else AmberWarningContainer,
                    contentColor = if (payStatus == PaymentStatus.PAID) SuccessGreen else AmberWarning
                )
            }
            Text(
                text = formatIstTimestamp(order.createdAt) +
                    if (order.assignedStaffName.isNotBlank()) " • स्टाफ: ${order.assignedStaffName}" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (canManage && status != OrderStatus.DELIVERED && status != OrderStatus.CANCELLED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (status == OrderStatus.PLACED) {
                        OutlinedButton(
                            onClick = { onAdvance(OrderStatus.OUT_FOR_DELIVERY, false) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("रवाना करें")
                        }
                    }
                    Button(
                        onClick = { onAdvance(OrderStatus.DELIVERED, true) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("डिलीवर + भुगतान")
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerCard(customer: Customer) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = customer.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(
                    label = CustomerType.fromRaw(customer.customerType).labelHi,
                    backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(4.dp))
                    Text(customer.phone, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (customer.area.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(4.dp))
                        Text(customer.area, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (customer.outstandingBalanceInr > 0) AmberWarningContainer.copy(alpha = 0.7f)
                    else SuccessGreenContainer.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("बकाया राशि", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = formatInr(customer.outstandingBalanceInr),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold),
                            color = if (customer.outstandingBalanceInr > 0) AmberWarning else SuccessGreen
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                        }
                        Column {
                            Text("खाली कैन", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${customer.emptyCansHeld}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddCustomerDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, CustomerType, Double, Long, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("धूमा बाजार") }
    var address by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(CustomerType.HOUSEHOLD) }
    var due by remember { mutableStateOf("0") }
    var emptyCans by remember { mutableStateOf("0") }
    var monthly by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("नया ग्राहक जोड़ें") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("ग्राहक / दुकान का नाम") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("मोबाइल नंबर") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it },
                    label = { Text("क्षेत्र / मोहल्ला") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("पूरा पता") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CustomerType.entries.forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.labelHi) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = due,
                        onValueChange = { due = it },
                        label = { Text("बकाया (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = emptyCans,
                        onValueChange = { emptyCans = it },
                        label = { Text("खाली कैन") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("मासिक बिलिंग (Monthly Billing)")
                    Switch(checked = monthly, onCheckedChange = { monthly = it })
                }
                if (!err.isNullOrBlank()) {
                    Text(err.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        name.trim().length < 2 -> err = "नाम कम से कम 2 अक्षर का लिखें।"
                        phone.trim().length < 8 -> err = "सही मोबाइल नंबर दर्ज करें।"
                        else -> onSave(
                            name, phone, address, area, type,
                            due.trim().toDoubleOrNull() ?: 0.0,
                            emptyCans.trim().toLongOrNull() ?: 0L,
                            monthly
                        )
                    }
                }
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun CreateOrderDialog(
    customers: List<Customer>,
    products: List<Product>,
    onDismiss: () -> Unit,
    onCreate: (Customer, Product, Long, PaymentMode, String, String) -> Unit
) {
    var selectedCustomer by remember { mutableStateOf(customers.firstOrNull()) }
    var selectedProduct by remember { mutableStateOf(products.firstOrNull()) }
    var qtyText by remember { mutableStateOf("2") }
    var mode by remember { mutableStateOf(PaymentMode.COD) }
    var note by remember { mutableStateOf("") }
    var staff by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("नया ऑर्डर दर्ज करें") },
        text = {
            if (customers.isEmpty() || products.isEmpty()) {
                Text("ऑर्डर बनाने के लिए पहले 'ग्राहक' और 'उत्पाद' जोड़ें।")
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("ग्राहक चुनें:", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        customers.forEach { c ->
                            FilterChip(
                                selected = selectedCustomer?.id == c.id,
                                onClick = { selectedCustomer = c },
                                label = { Text(c.name) }
                            )
                        }
                    }
                    Text("उत्पाद चुनें:", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        products.forEach { p ->
                            FilterChip(
                                selected = selectedProduct?.id == p.id,
                                onClick = { selectedProduct = p },
                                label = { Text("${p.nameHi} (₹${p.priceInr.toInt()})") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("मात्रा") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("भुगतान माध्यम:", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaymentMode.entries.forEach { pm ->
                            FilterChip(selected = mode == pm, onClick = { mode = pm }, label = { Text(pm.labelHi) })
                        }
                    }
                    OutlinedTextField(
                        value = staff,
                        onValueChange = { staff = it },
                        label = { Text("डिलीवरी स्टाफ नाम (वैकल्पिक)") },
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
                    val qty = qtyText.trim().toLongOrNull() ?: 0L
                    val previewTotal = qty * (selectedProduct?.priceInr ?: 0.0)
                    Text(
                        text = "कुल राशि: ${formatInr(previewTotal)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (!err.isNullOrBlank()) {
                        Text(err.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        },
        confirmButton = {
            if (customers.isNotEmpty() && products.isNotEmpty()) {
                Button(
                    onClick = {
                        val c = selectedCustomer
                        val p = selectedProduct
                        val q = qtyText.trim().toLongOrNull() ?: 0L
                        if (c == null || p == null || q < 1L) {
                            err = "ग्राहक, उत्पाद और सही मात्रा चुनें।"
                        } else {
                            onCreate(c, p, q, mode, note, staff)
                        }
                    }
                ) { Text("ऑर्डर बनाएं") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
