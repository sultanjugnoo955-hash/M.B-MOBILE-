package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object ProductCategories {
    val all = listOf(
        "Smartphones",
        "Covers & Cases",
        "Chargers & Cables",
        "Tempered Glass",
        "Audio/Accessories",
        "Repair Parts"
    )
}

object TransactionTypes {
    const val SALE = "SALE"
    const val EXPENSE = "EXPENSE"
    const val REPAIR_INCOME = "REPAIR_INCOME"
    const val UDHAR_GIVEN = "UDHAR_GIVEN"
    const val UDHAR_JAMA = "UDHAR_JAMA"
}

object ExpenseCategories {
    val all = listOf(
        "Tea & Snacks",
        "Electricity",
        "Packaging",
        "Courier",
        "Supplier Payment",
        "Shop Rent",
        "Other"
    )
}

object RepairStatuses {
    const val PENDING = "Pending"
    const val IN_PROGRESS = "In Progress"
    const val READY = "Ready"
    const val DELIVERED = "Delivered"

    val all = listOf(PENDING, IN_PROGRESS, READY, DELIVERED)
}

enum class StockStatus {
    IN_STOCK,
    LOW_STOCK,
    OUT_OF_STOCK
}

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val category: String,
    val brandOrModel: String,
    val purchasePrice: Double,
    val sellingPrice: Double,
    val stockQuantity: Int,
    val lowStockThreshold: Int = 5,
    val skuOrImei: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    val stockStatus: StockStatus
        get() = when {
            stockQuantity <= 0 -> StockStatus.OUT_OF_STOCK
            stockQuantity <= lowStockThreshold -> StockStatus.LOW_STOCK
            else -> StockStatus.IN_STOCK
        }
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: String,
    val title: String,
    val category: String,
    val amount: Double,
    val paidAmount: Double,
    val quantity: Int = 1,
    val productId: Long? = null,
    val customerName: String = "",
    val customerPhone: String = "",
    val notes: String = "",
    val invoiceId: Long? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "customer_udhar")
data class CustomerUdharEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val customerName: String,
    val phoneNumber: String,
    val totalUdhar: Double = 0.0,
    val totalJama: Double = 0.0,
    val lastNote: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    val pendingBalance: Double
        get() = (totalUdhar - totalJama).coerceAtLeast(0.0)
}

@Entity(
    tableName = "udhar_entries",
    foreignKeys = [
        ForeignKey(
            entity = CustomerUdharEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("customerId")]
)
data class UdharEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val customerId: Long,
    val entryType: String, // "UDHAR" or "JAMA"
    val amount: Double,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "repair_jobs")
data class RepairJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val jobNumber: String,
    val customerName: String,
    val phoneNumber: String,
    val phoneModel: String,
    val imei: String = "",
    val problemDescription: String,
    val estimatedCost: Double,
    val advancePaid: Double = 0.0,
    val status: String = RepairStatuses.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val balanceDue: Double
        get() = (estimatedCost - advancePaid).coerceAtLeast(0.0)
}

data class InvoiceLineItem(
    val name: String,
    val quantity: Int,
    val unitPrice: Double,
    val productId: Long? = null
) {
    val lineTotal: Double
        get() = quantity * unitPrice
}

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val invoiceNumber: String,
    val billType: String, // "SALE" or "REPAIR"
    val customerName: String,
    val customerPhone: String,
    val itemsJson: String,
    val totalAmount: Double,
    val paidAmount: Double,
    val balanceDue: Double,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun parsedItems(): List<InvoiceLineItem> = InvoiceItemCodec.decode(itemsJson)
}

object InvoiceItemCodec {
    private const val FIELD_SEP = "\u001F"
    private const val RECORD_SEP = "\u001E"

    fun encode(items: List<InvoiceLineItem>): String {
        return items.joinToString(separator = RECORD_SEP) { item ->
            val safeName = item.name.replace(FIELD_SEP, " ").replace(RECORD_SEP, " ")
            listOf(
                safeName,
                item.quantity.toString(),
                item.unitPrice.toString(),
                item.productId?.toString() ?: ""
            ).joinToString(FIELD_SEP)
        }
    }

    fun decode(encoded: String): List<InvoiceLineItem> {
        if (encoded.isBlank()) return emptyList()
        return encoded.split(RECORD_SEP).mapNotNull { record ->
            val parts = record.split(FIELD_SEP)
            if (parts.size < 3) return@mapNotNull null
            InvoiceLineItem(
                name = parts[0],
                quantity = parts[1].toIntOrNull() ?: 1,
                unitPrice = parts[2].toDoubleOrNull() ?: 0.0,
                productId = parts.getOrNull(3)?.toLongOrNull()
            )
        }
    }
}
