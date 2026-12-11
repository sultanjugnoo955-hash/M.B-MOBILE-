package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.CustomerUdharEntity
import com.example.data.local.InvoiceEntity
import com.example.data.local.InvoiceLineItem
import com.example.data.local.ProductEntity
import com.example.data.local.RepairJobEntity
import com.example.data.local.RepairStatuses
import com.example.data.local.StockStatus
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionTypes
import com.example.data.local.UdharEntryEntity
import com.example.data.repository.ShopRepository
import com.example.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardMetrics(
    val totalProducts: Int = 0,
    val totalStockUnits: Int = 0,
    val lowStockCount: Int = 0,
    val outOfStockCount: Int = 0,
    val todaySales: Double = 0.0,
    val todayExpenses: Double = 0.0,
    val todayNetProfit: Double = 0.0,
    val totalPendingUdhar: Double = 0.0,
    val activeRepairsCount: Int = 0,
    val readyRepairsCount: Int = 0
)

class ShopViewModel(private val repository: ShopRepository) : ViewModel() {

    val products: StateFlow<List<ProductEntity>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val udharCustomers: StateFlow<List<CustomerUdharEntity>> = repository.allUdharCustomers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val udharEntries: StateFlow<List<UdharEntryEntity>> = repository.allUdharEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val repairs: StateFlow<List<RepairJobEntity>> = repository.allRepairs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val invoices: StateFlow<List<InvoiceEntity>> = repository.allInvoices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        products,
        transactions,
        udharCustomers,
        repairs
    ) { productList, txList, udharList, repairList ->
        val startOfToday = Formatters.startOfTodayMillis()
        val todayTxs = txList.filter { it.timestamp >= startOfToday }

        val todaySales = todayTxs
            .filter { it.type == TransactionTypes.SALE || it.type == TransactionTypes.REPAIR_INCOME }
            .sumOf { it.amount }
        val todayExpenses = todayTxs
            .filter { it.type == TransactionTypes.EXPENSE }
            .sumOf { it.amount }
        val todayCashIn = todayTxs
            .filter {
                it.type == TransactionTypes.SALE ||
                    it.type == TransactionTypes.REPAIR_INCOME ||
                    it.type == TransactionTypes.UDHAR_JAMA
            }
            .sumOf { it.paidAmount }

        DashboardMetrics(
            totalProducts = productList.size,
            totalStockUnits = productList.sumOf { it.stockQuantity },
            lowStockCount = productList.count {
                it.stockStatus == StockStatus.LOW_STOCK || it.stockStatus == StockStatus.OUT_OF_STOCK
            },
            outOfStockCount = productList.count { it.stockStatus == StockStatus.OUT_OF_STOCK },
            todaySales = todaySales,
            todayExpenses = todayExpenses,
            todayNetProfit = todayCashIn - todayExpenses,
            totalPendingUdhar = udharList.sumOf { it.pendingBalance },
            activeRepairsCount = repairList.count { it.status != RepairStatuses.DELIVERED },
            readyRepairsCount = repairList.count { it.status == RepairStatuses.READY }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    private val _selectedInvoiceForPreview = MutableStateFlow<InvoiceEntity?>(null)
    val selectedInvoiceForPreview: StateFlow<InvoiceEntity?> = _selectedInvoiceForPreview.asStateFlow()

    fun openInvoicePreview(invoice: InvoiceEntity) {
        _selectedInvoiceForPreview.value = invoice
    }

    fun closeInvoicePreview() {
        _selectedInvoiceForPreview.value = null
    }

    fun saveProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.saveProduct(product)
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.deleteProduct(product)
        }
    }

    fun adjustStock(productId: Long, delta: Int) {
        viewModelScope.launch {
            repository.adjustProductStock(productId, delta)
        }
    }

    fun recordProductSale(
        product: ProductEntity,
        quantity: Int,
        unitSalePrice: Double,
        paidAmount: Double,
        customerName: String,
        customerPhone: String,
        notes: String
    ) {
        viewModelScope.launch {
            repository.recordProductSale(
                product = product,
                quantity = quantity,
                unitSalePrice = unitSalePrice,
                paidAmount = paidAmount,
                customerName = customerName,
                customerPhone = customerPhone,
                notes = notes
            )
        }
    }

    fun recordCustomTransaction(
        isExpense: Boolean,
        title: String,
        category: String,
        amount: Double,
        customerName: String,
        customerPhone: String,
        notes: String,
        isRepairIncome: Boolean = false
    ) {
        viewModelScope.launch {
            repository.recordCustomIncomeOrExpense(
                isExpense = isExpense,
                title = title,
                category = category,
                amount = amount,
                customerName = customerName,
                customerPhone = customerPhone,
                notes = notes,
                isRepairIncome = isRepairIncome
            )
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
        }
    }

    fun addCustomerUdhar(
        customerName: String,
        phoneNumber: String,
        amount: Double,
        note: String,
        isJama: Boolean
    ) {
        viewModelScope.launch {
            repository.addCustomerUdhar(customerName, phoneNumber, amount, note, isJama)
        }
    }

    fun recordExistingCustomerEntry(
        customer: CustomerUdharEntity,
        isJama: Boolean,
        amount: Double,
        note: String
    ) {
        viewModelScope.launch {
            repository.recordExistingCustomerEntry(customer, isJama, amount, note)
        }
    }

    fun deleteUdharCustomer(customer: CustomerUdharEntity) {
        viewModelScope.launch {
            repository.deleteUdharCustomer(customer)
        }
    }

    fun saveRepairJob(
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
        viewModelScope.launch {
            repository.saveRepairJob(
                existingJob = existingJob,
                customerName = customerName,
                phoneNumber = phoneNumber,
                phoneModel = phoneModel,
                imei = imei,
                problemDescription = problemDescription,
                estimatedCost = estimatedCost,
                advancePaid = advancePaid,
                status = status
            )
        }
    }

    fun updateRepairStatus(job: RepairJobEntity, status: String) {
        viewModelScope.launch {
            repository.updateRepairStatus(job, status)
        }
    }

    fun deleteRepairJob(job: RepairJobEntity) {
        viewModelScope.launch {
            repository.deleteRepairJob(job)
        }
    }

    fun createAndOpenInvoice(
        billType: String,
        customerName: String,
        customerPhone: String,
        items: List<InvoiceLineItem>,
        paidAmount: Double,
        notes: String,
        deductInventoryStock: Boolean,
        recordLedgerAndUdhar: Boolean
    ) {
        viewModelScope.launch {
            val saved = repository.createInvoice(
                billType = billType,
                customerName = customerName,
                customerPhone = customerPhone,
                items = items,
                paidAmount = paidAmount,
                notes = notes,
                deductInventoryStock = deductInventoryStock,
                recordLedgerAndUdhar = recordLedgerAndUdhar
            )
            _selectedInvoiceForPreview.value = saved
        }
    }

    fun deleteInvoice(invoice: InvoiceEntity) {
        viewModelScope.launch {
            repository.deleteInvoice(invoice)
            if (_selectedInvoiceForPreview.value?.id == invoice.id) {
                _selectedInvoiceForPreview.value = null
            }
        }
    }
}

class ShopViewModelFactory(private val repository: ShopRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ShopViewModel::class.java)) {
            return ShopViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
