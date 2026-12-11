package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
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
import com.example.data.local.ProductCategories
import com.example.data.local.ProductEntity
import com.example.data.local.StockStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MBMobileTheme
import com.example.ui.theme.MonoFontFamily
import com.example.util.Formatters

private enum class StockFilterTab(val label: String) {
    ALL("All"),
    IN_STOCK("In Stock"),
    LOW_STOCK("Low Stock"),
    OUT_OF_STOCK("Out of Stock")
}

@Composable
fun InventoryScreen(
    products: List<ProductEntity>,
    onAddProductClick: () -> Unit,
    onEditProductClick: (ProductEntity) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
    onAdjustStock: (Long, Int) -> Unit,
    onQuickSellProduct: (ProductEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val shopColors = MBMobileTheme.shopColors
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var stockFilter by remember { mutableStateOf(StockFilterTab.ALL) }
    var productToDelete by remember { mutableStateOf<ProductEntity?>(null) }

    val filteredProducts by remember(products, searchQuery, selectedCategory, stockFilter) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            products.filter { item ->
                val matchesCategory = selectedCategory == "All" || item.category == selectedCategory
                val matchesStatus = when (stockFilter) {
                    StockFilterTab.ALL -> true
                    StockFilterTab.IN_STOCK -> item.stockStatus == StockStatus.IN_STOCK
                    StockFilterTab.LOW_STOCK -> item.stockStatus == StockStatus.LOW_STOCK
                    StockFilterTab.OUT_OF_STOCK -> item.stockStatus == StockStatus.OUT_OF_STOCK
                }
                val matchesQuery = q.isEmpty() ||
                    item.name.lowercase().contains(q) ||
                    item.brandOrModel.lowercase().contains(q) ||
                    item.category.lowercase().contains(q) ||
                    item.skuOrImei.lowercase().contains(q)
                matchesCategory && matchesStatus && matchesQuery
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("inventory_screen"),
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
                        text = "Dukan ka Saman",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${products.size} items • ${products.sumOf { it.stockQuantity }} total stock units",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onAddProductClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Item")
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search item, brand, model, IMEI or SKU...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inventory_search_input")
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (listOf("All") + ProductCategories.all).forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category) }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StockFilterTab.entries.forEach { tab ->
                        FilterChip(
                            selected = stockFilter == tab,
                            onClick = { stockFilter = tab },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }

        if (filteredProducts.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Inventory2,
                    title = if (products.isEmpty()) "No products in M.B Mobile yet" else "No matching products",
                    subtitle = if (products.isEmpty()) {
                        "Tap the \"Add\" button at the top to add smartphones, covers, chargers, tempered glass, audio gear, or repair parts."
                    } else {
                        "Try clearing your search or category filter."
                    },
                    actionLabel = if (products.isEmpty()) "Add First Product" else null,
                    onActionClick = if (products.isEmpty()) onAddProductClick else null
                )
            }
        } else {
            items(filteredProducts, key = { it.id }) { product ->
                InventoryProductCard(
                    product = product,
                    onIncrement = { onAdjustStock(product.id, 1) },
                    onDecrement = { onAdjustStock(product.id, -1) },
                    onEdit = { onEditProductClick(product) },
                    onDelete = { productToDelete = product },
                    onQuickSell = { onQuickSellProduct(product) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (productToDelete != null) {
        AlertDialog(
            onDismissRequest = { productToDelete = null },
            title = { Text("Delete Product?") },
            text = { Text("Remove \"${productToDelete?.name}\" from M.B Mobile inventory?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        productToDelete?.let(onDeleteProduct)
                        productToDelete = null
                    }
                ) {
                    Text("Delete", color = shopColors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { productToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun InventoryProductCard(
    product: ProductEntity,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onQuickSell: () -> Unit
) {
    val shopColors = MBMobileTheme.shopColors
    val (statusLabel, statusColor, statusBg) = when (product.stockStatus) {
        StockStatus.IN_STOCK -> Triple("In Stock", shopColors.success, shopColors.successSurface)
        StockStatus.LOW_STOCK -> Triple("Low Stock", shopColors.warning, shopColors.warningSurface)
        StockStatus.OUT_OF_STOCK -> Triple("Out of Stock", shopColors.danger, shopColors.dangerSurface)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusBadge(
                            text = product.category,
                            textColor = MaterialTheme.colorScheme.primary,
                            backgroundColor = MaterialTheme.colorScheme.primaryContainer
                        )
                        StatusBadge(
                            text = statusLabel,
                            textColor = statusColor,
                            backgroundColor = statusBg
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (product.brandOrModel.isNotBlank()) {
                        Text(
                            text = product.brandOrModel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (product.skuOrImei.isNotBlank()) {
                        Text(
                            text = "SKU/IMEI: ${product.skuOrImei}",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.inr(product.sellingPrice),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    if (product.purchasePrice > 0) {
                        Text(
                            text = "Cost: ${Formatters.inr(product.purchasePrice)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Quick Stock Stepper
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = onDecrement,
                        enabled = product.stockQuantity > 0,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease stock")
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "${product.stockQuantity} pcs",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onIncrement,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase stock")
                    }
                }

                // Quick Sell, Edit, Delete
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    FilledTonalButton(
                        onClick = onQuickSell,
                        enabled = product.stockQuantity > 0,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PointOfSale,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sell", style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit product",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete product",
                            tint = shopColors.danger
                        )
                    }
                }
            }
        }
    }
}
