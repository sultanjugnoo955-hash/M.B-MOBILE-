package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.local.InvoiceEntity
import java.net.URLEncoder
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Formatters {
    private val inrFormat = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }

    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    fun inr(amount: Double): String {
        val clean = if (kotlin.math.abs(amount) < 0.005) 0.0 else amount
        return if (clean < 0) "-₹${inrFormat.format(kotlin.math.abs(clean))}" else "₹${inrFormat.format(clean)}"
    }

    fun formatDate(timestamp: Long): String = dateFormat.format(Date(timestamp))

    fun formatTime(timestamp: Long): String = timeFormat.format(Date(timestamp))

    fun formatDateTime(timestamp: Long): String = dateTimeFormat.format(Date(timestamp))

    fun startOfTodayMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun daysAgoMillis(days: Int): Long {
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -days)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun cleanIndianPhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.length == 10 -> "91$digits"
            digits.length == 12 && digits.startsWith("91") -> digits
            digits.length > 10 -> "91${digits.takeLast(10)}"
            else -> digits
        }
    }

    fun extract10Digits(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length >= 10) digits.takeLast(10) else digits
    }
}

object MessagingLinks {
    fun buildUdharReminderMessage(customerName: String, pendingAmount: Double): String {
        return buildString {
            append("Namaste $customerName ji,\n")
            append("This is a friendly payment reminder from *M.B Mobile* (Smartphones • Accessories • Repairing).\n")
            append("Your pending Udhar / Baki balance is *${Formatters.inr(pendingAmount)}*.\n")
            append("Kindly settle at your convenience. Thank you!")
        }
    }

    fun buildRepairStatusMessage(
        customerName: String,
        jobNumber: String,
        phoneModel: String,
        status: String,
        balanceDue: Double
    ): String {
        return buildString {
            append("Hello $customerName,\n")
            append("*M.B Mobile Repair Update* ($jobNumber)\n")
            append("Device: $phoneModel\n")
            append("Status: *$status*\n")
            if (balanceDue > 0.0) {
                append("Balance Due: *${Formatters.inr(balanceDue)}*\n")
            } else {
                append("Payment Status: Fully Paid\n")
            }
            append("Thank you for choosing M.B Mobile!")
        }
    }

    fun buildBillNotificationMessage(invoice: InvoiceEntity): String {
        val items = invoice.parsedItems()
        val shareUrl = "https://mbmobile.shop/bill/${invoice.invoiceNumber}"
        return buildString {
            append("*M.B Mobile* — Digital Invoice\n")
            append("Smartphones • Accessories • Repairing\n")
            append("----------------------------\n")
            append("Invoice No: *${invoice.invoiceNumber}*\n")
            append("Date: ${Formatters.formatDateTime(invoice.createdAt)}\n")
            append("Customer: ${invoice.customerName}\n")
            if (items.isNotEmpty()) {
                append("\n*Items:*\n")
                items.forEachIndexed { idx, item ->
                    append("${idx + 1}. ${item.name} × ${item.quantity} = ${Formatters.inr(item.lineTotal)}\n")
                }
            }
            append("----------------------------\n")
            append("Total Amount: *${Formatters.inr(invoice.totalAmount)}*\n")
            append("Paid Amount: ${Formatters.inr(invoice.paidAmount)}\n")
            if (invoice.balanceDue > 0.0) {
                append("Balance Due (Baki): *${Formatters.inr(invoice.balanceDue)}*\n")
            } else {
                append("Status: *PAID IN FULL*\n")
            }
            append("\nDigital Bill Link: $shareUrl\n")
            append("Thank you for shopping at M.B Mobile!")
        }
    }

    fun openWhatsApp(context: Context, rawPhone: String, message: String) {
        val waNumber = Formatters.cleanIndianPhone(rawPhone)
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = if (waNumber.length >= 10) {
            Uri.parse("https://wa.me/$waNumber?text=$encoded")
        } else {
            Uri.parse("https://wa.me/?text=$encoded")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri)
        runCatching { context.startActivity(intent) }.onFailure {
            Toast.makeText(context, "Unable to open WhatsApp link", Toast.LENGTH_SHORT).show()
        }
    }

    fun openSms(context: Context, rawPhone: String, message: String) {
        val tenDigits = Formatters.extract10Digits(rawPhone)
        val uri = Uri.parse("smsto:$tenDigits")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", message)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            Toast.makeText(context, "No SMS app found on device", Toast.LENGTH_SHORT).show()
        }
    }
}
