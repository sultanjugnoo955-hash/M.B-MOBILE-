package com.example

import com.example.data.local.CustomerUdharEntity
import com.example.data.local.InvoiceItemCodec
import com.example.data.local.InvoiceLineItem
import com.example.data.local.ProductEntity
import com.example.data.local.RepairJobEntity
import com.example.data.local.StockStatus
import com.example.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `currency and phone formatters handle Indian formats`() {
        assertEquals("₹1,250", Formatters.inr(1250.0))
        assertEquals("₹0", Formatters.inr(0.0))
        assertEquals("919876543210", Formatters.cleanIndianPhone("9876543210"))
        assertEquals("919876543210", Formatters.cleanIndianPhone("+91 98765-43210"))
        assertEquals("9876543210", Formatters.extract10Digits("+91 9876543210"))
    }

    @Test
    fun `product stock status classifies in stock, low stock, and out of stock`() {
        val inStock = ProductEntity(
            name = "25W Charger",
            category = "Chargers & Cables",
            brandOrModel = "Samsung",
            purchasePrice = 400.0,
            sellingPrice = 799.0,
            stockQuantity = 10,
            lowStockThreshold = 5
        )
        val lowStock = inStock.copy(stockQuantity = 5)
        val outOfStock = inStock.copy(stockQuantity = 0)

        assertEquals(StockStatus.IN_STOCK, inStock.stockStatus)
        assertEquals(StockStatus.LOW_STOCK, lowStock.stockStatus)
        assertEquals(StockStatus.OUT_OF_STOCK, outOfStock.stockStatus)
    }

    @Test
    fun `udhar balance and repair balance due never go negative`() {
        val customer = CustomerUdharEntity(
            customerName = "Suresh",
            phoneNumber = "9876543210",
            totalUdhar = 1500.0,
            totalJama = 600.0
        )
        assertEquals(900.0, customer.pendingBalance, 0.01)

        val overpaid = customer.copy(totalJama = 2000.0)
        assertEquals(0.0, overpaid.pendingBalance, 0.01)

        val repair = RepairJobEntity(
            jobNumber = "REP-1001",
            customerName = "Ravi",
            phoneNumber = "9988776655",
            phoneModel = "Redmi Note 12",
            problemDescription = "Charging Jack",
            estimatedCost = 850.0,
            advancePaid = 300.0
        )
        assertEquals(550.0, repair.balanceDue, 0.01)
    }

    @Test
    fun `invoice line items encode and decode round trip`() {
        val original = listOf(
            InvoiceLineItem(name = "iPhone 15 Cover", quantity = 2, unitPrice = 350.0, productId = 4L),
            InvoiceLineItem(name = "Tempered Glass", quantity = 1, unitPrice = 150.0, productId = null)
        )
        val json = InvoiceItemCodec.encode(original)
        val decoded = InvoiceItemCodec.decode(json)

        assertEquals(2, decoded.size)
        assertEquals("iPhone 15 Cover", decoded[0].name)
        assertEquals(2, decoded[0].quantity)
        assertEquals(700.0, decoded[0].lineTotal, 0.01)
        assertEquals(4L, decoded[0].productId)
        assertEquals(null, decoded[1].productId)
    }
}
