package com.example.data.repository

import android.content.Context
import android.util.Base64
import com.example.R
import com.example.data.model.AiMessage
import com.example.data.model.AuditLog
import com.example.data.model.Branch
import com.example.data.model.Customer
import com.example.data.model.CustomerRequest
import com.example.data.model.CustomerType
import com.example.data.model.DeliveryStaff
import com.example.data.model.FinancialTransaction
import com.example.data.model.InventoryItem
import com.example.data.model.InventoryItemType
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMode
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.ProductCategory
import com.example.data.model.ProductionLog
import com.example.data.model.TxnType
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

class DropletRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("डेटा एक्सेस करने से पहले Google से लॉग इन करना आवश्यक है।")

    private fun requireUserEmail(): String =
        auth.currentUser?.email ?: "unknown@droplet.local"

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, expectedUid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: (error as? Exception)
            if (root != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(root, op, path)
            }
            throw error
        }

    // --- User Profile ---

    suspend fun ensureUserProfile(
        uid: String,
        displayName: String,
        email: String,
        isAdminAccount: Boolean
    ): Result<UserProfile> {
        val docPath = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Authenticated user mismatch." }
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(id = uid, ownerId = uid, displayName = displayName, email = email)
                Result.success(existing)
            } else {
                val role = if (isAdminAccount) UserRole.ADMIN.name else UserRole.CUSTOMER.name
                val safeName = displayName.trim().ifBlank { email.substringBefore("@").ifBlank { "User" } }.take(100)
                val safeEmail = email.trim().take(160)
                ref.set(
                    mapOf(
                        "ownerId" to uid,
                        "displayName" to safeName,
                        "email" to safeEmail,
                        "role" to role,
                        "branchId" to DEFAULT_BRANCH_ID,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(UserProfile(id = uid, ownerId = uid, displayName = safeName, email = safeEmail, role = role, branchId = DEFAULT_BRANCH_ID, active = true))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveUserContact(uid: String, name: String, phone: String, isAdminAccount: Boolean): Result<Unit> {
        val docPath = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Authenticated user mismatch." }
            val safeName = name.trim().take(100)
            val safePhone = phone.trim().take(20)
            require(safeName.length >= 2) { "कृपया सही नाम दर्ज करें।" }
            require(safePhone.length >= 8) { "कृपया सही मोबाइल नंबर दर्ज करें।" }

            db.collection("users").document(uid)
                .update(mapOf("displayName" to safeName, "phone" to safePhone, "updatedAt" to FieldValue.serverTimestamp()))
                .await()

            if (isAdminAccount) {
                val branchExists = db.collection("branches").document(DEFAULT_BRANCH_ID).get().await().exists()
                if (branchExists) {
                    val custId = "mob-${safePhone.filter { it.isDigit() }}"
                    val custRef = db.collection("customers").document(custId)
                    val existing = custRef.get().await()
                    if (existing.exists()) {
                        custRef.update(mapOf("name" to safeName, "phone" to safePhone, "updatedAt" to FieldValue.serverTimestamp())).await()
                    } else {
                        custRef.set(
                            mapOf(
                                "ownerId" to uid,
                                "branchId" to DEFAULT_BRANCH_ID,
                                "name" to safeName,
                                "phone" to safePhone,
                                "address" to "धूमा",
                                "area" to "धूमा",
                                "customerType" to CustomerType.HOUSEHOLD.name,
                                "outstandingBalanceInr" to 0.0,
                                "emptyCansHeld" to 0L,
                                "monthlyBilling" to false,
                                "active" to true,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Real-Time Observers ---

    fun observeBranches(isAdmin: Boolean): Flow<List<Branch>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) db.collection("branches") else db.collection("branches").whereEqualTo("ownerId", uid)
        emitAll(query.snapshots().map { it.toObjects(Branch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }.logFirestoreErrors(OperationType.LIST, "branches", uid))
    }

    fun observeProducts(isAdmin: Boolean): Flow<List<Product>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) db.collection("products") else db.collection("products").whereEqualTo("ownerId", uid)
        emitAll(query.snapshots().map { s -> s.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedBy { it.nameHi } }.logFirestoreErrors(OperationType.LIST, "products", uid))
    }

    fun observeCustomers(isAdmin: Boolean): Flow<List<Customer>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) db.collection("customers") else db.collection("customers").whereEqualTo("ownerId", uid)
        emitAll(query.snapshots().map { s -> s.toObjects(Customer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.outstandingBalanceInr } }.logFirestoreErrors(OperationType.LIST, "customers", uid))
    }

    fun observeOrders(isAdmin: Boolean): Flow<List<Order>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) db.collection("orders") else db.collection("orders").whereEqualTo("ownerId", uid)
        emitAll(query.snapshots().map { s -> s.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.createdAt?.seconds ?: 0L } }.logFirestoreErrors(OperationType.LIST, "orders", uid))
    }

    fun observeInventory(isAdmin: Boolean): Flow<List<InventoryItem>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) db.collection("inventory") else db.collection("inventory").whereEqualTo("ownerId", uid)
        emitAll(query.snapshots().map { s -> s.toObjects(InventoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedBy { it.nameHi } }.logFirestoreErrors(OperationType.LIST, "inventory", uid))
    }

    fun observeDeliveryStaff(isAdmin: Boolean): Flow<List<DeliveryStaff>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) db.collection("delivery_staff") else db.collection("delivery_staff").whereEqualTo("ownerId", uid)
        emitAll(query.snapshots().map { s -> s.toObjects(DeliveryStaff::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedBy { it.name } }.logFirestoreErrors(OperationType.LIST, "delivery_staff", uid))
    }

    fun observeProductionLogs(isAdmin: Boolean): Flow<List<ProductionLog>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) db.collection("production_logs") else db.collection("production_logs").whereEqualTo("ownerId", uid)
        emitAll(query.snapshots().map { s -> s.toObjects(ProductionLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.createdAt?.seconds ?: 0L } }.logFirestoreErrors(OperationType.LIST, "production_logs", uid))
    }

    fun observeTransactions(isAdmin: Boolean): Flow<List<FinancialTransaction>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) db.collection("transactions") else db.collection("transactions").whereEqualTo("ownerId", uid)
        emitAll(query.snapshots().map { s -> s.toObjects(FinancialTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.createdAt?.seconds ?: 0L } }.logFirestoreErrors(OperationType.LIST, "transactions", uid))
    }

    fun observeAuditLogs(isAdmin: Boolean): Flow<List<AuditLog>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) db.collection("audit_logs") else db.collection("audit_logs").whereEqualTo("actorUid", uid)
        emitAll(query.snapshots().map { s -> s.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.createdAt?.seconds ?: 0L }.take(30) }.logFirestoreErrors(OperationType.LIST, "audit_logs", uid))
    }

    fun observeAiMessages(userId: String): Flow<List<AiMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user AI chat read." }
        emitAll(
            db.collection("ai_chats").document(uid).collection("messages")
                .snapshots()
                .map { s -> s.toObjects(AiMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE } }
                .logFirestoreErrors(OperationType.LIST, "ai_chats/$uid/messages", uid)
        )
    }

    fun observeCustomerRequests(userId: String): Flow<List<CustomerRequest>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user customer request read." }
        emitAll(
            db.collection("customer_requests").document(uid).collection("items")
                .snapshots()
                .map { s -> s.toObjects(CustomerRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.createdAt?.seconds ?: 0L } }
                .logFirestoreErrors(OperationType.LIST, "customer_requests/$uid/items", uid)
        )
    }

    // --- Bootstrap Dhuma Workspace ---

    suspend fun bootstrapDhumaWorkspace(): Result<Unit> = runMutation("bootstrap/dhuma-main", OperationType.WRITE) { uid, email ->
        val batch = db.batch()
        val ts = FieldValue.serverTimestamp()
        batch.set(
            db.collection("branches").document(DEFAULT_BRANCH_ID),
            mapOf(
                "ownerId" to uid, "code" to "DHUMA01",
                "name" to "Srajan Mineral Water Dhuma", "nameHi" to "सृजन मिनरल वाटर, धूमा",
                "city" to "Dhuma", "state" to "Madhya Pradesh",
                "address" to "मेन रोड, धूमा, जिला सिवनी, मध्य प्रदेश",
                "phone" to "9800000000", "timezone" to "Asia/Kolkata",
                "active" to true, "createdAt" to ts, "updatedAt" to ts
            )
        )
        data class SeedProd(val id: String, val sku: String, val name: String, val nameHi: String, val cat: ProductCategory, val unit: String, val price: Double, val dep: Double, val pack: Long, val ret: Boolean, val stock: Long, val low: Long)
        listOf(
            SeedProd("can-20l", "DRP-CAN20", "20 Litre Water Can", "20 लीटर वाटर कैन", ProductCategory.CAN_20L, "कैन", 40.0, 150.0, 1, true, 120, 25),
            SeedProd("bot-200ml", "DRP-B200", "200 ml Bottle Box", "200 ml बोतल (पेटी)", ProductCategory.BOTTLE_200ML, "पेटी", 160.0, 0.0, 24, false, 60, 15),
            SeedProd("bot-500ml", "DRP-B500", "500 ml Bottle Box", "500 ml बोतल (पेटी)", ProductCategory.BOTTLE_500ML, "पेटी", 190.0, 0.0, 24, false, 50, 12),
            SeedProd("bot-1l", "DRP-B1L", "1 Litre Bottle Box", "1 लीटर बोतल (पेटी)", ProductCategory.BOTTLE_1L, "पेटी", 220.0, 0.0, 12, false, 45, 10),
            SeedProd("pouch-water", "DRP-POUCH", "Water Pouch Bundle", "वाटर पाउच बंडल", ProductCategory.POUCH, "बंडल", 65.0, 0.0, 20, false, 80, 20)
        ).forEach { p ->
            batch.set(
                db.collection("products").document(p.id),
                mapOf(
                    "ownerId" to uid, "branchId" to DEFAULT_BRANCH_ID, "sku" to p.sku,
                    "name" to p.name, "nameHi" to p.nameHi, "category" to p.cat.name,
                    "unitLabel" to p.unit, "priceInr" to p.price, "depositInr" to p.dep,
                    "packSize" to p.pack, "returnable" to p.ret, "stockQty" to p.stock,
                    "lowStockThreshold" to p.low, "active" to true, "createdAt" to ts, "updatedAt" to ts
                )
            )
        }
        listOf(
            Triple("inv-caps-20l", "20L कैन ढक्कन", Triple("20L Can Caps", InventoryItemType.CAP, 500L to 120L)),
            Triple("inv-empty-cans", "खाली 20L कैन (प्लांट)", Triple("Empty 20L Cans", InventoryItemType.EMPTY_CAN, 85L to 20L)),
            Triple("inv-pouch-roll", "पाउच पैकिंग रोल", Triple("Pouch Film Roll", InventoryItemType.POUCH_ROLL, 14L to 5L)),
            Triple("inv-pet-500", "500ml खाली बोतल", Triple("500ml Empty Bottles", InventoryItemType.BOTTLE, 900L to 200L))
        ).forEach { (id, nameHi, info) ->
            val (nameEn, type, qtyPair) = info
            batch.set(
                db.collection("inventory").document(id),
                mapOf(
                    "ownerId" to uid, "branchId" to DEFAULT_BRANCH_ID, "name" to nameEn, "nameHi" to nameHi,
                    "itemType" to type.name, "unit" to if (type == InventoryItemType.POUCH_ROLL) "रोल" else "पीस",
                    "quantity" to qtyPair.first, "lowStockThreshold" to qtyPair.second,
                    "createdAt" to ts, "updatedAt" to ts
                )
            )
        }
        addAudit(batch, uid, email, "WORKSPACE_INIT", "branches", DEFAULT_BRANCH_ID, "धूमा मुख्य शाखा, 5 उत्पाद व प्रारंभिक प्लांट स्टॉक सेटअप किया गया")
        batch.commit().await()
    }

    // --- Branches (Multi-Branch Ready) ---

    suspend fun addBranch(code: String, name: String, nameHi: String, city: String, phone: String): Result<Unit> =
        runMutation("branches", OperationType.CREATE) { uid, email ->
            val safeCode = code.trim().uppercase().replace(" ", "-")
            val docRef = db.collection("branches").document("br-${safeCode.lowercase().filter { it.isLetterOrDigit() || it == '-' }}")
            require(safeCode.length in 2..20) { "शाखा कोड 2–20 अक्षर का हो।" }
            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "ownerId" to uid, "code" to safeCode, "name" to name.trim().take(120),
                    "nameHi" to nameHi.trim().take(120), "city" to city.trim().take(80),
                    "state" to "Madhya Pradesh", "address" to city.trim().take(300),
                    "phone" to phone.trim().take(20), "timezone" to "Asia/Kolkata",
                    "active" to true, "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addAudit(batch, uid, email, "BRANCH_CREATE", "branches", docRef.id, "नई शाखा जोड़ी गई: ${nameHi.trim()} ($city)")
            batch.commit().await()
        }

    // --- Products ---

    suspend fun saveProduct(
        existingId: String?, sku: String, name: String, nameHi: String, category: ProductCategory,
        unitLabel: String, priceInr: Double, depositInr: Double, packSize: Long, returnable: Boolean,
        stockQty: Long, lowStockThreshold: Long, description: String, imageUrl: String, active: Boolean
    ): Result<String> = try {
        val uid = requireUserId()
        val email = requireUserEmail()
        val docRef = if (existingId.isNullOrBlank()) db.collection("products").document() else db.collection("products").document(existingId)
        require(sku.trim().length in 2..40 && name.trim().length in 2..120 && nameHi.trim().length in 2..120) { "कृपया सही SKU और उत्पाद नाम भरें।" }
        require(priceInr in 0.01..100000.0 && stockQty in 0L..1000000L) { "कीमत और स्टॉक संख्या मान्य नहीं है।" }
        val safeDesc = description.trim().take(500)
        val safeImageUrl = imageUrl.trim().take(500)
        val batch = db.batch()
        val base = mapOf(
            "sku" to sku.trim().uppercase(), "name" to name.trim(), "nameHi" to nameHi.trim(),
            "category" to category.name, "unitLabel" to unitLabel.trim().ifBlank { "पीस" }.take(40),
            "priceInr" to priceInr, "depositInr" to depositInr.coerceIn(0.0, 10000.0),
            "packSize" to packSize.coerceIn(1L, 500L), "returnable" to returnable,
            "stockQty" to stockQty, "lowStockThreshold" to lowStockThreshold.coerceIn(0L, 100000L),
            "description" to safeDesc, "imageUrl" to safeImageUrl,
            "active" to active, "updatedAt" to FieldValue.serverTimestamp()
        )
        if (existingId.isNullOrBlank()) {
            batch.set(docRef, base + mapOf("ownerId" to uid, "branchId" to DEFAULT_BRANCH_ID, "createdAt" to FieldValue.serverTimestamp()))
        } else {
            batch.update(docRef, base)
        }
        addAudit(batch, uid, email, if (existingId.isNullOrBlank()) "PRODUCT_CREATE" else "PRODUCT_UPDATE", "products", docRef.id, "${nameHi.trim()} — ₹${priceInr.toInt()}, स्टॉक $stockQty")
        batch.commit().await()
        Result.success(docRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, "products/${existingId ?: "new"}")
        Result.failure(e)
    }

    // --- Customers & Due Collection ---

    suspend fun addCustomer(
        name: String, phone: String, address: String, area: String, customerType: CustomerType,
        openingDueInr: Double, emptyCansHeld: Long, monthlyBilling: Boolean
    ): Result<Unit> = runMutation("customers", OperationType.CREATE) { uid, email ->
        val docRef = db.collection("customers").document()
        require(name.trim().length in 2..120 && phone.trim().length in 8..20) { "सही नाम व मोबाइल नंबर दर्ज करें।" }
        val batch = db.batch()
        batch.set(
            docRef,
            mapOf(
                "ownerId" to uid, "branchId" to DEFAULT_BRANCH_ID, "name" to name.trim(),
                "phone" to phone.trim(), "address" to address.trim().take(300), "area" to area.trim().take(100),
                "customerType" to customerType.name, "outstandingBalanceInr" to openingDueInr.coerceIn(0.0, 10000000.0),
                "emptyCansHeld" to emptyCansHeld.coerceIn(0L, 10000L), "monthlyBilling" to monthlyBilling,
                "active" to true, "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        addAudit(batch, uid, email, "CUSTOMER_CREATE", "customers", docRef.id, "नया ग्राहक: ${name.trim()} (${area.trim().ifBlank { "धूमा" }})")
        batch.commit().await()
    }

    suspend fun collectCustomerDue(customer: Customer, amountInr: Double, paymentMode: String): Result<Unit> =
        runMutation("customers/${customer.id}", OperationType.UPDATE) { uid, email ->
            require(amountInr > 0.0 && amountInr <= customer.outstandingBalanceInr) { "वसूली राशि ₹1 से ₹${customer.outstandingBalanceInr.toInt()} के बीच हो।" }
            val safeMode = if (paymentMode in setOf("CASH", "UPI", "BANK_TRANSFER")) paymentMode else "CASH"
            val newDue = (customer.outstandingBalanceInr - amountInr).coerceAtLeast(0.0)
            val txnId = "col-${UUID.randomUUID().toString().take(12)}"
            val batch = db.batch()
            batch.update(db.collection("customers").document(customer.id), mapOf("outstandingBalanceInr" to newDue, "updatedAt" to FieldValue.serverTimestamp()))
            batch.set(
                db.collection("transactions").document(txnId),
                mapOf(
                    "ownerId" to uid, "branchId" to DEFAULT_BRANCH_ID, "txnType" to TxnType.COLLECTION.name,
                    "amountInr" to amountInr, "paymentMode" to safeMode, "referenceId" to customer.id,
                    "idempotencyKey" to txnId, "description" to "बकाया वसूली: ${customer.name} ($safeMode)".take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            addAudit(batch, uid, email, "DUE_COLLECTION", "customers", customer.id, "${customer.name} से ₹${amountInr.toInt()} वसूली ($safeMode)")
            batch.commit().await()
        }

    // --- Delivery Staff (Salted SHA-256 4-digit PIN) ---

    suspend fun addDeliveryStaff(name: String, phone: String, vehicleNumber: String, pin: String): Result<Unit> =
        runMutation("delivery_staff", OperationType.CREATE) { uid, email ->
            require(name.trim().length in 2..100) { "स्टाफ का नाम दर्ज करें।" }
            require(phone.trim().length in 8..20) { "सही मोबाइल नंबर दर्ज करें।" }
            require(pin.length == 4 && pin.all { it.isDigit() }) { "4-अंक का सुरक्षित PIN दर्ज करें।" }
            val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val hash = derivePinHash(pin, salt)
            val docRef = db.collection("delivery_staff").document()
            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "ownerId" to uid, "branchId" to DEFAULT_BRANCH_ID,
                    "name" to name.trim(), "phone" to phone.trim(),
                    "vehicleNumber" to vehicleNumber.trim().take(30),
                    "pinHash" to Base64.encodeToString(hash, Base64.NO_WRAP),
                    "pinSalt" to Base64.encodeToString(salt, Base64.NO_WRAP),
                    "active" to true, "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addAudit(batch, uid, email, "STAFF_CREATE", "delivery_staff", docRef.id, "डिलीवरी स्टाफ जोड़ा गया: ${name.trim()}")
            batch.commit().await()
        }

    fun verifyStaffPin(staff: DeliveryStaff, pin: String): Boolean {
        if (pin.length != 4 || !pin.all { it.isDigit() }) return false
        return try {
            val salt = Base64.decode(staff.pinSalt, Base64.NO_WRAP)
            val expected = Base64.decode(staff.pinHash, Base64.NO_WRAP)
            MessageDigest.isEqual(expected, derivePinHash(pin, salt))
        } catch (_: Exception) {
            false
        }
    }

    private fun derivePinHash(pin: String, salt: ByteArray): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        md.update(pin.toByteArray(Charsets.UTF_8))
        var out = md.digest()
        repeat(500) {
            md.reset()
            md.update(salt)
            out = md.digest(out)
        }
        return out
    }

    // --- Orders & Delivery Proof ---

    suspend fun createOrder(
        customer: Customer, product: Product, quantity: Long, paymentMode: PaymentMode,
        deliveryNote: String, assignedStaffName: String, assignedStaffId: String = ""
    ): Result<Unit> = runMutation("orders", OperationType.CREATE) { uid, email ->
        require(customer.id.isNotBlank() && product.id.isNotBlank() && quantity in 1L..10000L) { "सही ग्राहक, उत्पाद व मात्रा चुनें।" }
        val docRef = db.collection("orders").document()
        val total = quantity * product.priceInr
        val orderNo = "DRP-${System.currentTimeMillis().toString().takeLast(6)}"
        val batch = db.batch()
        batch.set(
            docRef,
            mapOf(
                "ownerId" to uid, "branchId" to DEFAULT_BRANCH_ID, "orderNumber" to orderNo,
                "customerId" to customer.id, "customerName" to customer.name.take(120),
                "productId" to product.id, "productNameHi" to product.nameHi.take(120),
                "quantity" to quantity, "unitPriceInr" to product.priceInr, "totalAmountInr" to total,
                "paymentMode" to paymentMode.name, "paymentStatus" to PaymentStatus.PENDING.name,
                "status" to if (assignedStaffName.isNotBlank()) OrderStatus.ASSIGNED.name else OrderStatus.PLACED.name,
                "deliveryNote" to deliveryNote.trim().take(300),
                "assignedStaffName" to assignedStaffName.trim().take(100),
                "assignedStaffId" to assignedStaffId.trim().take(128),
                "emptyCansReturned" to 0L,
                "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        addAudit(batch, uid, email, "ORDER_CREATE", "orders", docRef.id, "नया ऑर्डर $orderNo: ${customer.name} • $quantity × ${product.nameHi} (₹${total.toInt()})")
        batch.commit().await()
    }

    suspend fun assignOrderToStaff(order: Order, staff: DeliveryStaff): Result<Unit> =
        runMutation("orders/${order.id}", OperationType.UPDATE) { uid, email ->
            val batch = db.batch()
            batch.update(
                db.collection("orders").document(order.id),
                mapOf(
                    "assignedStaffId" to staff.id,
                    "assignedStaffName" to staff.name.take(100),
                    "status" to OrderStatus.ASSIGNED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            addAudit(batch, uid, email, "ORDER_ASSIGN", "orders", order.id, "ऑर्डर ${order.orderNumber} सौंपा गया: ${staff.name}")
            batch.commit().await()
        }

    suspend fun advanceOrderStatus(
        order: Order, newStatus: OrderStatus, markPaid: Boolean = false,
        emptyCansReturned: Long = 0L, proofNote: String = ""
    ): Result<Unit> = runMutation("orders/${order.id}", OperationType.UPDATE) { uid, email ->
        val safeReturned = emptyCansReturned.coerceIn(0L, 10000L)
        val isFirstDelivery = newStatus == OrderStatus.DELIVERED && order.status != OrderStatus.DELIVERED.name
        val ts = FieldValue.serverTimestamp()

        // Pre-fetch product & customer for safe clamped automation on first delivery
        val prodRef = if (isFirstDelivery && order.productId.isNotBlank()) db.collection("products").document(order.productId) else null
        val custRef = if (isFirstDelivery && order.customerId.isNotBlank()) db.collection("customers").document(order.customerId) else null
        val prodSnap = prodRef?.get()?.await()
        val custSnap = custRef?.get()?.await()

        val batch = db.batch()
        val updateMap = mutableMapOf<String, Any>(
            "status" to newStatus.name,
            "paymentStatus" to if (markPaid) PaymentStatus.PAID.name else order.paymentStatus,
            "emptyCansReturned" to safeReturned,
            "updatedAt" to ts
        )
        if (proofNote.isNotBlank()) {
            updateMap["proofNote"] = proofNote.trim().take(200)
        }
        batch.update(db.collection("orders").document(order.id), updateMap)

        val autoNotes = mutableListOf<String>()

        if (isFirstDelivery && prodSnap != null && prodSnap.exists()) {
            val currentStock = prodSnap.getLong("stockQty") ?: 0L
            val newStock = (currentStock - order.quantity).coerceIn(0L, 1000000L)
            batch.update(prodRef, mapOf("stockQty" to newStock, "updatedAt" to ts))
            autoNotes.add("स्टॉक -${order.quantity}")

            val isReturnable = prodSnap.getBoolean("returnable") == true
            if (custSnap != null && custSnap.exists()) {
                val custUpdates = mutableMapOf<String, Any>("updatedAt" to ts)
                if (isReturnable) {
                    val currentCans = custSnap.getLong("emptyCansHeld") ?: 0L
                    val newCans = (currentCans + order.quantity - safeReturned).coerceIn(0L, 10000L)
                    custUpdates["emptyCansHeld"] = newCans
                    autoNotes.add("खाली कैन: $newCans")
                }
                if (!markPaid && order.paymentStatus != PaymentStatus.PAID.name) {
                    val currentDue = custSnap.getDouble("outstandingBalanceInr") ?: 0.0
                    val newDue = (currentDue + order.totalAmountInr).coerceIn(0.0, 10000000.0)
                    custUpdates["outstandingBalanceInr"] = newDue
                    autoNotes.add("बकाया +₹${order.totalAmountInr.toInt()}")
                }
                if (custUpdates.size > 1) {
                    batch.update(custRef, custUpdates)
                }
            }
        }

        if (markPaid && order.paymentStatus != PaymentStatus.PAID.name) {
            val idempotencyKey = "sale-${order.id}"
            val ledgerMode = when (PaymentMode.fromRaw(order.paymentMode)) {
                PaymentMode.UPI -> "UPI"
                PaymentMode.BANK_TRANSFER -> "BANK_TRANSFER"
                PaymentMode.CREDIT -> "CREDIT"
                PaymentMode.COD -> "CASH"
            }
            batch.set(
                db.collection("transactions").document(idempotencyKey),
                mapOf(
                    "ownerId" to uid, "branchId" to DEFAULT_BRANCH_ID, "txnType" to TxnType.SALE.name,
                    "amountInr" to order.totalAmountInr, "paymentMode" to ledgerMode,
                    "referenceId" to order.id, "idempotencyKey" to idempotencyKey,
                    "description" to "ऑर्डर ${order.orderNumber} भुगतान (${order.customerName})".take(300),
                    "createdAt" to ts
                )
            )
            autoNotes.add("भुगतान दर्ज")
        }

        val suffix = if (autoNotes.isNotEmpty()) " (${autoNotes.joinToString(", ")})" else ""
        addAudit(batch, uid, email, "ORDER_STATUS", "orders", order.id, "ऑर्डर ${order.orderNumber}: ${newStatus.labelHi}$suffix")
        batch.commit().await()
    }

    // --- Plant Production & Inventory ---

    suspend fun recordDailyProduction(
        product: Product, producedQty: Long, wastageQty: Long, batchCode: String, note: String
    ): Result<Unit> = runMutation("production_logs", OperationType.CREATE) { uid, email ->
        require(producedQty in 1L..100000L) { "उत्पादन मात्रा 1 से 1,00,000 के बीच हो।" }
        require(wastageQty in 0L..100000L) { "वेस्टेज मात्रा मान्य नहीं है।" }
        val logRef = db.collection("production_logs").document()
        val safeBatch = batchCode.trim().ifBlank { "B-${System.currentTimeMillis().toString().takeLast(5)}" }.take(40)
        val batch = db.batch()
        batch.set(
            logRef,
            mapOf(
                "ownerId" to uid, "branchId" to DEFAULT_BRANCH_ID,
                "productId" to product.id, "productNameHi" to product.nameHi.take(120),
                "producedQty" to producedQty, "wastageQty" to wastageQty,
                "batchCode" to safeBatch, "note" to note.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            db.collection("products").document(product.id),
            mapOf("stockQty" to FieldValue.increment(producedQty), "updatedAt" to FieldValue.serverTimestamp())
        )
        addAudit(batch, uid, email, "PRODUCTION_LOG", "production_logs", logRef.id, "बैच $safeBatch: ${product.nameHi} +$producedQty (वेस्टेज: $wastageQty)")
        batch.commit().await()
    }

    suspend fun saveInventoryItem(
        existingId: String?, name: String, nameHi: String, itemType: InventoryItemType,
        unit: String, quantity: Long, lowStockThreshold: Long
    ): Result<Unit> = runMutation("inventory/${existingId ?: "new"}", if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE) { uid, email ->
        val docRef = if (existingId.isNullOrBlank()) db.collection("inventory").document() else db.collection("inventory").document(existingId)
        require(nameHi.trim().length in 2..120 && quantity >= 0L) { "सही स्टॉक नाम व मात्रा भरें।" }
        val batch = db.batch()
        val base = mapOf(
            "name" to name.trim().ifBlank { nameHi.trim() }.take(120),
            "nameHi" to nameHi.trim().take(120),
            "itemType" to itemType.name, "unit" to unit.trim().ifBlank { "पीस" }.take(40),
            "quantity" to quantity.coerceIn(0L, 10000000L),
            "lowStockThreshold" to lowStockThreshold.coerceIn(0L, 1000000L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (existingId.isNullOrBlank()) {
            batch.set(docRef, base + mapOf("ownerId" to uid, "branchId" to DEFAULT_BRANCH_ID, "createdAt" to FieldValue.serverTimestamp()))
        } else {
            batch.update(docRef, base)
        }
        addAudit(batch, uid, email, "INVENTORY_UPDATE", "inventory", docRef.id, "${nameHi.trim()}: स्टॉक $quantity $unit")
        batch.commit().await()
    }

    // --- Accounting (Expenses & Supplier Payments — Immutable Ledger) ---

    suspend fun recordLedgerOutflow(txnType: TxnType, amountInr: Double, description: String, paymentMode: String): Result<Unit> =
        runMutation("transactions", OperationType.CREATE) { uid, email ->
            require(amountInr in 1.0..10000000.0) { "राशि ₹1 से अधिक होनी चाहिए।" }
            require(description.trim().length in 2..300) { "विवरण लिखें।" }
            val safeMode = if (paymentMode in setOf("CASH", "UPI", "BANK_TRANSFER")) paymentMode else "CASH"
            val txnId = "${if (txnType == TxnType.SUPPLIER_PAYMENT) "sup" else "exp"}-${UUID.randomUUID().toString().take(12)}"
            val batch = db.batch()
            batch.set(
                db.collection("transactions").document(txnId),
                mapOf(
                    "ownerId" to uid, "branchId" to DEFAULT_BRANCH_ID, "txnType" to txnType.name,
                    "amountInr" to amountInr, "paymentMode" to safeMode, "referenceId" to txnId,
                    "idempotencyKey" to txnId, "description" to description.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            addAudit(batch, uid, email, "${txnType.name}_RECORD", "transactions", txnId, "${txnType.labelHi}: ₹${amountInr.toInt()} — ${description.trim()}")
            batch.commit().await()
        }

    // --- Customer Request (Isolated Per User) ---

    suspend fun submitCustomerRequest(
        userId: String, name: String, phone: String, productNameHi: String,
        quantity: Long, address: String, paymentPreference: String
    ): Result<Unit> = runMutation("customer_requests/$userId/items", OperationType.CREATE) { uid, _ ->
        check(uid == userId) { "Refusing cross-user request write." }
        require(quantity in 1L..500L) { "मात्रा 1 से 500 के बीच हो।" }
        db.collection("customer_requests").document(uid).collection("items").document().set(
            mapOf(
                "customerName" to name.trim().take(100),
                "phone" to phone.trim().take(20),
                "productNameHi" to productNameHi.trim().take(120),
                "quantity" to quantity,
                "address" to address.trim().take(300),
                "paymentPreference" to if (paymentPreference == "UPI") "UPI" else "COD",
                "status" to "REQUESTED",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // --- AI Chat History ---

    suspend fun saveAiMessage(userId: String, role: String, text: String): Result<Unit> {
        val docRef = db.collection("ai_chats").document(userId).collection("messages").document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user AI message write." }
            val safeText = text.trim().take(8000)
            if (safeText.isEmpty()) return Result.success(Unit)
            docRef.set(mapOf("role" to if (role == "assistant") "assistant" else "user", "text" to safeText, "createdAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    private fun addAudit(
        batch: com.google.firebase.firestore.WriteBatch,
        uid: String, email: String, action: String, targetCol: String, targetId: String, summary: String
    ) {
        batch.set(
            db.collection("audit_logs").document(),
            mapOf(
                "actorUid" to uid, "actorEmail" to email.take(160), "branchId" to DEFAULT_BRANCH_ID,
                "action" to action.take(80), "targetCollection" to targetCol.take(64),
                "targetId" to targetId.take(128), "summary" to summary.take(400),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
    }

    private suspend fun runMutation(
        path: String, op: OperationType, block: suspend (uid: String, email: String) -> Unit
    ): Result<Unit> = try {
        val uid = requireUserId()
        val email = requireUserEmail()
        block(uid, email)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    companion object {
        const val DEFAULT_BRANCH_ID = "dhuma-main"
    }
}
