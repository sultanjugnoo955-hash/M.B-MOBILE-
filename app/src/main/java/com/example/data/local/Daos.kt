package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY updatedAt DESC, id DESC")
    fun observeAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    @Query("UPDATE products SET stockQuantity = MAX(0, stockQuantity + :delta), updatedAt = :updatedAt WHERE id = :id")
    suspend fun adjustStock(id: Long, delta: Int, updatedAt: Long = System.currentTimeMillis())
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC, id DESC")
    fun observeAllTransactions(): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)
}

@Dao
interface UdharDao {
    @Query("SELECT * FROM customer_udhar ORDER BY updatedAt DESC, id DESC")
    fun observeAllCustomers(): Flow<List<CustomerUdharEntity>>

    @Query("SELECT * FROM udhar_entries WHERE customerId = :customerId ORDER BY timestamp DESC, id DESC")
    fun observeEntriesForCustomer(customerId: Long): Flow<List<UdharEntryEntity>>

    @Query("SELECT * FROM udhar_entries ORDER BY timestamp DESC, id DESC")
    fun observeAllEntries(): Flow<List<UdharEntryEntity>>

    @Query("SELECT * FROM customer_udhar WHERE phoneNumber = :phone LIMIT 1")
    suspend fun findByPhone(phone: String): CustomerUdharEntity?

    @Query("SELECT * FROM customer_udhar WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CustomerUdharEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerUdharEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerUdharEntity)

    @Delete
    suspend fun deleteCustomer(customer: CustomerUdharEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: UdharEntryEntity): Long

    @Transaction
    suspend fun recordUdharOrJama(
        customerId: Long,
        entryType: String,
        amount: Double,
        note: String,
        timestamp: Long = System.currentTimeMillis()
    ) {
        val existing = getById(customerId) ?: return
        val updated = if (entryType == "UDHAR") {
            existing.copy(
                totalUdhar = existing.totalUdhar + amount,
                lastNote = note.ifBlank { existing.lastNote },
                updatedAt = timestamp
            )
        } else {
            existing.copy(
                totalJama = existing.totalJama + amount,
                lastNote = note.ifBlank { existing.lastNote },
                updatedAt = timestamp
            )
        }
        updateCustomer(updated)
        insertEntry(
            UdharEntryEntity(
                customerId = customerId,
                entryType = entryType,
                amount = amount,
                note = note,
                timestamp = timestamp
            )
        )
    }
}

@Dao
interface RepairDao {
    @Query("SELECT * FROM repair_jobs ORDER BY updatedAt DESC, id DESC")
    fun observeAllRepairs(): Flow<List<RepairJobEntity>>

    @Query("SELECT COUNT(*) FROM repair_jobs")
    suspend fun getRepairCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRepair(job: RepairJobEntity): Long

    @Update
    suspend fun updateRepair(job: RepairJobEntity)

    @Delete
    suspend fun deleteRepair(job: RepairJobEntity)
}

@Dao
interface InvoiceDao {
    @Query("SELECT * FROM invoices ORDER BY createdAt DESC, id DESC")
    fun observeAllInvoices(): Flow<List<InvoiceEntity>>

    @Query("SELECT COUNT(*) FROM invoices")
    suspend fun getInvoiceCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: InvoiceEntity): Long

    @Delete
    suspend fun deleteInvoice(invoice: InvoiceEntity)
}
