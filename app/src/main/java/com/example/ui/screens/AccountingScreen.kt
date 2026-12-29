package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Customer
import com.example.data.model.FinancialTransaction
import com.example.data.model.TxnType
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
import com.example.util.PdfReportGenerator
import com.example.viewmodel.ErpViewModel

@Composable
fun AccountingScreen(viewModel: ErpViewModel) {
    val context = LocalContext.current
    val summary by viewModel.accountingSummary.collectAsStateWithLifecycle()
    val txnState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val customersState by viewModel.customersState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val branchesState by viewModel.branchesState.collectAsStateWithLifecycle()

    var outflowType by remember { mutableStateOf<TxnType?>(null) }
    var collectTarget by remember { mutableStateOf<Customer?>(null) }

    val txns = (txnState as? UiState.Success)?.data.orEmpty()
    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val allOrders = (ordersState as? UiState.Success)?.data.orEmpty()
    val dueCustomers = customers.filter { it.outstandingBalanceInr > 0.0 }
    val branchName = (branchesState as? UiState.Success)?.data?.firstOrNull()?.nameHi ?: "धूमा मुख्य शाखा"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "खाता-बही व रिपोर्ट",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "नकद/ऑनलाइन बिक्री, बकाया वसूली, खर्च, सप्लायर भुगतान व स्थायी PDF रिपोर्ट",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Security Notice — Live payment gateway disabled per user rule
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text(
                        text = "सुरक्षा नियम: रियल ऑनलाइन पेमेंट गेटवे एडमिन अनुमति के बिना सक्रिय नहीं है। सभी लेनदेन डुप्लीकेट-प्रूफ व स्थायी (Immutable) हैं।",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Profit / Loss KPI Summary
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = "कुल आवक (बिक्री+वसूली)",
                        value = formatInr(summary.totalInflowInr),
                        subtitle = "नकद: ${formatInr(summary.cashSalesInr)} • ऑनलाइन: ${formatInr(summary.onlineSalesInr)}",
                        icon = Icons.Rounded.TrendingUp,
                        accentColor = SuccessGreen,
                        containerColor = SuccessGreenContainer,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "कुल खर्च व भुगतान",
                        value = formatInr(summary.totalOutflowInr),
                        subtitle = "खर्च: ${formatInr(summary.expensesInr)} • सप्लायर: ${formatInr(summary.supplierPaymentsInr)}",
                        icon = Icons.Rounded.TrendingDown,
                        accentColor = AmberWarning,
                        containerColor = AmberWarningContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("अनुमानित लाभ / हानि (कुल)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = formatInr(summary.estimatedProfitInr),
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold),
                                color = if (summary.estimatedProfitInr >= 0) SuccessGreen else MaterialTheme.colorScheme.error
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("ग्राहकों पर बकाया", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = formatInr(summary.totalOutstandingInr),
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold),
                                color = AmberWarning
                            )
                        }
                    }
                }
            }
        }

        // Action Buttons
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { outflowType = TxnType.EXPENSE },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("acct_add_expense")
                ) {
                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("खर्च दर्ज", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { outflowType = TxnType.SUPPLIER_PAYMENT },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("acct_add_supplier")
                ) {
                    Icon(Icons.Rounded.AccountBalance, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("सप्लायर", maxLines = 1)
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val result = PdfReportGenerator.generateAndShareAccountingPdf(
                        context = context,
                        branchName = branchName,
                        summary = summary,
                        transactions = txns,
                        dueCustomers = dueCustomers
                    )
                    result.onFailure { err ->
                        Toast.makeText(context, "PDF रिपोर्ट त्रुटि: ${err.message}", Toast.LENGTH_LONG).show()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("acct_share_pdf")
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("PDF रिपोर्ट तैयार व शेयर करें")
            }
        }

        // Customers with Outstanding Dues
        item {
            Spacer(Modifier.height(4.dp))
            Text("बकाया वसूली (${dueCustomers.size} ग्राहक)", style = MaterialTheme.typography.titleMedium)
        }
        if (dueCustomers.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "किसी भी ग्राहक पर बकाया राशि नहीं है।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(dueCustomers, key = { it.id }) { cust ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cust.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${cust.phone} • खाली कैन: ${cust.emptyCansHeld}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = formatInr(cust.outstandingBalanceInr),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold),
                                color = AmberWarning
                            )
                            IconButton(
                                onClick = {
                                    val reminderText = buildString {
                                        append("💧 *Droplet — सृजन मिनरल वाटर धूमा*\n")
                                        append("नमस्ते ${cust.name} जी,\n")
                                        append("आपकी बकाया राशि: ${formatInr(cust.outstandingBalanceInr)}\n")
                                        if (cust.emptyCansHeld > 0L) {
                                            append("खाली 20L कैन बाकी: ${cust.emptyCansHeld}\n")
                                        }
                                        append("कृपया सुविधा अनुसार भुगतान करें। धन्यवाद!\n\n")
                                        append("Hello ${cust.name}, your pending balance is ${formatInr(cust.outstandingBalanceInr)}")
                                        if (cust.emptyCansHeld > 0L) append(" (Empty cans: ${cust.emptyCansHeld})")
                                        append(". Thank you — Srajan Mineral Water Dhuma.")
                                    }
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Droplet Payment Reminder — ${cust.name}")
                                        putExtra(Intent.EXTRA_TEXT, reminderText)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(shareIntent, "पेमेंट रिमाइंडर भेजें"))
                                    }
                                },
                                modifier = Modifier.testTag("remind_due_${cust.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = "पेमेंट रिमाइंडर शेयर करें",
                                    tint = AmberWarning
                                )
                            }
                            IconButton(
                                onClick = {
                                    val custOrders = allOrders.filter { it.customerId == cust.id }
                                    PdfReportGenerator.generateAndShareCustomerInvoicePdf(
                                        context = context,
                                        branchName = branchName,
                                        customer = cust,
                                        customerOrders = custOrders
                                    ).onFailure { err ->
                                        Toast.makeText(context, "बिल PDF त्रुटि: ${err.message}", Toast.LENGTH_LONG).show()
                                    }
                                },
                                modifier = Modifier.testTag("bill_pdf_${cust.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureAsPdf,
                                    contentDescription = "ग्राहक बिल PDF शेयर करें",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Button(
                                onClick = { collectTarget = cust },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("collect_due_${cust.id}")
                            ) {
                                Text("वसूली")
                            }
                        }
                    }
                }
            }
        }

        // Immutable Ledger Feed
        item {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text("स्थायी लेनदेन खाता-बही (${txns.size})", style = MaterialTheme.typography.titleMedium)
            }
        }

        when (txnState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                EmptySectionCard(
                    icon = Icons.Rounded.History,
                    title = "लेनदेन लोड नहीं हो सके",
                    subtitle = (txnState as UiState.Error).message
                )
            }
            is UiState.Success -> {
                if (txns.isEmpty()) {
                    item {
                        EmptySectionCard(
                            icon = Icons.Rounded.Payments,
                            title = "अभी कोई लेनदेन दर्ज नहीं",
                            subtitle = "बिक्री, वसूली, खर्च या सप्लायर भुगतान दर्ज करने पर वह यहाँ स्थायी रूप से दिखेगा।"
                        )
                    }
                } else {
                    items(txns.take(40), key = { it.id }) { txn ->
                        LedgerTransactionRow(txn)
                    }
                }
            }
        }
    }

    outflowType?.let { type ->
        OutflowDialog(
            txnType = type,
            onDismiss = { outflowType = null },
            onSave = { amt, desc, mode ->
                if (type == TxnType.SUPPLIER_PAYMENT) viewModel.recordSupplierPayment(amt, desc, mode)
                else viewModel.recordExpense(amt, desc, mode)
                outflowType = null
            }
        )
    }

    collectTarget?.let { customer ->
        CollectDueDialog(
            customer = customer,
            onDismiss = { collectTarget = null },
            onConfirm = { amt, mode ->
                viewModel.collectCustomerDue(customer, amt, mode)
                collectTarget = null
            }
        )
    }
}

