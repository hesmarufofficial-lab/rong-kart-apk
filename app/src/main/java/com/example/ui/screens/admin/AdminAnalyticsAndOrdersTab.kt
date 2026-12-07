package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.AppSettings
import com.example.core.model.DeliveryStaffRecord
import com.example.core.model.Order
import com.example.core.model.OrderStatus
import com.example.ui.components.formatCurrency
import com.example.ui.screens.OrderStatusChip
import com.example.ui.theme.RongBlueContainer
import com.example.ui.theme.RongBluePrimary
import com.example.ui.theme.RongCardBorder
import com.example.ui.theme.RongError
import com.example.ui.theme.RongErrorContainer
import com.example.ui.theme.RongInk
import com.example.ui.theme.RongInkMuted
import com.example.ui.theme.RongInkSecondary
import com.example.ui.theme.RongOffWhite
import com.example.ui.theme.RongOrangeAccent
import com.example.ui.theme.RongOrangeContainer
import com.example.ui.theme.RongSuccess
import com.example.ui.theme.RongSuccessContainer
import com.example.ui.theme.RongWhite
import com.example.ui.viewmodel.AdminAnalyticsSummary

@Composable
fun AdminAnalyticsAndOrdersTab(
    analytics: AdminAnalyticsSummary,
    orders: List<Order>,
    deliveryStaff: List<DeliveryStaffRecord>,
    appSettings: AppSettings,
    isBusy: Boolean,
    onUpdateOrderStatus: (Order, OrderStatus, String?) -> Unit,
    onProcessRefund: (Order, Boolean, Double, String) -> Unit,
    onAssignStaff: (Order, String, String) -> Unit,
    onSaveAppSettings: (AppSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    var statusFilter by rememberSaveable { mutableStateOf("ALL") }
    var assignTargetOrder by remember { mutableStateOf<Order?>(null) }
    var refundTargetOrder by remember { mutableStateOf<Order?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    if (showSettingsDialog) {
        AppSettingsDialog(
            current = appSettings,
            onDismiss = { showSettingsDialog = false },
            onSave = { updated ->
                onSaveAppSettings(updated)
                showSettingsDialog = false
            }
        )
    }

    if (refundTargetOrder != null) {
        val targetOrder = refundTargetOrder!!
        var amountInput by remember { mutableStateOf(targetOrder.totalAmount.toString()) }
        var noteInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { refundTargetOrder = null },
            title = { Text("Return & Refund (${targetOrder.orderNumber})", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Customer reason: ${targetOrder.returnReason ?: "Not specified"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = RongInkSecondary
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("Refund Amount ($)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("Admin Resolution Note") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onProcessRefund(
                            targetOrder,
                            true,
                            amountInput.toDoubleOrNull() ?: targetOrder.totalAmount,
                            noteInput
                        )
                        refundTargetOrder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RongSuccess)
                ) { Text("Approve Refund") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            onProcessRefund(targetOrder, false, 0.0, noteInput)
                            refundTargetOrder = null
                        }
                    ) { Text("Decline", color = RongError) }
                    TextButton(onClick = { refundTargetOrder = null }) { Text("Close") }
                }
            }
        )
    }

    if (assignTargetOrder != null) {
        val targetOrder = assignTargetOrder!!
        val activeStaff = deliveryStaff.filter { it.active }
        AlertDialog(
            onDismissRequest = { assignTargetOrder = null },
            title = { Text("Assign Courier (${targetOrder.orderNumber})", fontWeight = FontWeight.Bold) },
            text = {
                if (activeStaff.isEmpty()) {
                    Text(
                        "No active delivery staff registered yet. Add a Delivery Staff member in the Team tab first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RongInkSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeStaff.forEach { staff ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RongOffWhite,
                                border = BorderStroke(1.dp, RongCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(staff.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${staff.vehicleType} • ${if (staff.available) "Available" else "Busy"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = RongInkMuted
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            onAssignStaff(targetOrder, staff.userId, staff.displayName)
                                            assignTargetOrder = null
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary)
                                    ) {
                                        Text("Assign")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { assignTargetOrder = null }) { Text("Close") }
            }
        )
    }

    val filteredOrders = remember(orders, statusFilter) {
        when (statusFilter) {
            "ALL" -> orders
            "WHATSAPP" -> orders.filter { it.isWhatsAppOrder }
            else -> orders.filter { it.status == statusFilter }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(RongWhite),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "kpi_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sales & Operations Analytics",
                    style = MaterialTheme.typography.titleLarge,
                    color = RongInk
                )
                OutlinedButton(
                    onClick = { showSettingsDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("admin_app_settings_button")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Store & WA")
                }
            }
        }

        item(key = "kpi_cards") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Total Revenue",
                        value = formatCurrency(analytics.totalRevenue),
                        subtitle = "${analytics.deliveredOrders} delivered",
                        container = RongBlueContainer,
                        accent = RongBluePrimary,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Pending / WA",
                        value = "${analytics.pendingOrders}",
                        subtitle = "${analytics.whatsappPendingCount} WhatsApp awaiting",
                        container = RongOrangeContainer,
                        accent = RongOrangeAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Returns / Low Stock",
                        value = "${analytics.returnRequestedCount} / ${analytics.lowStockCount}",
                        subtitle = "returns req • SKUs <= 10",
                        container = RongOffWhite,
                        accent = if (analytics.returnRequestedCount > 0 || analytics.lowStockCount > 0) RongError else RongSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Safety / Support",
                        value = "${analytics.openSafetyAlerts} / ${analytics.openTicketsCount}",
                        subtitle = "${analytics.activeStaffCount} couriers active",
                        container = if (analytics.openSafetyAlerts > 0) RongErrorContainer else RongSuccessContainer,
                        accent = if (analytics.openSafetyAlerts > 0) RongError else RongSuccess,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item(key = "orders_filter") {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Customer Orders (${filteredOrders.size})",
                style = MaterialTheme.typography.titleMedium,
                color = RongInk
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val filterItems = listOf(
                    "ALL" to "All",
                    "WHATSAPP" to "WhatsApp Orders"
                ) + OrderStatus.entries.map { it.name to it.label }
                items(filterItems, key = { it.first }) { (key, label) ->
                    FilterChip(
                        selected = statusFilter == key,
                        onClick = { statusFilter = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RongBluePrimary,
                            selectedLabelColor = RongWhite,
                            containerColor = RongOffWhite,
                            labelColor = RongInk
                        )
                    )
                }
            }
        }

        if (filteredOrders.isEmpty()) {
            item(key = "no_orders") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RongOffWhite,
                    border = BorderStroke(1.dp, RongCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No customer orders match this filter yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RongInkMuted,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(filteredOrders, key = { it.id }) { order ->
                AdminOrderCard(
                    order = order,
                    isBusy = isBusy,
                    onUpdateStatus = { next -> onUpdateOrderStatus(order, next, null) },
                    onReviewRefund = { refundTargetOrder = order },
                    onAssignCourier = { assignTargetOrder = order }
                )
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    container: androidx.compose.ui.graphics.Color,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = container,
        border = BorderStroke(1.dp, RongCardBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = RongInkSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = RongInkMuted)
        }
    }
}

@Composable
private fun AdminOrderCard(
    order: Order,
    isBusy: Boolean,
    onUpdateStatus: (OrderStatus) -> Unit,
    onReviewRefund: () -> Unit,
    onAssignCourier: () -> Unit
) {
    val status = order.resolvedStatus
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = RongWhite),
        border = BorderStroke(1.dp, RongCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_order_card_${order.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${order.orderNumber} • ${formatCurrency(order.totalAmount)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = RongInk
                        )
                        if (order.isWhatsAppOrder) {
                            Surface(shape = RoundedCornerShape(50), color = RongSuccessContainer) {
                                Text(
                                    text = "WA",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = RongSuccess,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${order.shippingName} (${order.shippingPhone})",
                        style = MaterialTheme.typography.bodySmall,
                        color = RongInkSecondary
                    )
                }
                OrderStatusChip(status = status)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = listOf(order.shippingAddress, order.shippingCity, order.shippingPostalCode)
                    .filter { it.isNotBlank() }
                    .joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = RongInkMuted
            )
            if (!order.deliveryProblemNote.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Courier note: ${order.deliveryProblemNote}",
                    style = MaterialTheme.typography.labelMedium,
                    color = RongOrangeAccent
                )
            }
            if (order.returnRequested && !order.returnReason.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Return reason: ${order.returnReason}",
                    style = MaterialTheme.typography.labelMedium,
                    color = RongOrangeAccent
                )
            }
            if (order.deliveryStaffName != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.LocalShipping,
                        contentDescription = null,
                        tint = RongBluePrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Courier: ${order.deliveryStaffName} (${order.resolvedStaffAssignmentStatus.label})",
                        style = MaterialTheme.typography.labelMedium,
                        color = RongBluePrimary
                    )
                }
            }
            if (order.cancellationRequested && status != OrderStatus.CANCELLED) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Cancellation requested: ${order.cancellationReason ?: "Customer request"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = RongError
                )
            }
            if (order.deliverySafetyFlagged) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = RongError, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Safety Flagged: ${order.safetyNote ?: "Review required"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = RongError
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = RongCardBorder)
            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (status == OrderStatus.PENDING_WHATSAPP_CONFIRMATION) {
                    item {
                        Button(
                            onClick = { onUpdateStatus(OrderStatus.ACCEPTED) },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RongSuccess)
                        ) { Text("Confirm WhatsApp Order") }
                    }
                    item {
                        OutlinedButton(
                            onClick = { onUpdateStatus(OrderStatus.REJECTED) },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("Reject", color = RongError) }
                    }
                }
                if (status == OrderStatus.PENDING) {
                    item {
                        Button(
                            onClick = { onUpdateStatus(OrderStatus.ACCEPTED) },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary)
                        ) { Text("Accept") }
                    }
                    item {
                        OutlinedButton(
                            onClick = { onUpdateStatus(OrderStatus.REJECTED) },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("Reject", color = RongError) }
                    }
                }
                if (status == OrderStatus.ACCEPTED) {
                    item {
                        Button(
                            onClick = { onUpdateStatus(OrderStatus.PROCESSING) },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RongOrangeAccent)
                        ) { Text("Start Processing") }
                    }
                }
                if (status == OrderStatus.PROCESSING) {
                    item {
                        Button(
                            onClick = { onUpdateStatus(OrderStatus.PACKED) },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RongOrangeAccent)
                        ) { Text("Mark Packed") }
                    }
                }
                if (status == OrderStatus.PROCESSING || status == OrderStatus.PACKED || status == OrderStatus.ACCEPTED || status == OrderStatus.SHIPPED) {
                    item {
                        Button(
                            onClick = onAssignCourier,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary)
                        ) { Text(if (order.deliveryStaffId == null) "Assign Courier" else "Reassign Courier") }
                    }
                }
                if (status == OrderStatus.RETURN_REQUESTED) {
                    item {
                        Button(
                            onClick = onReviewRefund,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RongOrangeAccent)
                        ) { Text("Process Return / Refund") }
                    }
                }
                if (status != OrderStatus.DELIVERED &&
                    status != OrderStatus.CANCELLED &&
                    status != OrderStatus.REJECTED &&
                    status != OrderStatus.RETURN_REQUESTED &&
                    status != OrderStatus.REFUNDED
                ) {
                    item {
                        OutlinedButton(
                            onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("Cancel Order", color = RongError) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppSettingsDialog(
    current: AppSettings,
    onDismiss: () -> Unit,
    onSave: (AppSettings) -> Unit
) {
    var shopName by remember { mutableStateOf(current.shopName) }
    var shopEmail by remember { mutableStateOf(current.shopEmail) }
    var shopAddress by remember { mutableStateOf(current.shopAddress) }
    var whatsappNumber by remember { mutableStateOf(current.whatsappNumber) }
    var deliveryAreasText by remember { mutableStateOf(current.deliveryAreas.joinToString(", ")) }
    var codEnabled by remember { mutableStateOf(current.codEnabled) }
    var maintenanceMode by remember { mutableStateOf(current.maintenanceMode) }
    var serviceAvailable by remember { mutableStateOf(current.serviceAvailable) }
    var freeThreshold by remember { mutableStateOf(current.freeDeliveryThreshold.toString()) }
    var standardFee by remember { mutableStateOf(current.standardDeliveryFee.toString()) }
    var courierPayout by remember { mutableStateOf(current.defaultCourierPayout.toString()) }
    var bannerText by remember { mutableStateOf(current.supportBanner) }
    var returnPolicyText by remember { mutableStateOf(current.returnPolicyText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Store, WhatsApp & Policy Settings", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it },
                    label = { Text("Official Shop Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = whatsappNumber,
                    onValueChange = { whatsappNumber = it },
                    label = { Text("WhatsApp Business Number (e.g. +15550192834)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = shopEmail,
                    onValueChange = { shopEmail = it },
                    label = { Text("Store Support Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = shopAddress,
                    onValueChange = { shopAddress = it },
                    label = { Text("Store Hub Address") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deliveryAreasText,
                    onValueChange = { deliveryAreasText = it },
                    label = { Text("Serviceable Cities (comma-separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Service Open (Accepting Orders)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = serviceAvailable, onCheckedChange = { serviceAvailable = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Cash on Delivery Enabled", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = codEnabled, onCheckedChange = { codEnabled = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Maintenance Mode (Pause Checkout)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = maintenanceMode, onCheckedChange = { maintenanceMode = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = freeThreshold,
                        onValueChange = { freeThreshold = it },
                        label = { Text("Free Ship ($)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = standardFee,
                        onValueChange = { standardFee = it },
                        label = { Text("Delivery ($)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = courierPayout,
                    onValueChange = { courierPayout = it },
                    label = { Text("Default Courier Payout per Delivery ($)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bannerText,
                    onValueChange = { bannerText = it },
                    label = { Text("Home Storefront Banner") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = returnPolicyText,
                    onValueChange = { returnPolicyText = it },
                    label = { Text("Return & Refund Policy") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val areas = deliveryAreasText.split(",")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                    onSave(
                        current.copy(
                            shopName = shopName,
                            shopEmail = shopEmail,
                            shopAddress = shopAddress,
                            whatsappNumber = whatsappNumber,
                            deliveryAreas = areas,
                            serviceAvailable = serviceAvailable,
                            codEnabled = codEnabled,
                            maintenanceMode = maintenanceMode,
                            freeDeliveryThreshold = freeThreshold.toDoubleOrNull() ?: current.freeDeliveryThreshold,
                            standardDeliveryFee = standardFee.toDoubleOrNull() ?: current.standardDeliveryFee,
                            defaultCourierPayout = courierPayout.toDoubleOrNull() ?: current.defaultCourierPayout,
                            supportBanner = bannerText,
                            returnPolicyText = returnPolicyText
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary)
            ) { Text("Save Settings") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
