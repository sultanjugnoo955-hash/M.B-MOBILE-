package com.example.data.repository

import com.example.data.local.CustomerUdharEntity
import com.example.data.local.InvoiceDao
import com.example.data.local.InvoiceEntity
import com.example.data.local.InvoiceItemCodec
import com.example.data.local.InvoiceLineItem
import com.example.data.local.MBMobileDatabase
import com.example.data.local.ProductDao
import com.example.data.local.ProductEntity
import com.example.data.local.RepairDao
import com.example.data.local.RepairJobEntity
import com.example.data.local.TransactionDao
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionTypes
import com.example.data.local.UdharDao
import com.example.data.local.UdharEntryEntity
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class ShopRepository(
    private val db: MBMobileDatabase,
    private val productDao: ProductDao = db.productDao(),
    private val transactionDao: TransactionDao = db.transactionDao(),
    private val udharDao: UdharDao = db.udharDao(),
    private val repairDao: RepairDao = db.repairDao(),
    private val invoiceDao: InvoiceDao = db.invoiceDao()
) {
    val allProducts: Flow<List<ProductEntity>> = productDao.observeAllProducts()
    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.observeAllTransactions()
    val allUdharCustomers: Flow<List<CustomerUdharEntity>> = udharDao.observeAllCustomers()
    val allUdharEntries: Flow<List<UdharEntryEntity>> = udharDao.observeAllEntries()
    val allRepairs: Flow<List<RepairJobEntity>> = repairDao.observeAllRepairs()
    val allInvoices: Flow<List<InvoiceEntity>> = invoiceDao.observeAllInvoices()

    suspend fun saveProduct(product: ProductEntity) {
        val now = System.currentTimeMillis()
        if (product.id == 0L) {
            productDao.insertProduct(product.copy(updatedAt = now))
        } else {
            productDao.updateProduct(product.copy(updatedAt = now))
        }
    }

    suspend fun deleteProduct(product: ProductEntity) {
        productDao.deleteProduct(product)
    }

    suspend fun adjustProductStock(productId: Long, delta: Int) {
        productDao.adjustStock(productId, delta, System.currentTimeMillis())
    }

    suspend fun recordProductSale(
        product: ProductEntity,
        quantity: Int,
        unitSalePrice: Double,
        paidAmount: Double,
        customerName: String,
        customerPhone: String,
        notes: String
    ) {
        val now = System.currentTimeMillis()
        val total = quantity * unitSalePrice
        val cleanPaid = paidAmount.coerceIn(0.0, total)
        val baki = (total - cleanPaid).coerceAtLeast(0.0)

        db.withTransaction {
            productDao.adjustStock(product.id, -quantity, now)
            transactionDao.insertTransaction(
                TransactionEntity(
                    type = TransactionTypes.SALE,
                    title = "${product.name} × $quantity",
                    category = product.category,
                    amount = total,
                    paidAmount = cleanPaid,
                    quantity = quantity,
                    productId = product.id,
                    customerName = customerName.trim(),
                    customerPhone = customerPhone.trim(),
                    notes = notes.trim(),
                    timestamp = now
                )
            )
            if (baki > 0.0 && customerName.isNotBlank()) {
                addUdharInternal(
                    customerName = customerName.trim(),
                    phoneNumber = customerPhone.trim(),
                    amount = baki,
                    note = "Sale: ${product.name} × $quantity",
                    timestamp = now
                )
            }
        }
    }

    suspend fun recordCustomIncomeOrExpense(
        isExpense: Boolean,
        title: String,
        category: String,
        amount: Double,
        customerName: String,
        customerPhone: String,
        notes: String,
        isRepairIncome: Boolean = false
    ) {
        val now = System.currentTimeMillis()
        val type = when {
            isExpense -> TransactionTypes.EXPENSE
            isRepairIncome -> TransactionTypes.REPAIR_INCOME
            else -> TransactionTypes.SALE
        }
        transactionDao.insertTransaction(
            TransactionEntity(
                type = type,
                title = title.trim(),
                category = category,
                amount = amount,
                paidAmount = amount,
                quantity = 1,
                customerName = customerName.trim(),
                customerPhone = customerPhone.trim(),
                notes = notes.trim(),
                timestamp = now
            )
        )
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        transactionDao.deleteTransaction(transaction)
    }

    suspend fun addCustomerUdhar(
        customerName: String,
        phoneNumber: String,
        amount: Double,
        note: String,
        isJama: Boolean = false
    ) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            if (isJama) {
                val existing = if (phoneNumber.isNotBlank()) udharDao.findByPhone(phoneNumber.trim()) else null
                if (existing != null) {
                    udharDao.recordUdharOrJama(existing.id, "JAMA", amount, note, now)
                } else {
                    val newId = udharDao.insertCustomer(
                        CustomerUdharEntity(
                            customerName = customerName.trim(),
                            phoneNumber = phoneNumber.trim(),
                            totalUdhar = 0.0,
                            totalJama = amount,
                            lastNote = note.trim(),
                            updatedAt = now
                        )
                    )
                    udharDao.insertEntry(
                        UdharEntryEntity(
                            customerId = newId,
                            entryType = "JAMA",
                            amount = amount,
                            note = note.trim(),
                            timestamp = now
                        )
                    )
                }
                transactionDao.insertTransaction(
                    TransactionEntity(
                        type = TransactionTypes.UDHAR_JAMA,
                        title = "Udhar Jama: ${customerName.trim()}",
                        category = "Udhar Recovery",
                        amount = amount,
                        paidAmount = amount,
                        customerName = customerName.trim(),
                        customerPhone = phoneNumber.trim(),
                        notes = note.trim(),
                        timestamp = now
                    )
                )
            } else {
                addUdharInternal(
                    customerName = customerName.trim(),
                    phoneNumber = phoneNumber.trim(),
                    amount = amount,
                    note = note.trim(),
                    timestamp = now
                )
            }
        }
    }

    suspend fun recordExistingCustomerEntry(
        customer: CustomerUdharEntity,
        isJama: Boolean,
        amount: Double,
        note: String
    ) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            udharDao.recordUdharOrJama(
                customerId = customer.id,
                entryType = if (isJama) "JAMA" else "UDHAR",
                amount = amount,
                note = note.trim(),
                timestamp = now
            )
            if (isJama) {
                transactionDao.insertTransaction(
                    TransactionEntity(
                        type = TransactionTypes.UDHAR_JAMA,
                        title = "Udhar Jama: ${customer.customerName}",
                        category = "Udhar Recovery",
                        amount = amount,
                        paidAmount = amount,
                        customerName = customer.customerName,
                        customerPhone = customer.phoneNumber,
                        notes = note.trim(),
                        timestamp = now
                    )
                )
            }
        }
    }

    suspend fun deleteUdharCustomer(customer: CustomerUdharEntity) {
        udharDao.deleteCustomer(customer)
    }

    private suspend fun addUdharInternal(
        customerName: String,
        phoneNumber: String,
        amount: Double,
        note: String,
        timestamp: Long
    ) {
        val existing = if (phoneNumber.isNotBlank()) udharDao.findByPhone(phoneNumber) else null
        if (existing != null) {
            udharDao.recordUdharOrJama(existing.id, "UDHAR", amount, note, timestamp)
        } else {
            val id = udharDao.insertCustomer(
                CustomerUdharEntity(
                    customerName = customerName,
                    phoneNumber = phoneNumber,
                    totalUdhar = amount,
                    totalJama = 0.0,
                    lastNote = note,
                    updatedAt = timestamp
                )
            )
            udharDao.insertEntry(
                UdharEntryEntity(
                    customerId = id,
                    entryType = "UDHAR",
                    amount = amount,
                    note = note,
                    timestamp = timestamp
                )
            )
        }
    }

    suspend fun saveRepairJob(
        existingJob: RepairJobEntity?,
        customerName: String,
        phoneNumber: String,
        phoneModel: String,
        imei: String,
        problemDescription: String,
        estimatedCost: Double,
        advancePaid: Double,
        status: String
    ) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            if (existingJob == null) {
                val count = repairDao.getRepairCount() + 1
                val jobNumber = "REP-${1000 + count}"
                repairDao.insertRepair(
                    RepairJobEntity(
                        jobNumber = jobNumber,
                        customerName = customerName.trim(),
                        phoneNumber = phoneNumber.trim(),
                        phoneModel = phoneModel.trim(),
                        imei = imei.trim(),
                        problemDescription = problemDescription.trim(),
                        estimatedCost = estimatedCost,
                        advancePaid = advancePaid,
                        status = status,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                if (advancePaid > 0.0) {
                    transactionDao.insertTransaction(
                        TransactionEntity(
                            type = TransactionTypes.REPAIR_INCOME,
                            title = "Repair Advance: $phoneModel ($jobNumber)",
                            category = "Mobile Repairing",
                            amount = advancePaid,
                            paidAmount = advancePaid,
                            customerName = customerName.trim(),
                            customerPhone = phoneNumber.trim(),
                            notes = problemDescription.trim(),
                            timestamp = now
                        )
                    )
                }
            } else {
                repairDao.updateRepair(
                    existingJob.copy(
                        customerName = customerName.trim(),
                        phoneNumber = phoneNumber.trim(),
                        phoneModel = phoneModel.trim(),
                        imei = imei.trim(),
                        problemDescription = problemDescription.trim(),
                        estimatedCost = estimatedCost,
                        advancePaid = advancePaid,
                        status = status,
                        updatedAt = now
                    )
                )
            }
        }
    }

    suspend fun updateRepairStatus(job: RepairJobEntity, newStatus: String) {
        repairDao.updateRepair(job.copy(status = newStatus, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteRepairJob(job: RepairJobEntity) {
        repairDao.deleteRepair(job)
    }

    suspend fun createInvoice(
        billType: String,
        customerName: String,
        customerPhone: String,
        items: List<InvoiceLineItem>,
        paidAmount: Double,
        notes: String,
        deductInventoryStock: Boolean,
        recordLedgerAndUdhar: Boolean
    ): InvoiceEntity {
        val now = System.currentTimeMillis()
        val total = items.sumOf { it.lineTotal }
        val cleanPaid = paidAmount.coerceIn(0.0, total)
        val balanceDue = (total - cleanPaid).coerceAtLeast(0.0)
        val year = Calendar.getInstance().get(Calendar.YEAR)

        return db.withTransaction {
            val nextSeq = invoiceDao.getInvoiceCount() + 1
            val invoiceNumber = "MB-$year-${nextSeq.toString().padStart(3, '0')}"

            if (deductInventoryStock) {
                items.forEach { line ->
                    if (line.productId != null) {
                        productDao.adjustStock(line.productId, -line.quantity, now)
                    }
                }
            }

            val invoice = InvoiceEntity(
                invoiceNumber = invoiceNumber,
                billType = billType,
                customerName = customerName.trim().ifBlank { "Walk-in Customer" },
                customerPhone = customerPhone.trim(),
                itemsJson = InvoiceItemCodec.encode(items),
                totalAmount = total,
                paidAmount = cleanPaid,
                balanceDue = balanceDue,
                notes = notes.trim(),
                createdAt = now
            )
            val savedId = invoiceDao.insertInvoice(invoice)
            val savedInvoice = invoice.copy(id = savedId)

            if (recordLedgerAndUdhar) {
                val summaryTitle = if (items.size == 1) {
                    "${items.first().name} × ${items.first().quantity} ($invoiceNumber)"
                } else {
                    "Bill $invoiceNumber (${items.size} items)"
                }
                transactionDao.insertTransaction(
                    TransactionEntity(
                        type = if (billType == "REPAIR") TransactionTypes.REPAIR_INCOME else TransactionTypes.SALE,
                        title = summaryTitle,
                        category = if (billType == "REPAIR") "Mobile Repairing" else "Invoice Bill",
                        amount = total,
                        paidAmount = cleanPaid,
                        quantity = items.sumOf { it.quantity },
                        customerName = savedInvoice.customerName,
                        customerPhone = savedInvoice.customerPhone,
                        notes = notes.trim(),
                        invoiceId = savedId,
                        timestamp = now
                    )
                )
                if (balanceDue > 0.0 && savedInvoice.customerName != "Walk-in Customer") {
                    addUdharInternal(
                        customerName = savedInvoice.customerName,
                        phoneNumber = savedInvoice.customerPhone,
                        amount = balanceDue,
                        note = "Balance on Bill $invoiceNumber",
                        timestamp = now
                    )
                }
            }
            savedInvoice
        }
    }

    suspend fun deleteInvoice(invoice: InvoiceEntity) {
        invoiceDao.deleteInvoice(invoice)
    }
}
