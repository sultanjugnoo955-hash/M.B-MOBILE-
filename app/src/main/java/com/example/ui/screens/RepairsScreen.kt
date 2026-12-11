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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.RepairJobEntity
import com.example.data.local.RepairStatuses
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MBMobileTheme
import com.example.ui.theme.MonoFontFamily
import com.example.util.Formatters
import com.example.util.MessagingLinks

@Composable
fun RepairsScreen(
    repairs: List<RepairJobEntity>,
    onSaveRepairJob: (
        existing: RepairJobEntity?,
        customerName: String,
        phoneNumber: String,
        phoneModel: String,
        imei: String,
        problem: String,
        estimatedCost: Double,
        advancePaid: Double,
        status: String
    ) -> Unit,
    onUpdateStatus: (RepairJobEntity, String) -> Unit,
    onDeleteRepair: (RepairJobEntity) -> Unit,
    onCreateBillFromRepair: (RepairJobEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val shopColors = MBMobileTheme.shopColors
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("All") }
    var editingJob by remember { mutableStateOf<RepairJobEntity?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var jobToDelete by remember { mutableStateOf<RepairJobEntity?>(null) }

    val filteredRepairs by remember(repairs, searchQuery, statusFilter) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            repairs.filter { job ->
                val matchesStatus = statusFilter == "All" || job.status == statusFilter
                val matchesQuery = q.isEmpty() ||
                    job.customerName.lowercase().contains(q) ||
                    job.phoneModel.lowercase().contains(q) ||
                    job.phoneNumber.contains(q) ||
                    job.jobNumber.lowercase().contains(q) ||
                    job.problemDescription.lowercase().contains(q)
                matchesStatus && matchesQuery
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("repairs_screen"),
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
                        text = "Mobile Repairing",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${repairs.count { it.status != RepairStatuses.DELIVERED }} active • ${repairs.count { it.status == RepairStatuses.READY }} ready",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        editingJob = null
                        showFormDialog = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Repair")
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search customer, model, job #, issue...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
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
                (listOf("All") + RepairStatuses.all).forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st) }
                    )
                }
            }
        }

        if (filteredRepairs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Build,
                    title = if (repairs.isEmpty()) "No repairing jobs yet" else "No matching repair jobs",
                    subtitle = "Log display/folder replacements, charging jack fixes, battery swaps, or speaker repairs with advance & balance due tracking.",
                    actionLabel = if (repairs.isEmpty()) "Add Repair Order" else null,
                    onActionClick = if (repairs.isEmpty()) {
                        {
                            editingJob = null
                            showFormDialog = true
                        }
                    } else null
                )
            }
        } else {
            items(filteredRepairs, key = { it.id }) { job ->
                RepairJobCard(
                    job = job,
                    onStatusSelect = { newStatus -> onUpdateStatus(job, newStatus) },
                    onEdit = {
                        editingJob = job
                        showFormDialog = true
                    },
                    onDelete = { jobToDelete = job },
                    onCreateBill = { onCreateBillFromRepair(job) },
                    onWhatsAppUpdate = {
                        val msg = MessagingLinks.buildRepairStatusMessage(
                            customerName = job.customerName,
                            jobNumber = job.jobNumber,
                            phoneModel = job.phoneModel,
                            status = job.status,
                            balanceDue = job.balanceDue
                        )
                        MessagingLinks.openWhatsApp(context, job.phoneNumber, msg)
                    }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showFormDialog) {
        RepairFormDialog(
            initialJob = editingJob,
            onDismiss = { showFormDialog = false },
            onSave = { name, phone, model, imei, problem, cost, advance, status ->
                onSaveRepairJob(editingJob, name, phone, model, imei, problem, cost, advance, status)
                showFormDialog = false
            }
        )
    }

    jobToDelete?.let { job ->
        AlertDialog(
            onDismissRequest = { jobToDelete = null },
            title = { Text("Delete Repair Job?") },
            text = { Text("Remove ${job.jobNumber} (${job.phoneModel})?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRepair(job)
                        jobToDelete = null
                    }
                ) {
                    Text("Delete", color = shopColors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { jobToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun RepairJobCard(
    job: RepairJobEntity,
    onStatusSelect: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCreateBill: () -> Unit,
    onWhatsAppUpdate: () -> Unit
) {
    val shopColors = MBMobileTheme.shopColors
    val (statusColor, statusBg) = when (job.status) {
        RepairStatuses.PENDING -> shopColors.warning to shopColors.warningSurface
        RepairStatuses.IN_PROGRESS -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
        RepairStatuses.READY -> shopColors.success to shopColors.successSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceVariant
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
                            text = job.jobNumber,
                            textColor = MaterialTheme.colorScheme.onSurface,
                            backgroundColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        StatusBadge(
                            text = job.status,
                            textColor = statusColor,
                            backgroundColor = statusBg
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = job.phoneModel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${job.customerName} • ${job.phoneNumber}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (job.imei.isNotBlank()) {
                        Text(
                            text = "IMEI: ${job.imei}",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.inr(job.estimatedCost),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Adv: ${Formatters.inr(job.advancePaid)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = shopColors.success
                    )
                    Text(
                        text = "Due: ${Formatters.inr(job.balanceDue)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (job.balanceDue > 0) shopColors.danger else shopColors.success
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Issue: ${job.problemDescription}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(10.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Quick status stepper chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RepairStatuses.all.forEach { st ->
                    FilterChip(
                        selected = job.status == st,
                        onClick = { onStatusSelect(st) },
                        label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onCreateBill,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Make Bill", style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onWhatsAppUpdate,
                    enabled = job.phoneNumber.isNotBlank(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Notify", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit repair", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete repair", tint = shopColors.danger)
                }
            }
        }
    }
}

@Composable
private fun RepairFormDialog(
    initialJob: RepairJobEntity?,
    onDismiss: () -> Unit,
    onSave: (
        customerName: String,
        phoneNumber: String,
        phoneModel: String,
        imei: String,
        problem: String,
        estimatedCost: Double,
        advancePaid: Double,
        status: String
    ) -> Unit
) {
    val shopColors = MBMobileTheme.shopColors
    var customerName by remember(initialJob) { mutableStateOf(initialJob?.customerName ?: "") }
    var phoneNumber by remember(initialJob) { mutableStateOf(initialJob?.phoneNumber ?: "") }
    var phoneModel by remember(initialJob) { mutableStateOf(initialJob?.phoneModel ?: "") }
    var imei by remember(initialJob) { mutableStateOf(initialJob?.imei ?: "") }
    var problem by remember(initialJob) { mutableStateOf(initialJob?.problemDescription ?: "") }
    var costText by remember(initialJob) {
        mutableStateOf(initialJob?.estimatedCost?.toString()?.removeSuffix(".0") ?: "")
    }
    var advanceText by remember(initialJob) {
        mutableStateOf(initialJob?.advancePaid?.let { if (it == 0.0) "" else it.toString().removeSuffix(".0") } ?: "")
    }
    var status by remember(initialJob) { mutableStateOf(initialJob?.status ?: RepairStatuses.PENDING) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val quickIssues = listOf("Display / Folder", "Charging Jack", "Battery", "Speaker / Mic", "Software")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialJob == null) "New Repair Order" else "Edit Repair Order") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = {
                        customerName = it
                        errorMessage = null
                    },
                    label = { Text("Customer Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it.filter { ch -> ch.isDigit() }.take(10) },
                    label = { Text("Mobile Number (10 digits) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phoneModel,
                    onValueChange = {
                        phoneModel = it
                        errorMessage = null
                    },
                    label = { Text("Phone Model *") },
                    placeholder = { Text("e.g. Redmi Note 12, iPhone 13") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = imei,
                    onValueChange = { imei = it },
                    label = { Text("IMEI / Serial (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Common Issues", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickIssues.forEach { tag ->
                        FilterChip(
                            selected = problem.contains(tag, ignoreCase = true),
                            onClick = {
                                problem = if (problem.isBlank()) tag else "$problem, $tag"
                            },
                            label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = problem,
                    onValueChange = {
                        problem = it
                        errorMessage = null
                    },
                    label = { Text("Problem / Issue Description *") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = costText,
                        onValueChange = {
                            costText = it
                            errorMessage = null
                        },
                        label = { Text("Est. Cost (₹) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = advanceText,
                        onValueChange = { advanceText = it },
                        label = { Text("Advance (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Status", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RepairStatuses.all.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                if (errorMessage != null) {
                    Text(errorMessage!!, color = shopColors.danger, style = MaterialTheme.typography.labelMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val est = costText.toDoubleOrNull()
                    if (customerName.isBlank() || phoneNumber.length < 10 || phoneModel.isBlank() || problem.isBlank()) {
                        errorMessage = "Fill Customer Name, 10-digit Mobile, Phone Model, and Issue."
                        return@Button
                    }
                    if (est == null || est <= 0.0) {
                        errorMessage = "Enter a valid Estimated Cost."
                        return@Button
                    }
                    val adv = (advanceText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, est)
                    onSave(customerName, phoneNumber, phoneModel, imei, problem, est, adv, status)
                }
            ) {
                Text(if (initialJob == null) "Save Job" else "Update Job")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
