package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.MBMobileDatabase
import com.example.data.local.ProductEntity
import com.example.data.local.RepairJobEntity
import com.example.data.repository.ShopRepository
import com.example.ui.ShopViewModel
import com.example.ui.ShopViewModelFactory
import com.example.ui.components.CustomTransactionDialog
import com.example.ui.components.MBMobileTopBar
import com.example.ui.components.ProductFormDialog
import com.example.ui.components.RecordProductSaleDialog
import com.example.ui.screens.BillsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.KhataScreen
import com.example.ui.screens.RepairsScreen
import com.example.ui.theme.MBMobileTheme
import com.example.ui.theme.Navy900

enum class AppTab(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD(R.string.nav_dashboard, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    STOCK(R.string.nav_stock, Icons.Rounded.Inventory2, Icons.Outlined.Inventory2, "nav_stock"),
    KHATA(R.string.nav_khata, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_khata"),
    REPAIRS(R.string.nav_repairs, Icons.Rounded.Build, Icons.Outlined.Build, "nav_repairs"),
    BILLS(R.string.nav_bills, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_bills")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Navy900.toArgb()),
            navigationBarStyle = SystemBarStyle.light(Color.White.toArgb(), Navy900.toArgb())
        )

        val database = MBMobileDatabase.getInstance(applicationContext)
        val repository = ShopRepository(database)
        val factory = ShopViewModelFactory(repository)

        setContent {
            MBMobileTheme {
                val viewModel: ShopViewModel = viewModel(factory = factory)
                MBMobileApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MBMobileApp(viewModel: ShopViewModel) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val udharCustomers by viewModel.udharCustomers.collectAsStateWithLifecycle()
    val udharEntries by viewModel.udharEntries.collectAsStateWithLifecycle()
    val repairs by viewModel.repairs.collectAsStateWithLifecycle()
    val invoices by viewModel.invoices.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val selectedInvoiceForPreview by viewModel.selectedInvoiceForPreview.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.DASHBOARD) }

    // Global modal states
    var showProductForm by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }

    var showSaleDialog by remember { mutableStateOf(false) }
    var preselectedSaleProduct by remember { mutableStateOf<ProductEntity?>(null) }

    var customTxIsExpense by remember { mutableStateOf<Boolean?>(null) }
    var prefillRepairForBill by remember { mutableStateOf<RepairJobEntity?>(null) }

    // Return to Dashboard on system back when on secondary tabs
    BackHandler(enabled = currentTab != AppTab.DASHBOARD && selectedInvoiceForPreview == null) {
        currentTab = AppTab.DASHBOARD
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                MBMobileTopBar(
                    onAddProductClick = {
                        editingProduct = null
                        showProductForm = true
                    }
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (tab != AppTab.BILLS) viewModel.closeInvoicePreview()
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.titleRes)
                                    )
                                },
                                label = { Text(stringResource(tab.titleRes), maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab != AppTab.BILLS) viewModel.closeInvoicePreview()
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.titleRes)
                                    )
                                },
                                label = { Text(stringResource(tab.titleRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)

                    when (currentTab) {
                        AppTab.DASHBOARD -> DashboardScreen(
                            metrics = metrics,
                            transactions = transactions,
                            onGoToStock = { currentTab = AppTab.STOCK },
                            onGoToKhata = { currentTab = AppTab.KHATA },
                            onGoToRepairs = { currentTab = AppTab.REPAIRS },
                            onGoToBills = { currentTab = AppTab.BILLS },
                            onQuickAddProduct = {
                                editingProduct = null
                                showProductForm = true
                            },
                            onDeleteTransaction = { viewModel.deleteTransaction(it) },
                            modifier = contentModifier
                        )

                        AppTab.STOCK -> InventoryScreen(
                            products = products,
                            onAddProductClick = {
                                editingProduct = null
                                showProductForm = true
                            },
                            onEditProductClick = { prod ->
                                editingProduct = prod
                                showProductForm = true
                            },
                            onDeleteProduct = { viewModel.deleteProduct(it) },
                            onAdjustStock = { id, delta -> viewModel.adjustStock(id, delta) },
                            onQuickSellProduct = { prod ->
                                preselectedSaleProduct = prod
                                showSaleDialog = true
                            },
                            modifier = contentModifier
                        )

                        AppTab.KHATA -> KhataScreen(
                            metrics = metrics,
                            transactions = transactions,
                            udharCustomers = udharCustomers,
                            udharEntries = udharEntries,
                            onOpenProductSaleDialog = {
                                preselectedSaleProduct = null
                                showSaleDialog = true
                            },
                            onOpenCustomIncomeDialog = { customTxIsExpense = false },
                            onOpenExpenseDialog = { customTxIsExpense = true },
                            onAddCustomerUdhar = { name, phone, amt, note, isJama ->
                                viewModel.addCustomerUdhar(name, phone, amt, note, isJama)
                            },
                            onRecordExistingEntry = { cust, isJama, amt, note ->
                                viewModel.recordExistingCustomerEntry(cust, isJama, amt, note)
                            },
                            onDeleteUdharCustomer = { viewModel.deleteUdharCustomer(it) },
                            modifier = contentModifier
                        )

                        AppTab.REPAIRS -> RepairsScreen(
                            repairs = repairs,
                            onSaveRepairJob = { existing, name, phone, model, imei, problem, cost, adv, status ->
                                viewModel.saveRepairJob(existing, name, phone, model, imei, problem, cost, adv, status)
                            },
                            onUpdateStatus = { job, status -> viewModel.updateRepairStatus(job, status) },
                            onDeleteRepair = { viewModel.deleteRepairJob(it) },
                            onCreateBillFromRepair = { job ->
                                prefillRepairForBill = job
                                viewModel.closeInvoicePreview()
                                currentTab = AppTab.BILLS
                            },
                            modifier = contentModifier
                        )

                        AppTab.BILLS -> BillsScreen(
                            invoices = invoices,
                            products = products,
                            selectedInvoiceForPreview = selectedInvoiceForPreview,
                            prefillFromRepair = prefillRepairForBill,
                            onClearPrefillRepair = { prefillRepairForBill = null },
                            onSelectInvoice = { viewModel.openInvoicePreview(it) },
                            onCloseInvoicePreview = { viewModel.closeInvoicePreview() },
                            onCreateInvoice = { billType, name, phone, items, paid, notes, deductStock, recordLedger ->
                                viewModel.createAndOpenInvoice(
                                    billType = billType,
                                    customerName = name,
                                    customerPhone = phone,
                                    items = items,
                                    paidAmount = paid,
                                    notes = notes,
                                    deductInventoryStock = deductStock,
                                    recordLedgerAndUdhar = recordLedger
                                )
                            },
                            onDeleteInvoice = { viewModel.deleteInvoice(it) },
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }

    if (showProductForm) {
        ProductFormDialog(
            initialProduct = editingProduct,
            onDismiss = { showProductForm = false },
            onSave = { product ->
                viewModel.saveProduct(product)
                showProductForm = false
            }
        )
    }

    if (showSaleDialog) {
        RecordProductSaleDialog(
            products = products,
            preselectedProduct = preselectedSaleProduct,
            onDismiss = {
                showSaleDialog = false
                preselectedSaleProduct = null
            },
            onConfirmSale = { prod, qty, rate, paid, custName, custPhone, notes ->
                viewModel.recordProductSale(prod, qty, rate, paid, custName, custPhone, notes)
                showSaleDialog = false
                preselectedSaleProduct = null
            }
        )
    }

    customTxIsExpense?.let { isExpense ->
        CustomTransactionDialog(
            isExpense = isExpense,
            onDismiss = { customTxIsExpense = null },
            onSave = { title, category, amount, custName, custPhone, notes, isRepairIncome ->
                viewModel.recordCustomTransaction(
                    isExpense = isExpense,
                    title = title,
                    category = category,
                    amount = amount,
                    customerName = custName,
                    customerPhone = custPhone,
                    notes = notes,
                    isRepairIncome = isRepairIncome
                )
                customTxIsExpense = null
            }
        )
    }
}
