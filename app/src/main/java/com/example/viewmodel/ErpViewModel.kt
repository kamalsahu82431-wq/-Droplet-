package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.ADMIN_BOOTSTRAP_EMAIL
import com.example.data.model.AccountingSummary
import com.example.data.model.AiMessage
import com.example.data.model.AuditLog
import com.example.data.model.Branch
import com.example.data.model.Customer
import com.example.data.model.CustomerRequest
import com.example.data.model.CustomerType
import com.example.data.model.DashboardMetrics
import com.example.data.model.DeliveryStaff
import com.example.data.model.FinancialTransaction
import com.example.data.model.InventoryItem
import com.example.data.model.InventoryItemType
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMode
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.data.model.ProductionLog
import com.example.data.model.TxnType
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.AiBusinessManager
import com.example.data.repository.DropletRepository
import com.example.util.BackupExporter
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

private const val TAG = "ErpViewModel"
private const val STOP_TIMEOUT_MILLIS = 5000L

sealed interface AiResponseState {
    data object Idle : AiResponseState
    data object Loading : AiResponseState
    data class Streaming(val text: String) : AiResponseState
    data class Error(val message: String) : AiResponseState
}

class ErpViewModel(
    private val repository: DropletRepository,
    private val aiManager: AiBusinessManager,
    val currentUserId: String,
    val userEmail: String,
    val displayName: String,
    val emailVerified: Boolean
) : ViewModel() {

    val isAdmin: Boolean = emailVerified && userEmail.equals(ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true)

    private val _profileState = MutableStateFlow<UiState<UserProfile>>(UiState.Loading)
    val profileState: StateFlow<UiState<UserProfile>> = _profileState.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _aiResponseState = MutableStateFlow<AiResponseState>(AiResponseState.Idle)
    val aiResponseState: StateFlow<AiResponseState> = _aiResponseState.asStateFlow()

    private fun <T> Flow<List<T>>.toUiStateFlow(label: String): StateFlow<UiState<List<T>>> =
        map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.message ?: "$label लोड नहीं हो सका।"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val branchesState: StateFlow<UiState<List<Branch>>> = repository.observeBranches(isAdmin).toUiStateFlow("शाखाएं")
    val productsState: StateFlow<UiState<List<Product>>> = repository.observeProducts(isAdmin).toUiStateFlow("उत्पाद")
    val customersState: StateFlow<UiState<List<Customer>>> = repository.observeCustomers(isAdmin).toUiStateFlow("ग्राहक")
    val ordersState: StateFlow<UiState<List<Order>>> = repository.observeOrders(isAdmin).toUiStateFlow("ऑर्डर")
    val inventoryState: StateFlow<UiState<List<InventoryItem>>> = repository.observeInventory(isAdmin).toUiStateFlow("इन्वेंट्री")
    val staffState: StateFlow<UiState<List<DeliveryStaff>>> = repository.observeDeliveryStaff(isAdmin).toUiStateFlow("डिलीवरी स्टाफ")
    val productionState: StateFlow<UiState<List<ProductionLog>>> = repository.observeProductionLogs(isAdmin).toUiStateFlow("उत्पादन लॉग")
    val transactionsState: StateFlow<UiState<List<FinancialTransaction>>> = repository.observeTransactions(isAdmin).toUiStateFlow("लेनदेन")
    val auditLogsState: StateFlow<UiState<List<AuditLog>>> = repository.observeAuditLogs(isAdmin).toUiStateFlow("ऑडिट लॉग")
    val aiMessagesState: StateFlow<UiState<List<AiMessage>>> = repository.observeAiMessages(currentUserId).toUiStateFlow("AI संदेश")
    val customerRequestsState: StateFlow<UiState<List<CustomerRequest>>> = repository.observeCustomerRequests(currentUserId).toUiStateFlow("ग्राहक अनुरोध")

    val accountingSummary: StateFlow<AccountingSummary> = combine(transactionsState, customersState) { txnS, custS ->
        val txns = (txnS as? UiState.Success)?.data.orEmpty()
        val customers = (custS as? UiState.Success)?.data.orEmpty()
        AccountingSummary(
            cashSalesInr = txns.filter { TxnType.fromRaw(it.txnType) == TxnType.SALE && it.paymentMode == "CASH" }.sumOf { it.amountInr },
            onlineSalesInr = txns.filter { TxnType.fromRaw(it.txnType) == TxnType.SALE && it.paymentMode in setOf("UPI", "BANK_TRANSFER") }.sumOf { it.amountInr },
            collectionsInr = txns.filter { TxnType.fromRaw(it.txnType) == TxnType.COLLECTION }.sumOf { it.amountInr },
            expensesInr = txns.filter { TxnType.fromRaw(it.txnType) == TxnType.EXPENSE }.sumOf { it.amountInr },
            supplierPaymentsInr = txns.filter { TxnType.fromRaw(it.txnType) == TxnType.SUPPLIER_PAYMENT }.sumOf { it.amountInr },
            totalOutstandingInr = customers.sumOf { it.outstandingBalanceInr }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), AccountingSummary())

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        productsState, customersState, ordersState, inventoryState, combine(transactionsState, productionState) { t, p -> t to p }
    ) { prodS, custS, ordS, invS, txnProd ->
        val products = (prodS as? UiState.Success)?.data.orEmpty()
        val customers = (custS as? UiState.Success)?.data.orEmpty()
        val orders = (ordS as? UiState.Success)?.data.orEmpty()
        val inventory = (invS as? UiState.Success)?.data.orEmpty()
        val txns = (txnProd.first as? UiState.Success)?.data.orEmpty()
        val prodLogs = (txnProd.second as? UiState.Success)?.data.orEmpty()

        val todayStart = startOfTodayIstMillis()
        DashboardMetrics(
            todaySalesInr = txns.filter { TxnType.fromRaw(it.txnType) in setOf(TxnType.SALE, TxnType.COLLECTION) && isOnOrAfter(it.createdAt, todayStart) }.sumOf { it.amountInr },
            todayExpensesInr = txns.filter { TxnType.fromRaw(it.txnType) in setOf(TxnType.EXPENSE, TxnType.SUPPLIER_PAYMENT) && isOnOrAfter(it.createdAt, todayStart) }.sumOf { it.amountInr },
            todayCansDelivered = orders.filter { OrderStatus.fromRaw(it.status) == OrderStatus.DELIVERED && isOnOrAfter(it.updatedAt ?: it.createdAt, todayStart) }.sumOf { it.quantity },
            pendingOrdersCount = orders.count { OrderStatus.fromRaw(it.status) in setOf(OrderStatus.PLACED, OrderStatus.ASSIGNED, OrderStatus.OUT_FOR_DELIVERY) },
            totalOutstandingInr = customers.sumOf { it.outstandingBalanceInr },
            customersWithDueCount = customers.count { it.outstandingBalanceInr > 0.0 },
            totalEmptyCansHeld = customers.sumOf { it.emptyCansHeld },
            lowStockItemsCount = products.count { it.stockQty <= it.lowStockThreshold } + inventory.count { it.quantity <= it.lowStockThreshold },
            totalCustomersCount = customers.size,
            totalProductsCount = products.size,
            todayProducedQty = prodLogs.filter { isOnOrAfter(it.createdAt, todayStart) }.sumOf { it.producedQty },
            todayWastageQty = prodLogs.filter { isOnOrAfter(it.createdAt, todayStart) }.sumOf { it.wastageQty }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), DashboardMetrics())

    init {
        viewModelScope.launch {
            val result = repository.ensureUserProfile(currentUserId, displayName, userEmail, isAdmin)
            _profileState.value = result.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "प्रोफ़ाइल लोड नहीं हो सकी।") }
            )
            if (isAdmin) {
                repository.ensureSuperAdminRecord(currentUserId, userEmail)
            }
        }
    }

    fun clearBanners() {
        _actionMessage.value = null
        _actionError.value = null
    }

    fun saveCustomerContact(name: String, phone: String) {
        viewModelScope.launch { repository.saveUserContact(currentUserId, name, phone, isAdmin) }
    }

    fun bootstrapDhumaWorkspace() = runMutation("धूमा मुख्य शाखा व 5 Droplet उत्पाद तैयार हो गए!") { repository.bootstrapDhumaWorkspace() }

    fun addBranch(code: String, name: String, nameHi: String, city: String, phone: String) =
        runMutation("नई शाखा सफलतापूर्वक जोड़ी गई।") { repository.addBranch(code, name, nameHi, city, phone) }

    fun saveProduct(
        existingId: String?, sku: String, name: String, nameHi: String, category: ProductCategory,
        unitLabel: String, priceInr: Double, depositInr: Double, packSize: Long, returnable: Boolean,
        stockQty: Long, lowStockThreshold: Long, description: String = "", imageUrl: String = "",
        active: Boolean, onSaved: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _actionError.value = null
            _actionMessage.value = null
            val res = repository.saveProduct(
                existingId, sku, name, nameHi, category, unitLabel, priceInr, depositInr,
                packSize, returnable, stockQty, lowStockThreshold, description, imageUrl, active
            )
            _isBusy.value = false
            res.fold(
                onSuccess = { savedId ->
                    onSaved(savedId)
                    _actionMessage.value = if (existingId.isNullOrBlank()) "नया उत्पाद व विवरण जोड़ा गया।" else "उत्पाद की कीमत व विवरण अपडेट हुआ।"
                },
                onFailure = { err -> _actionError.value = err.message ?: "उत्पाद सहेजा नहीं जा सका।" }
            )
        }
    }

    fun addCustomer(
        name: String, phone: String, address: String, area: String, customerType: CustomerType,
        openingDueInr: Double, emptyCansHeld: Long, monthlyBilling: Boolean
    ) = runMutation("ग्राहक जोड़ा गया।") {
        repository.addCustomer(name, phone, address, area, customerType, openingDueInr, emptyCansHeld, monthlyBilling)
    }

    fun collectCustomerDue(customer: Customer, amountInr: Double, paymentMode: String) =
        runMutation("बकाया वसूली स्थायी खाता-बही में दर्ज हुई।") { repository.collectCustomerDue(customer, amountInr, paymentMode) }

    fun addDeliveryStaff(name: String, phone: String, vehicleNumber: String, pin: String) =
        runMutation("डिलीवरी स्टाफ सुरक्षित 4-अंक PIN के साथ जोड़ा गया।") { repository.addDeliveryStaff(name, phone, vehicleNumber, pin) }

    fun resetStaffPin(staff: DeliveryStaff, newPin: String) =
        runMutation("${staff.name} का नया 4-अंक PIN सेट हो गया।") { repository.resetDeliveryStaffPin(staff, newPin) }

    fun verifyStaffPin(staff: DeliveryStaff, pin: String): Boolean = repository.verifyStaffPin(staff, pin)

    fun createOrder(
        customer: Customer, product: Product, quantity: Long, paymentMode: PaymentMode,
        deliveryNote: String, assignedStaffName: String, assignedStaffId: String = ""
    ) = runMutation("नया ऑर्डर दर्ज हो गया।") {
        repository.createOrder(customer, product, quantity, paymentMode, deliveryNote, assignedStaffName, assignedStaffId)
    }

    fun assignOrder(order: Order, staff: DeliveryStaff) =
        runMutation("ऑर्डर ${staff.name} को सौंपा गया।") { repository.assignOrderToStaff(order, staff) }

    fun updateOrderStatus(order: Order, status: OrderStatus, markPaid: Boolean = false, emptyCansReturned: Long = 0L, proofNote: String = "") =
        runMutation(if (markPaid) "डिलीवरी व भुगतान दर्ज हुआ।" else "ऑर्डर स्थिति: ${status.labelHi}") {
            repository.advanceOrderStatus(order, status, markPaid, emptyCansReturned, proofNote)
        }

    fun recordDailyProduction(product: Product, producedQty: Long, wastageQty: Long, batchCode: String, note: String) =
        runMutation("उत्पादन बैच दर्ज हुआ व स्टॉक अपडेट हो गया।") {
            repository.recordDailyProduction(product, producedQty, wastageQty, batchCode, note)
        }

    fun saveInventoryItem(
        existingId: String?, name: String, nameHi: String, itemType: InventoryItemType,
        unit: String, quantity: Long, lowStockThreshold: Long
    ) = runMutation("प्लांट स्टॉक अपडेट हो गया।") {
        repository.saveInventoryItem(existingId, name, nameHi, itemType, unit, quantity, lowStockThreshold)
    }

    fun recordExpense(amountInr: Double, description: String, paymentMode: String) =
        runMutation("खर्च स्थायी खाता-बही में दर्ज हुआ।") { repository.recordLedgerOutflow(TxnType.EXPENSE, amountInr, description, paymentMode) }

    fun recordSupplierPayment(amountInr: Double, description: String, paymentMode: String) =
        runMutation("सप्लायर भुगतान स्थायी खाता-बही में दर्ज हुआ।") { repository.recordLedgerOutflow(TxnType.SUPPLIER_PAYMENT, amountInr, description, paymentMode) }

    fun submitCustomerRequest(name: String, phone: String, productNameHi: String, quantity: Long, address: String, paymentPreference: String) =
        runMutation("आपका पानी ऑर्डर अनुरोध दर्ज हो गया है!") {
            repository.submitCustomerRequest(currentUserId, name, phone, productNameHi, quantity, address, paymentPreference)
        }

    fun cancelCustomerRequest(reqId: String) =
        runMutation("ऑर्डर अनुरोध रद्द किया गया।") {
            repository.cancelCustomerRequest(currentUserId, reqId)
        }

    fun exportBackupJson(context: Context): Result<Unit> {
        return BackupExporter.exportAndShare(
            context = context,
            branches = (branchesState.value as? UiState.Success)?.data.orEmpty(),
            products = (productsState.value as? UiState.Success)?.data.orEmpty(),
            customers = (customersState.value as? UiState.Success)?.data.orEmpty(),
            orders = (ordersState.value as? UiState.Success)?.data.orEmpty(),
            inventory = (inventoryState.value as? UiState.Success)?.data.orEmpty(),
            staff = (staffState.value as? UiState.Success)?.data.orEmpty(),
            productionLogs = (productionState.value as? UiState.Success)?.data.orEmpty(),
            transactions = (transactionsState.value as? UiState.Success)?.data.orEmpty()
        )
    }

    fun askAiManager(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty() || _aiResponseState.value is AiResponseState.Loading || _aiResponseState.value is AiResponseState.Streaming) return
        viewModelScope.launch {
            _aiResponseState.value = AiResponseState.Loading
            repository.saveAiMessage(currentUserId, "user", trimmed)
            val accumulated = StringBuilder()
            try {
                aiManager.streamAnswer(trimmed, buildAuthorizedAiContext()).collect { delta ->
                    accumulated.append(delta)
                    _aiResponseState.value = AiResponseState.Streaming(accumulated.toString())
                }
                val finalAnswer = accumulated.toString().trim()
                if (finalAnswer.isNotEmpty()) {
                    repository.saveAiMessage(currentUserId, "assistant", finalAnswer)
                    _aiResponseState.value = AiResponseState.Idle
                } else {
                    _aiResponseState.value = AiResponseState.Error("AI से कोई उत्तर प्राप्त नहीं हुआ।")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI timed out", e)
                _aiResponseState.value = AiResponseState.Error("AI उत्तर में समय अधिक लगा। पुनः प्रयास करें।")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI request failed", e)
                _aiResponseState.value = AiResponseState.Error(e.localizedMessage ?: "AI सेवा अभी उपलब्ध नहीं है।")
            }
        }
    }

    private fun buildAuthorizedAiContext(): String {
        if (!isAdmin) {
            return "उपयोगकर्ता की भूमिका: ${UserRole.CUSTOMER.labelHi}. कंपनी के वित्तीय डेटा तक पहुंच प्रतिबंधित है। केवल Droplet उत्पादों और सेवा की सामान्य जानकारी दें।"
        }
        val m = dashboardMetrics.value
        val a = accountingSummary.value
        val products = (productsState.value as? UiState.Success)?.data.orEmpty()
        val customers = (customersState.value as? UiState.Success)?.data.orEmpty()
        val inventory = (inventoryState.value as? UiState.Success)?.data.orEmpty()
        val staff = (staffState.value as? UiState.Success)?.data.orEmpty()
        val lowProd = products.filter { it.stockQty <= it.lowStockThreshold }.joinToString(", ") { "${it.nameHi}: ${it.stockQty}" }.ifBlank { "कोई नहीं" }
        val lowInv = inventory.filter { it.quantity <= it.lowStockThreshold }.joinToString(", ") { "${it.nameHi}: ${it.quantity}" }.ifBlank { "कोई नहीं" }
        val topDue = customers.filter { it.outstandingBalanceInr > 0.0 }.take(5).joinToString("; ") { "${it.name} (₹${it.outstandingBalanceInr.toInt()}, खाली कैन: ${it.emptyCansHeld})" }.ifBlank { "कोई नहीं" }
        val reorder = customers.filter { it.emptyCansHeld >= 3 }.take(5).joinToString("; ") { "${it.name} (${it.emptyCansHeld} कैन)" }.ifBlank { "पर्याप्त डेटा उपलब्ध नहीं" }
        return """
            शाखा: सृजन मिनरल वाटर, धूमा
            आज बिक्री: ₹${m.todaySalesInr.toInt()} | आज खर्च: ₹${m.todayExpensesInr.toInt()}
            नकद बिक्री: ₹${a.cashSalesInr.toInt()} | ऑनलाइन बिक्री: ₹${a.onlineSalesInr.toInt()} | वसूली: ₹${a.collectionsInr.toInt()} | सप्लायर भुगतान: ₹${a.supplierPaymentsInr.toInt()}
            अनुमानित कुल लाभ: ₹${a.estimatedProfitInr.toInt()}
            आज डिलीवर: ${m.todayCansDelivered} | लंबित ऑर्डर: ${m.pendingOrdersCount} | डिलीवरी स्टाफ: ${staff.size}
            आज उत्पादन: ${m.todayProducedQty} | आज वेस्टेज: ${m.todayWastageQty}
            कुल बकाया: ₹${m.totalOutstandingInr.toInt()} (${m.customersWithDueCount} ग्राहक) | खाली कैन बाहर: ${m.totalEmptyCansHeld}
            कम स्टॉक उत्पाद: $lowProd | कम कच्चा माल: $lowInv
            शीर्ष बकाया ग्राहक: $topDue
            संभावित दोबारा ऑर्डर ग्राहक: $reorder
        """.trimIndent()
    }

    private fun runMutation(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            _actionError.value = null
            _actionMessage.value = null
            val res = block()
            _isBusy.value = false
            res.fold(
                onSuccess = { _actionMessage.value = successMessage },
                onFailure = { err -> _actionError.value = err.message ?: "कार्य पूरा नहीं हो सका।" }
            )
        }
    }

    private fun startOfTodayIstMillis(): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata"))
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun isOnOrAfter(ts: Timestamp?, thresholdMs: Long): Boolean {
        val ms = ts?.toDate()?.time ?: return false
        return ms >= thresholdMs
    }
}
