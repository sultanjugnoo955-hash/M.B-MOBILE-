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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.InvoiceEntity
import com.example.data.local.InvoiceLineItem
import com.example.data.local.ProductEntity
import com.example.data.local.RepairJobEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InvoicePreviewView
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MBMobileTheme
import com.example.ui.theme.MonoFontFamily
import com.example.util.Formatters

@Composable
fun BillsScreen(
    invoices: List<InvoiceEntity>,
    products: List<ProductEntity>,
    selectedInvoiceForPreview: InvoiceEntity?,
    prefillFromRepair: RepairJobEntity?,
    onClearPrefillRepair: () -> Unit,
    onSelectInvoice: (InvoiceEntity) -> Unit,
    onCloseInvoicePreview: () -> Unit,
    onCreateInvoice: (
        billType: String,
        customerName: String,
        customerPhone: String,
        items: List<InvoiceLineItem>,
        paidAmount: Double,
        notes: String,
        deductStock: Boolean,
        recordLedgerAndUdhar: Boolean
    ) -> Unit,
    onDeleteInvoice: (InvoiceEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val shopColors = MBMobileTheme.shopColors
    var showCreateBillDialog by remember(prefillFromRepair) { mutableStateOf(prefillFromRepair != null) }
    var invoiceToDelete by remember { mutableStateOf<InvoiceEntity?>(null) }

    if (selectedInvoiceForPreview != null) {
        InvoicePreviewView(
            invoice = selectedInvoiceForPreview,
            onBack = onCloseInvoicePreview,
            modifier = modifier
        )
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("bills_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Digital Bills & Invoices",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${invoices.size} saved bills • Print, PDF & WhatsApp links",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showCreateBillDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("create_bill_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Bill")
                }
            }
        }

        if (invoices.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "No digital bills generated yet",
                    subtitle = "Create an M.B Mobile sale or repair invoice with customer mobile number to Print, Download PDF, or send a WhatsApp/SMS bill link.",
                    actionLabel = "Create First Bill",
                    onActionClick = { showCreateBillDialog = true }
                )
            }
        } else {
            items(invoices, key = { it.id }) { invoice ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectInvoice(invoice) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, shopColors.cardBorder),
                    tonalElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = invoice.invoiceNumber,
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                StatusBadge(
                                    text = if (invoice.balanceDue > 0) "Due ${Formatters.inr(invoice.balanceDue)}" else "Paid",
                                    textColor = if (invoice.balanceDue > 0) shopColors.danger else shopColors.success,
                                    backgroundColor = if (invoice.balanceDue > 0) shopColors.dangerSurface else shopColors.successSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = invoice.customerName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${Formatters.formatDateTime(invoice.createdAt)}" +
                                    if (invoice.customerPhone.isNotBlank()) " • ${invoice.customerPhone}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = Formatters.inr(invoice.totalAmount),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { invoiceToDelete = invoice },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete bill",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showCreateBillDialog) {
        CreateInvoiceDialog(
            products = products,
            prefillRepair = prefillFromRepair,
            onDismiss = {
                showCreateBillDialog = false
                onClearPrefillRepair()
            },
            onCreate = { billType, name, phone, items, paid, notes, deductStock, recordLedger ->
                onCreateInvoice(billType, name, phone, items, paid, notes, deductStock, recordLedger)
                showCreateBillDialog = false
                onClearPrefillRepair()
            }
        )
    }

    invoiceToDelete?.let { inv ->
        AlertDialog(
            onDismissRequest = { invoiceToDelete = null },
            title = { Text("Delete Invoice?") },
            text = { Text("Remove ${inv.invoiceNumber} (${inv.customerName})?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteInvoice(inv)
                        invoiceToDelete = null
                    }
                ) {
                    Text("Delete", color = shopColors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { invoiceToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateInvoiceDialog(
    products: List<ProductEntity>,
    prefillRepair: RepairJobEntity?,
    onDismiss: () -> Unit,
    onCreate: (
        billType: String,
        customerName: String,
        customerPhone: String,
        items: List<InvoiceLineItem>,
        paidAmount: Double,
        notes: String,
        deductStock: Boolean,
        recordLedger: Boolean
    ) -> Unit
) {
    val shopColors = MBMobileTheme.shopColors
    var billType by remember(prefillRepair) {
        mutableStateOf(if (prefillRepair != null) "REPAIR" else "SALE")
    }
    var customerName by remember(prefillRepair) { mutableStateOf(prefillRepair?.customerName ?: "") }
    var customerPhone by remember(prefillRepair) { mutableStateOf(prefillRepair?.phoneNumber ?: "") }
    var notes by remember(prefillRepair) {
        mutableStateOf(
            if (prefillRepair != null) "Repair Job ${prefillRepair.jobNumber} • ${prefillRepair.phoneModel}" else ""
        )
    }
    val lineItems = remember(prefillRepair) {
        mutableStateListOf<InvoiceLineItem>().apply {
            if (prefillRepair != null) {
                add(
                    InvoiceLineItem(
                        name = "${prefillRepair.phoneModel} (${prefillRepair.problemDescription})",
                        quantity = 1,
                        unitPrice = prefillRepair.estimatedCost
                    )
                )
            }
        }
    }

    // Add item mini-form state
    var productMenuExpanded by remember { mutableStateOf(false) }
    var selectedProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var itemName by remember { mutableStateOf("") }
    var itemQtyText by remember { mutableStateOf("1") }
    var itemPriceText by remember { mutableStateOf("") }

    var paidManuallyEdited by remember(prefillRepair) { mutableStateOf(prefillRepair != null) }
    var paidAmountText by remember(prefillRepair) {
        mutableStateOf(prefillRepair?.advancePaid?.toString()?.removeSuffix(".0") ?: "")
    }
    var deductStock by remember(prefillRepair) { mutableStateOf(prefillRepair == null) }
    var recordLedger by remember(prefillRepair) { mutableStateOf(prefillRepair == null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val totalAmount = lineItems.sumOf { it.lineTotal }
    val effectivePaid = if (paidManuallyEdited) {
        paidAmountText.toDoubleOrNull() ?: 0.0
    } else {
        totalAmount
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create M.B Mobile Bill") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = billType == "SALE",
                        onClick = { billType = "SALE" },
                        label = { Text("Retail Sale") }
                    )
                    FilterChip(
                        selected = billType == "REPAIR",
                        onClick = { billType = "REPAIR" },
                        label = { Text("Mobile Repair") }
                    )
                }

                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("Customer Name") },
                    placeholder = { Text("Walk-in Customer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it.filter { ch -> ch.isDigit() }.take(10) },
                    label = { Text("Customer Mobile (10 digits)") },
                    placeholder = { Text("For WhatsApp / SMS Bill Link") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                Text("Add Line Items", style = MaterialTheme.typography.titleSmall)

                if (products.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = productMenuExpanded,
                        onExpandedChange = { productMenuExpanded = !productMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedProduct?.name ?: "Pick from Inventory (Optional)",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = productMenuExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = productMenuExpanded,
                            onDismissRequest = { productMenuExpanded = false }
                        ) {
                            products.forEach { prod ->
                                DropdownMenuItem(
                                    text = { Text("${prod.name} • ${Formatters.inr(prod.sellingPrice)} (${prod.stockQuantity} left)") },
                                    onClick = {
                                        selectedProduct = prod
                                        itemName = prod.name
                                        itemQtyText = "1"
                                        itemPriceText = prod.sellingPrice.toString().removeSuffix(".0")
                                        productMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = itemName,
                    onValueChange = { itemName = it },
                    label = { Text("Item / Service Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = itemQtyText,
                        onValueChange = { itemQtyText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                    OutlinedTextField(
                        value = itemPriceText,
                        onValueChange = { itemPriceText = it },
                        label = { Text("Rate (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = {
                            val qty = itemQtyText.toIntOrNull() ?: 1
                            val price = itemPriceText.toDoubleOrNull()
                            if (itemName.isBlank() || price == null || price <= 0.0 || qty <= 0) {
                                errorMessage = "Enter item name, valid qty, and rate."
                                return@FilledTonalButton
                            }
                            lineItems.add(
                                InvoiceLineItem(
                                    name = itemName.trim(),
                                    quantity = qty,
                                    unitPrice = price,
                                    productId = selectedProduct?.id
                                )
                            )
                            selectedProduct = null
                            itemName = ""
                            itemQtyText = "1"
                            itemPriceText = ""
                            errorMessage = null
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("+ Add")
                    }
                }

                if (lineItems.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            lineItems.forEachIndexed { idx, line ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${line.name} × ${line.quantity}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = Formatters.inr(line.lineTotal),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(
                                        onClick = { lineItems.removeAt(idx) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove item", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Bill Total", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = Formatters.inr(totalAmount),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = if (paidManuallyEdited) paidAmountText else totalAmount.toString().removeSuffix(".0"),
                    onValueChange = {
                        paidManuallyEdited = true
                        paidAmountText = it
                    },
                    label = { Text("Paid Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Warranty (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = deductStock, onCheckedChange = { deductStock = it })
                    Text("Deduct inventory stock", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = recordLedger, onCheckedChange = { recordLedger = it })
                    Text("Save in Daily Hisab & Udhar (if Baki)", style = MaterialTheme.typography.bodySmall)
                }

                if (errorMessage != null) {
                    Text(errorMessage!!, color = shopColors.danger, style = MaterialTheme.typography.labelMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (lineItems.isEmpty()) {
                        errorMessage = "Add at least one item to generate the bill."
                        return@Button
                    }
                    val paid = if (paidManuallyEdited) {
                        (paidAmountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, totalAmount)
                    } else {
                        totalAmount
                    }
                    onCreate(
                        billType,
                        customerName,
                        customerPhone,
                        lineItems.toList(),
                        paid,
                        notes,
                        deductStock,
                        recordLedger
                    )
                }
            ) {
                Text("Generate Bill")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
