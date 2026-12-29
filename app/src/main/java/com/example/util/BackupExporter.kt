package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.Branch
import com.example.data.model.Customer
import com.example.data.model.DeliveryStaff
import com.example.data.model.FinancialTransaction
import com.example.data.model.InventoryItem
import com.example.data.model.Order
import com.example.data.model.Product
import com.example.data.model.ProductionLog
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object BackupExporter {

    /**
     * Generates a portable JSON backup in cacheDir/reports/ and shares it via FileProvider.
     * Deliberately excludes sensitive credentials such as delivery staff pinHash / pinSalt.
     */
    fun exportAndShare(
        context: Context,
        branches: List<Branch>,
        products: List<Product>,
        customers: List<Customer>,
        orders: List<Order>,
        inventory: List<InventoryItem>,
        staff: List<DeliveryStaff>,
        productionLogs: List<ProductionLog>,
        transactions: List<FinancialTransaction>
    ): Result<Unit> = runCatching {
        val ist = TimeZone.getTimeZone("Asia/Kolkata")
        val exportedAt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).apply {
            timeZone = ist
        }.format(Date())

        val root = JSONObject().apply {
            put("app", "Droplet AI System ERP")
            put("company", "Srajan Mineral Water Dhuma")
            put("owner", "Sarthak Sahu")
            put("exportedAtIst", exportedAt)
            put("branches", JSONArray().apply {
                branches.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("code", b.code)
                        put("name", b.name)
                        put("nameHi", b.nameHi)
                        put("city", b.city)
                        put("state", b.state)
                        put("address", b.address)
                        put("phone", b.phone)
                        put("active", b.active)
                    })
                }
            })
            put("products", JSONArray().apply {
                products.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("sku", p.sku)
                        put("name", p.name)
                        put("nameHi", p.nameHi)
                        put("category", p.category)
                        put("unitLabel", p.unitLabel)
                        put("priceInr", p.priceInr)
                        put("depositInr", p.depositInr)
                        put("packSize", p.packSize)
                        put("returnable", p.returnable)
                        put("stockQty", p.stockQty)
                        put("lowStockThreshold", p.lowStockThreshold)
                        put("description", p.description)
                        put("active", p.active)
                    })
                }
            })
            put("customers", JSONArray().apply {
                customers.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("phone", c.phone)
                        put("address", c.address)
                        put("area", c.area)
                        put("customerType", c.customerType)
                        put("outstandingBalanceInr", c.outstandingBalanceInr)
                        put("emptyCansHeld", c.emptyCansHeld)
                        put("monthlyBilling", c.monthlyBilling)
                        put("active", c.active)
                    })
                }
            })
            put("orders", JSONArray().apply {
                orders.forEach { o ->
                    put(JSONObject().apply {
                        put("id", o.id)
                        put("orderNumber", o.orderNumber)
                        put("customerId", o.customerId)
                        put("customerName", o.customerName)
                        put("productId", o.productId)
                        put("productNameHi", o.productNameHi)
                        put("quantity", o.quantity)
                        put("unitPriceInr", o.unitPriceInr)
                        put("totalAmountInr", o.totalAmountInr)
                        put("paymentMode", o.paymentMode)
                        put("paymentStatus", o.paymentStatus)
                        put("status", o.status)
                        put("assignedStaffName", o.assignedStaffName)
                        put("emptyCansReturned", o.emptyCansReturned)
                        put("proofNote", o.proofNote)
                        put("createdAtEpochSec", o.createdAt?.seconds ?: 0L)
                    })
                }
            })
            put("inventory", JSONArray().apply {
                inventory.forEach { i ->
                    put(JSONObject().apply {
                        put("id", i.id)
                        put("name", i.name)
                        put("nameHi", i.nameHi)
                        put("itemType", i.itemType)
                        put("unit", i.unit)
                        put("quantity", i.quantity)
                        put("lowStockThreshold", i.lowStockThreshold)
                    })
                }
            })
            // Security: deliberately omit pinHash & pinSalt from exported backups
            put("deliveryStaff", JSONArray().apply {
                staff.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("name", s.name)
                        put("phone", s.phone)
                        put("vehicleNumber", s.vehicleNumber)
                        put("active", s.active)
                    })
                }
            })
            put("productionLogs", JSONArray().apply {
                productionLogs.forEach { l ->
                    put(JSONObject().apply {
                        put("id", l.id)
                        put("productId", l.productId)
                        put("productNameHi", l.productNameHi)
                        put("producedQty", l.producedQty)
                        put("wastageQty", l.wastageQty)
                        put("batchCode", l.batchCode)
                        put("note", l.note)
                        put("createdAtEpochSec", l.createdAt?.seconds ?: 0L)
                    })
                }
            })
            put("transactions", JSONArray().apply {
                transactions.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("txnType", t.txnType)
                        put("amountInr", t.amountInr)
                        put("paymentMode", t.paymentMode)
                        put("referenceId", t.referenceId)
                        put("idempotencyKey", t.idempotencyKey)
                        put("description", t.description)
                        put("createdAtEpochSec", t.createdAt?.seconds ?: 0L)
                    })
                }
            })
        }

        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).apply { timeZone = ist }.format(Date())
        val backupFile = File(reportsDir, "Droplet_Backup_$stamp.json")
        backupFile.writeText(root.toString(2), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            backupFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Droplet ERP Backup — $stamp")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Droplet बैकअप JSON शेयर करें"))
    }
}
