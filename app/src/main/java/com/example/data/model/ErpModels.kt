package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole(val labelHi: String) {
    ADMIN("एडमिन"),
    STAFF("डिलीवरी स्टाफ"),
    PLANT_OPERATOR("प्लांट ऑपरेटर"),
    CUSTOMER("ग्राहक");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

enum class ProductCategory(val labelHi: String) {
    CAN_20L("20 लीटर कैन"),
    BOTTLE_200ML("200 ml बोतल"),
    BOTTLE_500ML("500 ml बोतल"),
    BOTTLE_1L("1 लीटर बोतल"),
    POUCH("वाटर पाउच"),
    OTHER("अन्य");

    companion object {
        fun fromRaw(raw: String?): ProductCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class CustomerType(val labelHi: String) {
    HOUSEHOLD("घरेलू"),
    SHOP("दुकान"),
    OFFICE("ऑफिस"),
    EVENT("कार्यक्रम");

    companion object {
        fun fromRaw(raw: String?): CustomerType =
            entries.firstOrNull { it.name == raw } ?: HOUSEHOLD
    }
}

enum class PaymentMode(val labelHi: String) {
    COD("कैश / COD"),
    UPI("UPI / ऑनलाइन"),
    BANK_TRANSFER("बैंक ट्रांसफर"),
    CREDIT("उधार (खाता)");

    companion object {
        fun fromRaw(raw: String?): PaymentMode =
            entries.firstOrNull { it.name == raw } ?: COD
    }
}

enum class PaymentStatus(val labelHi: String) {
    PENDING("बाकी"),
    PAID("भुगतान पूर्ण"),
    PARTIAL("आंशिक");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class OrderStatus(val labelHi: String) {
    PLACED("नया ऑर्डर"),
    ASSIGNED("सौंपा गया"),
    OUT_FOR_DELIVERY("रास्ते में"),
    DELIVERED("डिलीवर पूर्ण"),
    CANCELLED("रद्द");

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PLACED
    }
}

enum class InventoryItemType(val labelHi: String) {
    RAW_MATERIAL("कच्चा माल"),
    BOTTLE("खाली बोतल"),
    CAP("ढक्कन (Cap)"),
    POUCH_ROLL("पाउच रोल"),
    EMPTY_CAN("खाली कैन"),
    FINISHED_GOOD("तैयार माल");

    companion object {
        fun fromRaw(raw: String?): InventoryItemType =
            entries.firstOrNull { it.name == raw } ?: RAW_MATERIAL
    }
}

enum class TxnType(val labelHi: String) {
    SALE("बिक्री"),
    EXPENSE("खर्च"),
    SUPPLIER_PAYMENT("सप्लायर भुगतान"),
    COLLECTION("बकाया वसूली"),
    REFUND("रिफंड");

    companion object {
        fun fromRaw(raw: String?): TxnType =
            entries.firstOrNull { it.name == raw } ?: SALE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRole.CUSTOMER.name,
    val branchId: String = "dhuma-main",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Branch(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val code: String = "",
    val name: String = "",
    val nameHi: String = "",
    val city: String = "",
    val state: String = "",
    val address: String = "",
    val phone: String = "",
    val timezone: String = "Asia/Kolkata",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val branchId: String = "dhuma-main",
    val sku: String = "",
    val name: String = "",
    val nameHi: String = "",
    val category: String = ProductCategory.CAN_20L.name,
    val unitLabel: String = "कैन",
    val priceInr: Double = 0.0,
    val depositInr: Double = 0.0,
    val packSize: Long = 1L,
    val returnable: Boolean = false,
    val stockQty: Long = 0L,
    val lowStockThreshold: Long = 10L,
    val description: String = "",
    val imageUrl: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val branchId: String = "dhuma-main",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val area: String = "",
    val customerType: String = CustomerType.HOUSEHOLD.name,
    val outstandingBalanceInr: Double = 0.0,
    val emptyCansHeld: Long = 0L,
    val monthlyBilling: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val branchId: String = "dhuma-main",
    val orderNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val productId: String = "",
    val productNameHi: String = "",
    val quantity: Long = 1L,
    val unitPriceInr: Double = 0.0,
    val totalAmountInr: Double = 0.0,
    val paymentMode: String = PaymentMode.COD.name,
    val paymentStatus: String = PaymentStatus.PENDING.name,
    val status: String = OrderStatus.PLACED.name,
    val deliveryNote: String = "",
    val assignedStaffName: String = "",
    val assignedStaffId: String = "",
    val proofNote: String = "",
    val emptyCansReturned: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val branchId: String = "dhuma-main",
    val name: String = "",
    val nameHi: String = "",
    val itemType: String = InventoryItemType.RAW_MATERIAL.name,
    val unit: String = "पीस",
    val quantity: Long = 0L,
    val lowStockThreshold: Long = 10L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FinancialTransaction(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val branchId: String = "dhuma-main",
    val txnType: String = TxnType.SALE.name,
    val amountInr: Double = 0.0,
    val paymentMode: String = "CASH",
    val referenceId: String = "",
    val idempotencyKey: String = "",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val branchId: String = "dhuma-main",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiMessage(
    @DocumentId val id: String = "",
    val role: String = "user",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeliveryStaff(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val branchId: String = "dhuma-main",
    val name: String = "",
    val phone: String = "",
    val vehicleNumber: String = "",
    val pinHash: String = "",
    val pinSalt: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProductionLog(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val branchId: String = "dhuma-main",
    val productId: String = "",
    val productNameHi: String = "",
    val producedQty: Long = 0L,
    val wastageQty: Long = 0L,
    val batchCode: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomerRequest(
    @DocumentId val id: String = "",
    val customerName: String = "",
    val phone: String = "",
    val productNameHi: String = "",
    val quantity: Long = 1L,
    val address: String = "",
    val paymentPreference: String = "COD",
    val status: String = "REQUESTED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class DashboardMetrics(
    val todaySalesInr: Double = 0.0,
    val todayExpensesInr: Double = 0.0,
    val todayCansDelivered: Long = 0L,
    val pendingOrdersCount: Int = 0,
    val totalOutstandingInr: Double = 0.0,
    val customersWithDueCount: Int = 0,
    val totalEmptyCansHeld: Long = 0L,
    val lowStockItemsCount: Int = 0,
    val totalCustomersCount: Int = 0,
    val totalProductsCount: Int = 0,
    val todayProducedQty: Long = 0L,
    val todayWastageQty: Long = 0L
)

data class AccountingSummary(
    val cashSalesInr: Double = 0.0,
    val onlineSalesInr: Double = 0.0,
    val collectionsInr: Double = 0.0,
    val expensesInr: Double = 0.0,
    val supplierPaymentsInr: Double = 0.0,
    val totalOutstandingInr: Double = 0.0
) {
    val totalInflowInr: Double get() = cashSalesInr + onlineSalesInr + collectionsInr
    val totalOutflowInr: Double get() = expensesInr + supplierPaymentsInr
    val estimatedProfitInr: Double get() = totalInflowInr - totalOutflowInr
}
