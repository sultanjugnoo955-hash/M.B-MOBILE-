package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionTypes
import com.example.ui.DashboardMetrics
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.SummaryMetricCard
import com.example.ui.theme.MBMobileTheme
import com.example.util.Formatters

private enum class DateRangeFilter(val label: String) {
    TODAY("Today"),
    WEEK("7 Days"),
    ALL("All Dates")
}

private enum class LedgerTypeFilter(val label: String) {
    ALL("All"),
    SALES("Sales"),
    EXPENSES("Expenses"),
    REPAIRS("Repairs"),
    UDHAR_JAMA("Jama")
}

@Composable
fun DashboardScreen(
    metrics: DashboardMetrics,
    transactions: List<TransactionEntity>,
    onGoToStock: () -> Unit,
    onGoToKhata: () -> Unit,
    onGoToRepairs: () -> Unit,
    onGoToBills: () -> Unit,
    onQuickAddProduct: () -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val shopColors = MBMobileTheme.shopColors
    var dateFilter by remember { mutableStateOf(DateRangeFilter.ALL) }
    var typeFilter by remember { mutableStateOf(LedgerTypeFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var txToDelete by remember { mutableStateOf<TransactionEntity?>(null) }

    val filteredTransactions by remember(transactions, dateFilter, typeFilter, searchQuery) {
        derivedStateOf {
            val cutoff = when (dateFilter) {
                DateRangeFilter.TODAY -> Formatters.startOfTodayMillis()
                DateRangeFilter.WEEK -> Formatters.daysAgoMillis(7)
                DateRangeFilter.ALL -> 0L
            }
            val q = searchQuery.trim().lowercase()
            transactions.filter { tx ->
                val matchesDate = tx.timestamp >= cutoff
                val matchesType = when (typeFilter) {
                    LedgerTypeFilter.ALL -> true
                    LedgerTypeFilter.SALES -> tx.type == TransactionTypes.SALE
                    LedgerTypeFilter.EXPENSES -> tx.type == TransactionTypes.EXPENSE
                    LedgerTypeFilter.REPAIRS -> tx.type == TransactionTypes.REPAIR_INCOME
                    LedgerTypeFilter.UDHAR_JAMA -> tx.type == TransactionTypes.UDHAR_JAMA
                }
                val matchesQuery = q.isEmpty() ||
                    tx.title.lowercase().contains(q) ||
                    tx.customerName.lowercase().contains(q) ||
                    tx.category.lowercase().contains(q) ||
                    tx.customerPhone.contains(q)
                matchesDate && matchesType && matchesQuery
            }
        }
    }

    val groupedByDate by remember(filteredTransactions) {
        derivedStateOf {
            filteredTransactions.groupBy { Formatters.formatDate(it.timestamp) }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Shop Overview",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Row 1 of Summary Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryMetricCard(
                    title = "Inventory & Low Stock",
                    value = "${metrics.totalProducts} Items",
                    subtitle = if (metrics.lowStockCount > 0) {
                        "${metrics.lowStockCount} Low / Out • ${metrics.totalStockUnits} pcs"
                    } else {
                        "${metrics.totalStockUnits} pcs in stock"
                    },
                    icon = Icons.Rounded.Inventory2,
                    accentColor = if (metrics.lowStockCount > 0) shopColors.warning else shopColors.electricAccent,
                    accentSurface = if (metrics.lowStockCount > 0) shopColors.warningSurface else MaterialTheme.colorScheme.primaryContainer,
                    onClick = onGoToStock,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    title = "Today's Sales",
                    value = Formatters.inr(metrics.todaySales),
                    subtitle = "Products & repairs",
                    icon = Icons.Rounded.TrendingUp,
                    accentColor = shopColors.success,
                    accentSurface = shopColors.successSurface,
                    onClick = onGoToKhata,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Row 2 of Summary Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryMetricCard(
                    title = "Today's Expenses",
                    value = Formatters.inr(metrics.todayExpenses),
                    subtitle = "Daily shop costs",
                    icon = Icons.Rounded.TrendingDown,
                    accentColor = shopColors.danger,
                    accentSurface = shopColors.dangerSurface,
                    onClick = onGoToKhata,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    title = "Net Balance / Profit",
                    value = Formatters.inr(metrics.todayNetProfit),
                    subtitle = "Today cash in − expenses",
                    icon = Icons.Rounded.CurrencyRupee,
                    accentColor = if (metrics.todayNetProfit >= 0) shopColors.electricAccent else shopColors.danger,
                    accentSurface = if (metrics.todayNetProfit >= 0) MaterialTheme.colorScheme.primaryContainer else shopColors.dangerSurface,
                    onClick = onGoToKhata,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Row 3 of Summary Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryMetricCard(
                    title = "Total Pending Udhar",
                    value = Formatters.inr(metrics.totalPendingUdhar),
                    subtitle = "Customer Baki khata",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    accentColor = shopColors.gold600Safe(),
                    accentSurface = shopColors.goldSurface,
                    onClick = onGoToKhata,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    title = "Active Repair Jobs",
                    value = "${metrics.activeRepairsCount}",
                    subtitle = if (metrics.readyRepairsCount > 0) {
                        "${metrics.readyRepairsCount} ready for pickup"
                    } else {
                        "Tap to manage repairs"
                    },
                    icon = Icons.Rounded.Build,
                    accentColor = shopColors.repairAccent,
                    accentSurface = shopColors.repairSurface,
                    onClick = onGoToRepairs,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Action Shortcuts
        item {
            Text(
                text = "Quick Actions",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionPill(
                    label = "Add Stock",
                    icon = Icons.Rounded.Add,
                    onClick = onQuickAddProduct
                )
                QuickActionPill(
                    label = "Hisab / Sale",
                    icon = Icons.Rounded.ShoppingBag,
                    onClick = onGoToKhata
                )
                QuickActionPill(
                    label = "New Repair",
                    icon = Icons.Rounded.Build,
                    onClick = onGoToRepairs
                )
                QuickActionPill(
                    label = "Make Bill",
                    icon = Icons.Rounded.ReceiptLong,
                    onClick = onGoToBills
                )
            }
        }

        // Date-wise Transaction History (Ledger)
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Date-Wise Ledger",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${filteredTransactions.size} entries",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search ledger by item, customer, category...") },
                leadingIcon = {
                    Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DateRangeFilter.entries.forEach { range ->
                    FilterChip(
                        selected = dateFilter == range,
                        onClick = { dateFilter = range },
                        label = { Text(range.label) }
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                LedgerTypeFilter.entries.forEach { type ->
                    FilterChip(
                        selected = typeFilter == type,
                        onClick = { typeFilter = type },
                        label = { Text(type.label) }
                    )
                }
            }
        }

        if (filteredTransactions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "No ledger entries yet",
                    subtitle = "Record a product sale, repair income, or daily shop expense in Khata or Bills to build your date-wise hisab-kitab.",
                    actionLabel = "Open Khata & Sales",
                    onActionClick = onGoToKhata
                )
            }
        } else {
            groupedByDate.forEach { (dateLabel, dayItems) ->
                val dayIn = dayItems.filter { it.type != TransactionTypes.EXPENSE }.sumOf { it.paidAmount }
                val dayOut = dayItems.filter { it.type == TransactionTypes.EXPENSE }.sumOf { it.amount }

                item(key = "header_$dateLabel") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (dayIn > 0) {
                                Text(
                                    text = "+${Formatters.inr(dayIn)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = shopColors.success,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (dayOut > 0) {
                                Text(
                                    text = "-${Formatters.inr(dayOut)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = shopColors.danger,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                items(dayItems, key = { it.id }) { tx ->
                    LedgerTransactionCard(
                        transaction = tx,
                        onDeleteClick = { txToDelete = tx }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (txToDelete != null) {
        AlertDialog(
            onDismissRequest = { txToDelete = null },
            title = { Text("Delete Ledger Entry?") },
            text = { Text("Remove \"${txToDelete?.title}\" from the transaction history?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        txToDelete?.let(onDeleteTransaction)
                        txToDelete = null
                    }
                ) {
                    Text("Delete", color = shopColors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { txToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun LedgerTransactionCard(
    transaction: TransactionEntity,
    onDeleteClick: () -> Unit
) {
    val shopColors = MBMobileTheme.shopColors
    val isExpense = transaction.type == TransactionTypes.EXPENSE
    val badgeLabel = when (transaction.type) {
        TransactionTypes.SALE -> "SALE"
        TransactionTypes.EXPENSE -> "EXPENSE"
        TransactionTypes.REPAIR_INCOME -> "REPAIR"
        TransactionTypes.UDHAR_JAMA -> "JAMA"
        else -> transaction.type
    }
    val badgeColor = when (transaction.type) {
        TransactionTypes.EXPENSE -> shopColors.danger
        TransactionTypes.REPAIR_INCOME -> shopColors.repairAccent
        TransactionTypes.UDHAR_JAMA -> shopColors.electricAccent
        else -> shopColors.success
    }
    val badgeBg = when (transaction.type) {
        TransactionTypes.EXPENSE -> shopColors.dangerSurface
        TransactionTypes.REPAIR_INCOME -> shopColors.repairSurface
        TransactionTypes.UDHAR_JAMA -> MaterialTheme.colorScheme.primaryContainer
        else -> shopColors.successSurface
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, shopColors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusBadge(
                        text = badgeLabel,
                        textColor = badgeColor,
                        backgroundColor = badgeBg
                    )
                    Text(
                        text = Formatters.formatTime(transaction.timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = transaction.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitleParts = buildList {
                    if (transaction.category.isNotBlank()) add(transaction.category)
                    if (transaction.customerName.isNotBlank()) add(transaction.customerName)
                    if (transaction.notes.isNotBlank()) add(transaction.notes)
                }
                if (subtitleParts.isNotEmpty()) {
                    Text(
                        text = subtitleParts.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (isExpense) "-${Formatters.inr(transaction.amount)}" else "+${Formatters.inr(transaction.amount)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isExpense) shopColors.danger else shopColors.success
                )
                if (!isExpense && transaction.paidAmount < transaction.amount) {
                    Text(
                        text = "Paid ${Formatters.inr(transaction.paidAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = shopColors.warning
                    )
                }
            }

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete transaction",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun com.example.ui.theme.MBShopColors.gold600Safe() = this.warning
