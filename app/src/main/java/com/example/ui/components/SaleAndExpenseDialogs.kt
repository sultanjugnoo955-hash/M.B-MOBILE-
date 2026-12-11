package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpenseCategories
import com.example.data.local.ProductEntity
import com.example.ui.theme.MBMobileTheme
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordProductSaleDialog(
    products: List<ProductEntity>,
    preselectedProduct: ProductEntity?,
    onDismiss: () -> Unit,
    onConfirmSale: (
        product: ProductEntity,
        quantity: Int,
        unitSalePrice: Double,
        paidAmount: Double,
        customerName: String,
        customerPhone: String,
        notes: String
    ) -> Unit
) {
    val shopColors = MBMobileTheme.shopColors
    val availableProducts = remember(products) { products.filter { it.stockQuantity > 0 } }
    var selectedProduct by remember(preselectedProduct, availableProducts) {
        mutableStateOf(preselectedProduct ?: availableProducts.firstOrNull())
    }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var qtyText by remember { mutableStateOf("1") }
    var unitPriceText by remember(selectedProduct) {
        mutableStateOf(
            selectedProduct?.sellingPrice?.toString()?.removeSuffix(".0") ?: ""
        )
    }
    var paidAmountText by remember { mutableStateOf("") }
    var paidManuallyEdited by remember { mutableStateOf(false) }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val qty = qtyText.toIntOrNull() ?: 1
    val unitPrice = unitPriceText.toDoubleOrNull() ?: 0.0
    val totalAmount = qty * unitPrice
    val effectivePaid = if (paidManuallyEdited) {
        paidAmountText.toDoubleOrNull() ?: 0.0
    } else {
        totalAmount
    }
    val baki = (totalAmount - effectivePaid).coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Inventory Sale") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (availableProducts.isEmpty()) {
                    Text(
                        text = "No in-stock products available. Add stock in the Inventory tab first or use Custom Sale.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = shopColors.danger
                    )
                } else {
                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded,
                        onExpandedChange = { dropdownExpanded = !dropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedProduct?.let { "${it.name} (${it.stockQuantity} left)" } ?: "Select Product",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Product *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false }
                        ) {
                            availableProducts.forEach { prod ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${prod.name} • ${Formatters.inr(prod.sellingPrice)} (${prod.stockQuantity} pcs)")
                                    },
                                    onClick = {
                                        selectedProduct = prod
                                        unitPriceText = prod.sellingPrice.toString().removeSuffix(".0")
                                        paidManuallyEdited = false
                                        dropdownExpanded = false
                                        errorMessage = null
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = {
                                qtyText = it.filter { ch -> ch.isDigit() }
                                errorMessage = null
                            },
                            label = { Text("Qty *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unitPriceText,
                            onValueChange = {
                                unitPriceText = it
                                errorMessage = null
                            },
                            label = { Text("Rate (₹) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Bill", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = Formatters.inr(totalAmount),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    OutlinedTextField(
                        value = if (paidManuallyEdited) paidAmountText else totalAmount.toString().removeSuffix(".0"),
                        onValueChange = {
                            paidManuallyEdited = true
                            paidAmountText = it
                        },
                        label = { Text("Cash / UPI Received (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (baki > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = shopColors.warningSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Remaining ${Formatters.inr(baki)} will be saved to Customer Udhar (enter customer name below).",
                                style = MaterialTheme.typography.labelSmall,
                                color = shopColors.warning,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = customerName,
                        onValueChange = {
                            customerName = it
                            errorMessage = null
                        },
                        label = { Text(if (baki > 0.0) "Customer Name * (for Udhar)" else "Customer Name (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customerPhone,
                        onValueChange = { customerPhone = it.filter { ch -> ch.isDigit() }.take(10) },
                        label = { Text("Customer Mobile (10 digits)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (errorMessage != null) {
                    Text(errorMessage!!, color = shopColors.danger, style = MaterialTheme.typography.labelMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val prod = selectedProduct
                    if (prod == null) {
                        errorMessage = "Select a product first."
                        return@Button
                    }
                    val parsedQty = qtyText.toIntOrNull()
                    if (parsedQty == null || parsedQty <= 0) {
                        errorMessage = "Enter a valid quantity."
                        return@Button
                    }
                    if (parsedQty > prod.stockQuantity) {
                        errorMessage = "Only ${prod.stockQuantity} pcs available in stock."
                        return@Button
                    }
                    val parsedPrice = unitPriceText.toDoubleOrNull()
                    if (parsedPrice == null || parsedPrice <= 0.0) {
                        errorMessage = "Enter a valid sale price."
                        return@Button
                    }
                    val total = parsedQty * parsedPrice
                    val paid = if (paidManuallyEdited) {
                        (paidAmountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, total)
                    } else {
                        total
                    }
                    if (total - paid > 0.0 && customerName.isBlank()) {
                        errorMessage = "Enter Customer Name to record remaining Baki in Udhar Khata."
                        return@Button
                    }
                    onConfirmSale(prod, parsedQty, parsedPrice, paid, customerName, customerPhone, notes)
                },
                enabled = availableProducts.isNotEmpty()
            ) {
                Text("Complete Sale")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CustomTransactionDialog(
    isExpense: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, category: String, amount: Double, customerName: String, customerPhone: String, notes: String, isRepairIncome: Boolean) -> Unit
) {
    val shopColors = MBMobileTheme.shopColors
    var title by remember { mutableStateOf("") }
    var selectedCategory by remember {
        mutableStateOf(if (isExpense) ExpenseCategories.all.first() else "Custom Sale")
    }
    var amountText by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var isRepairIncome by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val categories = if (isExpense) ExpenseCategories.all else listOf("Custom Sale", "Mobile Repairing", "Recharge / SIM", "Other Income")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isExpense) "Add Shop Expense" else "Record Custom Income") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = cat
                                isRepairIncome = cat == "Mobile Repairing"
                                if (title.isBlank() && isExpense) {
                                    title = cat
                                }
                            },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorMessage = null
                    },
                    label = { Text(if (isExpense) "Expense Details *" else "Item / Work Description *") },
                    placeholder = { Text(if (isExpense) "e.g. Evening Tea & Snacks" else "e.g. Tempered Glass + Service") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorMessage = null
                    },
                    label = { Text("Amount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!isExpense) {
                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = { Text("Customer Name (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customerPhone,
                        onValueChange = { customerPhone = it.filter { ch -> ch.isDigit() }.take(10) },
                        label = { Text("Customer Mobile (Optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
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
                    if (title.isBlank()) {
                        errorMessage = "Please enter a description."
                        return@Button
                    }
                    if (amt == null || amt <= 0.0) {
                        errorMessage = "Please enter a valid amount."
                        return@Button
                    }
                    onSave(title, selectedCategory, amt, customerName, customerPhone, notes, isRepairIncome)
                }
            ) {
                Text(if (isExpense) "Save Expense" else "Save Income")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