@Composable
private fun LedgerTransactionRow(txn: FinancialTransaction) {
    val type = TxnType.fromRaw(txn.txnType)
    val isInflow = type in setOf(TxnType.SALE, TxnType.COLLECTION)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        label = type.labelHi,
                        backgroundColor = if (isInflow) SuccessGreenContainer else AmberWarningContainer,
                        contentColor = if (isInflow) SuccessGreen else AmberWarning
                    )
                    Text(txn.paymentMode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(txn.description, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(formatIstTimestamp(txn.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = (if (isInflow) "+" else "−") + formatInr(txn.amountInr),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold),
                color = if (isInflow) SuccessGreen else MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun OutflowDialog(
    txnType: TxnType,
    onDismiss: () -> Unit,
    onSave: (Double, String, String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("CASH") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        title = { Text(if (txnType == TxnType.SUPPLIER_PAYMENT) "सप्लायर भुगतान दर्ज करें" else "खर्च दर्ज करें") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("राशि (₹ INR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text(if (txnType == TxnType.SUPPLIER_PAYMENT) "सप्लायर का नाम व सामग्री" else "खर्च विवरण (डीज़ल, बिजली, मरम्मत)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("CASH" to "नकद", "UPI" to "UPI", "BANK_TRANSFER" to "बैंक").forEach { (k, l) ->
                        FilterChip(selected = mode == k, onClick = { mode = k }, label = { Text(l) })
                    }
                }
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.trim().toDoubleOrNull()
                    if (amt == null || amt <= 0.0) err = "सही राशि दर्ज करें।"
                    else if (desc.trim().length < 2) err = "विवरण लिखें।"
                    else onSave(amt, desc.trim(), mode)
                }
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

@Composable
private fun CollectDueDialog(
    customer: Customer,
    onDismiss: () -> Unit,
    onConfirm: (Double, String) -> Unit
) {
    var amountText by remember { mutableStateOf(customer.outstandingBalanceInr.toInt().toString()) }
    var mode by remember { mutableStateOf("CASH") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${customer.name} — बकाया वसूली") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("कुल बकाया: ${formatInr(customer.outstandingBalanceInr)}", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("वसूली राशि (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("CASH" to "नकद", "UPI" to "UPI", "BANK_TRANSFER" to "बैंक").forEach { (k, l) ->
                        FilterChip(selected = mode == k, onClick = { mode = k }, label = { Text(l) })
                    }
                }
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.trim().toDoubleOrNull()
                    if (amt == null || amt <= 0.0 || amt > customer.outstandingBalanceInr) {
                        err = "₹1 से ${formatInr(customer.outstandingBalanceInr)} के बीच राशि भरें।"
                    } else {
                        onConfirm(amt, mode)
                    }
                }
            ) { Text("वसूली दर्ज करें") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}
