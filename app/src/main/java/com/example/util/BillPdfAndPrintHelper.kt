package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.text.Html
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.local.InvoiceEntity
import java.io.File
import java.io.FileOutputStream

object BillPdfAndPrintHelper {

    // Hold a weak/active reference while WebView loads HTML for printing
    private var activePrintWebView: WebView? = null

    fun printInvoice(context: Context, invoice: InvoiceEntity) {
        val html = buildPrintableHtml(invoice)
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                if (printManager != null && view != null) {
                    val jobName = "M.B Mobile Bill - ${invoice.invoiceNumber}"
                    val printAdapter = view.createPrintDocumentAdapter(jobName)
                    printManager.print(
                        jobName,
                        printAdapter,
                        PrintAttributes.Builder()
                            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                            .build()
                    )
                } else {
                    Toast.makeText(context, "Print service unavailable on this device", Toast.LENGTH_SHORT).show()
                }
                activePrintWebView = null
            }
        }
        activePrintWebView = webView
        webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
    }

    fun generatePdfFile(context: Context, invoice: InvoiceEntity): File? {
        return runCatching {
            val billsDir = File(context.cacheDir, "bills").apply { mkdirs() }
            val pdfFile = File(billsDir, "MBMobile_${invoice.invoiceNumber}.pdf")
            val document = createPdfDocument(invoice)
            FileOutputStream(pdfFile).use { out ->
                document.writeTo(out)
            }
            document.close()
            pdfFile
        }.getOrNull()
    }

    fun writePdfToUri(context: Context, invoice: InvoiceEntity, targetUri: Uri): Boolean {
        return runCatching {
            val document = createPdfDocument(invoice)
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                document.writeTo(out)
            }
            document.close()
            true
        }.getOrDefault(false)
    }

    fun shareInvoicePdf(context: Context, invoice: InvoiceEntity) {
        val pdfFile = generatePdfFile(context, invoice)
        if (pdfFile == null) {
            Toast.makeText(context, "Could not generate invoice PDF", Toast.LENGTH_SHORT).show()
            return
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val summaryText = MessagingLinks.buildBillNotificationMessage(invoice)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "M.B Mobile Invoice ${invoice.invoiceNumber}")
            putExtra(Intent.EXTRA_TEXT, summaryText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, "Share M.B Mobile Bill"))
        }.onFailure {
            Toast.makeText(context, "No sharing app found", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createPdfDocument(invoice: InvoiceEntity): PdfDocument {
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = document.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val navyPaint = Paint().apply { color = Color.parseColor("#0F172A") }
        val goldPaint = Paint().apply { color = Color.parseColor("#F59E0B") }
        val bluePaint = Paint().apply { color = Color.parseColor("#2563EB") }
        val lightSurfacePaint = Paint().apply { color = Color.parseColor("#F8FAFC") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }
        val whiteTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val taglinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FBBF24")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11f
            textAlign = Paint.Align.RIGHT
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11.5f
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rightBodyPaint = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightBoldPaint = Paint(bodyBoldPaint).apply { textAlign = Paint.Align.RIGHT }

        // Top Navy Header
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 110f, navyPaint)
        canvas.drawRect(0f, 106f, pageWidth.toFloat(), 110f, goldPaint)

        // Monogram Badge
        canvas.drawRoundRect(36f, 26f, 84f, 74f, 10f, 10f, bluePaint)
        val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("MB", 60f, 56f, badgeText)

        canvas.drawText("M.B Mobile", 98f, 48f, whiteTitlePaint)
        canvas.drawText("SMARTPHONES • ACCESSORIES • REPAIRING", 98f, 68f, taglinePaint)
        canvas.drawText("DIGITAL TAX / RETAIL INVOICE", pageWidth - 36f, 45f, headerRightPaint)
        canvas.drawText(invoice.invoiceNumber, pageWidth - 36f, 65f, headerRightPaint)

        var y = 140f
        // Customer & Invoice Box
        canvas.drawRoundRect(36f, y, pageWidth - 36f, y + 72f, 8f, 8f, lightSurfacePaint)
        canvas.drawRoundRect(36f, y, pageWidth - 36f, y + 72f, 8f, 8f, borderPaint)

        canvas.drawText("BILL TO", 50f, y + 20f, labelPaint)
        canvas.drawText(invoice.customerName, 50f, y + 38f, bodyBoldPaint)
        val phoneDisplay = invoice.customerPhone.ifBlank { "No mobile provided" }
        canvas.drawText("Mobile: $phoneDisplay", 50f, y + 56f, bodyPaint)

        val rightLabelPaint = Paint(labelPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("INVOICE DETAILS", pageWidth - 50f, y + 20f, rightLabelPaint)
        canvas.drawText("Date: ${Formatters.formatDateTime(invoice.createdAt)}", pageWidth - 50f, y + 38f, rightBodyPaint)
        canvas.drawText("Type: ${if (invoice.billType == "REPAIR") "Mobile Repair" else "Retail Sale"}", pageWidth - 50f, y + 56f, rightBodyPaint)

        y += 96f

        // Table Header
        canvas.drawRect(36f, y, pageWidth - 36f, y + 28f, navyPaint)
        val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val tableHeaderRight = Paint(tableHeaderPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("#", 48f, y + 18f, tableHeaderPaint)
        canvas.drawText("ITEM / DESCRIPTION", 76f, y + 18f, tableHeaderPaint)
        canvas.drawText("QTY", 365f, y + 18f, tableHeaderRight)
        canvas.drawText("RATE", 450f, y + 18f, tableHeaderRight)
        canvas.drawText("AMOUNT", pageWidth - 48f, y + 18f, tableHeaderRight)
        y += 28f

        val items = invoice.parsedItems()
        items.forEachIndexed { idx, item ->
            val rowTop = y
            val rowBottom = y + 30f
            if (idx % 2 == 1) {
                canvas.drawRect(36f, rowTop, pageWidth - 36f, rowBottom, lightSurfacePaint)
            }
            val safeName = if (item.name.length > 36) item.name.take(33) + "..." else item.name
            canvas.drawText("${idx + 1}", 48f, y + 20f, bodyPaint)
            canvas.drawText(safeName, 76f, y + 20f, bodyBoldPaint)
            canvas.drawText("${item.quantity}", 365f, y + 20f, rightBodyPaint)
            canvas.drawText(Formatters.inr(item.unitPrice), 450f, y + 20f, rightBodyPaint)
            canvas.drawText(Formatters.inr(item.lineTotal), pageWidth - 48f, y + 20f, rightBoldPaint)
            canvas.drawLine(36f, rowBottom, pageWidth - 36f, rowBottom, borderPaint)
            y = rowBottom
        }

        y += 24f
        // Summary Box
        val summaryLeft = 320f
        canvas.drawRoundRect(summaryLeft, y, pageWidth - 36f, y + 96f, 8f, 8f, lightSurfacePaint)
        canvas.drawRoundRect(summaryLeft, y, pageWidth - 36f, y + 96f, 8f, 8f, borderPaint)

        canvas.drawText("Total Amount", summaryLeft + 16f, y + 26f, bodyPaint)
        canvas.drawText(Formatters.inr(invoice.totalAmount), pageWidth - 50f, y + 26f, rightBoldPaint)

        canvas.drawText("Paid Amount", summaryLeft + 16f, y + 50f, bodyPaint)
        canvas.drawText(Formatters.inr(invoice.paidAmount), pageWidth - 50f, y + 50f, rightBodyPaint)

        canvas.drawLine(summaryLeft + 12f, y + 62f, pageWidth - 48f, y + 62f, borderPaint)

        val duePaint = Paint(bodyBoldPaint).apply {
            color = if (invoice.balanceDue > 0) Color.parseColor("#DC2626") else Color.parseColor("#059669")
            textSize = 13f
        }
        val dueRightPaint = Paint(duePaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText(
            if (invoice.balanceDue > 0) "Balance Due" else "Status",
            summaryLeft + 16f,
            y + 84f,
            duePaint
        )
        canvas.drawText(
            if (invoice.balanceDue > 0) Formatters.inr(invoice.balanceDue) else "PAID IN FULL",
            pageWidth - 50f,
            y + 84f,
            dueRightPaint
        )

        if (invoice.notes.isNotBlank()) {
            canvas.drawText("NOTES", 36f, y + 20f, labelPaint)
            canvas.drawText(invoice.notes.take(45), 36f, y + 38f, bodyPaint)
        }

        // Footer
        canvas.drawLine(36f, pageHeight - 70f, pageWidth - 36f, pageHeight - 70f, borderPaint)
        val footerPaint = Paint(labelPaint).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText(
            "Thank you for shopping with M.B Mobile! Visit again for Smartphones, Accessories & Repairing.",
            pageWidth / 2f,
            pageHeight - 44f,
            footerPaint
        )

        document.finishPage(page)
        return document
    }

    private fun buildPrintableHtml(invoice: InvoiceEntity): String {
        val itemsRows = invoice.parsedItems().mapIndexed { idx, item ->
            """
            <tr>
              <td>${idx + 1}</td>
              <td><strong>${escapeHtml(item.name)}</strong></td>
              <td style="text-align:right;">${item.quantity}</td>
              <td style="text-align:right;">${escapeHtml(Formatters.inr(item.unitPrice))}</td>
              <td style="text-align:right;"><strong>${escapeHtml(Formatters.inr(item.lineTotal))}</strong></td>
            </tr>
            """.trimIndent()
        }.joinToString("\n")

        val statusColor = if (invoice.balanceDue > 0) "#DC2626" else "#059669"
        val statusValue = if (invoice.balanceDue > 0) Formatters.inr(invoice.balanceDue) else "PAID IN FULL"
        val statusLabel = if (invoice.balanceDue > 0) "Balance Due (Baki)" else "Payment Status"

        return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="utf-8" />
          <style>
            body { font-family: 'Segoe UI', Roboto, Arial, sans-serif; color: #0F172A; margin: 0; padding: 24px; }
            .header { background: #0F172A; color: #FFFFFF; padding: 20px 24px; border-radius: 10px; border-bottom: 4px solid #F59E0B; display: flex; justify-content: space-between; align-items: center; }
            .brand { display: flex; align-items: center; gap: 14px; }
            .badge { background: linear-gradient(135deg, #2563EB, #F59E0B); color: #FFFFFF; font-weight: 800; font-size: 20px; width: 46px; height: 46px; border-radius: 10px; display: flex; align-items: center; justify-content: center; }
            .title { font-size: 24px; font-weight: 800; margin: 0; }
            .tagline { color: #FBBF24; font-size: 11px; letter-spacing: 0.8px; margin-top: 3px; font-weight: 600; }
            .meta { text-align: right; font-size: 13px; }
            .card { background: #F8FAFC; border: 1px solid #CBD5E1; border-radius: 8px; padding: 14px 18px; margin: 18px 0; display: flex; justify-content: space-between; }
            table { width: 100%; border-collapse: collapse; margin-top: 8px; }
            th { background: #0F172A; color: #FFFFFF; text-align: left; padding: 10px; font-size: 12px; }
            td { padding: 10px; border-bottom: 1px solid #E2E8F0; font-size: 13px; }
            .summary { width: 280px; margin-left: auto; margin-top: 18px; background: #F8FAFC; border: 1px solid #CBD5E1; border-radius: 8px; padding: 12px 16px; }
            .summary-row { display: flex; justify-content: space-between; padding: 5px 0; font-size: 14px; }
            .summary-due { border-top: 1px solid #CBD5E1; margin-top: 6px; padding-top: 8px; font-weight: 800; font-size: 15px; color: $statusColor; }
            .footer { margin-top: 36px; border-top: 1px solid #E2E8F0; padding-top: 12px; text-align: center; font-size: 12px; color: #64748B; }
          </style>
        </head>
        <body>
          <div class="header">
            <div class="brand">
              <div class="badge">MB</div>
              <div>
                <div class="title">M.B Mobile</div>
                <div class="tagline">SMARTPHONES • ACCESSORIES • REPAIRING</div>
              </div>
            </div>
            <div class="meta">
              <div style="font-weight:700;">INVOICE</div>
              <div>${escapeHtml(invoice.invoiceNumber)}</div>
              <div>${escapeHtml(Formatters.formatDateTime(invoice.createdAt))}</div>
            </div>
          </div>

          <div class="card">
            <div>
              <div style="font-size:11px; color:#64748B; font-weight:700;">CUSTOMER DETAILS</div>
              <div style="font-size:15px; font-weight:700; margin-top:4px;">${escapeHtml(invoice.customerName)}</div>
              <div style="font-size:13px; margin-top:2px;">Mobile: ${escapeHtml(invoice.customerPhone.ifBlank { "N/A" })}</div>
            </div>
            <div style="text-align:right;">
              <div style="font-size:11px; color:#64748B; font-weight:700;">BILL TYPE</div>
              <div style="font-size:14px; font-weight:700; margin-top:4px;">${if (invoice.billType == "REPAIR") "Mobile Repairing" else "Retail Sale"}</div>
            </div>
          </div>

          <table>
            <thead>
              <tr>
                <th>#</th>
                <th>Item / Service</th>
                <th style="text-align:right;">Qty</th>
                <th style="text-align:right;">Rate</th>
                <th style="text-align:right;">Amount</th>
              </tr>
            </thead>
            <tbody>
              $itemsRows
            </tbody>
          </table>

          <div class="summary">
            <div class="summary-row"><span>Total Amount</span><strong>${escapeHtml(Formatters.inr(invoice.totalAmount))}</strong></div>
            <div class="summary-row"><span>Paid Amount</span><span>${escapeHtml(Formatters.inr(invoice.paidAmount))}</span></div>
            <div class="summary-row summary-due"><span>$statusLabel</span><span>${escapeHtml(statusValue)}</span></div>
          </div>

          ${if (invoice.notes.isNotBlank()) "<p style='font-size:12px; color:#475569; margin-top:16px;'><strong>Notes:</strong> ${escapeHtml(invoice.notes)}</p>" else ""}

          <div class="footer">
            Thank you for choosing <strong>M.B Mobile</strong> • Smartphones • Accessories • Repairing
          </div>
        </body>
        </html>
        """.trimIndent()
    }

    private fun escapeHtml(text: String): String = Html.escapeHtml(text)
}
