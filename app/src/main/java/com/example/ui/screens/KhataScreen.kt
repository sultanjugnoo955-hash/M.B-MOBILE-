package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomerUdharEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionTypes
import com.example.data.local.UdharEntryEntity
import com.example.ui.DashboardMetrics
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MBMobileTheme
import com.example.util.Formatters
import com.example.util.MessagingLinks

@Composable
fun KhataScreen(
    metrics: DashboardMetrics,
    transactions: List<TransactionEntity>,
    udharCustomers: List<CustomerUdharEntity>,
    udharEntries: List<UdharEntryEntity>,
    onOpenProductSaleDialog: () -> Unit,
    onOpenCustomIncomeDialog: () -> Unit,
    onOpenExpenseDialog: () -> Unit,
    onAddCustomerUdhar: (name: String, phone: String, amount: Double, note: String, isJama: Boolean) -> Unit,
    onRecordExistingEntry: (customer: CustomerUdharEntity, isJama: Boolean, amount: Double, note: String) -> Unit,
    onDeleteUdharCustomer: (CustomerUdharEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val shopColors = MBMobileTheme.shopColors
    val context = LocalContext.current
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Daily Hisab, 1 = Udhar Khata
    var showNewUdharDialog by remember { mutableStateOf(false) }
    var entryTargetCustomer by remember { mutableStateOf<Pair<CustomerUdharEntity, Boolean>?>(null) } // customer + isJama
    var historyCustomer by remember { mutableStateOf<CustomerUdharEntity?>(null) }
    var customerToDelete by remember { mutableStateOf<CustomerUdharEntity?>(null) }
    var udharSearch by remember { mutableStateOf("") }

    val filteredCustomers by remember(udharCustomers, udharSearch) {
        derivedStateOf {
            val q = udharSearch.trim().lowercase()
            udharCustomers.filter {
                q.isEmpty() || it.customerName.lowercase().contains(q) || it.phoneNumber.contains(q)
            }
        }
    }

    val todayTransactions by remember(transactions) {
        derivedStateOf {
            val start = Formatters.startOfTodayMillis()
            transactions.filter { it.timestamp >= start }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("khata_screen")
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            SegmentedButton(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) {
                Text("Daily Hisab-Kitab")
            }
            SegmentedButton(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) {
                Text("Udhar / Khata (${udharCustomers.count { it.pendingBalance > 0 }})")
            }
        }

        if (selectedSubTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, shopColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Today's Sales", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    Formatters.inr(metrics.todaySales),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = shopColors.success
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Expenses", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    Formatters.inr(metrics.todayExpenses),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = shopColors.danger
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Net Cash", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    Formatters.inr(metrics.todayNetProfit),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenProductSaleDialog,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sell Stock")
                        }
                        FilledTonalButton(
                            onClick = onOpenCustomIncomeDialog,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Income")
                        }
                        OutlinedButton(
                            onClick = onOpenExpenseDialog,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = shopColors.danger),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.MoneyOff, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Expense")
                        }
                    }
                }

                item {
                    Text(
                        text = "Today's Entries (${todayTransactions.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                if (todayTransactions.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Receipt,
                            title = "No entries recorded today",
                            subtitle = "Use Sell Stock to automatically deduct sold items from inventory, or log Income and Daily Shop Expenses (tea, electricity, courier, supplier)."
                        )
                    }
                } else {
                    items(todayTransactions, key = { it.id }) { tx ->
                        val isExpense = tx.type == TransactionTypes.EXPENSE
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, shopColors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${tx.category} • ${Formatters.formatTime(tx.timestamp)}" +
                                            if (tx.customerName.isNotBlank()) " • ${tx.customerName}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = (if (isExpense) "-" else "+") + Formatters.inr(tx.amount),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isExpense) shopColors.danger else shopColors.success
                                )
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = shopColors.goldSurface,
                        border = BorderStroke(1.dp, shopColors.goldAccent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Total Pending Udhar (Baki)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = shopColors.warning
                                )
                                Text(
                                    text = Formatters.inr(metrics.totalPendingUdhar),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = shopColors.danger
                                )
                            }
                            Button(
                                onClick = { showNewUdharDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Udhar")
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = udharSearch,
                        onValueChange = { udharSearch = it },
                        placeholder = { Text("Search customer name or mobile...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (filteredCustomers.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            title = if (udharCustomers.isEmpty()) "No Customer Udhar accounts yet" else "No matching customers",
                            subtitle = "Save customer Name, Mobile Number, and Baki amount to track credit, record Jama payments, and send 1-click WhatsApp reminders.",
                            actionLabel = if (udharCustomers.isEmpty()) "Add Customer Udhar" else null,
                            onActionClick = if (udharCustomers.isEmpty()) { { showNewUdharDialog = true } } else null
                        )
                    }
                } else {
                    items(filteredCustomers, key = { it.id }) { customer ->
                        UdharCustomerCard(
                            customer = customer,
                            onAddUdhar = { entryTargetCustomer = customer to false },
                            onAddJama = { entryTargetCustomer = customer to true },
                            onSendWhatsApp = {
                                val msg = MessagingLinks.buildUdharReminderMessage(
                                    customer.customerName,
                                    customer.pendingBalance
                                )
                                MessagingLinks.openWhatsApp(context, customer.phoneNumber, msg)
                            },
                            onViewHistory = { historyCustomer = customer },
                            onDelete = { customerToDelete = customer }
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }

    if (showNewUdharDialog) {
        NewUdharDialog(
            onDismiss = { showNewUdharDialog = false },
            onSave = { name, phone, amount, note, isJama ->
                onAddCustomerUdhar(name, phone, amount, note, isJama)
                showNewUdharDialog = false
            }
        )
    }

    entryTargetCustomer?.let { (customer, isJama) ->
        ExistingCustomerEntryDialog(
            customer = customer,
            isJama = isJama,
            onDismiss = { entryTargetCustomer = null },
            onSave = { amount, note ->
                onRecordExistingEntry(customer, isJama, amount, note)
                entryTargetCustomer = null
            }
        )
    }

    historyCustomer?.let { cust ->
        val entries = udharEntries.filter { it.customerId == cust.id }
        AlertDialog(
            onDismissRequest = { historyCustomer = null },
            title = { Text("${cust.customerName} • Khata") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Mobile: ${cust.phoneNumber.ifBlank { "Not saved" }} • Pending Baki: ${Formatters.inr(cust.pendingBalance)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (cust.pendingBalance > 0) shopColors.danger else shopColors.success
                    )
                    HorizontalDivider()
                    if (entries.isEmpty()) {
                        Text("No entries found.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        entries.forEach { entry ->
                            val isJama = entry.entryType == "JAMA"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isJama) "Payment Received (Jama)" else "Credit Given (Udhar)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isJama) shopColors.success else shopColors.danger
                                    )
                                    Text(
                                        text = Formatters.formatDateTime(entry.timestamp) +
                                            if (entry.note.isNotBlank()) " • ${entry.note}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = Formatters.inr(entry.amount),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isJama) shopColors.success else shopColors.danger
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { historyCustomer = null }) { Text("Close") }
            }
        )
    }

    customerToDelete?.let { cust ->
        AlertDialog(
            onDismissRequest = { customerToDelete = null },
            title = { Text("Delete Khata Account?") },
            text = { Text("Delete ${cust.customerName}'s Udhar Khata and entry history?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteUdharCustomer(cust)
                        customerToDelete = null
                    }
                ) {
                    Text("Delete", color = shopColors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { customerToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun UdharCustomerCard(
    customer: CustomerUdharEntity,
    onAddUdhar: () -> Unit,
    onAddJama: () -> Unit,
    onSendWhatsApp: () -> Unit,
    onViewHistory: () -> Unit,
    onDelete: () -> Unit
) {
    val shopColors = MBMobileTheme.shopColors
    val baki = customer.pendingBalance

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onViewHistory),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, shopColors.cardBorder),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = customer.customerName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = customer.phoneNumber.ifBlank { "No mobile number" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (customer.lastNote.isNotBlank()) {
                        Text(
                            text = "Note: ${customer.lastNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    StatusBadge(
                        text = if (baki > 0) "Baki: ${Formatters.inr(baki)}" else "Settled",
                        textColor = if (baki > 0) shopColors.danger else shopColors.success,
                        backgroundColor = if (baki > 0) shopColors.dangerSurface else shopColors.successSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Udhar ${Formatters.inr(customer.totalUdhar)} • Jama ${Formatters.inr(customer.totalJama)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onAddUdhar,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("+ Udhar", color = shopColors.danger, style = MaterialTheme.typography.labelMedium)
                }
                FilledTonalButton(
                    onClick = onAddJama,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("+ Jama", color = shopColors.success, style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onSendWhatsApp,
                    enabled = baki > 0 && customer.phoneNumber.isNotBlank(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Remind", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete customer",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun NewUdharDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, amount: Double, note: String, isJama: Boolean) -> Unit
) {
    val shopColors = MBMobileTheme.shopColors
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Customer Udhar") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMessage = null
                    },
                    label = { Text("Customer Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() }.take(10) },
                    label = { Text("Mobile Number (10 digits) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorMessage = null
                    },
                    label = { Text("Udhar Amount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Item / Reason Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMessage != null) {
                    Text(errorMessage!!, color = shopColors.danger, style = MaterialTheme.typography.labelMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (name.isBlank()) {
                        errorMessage = "Enter customer name."
                        return@Button
                    }
                    if (phone.length < 10) {
                        errorMessage = "Enter valid 10-digit mobile number."
                        return@Button
                    }
                    if (amt == null || amt <= 0.0) {
                        errorMessage = "Enter valid Udhar amount."
                        return@Button
                    }
                    onSave(name, phone, amt, note, false)
                }
            ) {
                Text("Save Udhar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ExistingCustomerEntryDialog(
    customer: CustomerUdharEntity,
    isJama: Boolean,
    onDismiss: () -> Unit,
    onSave: (amount: Double, note: String) -> Unit
) {
    val shopColors = MBMobileTheme.shopColors
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isJama) "Record Jama (${customer.customerName})" else "Add Udhar (${customer.customerName})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Current Pending Baki: ${Formatters.inr(customer.pendingBalance)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorMessage = null
                    },
                    label = { Text(if (isJama) "Payment Received (₹) *" else "Credit Amount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMessage != null) {
                    Text(errorMessage!!, color = shopColors.danger, style = MaterialTheme.typography.labelMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        errorMessage = "Enter a valid amount."
                        return@Button
                    }
                    onSave(amt, note)
                }
            ) {
                Text(if (isJama) "Save Jama" else "Add Udhar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
