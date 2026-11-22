package com.garagems.app.util

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.garagems.app.data.local.CompanyProfileEntity
import com.garagems.app.data.local.CustomerEntity
import com.garagems.app.data.local.InvoiceEntity
import com.garagems.app.data.local.JobCardEntity
import com.garagems.app.data.local.VehicleEntity
import com.garagems.app.data.model.InvoiceLineItem
import com.garagems.app.data.model.JobCardStatus
import com.garagems.app.data.model.PaymentRecord

object DocumentHelper {
    private var activeWebView: WebView? = null

    fun printHtml(context: Context, jobName: String, html: String) {
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = false

            override fun onPageFinished(view: WebView, url: String) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                if (printManager != null) {
                    val printAdapter = view.createPrintDocumentAdapter(jobName)
                    printManager.print(jobName, printAdapter, PrintAttributes.Builder().build())
                }
                activeWebView = null
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
        activeWebView = webView
    }

    fun shareText(context: Context, subject: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, "Share $subject"))
    }

    fun buildJobCardHtml(
        jobCard: JobCardEntity,
        vehicle: VehicleEntity?,
        customer: CustomerEntity?,
        mechanicName: String?,
        profile: CompanyProfileEntity?
    ): String {
        val companyName = profile?.companyName?.ifBlank { "GarageMS" } ?: "GarageMS"
        return """
            <html><head><style>
            body { font-family: sans-serif; padding: 24px; color: #1E293B; }
            .header { border-bottom: 2px solid #2563EB; padding-bottom: 12px; margin-bottom: 16px; }
            h1 { margin: 0; color: #1E3A8A; font-size: 22px; }
            .badge { display: inline-block; padding: 4px 10px; border-radius: 12px; background: #DBEAFE; color: #1D4ED8; font-size: 12px; font-weight: bold; }
            table { width: 100%; border-collapse: collapse; margin-top: 16px; }
            th, td { text-align: left; padding: 8px; border-bottom: 1px solid #E2E8F0; }
            </style></head><body>
            <div class="header">
              <h1>${escapeHtml(companyName)} — Job Card #${jobCard.id}</h1>
              <p>${escapeHtml(profile?.address ?: "")} ${escapeHtml(profile?.phone ?: "")}</p>
            </div>
            <p><span class="badge">${escapeHtml(JobCardStatus.displayLabel(jobCard.status))}</span> &nbsp; Priority: <b>${escapeHtml(jobCard.priority.uppercase())}</b></p>
            <table>
              <tr><th>Customer</th><td>${escapeHtml(customer?.name ?: "N/A")} (${escapeHtml(customer?.phone ?: "-")})</td></tr>
              <tr><th>Vehicle</th><td>${escapeHtml(vehicle?.let { "${it.plateNumber} — ${it.manufacturer} ${it.model} (${it.year})" } ?: "N/A")}</td></tr>
              <tr><th>Assigned Mechanic</th><td>${escapeHtml(mechanicName ?: "Unassigned")}</td></tr>
              <tr><th>Created</th><td>${escapeHtml(formatDateTime(jobCard.createdAt))}</td></tr>
              <tr><th>Problem Description</th><td>${escapeHtml(jobCard.problemDescription)}</td></tr>
            </table>
            </body></html>
        """.trimIndent()
    }

    fun buildInvoiceHtml(
        invoice: InvoiceEntity,
        services: List<InvoiceLineItem>,
        parts: List<InvoiceLineItem>,
        vehicle: VehicleEntity?,
        customer: CustomerEntity?,
        profile: CompanyProfileEntity?,
        isDuplicate: Boolean
    ): String {
        val companyName = profile?.companyName?.ifBlank { "GarageMS" } ?: "GarageMS"
        val rows = (services + parts).joinToString("") { item ->
            val lineTotal = item.quantity * item.unitPrice
            "<tr><td>${escapeHtml(item.description)}</td><td>${item.quantity}</td><td>${formatETB(item.unitPrice)}</td><td>${formatETB(lineTotal)}</td></tr>"
        }
        val balance = (invoice.totalAmount - invoice.paidAmount).coerceAtLeast(0.0)
        val duplicateBanner = if (isDuplicate) "<p style='color:#DC2626;font-weight:bold;'>DUPLICATE COPY</p>" else ""
        return """
            <html><head><style>
            body { font-family: sans-serif; padding: 24px; color: #0F172A; }
            .header { border-bottom: 2px solid #2563EB; padding-bottom: 12px; margin-bottom: 16px; }
            h1 { margin: 0; color: #1E3A8A; }
            table { width: 100%; border-collapse: collapse; margin-top: 16px; }
            th, td { text-align: left; padding: 8px; border-bottom: 1px solid #CBD5E1; }
            th { background: #F1F5F9; }
            .totals { margin-top: 16px; text-align: right; }
            </style></head><body>
            <div class="header">
              <h1>${escapeHtml(companyName)}</h1>
              <p>${escapeHtml(profile?.address ?: "")} | ${escapeHtml(profile?.phone ?: "")} | ${escapeHtml(profile?.email ?: "")}</p>
              ${if (!profile?.taxNumber.isNullOrBlank()) "<p>TIN/VAT: ${escapeHtml(profile!!.taxNumber)}</p>" else ""}
            </div>
            $duplicateBanner
            <h2>INVOICE INV-${invoice.id}</h2>
            <p><b>Date:</b> ${escapeHtml(formatDateTime(invoice.createdAt))} &nbsp;|&nbsp; <b>Job Card:</b> #${invoice.jobCardId}</p>
            <p><b>Customer:</b> ${escapeHtml(customer?.name ?: "N/A")} &nbsp;|&nbsp; <b>Vehicle:</b> ${escapeHtml(vehicle?.let { "${it.plateNumber} (${it.manufacturer} ${it.model})" } ?: "N/A")}</p>
            <table>
              <thead><tr><th>Description</th><th>Qty</th><th>Unit Price</th><th>Amount</th></tr></thead>
              <tbody>$rows</tbody>
            </table>
            <div class="totals">
              <p>Labor Cost: ${formatETB(invoice.laborCost)}</p>
              <p>Discount: -${formatETB(invoice.discount)}</p>
              <p>VAT (${invoice.vatRate}%)</p>
              <h3>Total: ${formatETB(invoice.totalAmount)}</h3>
              <p>Paid: ${formatETB(invoice.paidAmount)} | <b>Balance: ${formatETB(balance)}</b></p>
            </div>
            ${if (!profile?.bankInformation.isNullOrBlank()) "<hr/><p><b>Payment Info:</b><br/>${escapeHtml(profile!!.bankInformation).replace("\n", "<br/>")}</p>" else ""}
            ${if (!profile?.invoiceFooter.isNullOrBlank()) "<p style='color:#64748B;font-size:12px;'>${escapeHtml(profile!!.invoiceFooter)}</p>" else ""}
            </body></html>
        """.trimIndent()
    }

    fun buildReceiptHtml(
        invoice: InvoiceEntity,
        payment: PaymentRecord,
        customer: CustomerEntity?,
        profile: CompanyProfileEntity?,
        isDuplicate: Boolean
    ): String {
        val companyName = profile?.companyName?.ifBlank { "GarageMS" } ?: "GarageMS"
        val duplicateBanner = if (isDuplicate) "<p style='color:#DC2626;font-weight:bold;'>DUPLICATE RECEIPT</p>" else ""
        return """
            <html><head><style>
            body { font-family: sans-serif; padding: 24px; color: #0F172A; }
            .box { border: 2px solid #10B981; border-radius: 12px; padding: 20px; }
            h1 { margin-top: 0; color: #065F46; }
            </style></head><body>
            <div class="box">
              <h1>PAYMENT RECEIPT — ${escapeHtml(payment.receiptNumber)}</h1>
              $duplicateBanner
              <p><b>${escapeHtml(companyName)}</b><br/>${escapeHtml(profile?.address ?: "")}</p>
              <hr/>
              <p><b>Invoice:</b> INV-${invoice.id}</p>
              <p><b>Customer:</b> ${escapeHtml(customer?.name ?: "N/A")}</p>
              <p><b>Amount Paid:</b> ${formatETB(payment.amount)}</p>
              <p><b>Method:</b> ${escapeHtml(payment.paymentMethod)}</p>
              <p><b>Paid On:</b> ${escapeHtml(formatDateTime(payment.paidAt))}</p>
            </div>
            </body></html>
        """.trimIndent()
    }

    fun buildReportsHtml(
        totalRevenue: Double,
        pendingPayments: Double,
        customerCount: Int,
        vehicleCount: Int,
        activeJobs: Int,
        completedJobs: Int,
        totalJobs: Int,
        partsCount: Int,
        lowStockCount: Int,
        inventoryValue: Double,
        invoiceCount: Int
    ): String = """
        <html><head><style>
        body { font-family: sans-serif; padding: 24px; color: #0F172A; }
        h1 { color: #1E3A8A; }
        table { width: 100%; border-collapse: collapse; margin-top: 12px; }
        th, td { text-align: left; padding: 8px; border-bottom: 1px solid #E2E8F0; }
        </style></head><body>
        <h1>GarageMS — Business Analytics Report</h1>
        <p>Generated: ${escapeHtml(formatDateTime(System.currentTimeMillis()))}</p>
        <table>
          <tr><th>Total Revenue</th><td>${formatETB(totalRevenue)}</td></tr>
          <tr><th>Pending Payments</th><td>${formatETB(pendingPayments)}</td></tr>
          <tr><th>Total Invoices</th><td>$invoiceCount</td></tr>
          <tr><th>Total Customers</th><td>$customerCount</td></tr>
          <tr><th>Total Vehicles</th><td>$vehicleCount</td></tr>
          <tr><th>Total Job Cards</th><td>$totalJobs ($activeJobs active, $completedJobs delivered)</td></tr>
          <tr><th>Spare Parts Catalog</th><td>$partsCount items ($lowStockCount low stock)</td></tr>
          <tr><th>Total Inventory Value</th><td>${formatETB(inventoryValue)}</td></tr>
        </table>
        </body></html>
    """.trimIndent()

    private fun escapeHtml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
