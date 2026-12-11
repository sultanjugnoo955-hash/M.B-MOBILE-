package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProductEntity::class,
        TransactionEntity::class,
        CustomerUdharEntity::class,
        UdharEntryEntity::class,
        RepairJobEntity::class,
        InvoiceEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MBMobileDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun transactionDao(): TransactionDao
    abstract fun udharDao(): UdharDao
    abstract fun repairDao(): RepairDao
    abstract fun invoiceDao(): InvoiceDao

    companion object {
        @Volatile
        private var INSTANCE: MBMobileDatabase? = null

        fun getInstance(context: Context): MBMobileDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MBMobileDatabase::class.java,
                    "mb_mobile_shop.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
