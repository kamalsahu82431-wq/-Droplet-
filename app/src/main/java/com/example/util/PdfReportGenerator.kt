package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.AccountingSummary
import com.example.data.model.Customer
import com.example.data.model.FinancialTransaction
import com.example.data.model.Order
import com.example.data.model.PaymentStatus
import com.example.data.model.TxnType
import com.example.ui.components.formatInr
import com.example.ui.components.formatIstTimestamp
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object PdfReportGenerator {

    fun generateAndShareAccountingPdf(
        context: Context,
        branchName: String,
        summary: AccountingSummary,
        transactions: List<FinancialTransaction>,
        dueCustomers: List<Customer>
    ): Result<Unit> {
        return try {
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 portrait
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            val headerBg = Paint().apply { color = Color.parseColor("#005AA7") }
            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val subHeaderPaint = Paint().apply {
                color = Color.parseColor("#D6E9FF")
                textSize = 11f
                isAntiAlias = true
            }
            val sectionPaint = Paint().apply {
                color = Color.parseColor("#005AA7")
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val textPaint = Paint().apply {
                color = Color.parseColor("#0E1D2A")
                textSize = 10.5f
                isAntiAlias = true
            }
            val boldText = Paint().apply {
                color = Color.parseColor("#0E1D2A")
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#D5E3EE")
                strokeWidth = 1f
            }

            // Header Banner
            canvas.drawRect(0f, 0f, 595f, 92f, headerBg)
            canvas.drawText("DROPLET ERP — Accounting Report", 32f, 38f, titlePaint)
            canvas.drawText("Srajan Mineral Water Dhuma | $branchName", 32f, 58f, subHeaderPaint)
            val dateFmt = SimpleDateFormat("dd MMM yyyy, hh:mm a 'IST'", Locale("en", "IN")).apply {
                timeZone = TimeZone.getTimeZone("Asia/Kolkata")
            }
            canvas.drawText("Generated: ${dateFmt.format(Date())}", 32f, 76f, subHeaderPaint)

            var y = 122f

            // Financial Summary Section
            canvas.drawText("Financial Summary (INR)", 32f, y, sectionPaint)
            y += 10f
            canvas.drawLine(32f, y, 563f, y, linePaint)
            y += 20f

            val summaryRows = listOf(
                "Cash Sales" to formatInr(summary.cashSalesInr),
                "Online Sales (UPI / Bank)" to formatInr(summary.onlineSalesInr),
                "Customer Collections" to formatInr(summary.collectionsInr),
                "Total Inflow" to formatInr(summary.totalInflowInr),
                "Operating Expenses" to formatInr(summary.expensesInr),
                "Supplier Payments" to formatInr(summary.supplierPaymentsInr),
                "Estimated Profit / Loss" to formatInr(summary.estimatedProfitInr),
                "Total Outstanding Dues" to formatInr(summary.totalOutstandingInr)
            )
            summaryRows.forEach { (label, valStr) ->
                val isHighlight = label == "Total Inflow" || label == "Estimated Profit / Loss"
                canvas.drawText(label, 38f, y, if (isHighlight) boldText else textPaint)
                canvas.drawText(valStr, 420f, y, if (isHighlight) boldText else textPaint)
                y += 18f
            }

            // Outstanding Customer Dues
            y += 14f
            canvas.drawText("Top Customer Outstanding Balances", 32f, y, sectionPaint)
            y += 10f
            canvas.drawLine(32f, y, 563f, y, linePaint)
            y += 18f

            if (dueCustomers.isEmpty()) {
                canvas.drawText("No outstanding customer balances.", 38f, y, textPaint)
                y += 18f
            } else {
                dueCustomers.take(8).forEach { c ->
                    canvas.drawText("${c.name} (${c.phone})", 38f, y, textPaint)
                    canvas.drawText("Cans: ${c.emptyCansHeld}", 330f, y, textPaint)
                    canvas.drawText(formatInr(c.outstandingBalanceInr), 440f, y, boldText)
                    y += 16f
                }
            }

            // Recent Immutable Transactions
            y += 14f
            canvas.drawText("Recent Transactions (Immutable Ledger)", 32f, y, sectionPaint)
            y += 10f
            canvas.drawLine(32f, y, 563f, y, linePaint)
            y += 18f

            if (transactions.isEmpty()) {
                canvas.drawText("No transactions recorded yet.", 38f, y, textPaint)
            } else {
                transactions.take(18).forEach { t ->
                    if (y > 800f) return@forEach
                    val typeLabel = TxnType.fromRaw(t.txnType).name
                    canvas.drawText(formatIstTimestamp(t.createdAt), 38f, y, textPaint)
                    canvas.drawText(typeLabel, 145f, y, boldText)
                    canvas.drawText(t.description.take(36), 245f, y, textPaint)
                    canvas.drawText(formatInr(t.amountInr), 490f, y, boldText)
                    y += 16f
                }
            }

            // Footer
            canvas.drawLine(32f, 814f, 563f, 814f, linePaint)
            canvas.drawText("Droplet — Refreshing Every Moment | Verified ERP Export", 32f, 830f, Paint().apply {
                color = Color.GRAY
                textSize = 9f
                isAntiAlias = true
            })

            doc.finishPage(page)

            sharePdfDocument(
                context = context,
                doc = doc,
                filePrefix = "Droplet_Report",
                subject = "Droplet ERP Report — $branchName",
                chooserTitle = "PDF रिपोर्ट शेयर करें"
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun generateAndShareCustomerInvoicePdf(
        context: Context,
        branchName: String,
        customer: Customer,
        customerOrders: List<Order>
    ): Result<Unit> {
        return try {
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            val headerBg = Paint().apply { color = Color.parseColor("#005AA7") }
            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val subHeaderPaint = Paint().apply {
                color = Color.parseColor("#D6E9FF")
                textSize = 11f
                isAntiAlias = true
            }
            val sectionPaint = Paint().apply {
                color = Color.parseColor("#005AA7")
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val textPaint = Paint().apply {
                color = Color.parseColor("#0E1D2A")
                textSize = 10.5f
                isAntiAlias = true
            }
            val boldText = Paint().apply {
                color = Color.parseColor("#0E1D2A")
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#D5E3EE")
                strokeWidth = 1f
            }

            val monthFmt = SimpleDateFormat("MMMM yyyy", Locale("en", "IN")).apply {
                timeZone = TimeZone.getTimeZone("Asia/Kolkata")
            }
            val dateFmt = SimpleDateFormat("dd MMM yyyy, hh:mm a 'IST'", Locale("en", "IN")).apply {
                timeZone = TimeZone.getTimeZone("Asia/Kolkata")
            }

            canvas.drawRect(0f, 0f, 595f, 96f, headerBg)
            canvas.drawText("DROPLET — Customer Bill / Invoice", 32f, 38f, titlePaint)
            canvas.drawText("Srajan Mineral Water Dhuma | $branchName", 32f, 58f, subHeaderPaint)
            canvas.drawText("Statement: ${monthFmt.format(Date())}  |  ${dateFmt.format(Date())}", 32f, 78f, subHeaderPaint)

            var y = 128f
            canvas.drawText("Customer Details", 32f, y, sectionPaint)
            y += 10f
            canvas.drawLine(32f, y, 563f, y, linePaint)
            y += 20f
            canvas.drawText("Name: ${customer.name}", 38f, y, boldText)
            canvas.drawText("Phone: ${customer.phone}", 340f, y, textPaint)
            y += 18f
            canvas.drawText("Address: ${customer.address.ifBlank { customer.area.ifBlank { "Dhuma" } }}", 38f, y, textPaint)
            y += 18f
            canvas.drawText("Empty 20L Cans Held: ${customer.emptyCansHeld}", 38f, y, textPaint)
            canvas.drawText("Total Payable Due: ${formatInr(customer.outstandingBalanceInr)}", 340f, y, boldText)

            y += 26f
            canvas.drawText("Order History (${customerOrders.size} items)", 32f, y, sectionPaint)
            y += 10f
            canvas.drawLine(32f, y, 563f, y, linePaint)
            y += 18f
            canvas.drawText("Order #", 38f, y, boldText)
            canvas.drawText("Date", 125f, y, boldText)
            canvas.drawText("Item x Qty", 225f, y, boldText)
            canvas.drawText("Status", 390f, y, boldText)
            canvas.drawText("Amount", 495f, y, boldText)
            y += 14f

            if (customerOrders.isEmpty()) {
                canvas.drawText("No orders recorded for this customer yet.", 38f, y + 6f, textPaint)
            } else {
                var totalBilled = 0.0
                customerOrders.take(24).forEach { ord ->
                    if (y > 760f) return@forEach
                    totalBilled += ord.totalAmountInr
                    val statusShort = if (ord.paymentStatus == PaymentStatus.PAID.name) "PAID" else "DUE"
                    canvas.drawText(ord.orderNumber.take(12), 38f, y, textPaint)
                    canvas.drawText(formatIstTimestamp(ord.createdAt).take(14), 125f, y, textPaint)
                    canvas.drawText("${ord.quantity} x ${ord.productNameHi.take(18)}", 225f, y, textPaint)
                    canvas.drawText(statusShort, 390f, y, boldText)
                    canvas.drawText(formatInr(ord.totalAmountInr), 495f, y, boldText)
                    y += 17f
                }
                y += 10f
                canvas.drawLine(32f, y, 563f, y, linePaint)
                y += 20f
                canvas.drawText("Total Orders Value:", 330f, y, boldText)
                canvas.drawText(formatInr(totalBilled), 490f, y, boldText)
                y += 18f
                canvas.drawText("Current Balance Due:", 330f, y, sectionPaint)
                canvas.drawText(formatInr(customer.outstandingBalanceInr), 490f, y, sectionPaint)
            }

            canvas.drawLine(32f, 814f, 563f, 814f, linePaint)
            canvas.drawText("Droplet — Refreshing Every Moment | Srajan Mineral Water Dhuma", 32f, 830f, Paint().apply {
                color = Color.GRAY
                textSize = 9f
                isAntiAlias = true
            })

            doc.finishPage(page)

            val safeName = customer.name.filter { it.isLetterOrDigit() }.take(14).ifBlank { "Customer" }
            sharePdfDocument(
                context = context,
                doc = doc,
                filePrefix = "Droplet_Bill_$safeName",
                subject = "Droplet Bill — ${customer.name}",
                chooserTitle = "ग्राहक बिल PDF शेयर करें"
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun sharePdfDocument(
        context: Context,
        doc: PdfDocument,
        filePrefix: String,
        subject: String,
        chooserTitle: String
    ): Result<Unit> {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val pdfFile = File(reportsDir, "${filePrefix}_$stamp.pdf")
        FileOutputStream(pdfFile).use { out -> doc.writeTo(out) }
        doc.close()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
        return Result.success(Unit)
    }
}
