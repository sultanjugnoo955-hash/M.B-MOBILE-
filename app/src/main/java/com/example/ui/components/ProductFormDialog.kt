package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ProductCategories
import com.example.data.local.ProductEntity
import com.example.ui.theme.MBMobileTheme
import com.example.util.Formatters

@Composable
fun ProductFormDialog(
    initialProduct: ProductEntity?,
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit
) {
    val shopColors = MBMobileTheme.shopColors
    var itemName by remember(initialProduct) { mutableStateOf(initialProduct?.name ?: "") }
    var category by remember(initialProduct) {
        mutableStateOf(initialProduct?.category ?: ProductCategories.all.first())
    }
    var brandOrModel by remember(initialProduct) { mutableStateOf(initialProduct?.brandOrModel ?: "") }
    var purchasePriceText by remember(initialProduct) {
        mutableStateOf(initialProduct?.purchasePrice?.let { if (it == 0.0) "" else it.toString().removeSuffix(".0") } ?: "")
    }
    var sellingPriceText by remember(initialProduct) {
        mutableStateOf(initialProduct?.sellingPrice?.let { if (it == 0.0) "" else it.toString().removeSuffix(".0") } ?: "")
    }
    var stockQtyText by remember(initialProduct) {
        mutableStateOf(initialProduct?.stockQuantity?.toString() ?: "")
    }
    var lowStockThresholdText by remember(initialProduct) {
        mutableStateOf(initialProduct?.lowStockThreshold?.toString() ?: "5")
    }
    var skuOrImei by remember(initialProduct) { mutableStateOf(initialProduct?.skuOrImei ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val parsedPurchase = purchasePriceText.toDoubleOrNull() ?: 0.0
    val parsedSelling = sellingPriceText.toDoubleOrNull() ?: 0.0
    val unitMargin = parsedSelling - parsedPurchase

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialProduct == null) "Add Shop Product" else "Edit Product",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = itemName,
                    onValueChange = {
                        itemName = it
                        errorMessage = null
                    },
                    label = { Text("Item Name *") },
                    placeholder = { Text("e.g. iPhone 15 Cover, 25W Charger") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_name_input")
                )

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
                    ProductCategories.all.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = brandOrModel,
                    onValueChange = { brandOrModel = it },
                    label = { Text("Brand / Compatible Model") },
                    placeholder = { Text("e.g. Samsung, Apple, boAt, Vivo") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_brand_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = purchasePriceText,
                        onValueChange = { purchasePriceText = it },
                        label = { Text("Cost (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_cost_input")
                    )
                    OutlinedTextField(
                        value = sellingPriceText,
                        onValueChange = {
                            sellingPriceText = it
                            errorMessage = null
                        },
                        label = { Text("Sale Price (₹) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_sale_price_input")
                    )
                }

                if (parsedSelling > 0 && parsedPurchase > 0) {
                    Surface(
                        color = if (unitMargin >= 0) shopColors.successSurface else shopColors.dangerSurface,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Profit per unit: ${Formatters.inr(unitMargin)}",
                            color = if (unitMargin >= 0) shopColors.success else shopColors.danger,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = stockQtyText,
                        onValueChange = { stockQtyText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(if (initialProduct == null) "Opening Stock" else "Stock Qty") },
                        placeholder = { Text("0") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_stock_input")
                    )
                    OutlinedTextField(
                        value = lowStockThresholdText,
                        onValueChange = { lowStockThresholdText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Low Alert At") },
                        placeholder = { Text("5") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = skuOrImei,
                    onValueChange = { skuOrImei = it },
                    label = { Text("IMEI / Serial / SKU (Optional)") },
                    placeholder = { Text("Optional IMEI or barcode") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = shopColors.danger,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = itemName.trim()
                    val salePrice = sellingPriceText.toDoubleOrNull()
                    if (cleanName.isBlank()) {
                        errorMessage = "Please enter the item name."
                        return@Button
                    }
                    if (salePrice == null || salePrice <= 0.0) {
                        errorMessage = "Please enter a valid selling price."
                        return@Button
                    }
                    val costPrice = purchasePriceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val stockQty = stockQtyText.toIntOrNull()?.coerceAtLeast(0) ?: 0
                    val lowThreshold = lowStockThresholdText.toIntOrNull()?.coerceAtLeast(1) ?: 5

                    onSave(
                        ProductEntity(
                            id = initialProduct?.id ?: 0L,
                            name = cleanName,
                            category = category,
                            brandOrModel = brandOrModel.trim(),
                            purchasePrice = costPrice,
                            sellingPrice = salePrice,
                            stockQuantity = stockQty,
                            lowStockThreshold = lowThreshold,
                            skuOrImei = skuOrImei.trim()
                        )
                    )
                },
                modifier = Modifier.testTag("save_product_button")
            ) {
                Text(if (initialProduct == null) "Save Product" else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
