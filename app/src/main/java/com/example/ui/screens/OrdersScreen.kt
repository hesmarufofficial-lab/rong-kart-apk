package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.Order
import com.example.core.model.OrderStatus
import com.example.data.UiState
import com.example.ui.components.ProductImage
import com.example.ui.components.formatCurrency
import com.example.ui.theme.RongBlueContainer
import com.example.ui.theme.RongBlueDeep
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
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    ordersState: UiState<List<Order>>,
    onOrderClick: (Order) -> Unit,
    onViewInvoice: (Order) -> Unit = {},
    onStartShoppingClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RongWhite)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Order History",
                    style = MaterialTheme.typography.headlineSmall,
                    color = RongInk
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = RongWhite)
        )

        when (ordersState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RongBluePrimary)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ordersState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = RongError,
                        textAlign = TextAlign.Center
                    )
                }
            }

            is UiState.Success -> {
                val orders = ordersState.data
                if (orders.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = RongBlueContainer,
                                modifier = Modifier.size(80.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                        contentDescription = null,
                                        tint = RongBluePrimary,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.orders_empty_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = RongInk
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.orders_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = RongInkMuted,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = onStartShoppingClick,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary),
                                modifier = Modifier.testTag("orders_empty_shop_button")
                            ) {
                                Text("Explore Products", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(orders, key = { it.id }) { order ->
                            OrderHistoryCard(
                                order = order,
                                onClick = { onOrderClick(order) },
                                onViewInvoice = { onViewInvoice(order) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderHistoryCard(
    order: Order,
    onClick: () -> Unit,
    onViewInvoice: () -> Unit
) {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.US)
    val dateStr = order.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Just now"
    val status = order.resolvedStatus

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = RongWhite),
        border = BorderStroke(1.dp, RongCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("order_card_${order.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = order.orderNumber,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = RongInk
                        )
                        if (order.isWhatsAppOrder) {
                            Surface(shape = RoundedCornerShape(50), color = RongSuccessContainer) {
                                Text(
                                    text = "WhatsApp",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = RongSuccess,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.bodySmall,
                        color = RongInkMuted
                    )
                }
                OrderStatusChip(status = status)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                order.items.take(3).forEach { line ->
                    ProductImage(
                        imageUrl = line.imageUrl,
                        contentDescription = line.title,
                        category = "all",
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
                if (order.items.size > 3) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RongOffWhite,
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "+${order.items.size - 3}",
                                style = MaterialTheme.typography.titleSmall,
                                color = RongBluePrimary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${order.itemCount} item${if (order.itemCount == 1L) "" else "s"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = RongInkMuted
                    )
                    Text(
                        text = formatCurrency(order.totalAmount),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = RongBluePrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = RongCardBorder)
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (order.cancellationRequested && status != OrderStatus.CANCELLED) {
                        "Cancellation Requested"
                    } else {
                        "Tracking: ${order.trackingCode}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (order.cancellationRequested && status != OrderStatus.CANCELLED) RongOrangeAccent else RongInkSecondary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onViewInvoice) {
                        Text(
                            text = "Invoice",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = RongBluePrimary
                        )
                    }
                    Text(
                        text = "Track →",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = RongOrangeAccent
                    )
                }
            }
        }
    }
}

@Composable
fun OrderStatusChip(status: OrderStatus) {
    val (bg, fg) = when (status) {
        OrderStatus.PENDING, OrderStatus.PENDING_WHATSAPP_CONFIRMATION, OrderStatus.ACCEPTED -> RongBlueContainer to RongBlueDeep
        OrderStatus.PROCESSING, OrderStatus.PACKED, OrderStatus.SHIPPED, OrderStatus.OUT_FOR_DELIVERY, OrderStatus.RETURN_REQUESTED -> RongOrangeContainer to RongOrangeAccent
        OrderStatus.DELIVERED, OrderStatus.REFUNDED -> RongSuccessContainer to RongSuccess
        OrderStatus.CANCELLED, OrderStatus.REJECTED -> RongErrorContainer to RongError
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderTrackingScreen(
    order: Order?,
    returnPolicyText: String = "",
    isBusy: Boolean,
    onBack: () -> Unit,
    onViewInvoice: (Order) -> Unit = {},
    onCancelOrRequest: (Order, String) -> Unit,
    onRequestReturn: (Order, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCancelDialog by remember { mutableStateOf(false) }
    var cancelReason by remember { mutableStateOf("") }
    var showReturnDialog by remember { mutableStateOf(false) }
    var returnReason by remember { mutableStateOf("") }

    if (showCancelDialog && order != null) {
        val isImmediateCancel = order.resolvedStatus == OrderStatus.PENDING ||
            order.resolvedStatus == OrderStatus.PENDING_WHATSAPP_CONFIRMATION
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = {
                Text(
                    text = if (isImmediateCancel) "Cancel Order?" else "Request Order Cancellation",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isImmediateCancel) {
                            "This order is still pending and will be cancelled immediately."
                        } else {
                            "Since fulfillment has started, this submits a cancellation request to the store Admin."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = RongInkSecondary
                    )
                    OutlinedTextField(
                        value = cancelReason,
                        onValueChange = { cancelReason = it },
                        label = { Text("Reason (optional)") },
                        placeholder = { Text("Changed delivery time, wrong item…") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelDialog = false
                        onCancelOrRequest(order, cancelReason)
                        cancelReason = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RongError)
                ) {
                    Text(if (isImmediateCancel) "Cancel Now" else "Send Request")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text("Keep Order")
                }
            }
        )
    }

    if (showReturnDialog && order != null) {
        AlertDialog(
            onDismissRequest = { showReturnDialog = false },
            title = { Text("Request Return & Refund", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (returnPolicyText.isNotBlank()) {
                        Text(
                            text = returnPolicyText,
                            style = MaterialTheme.typography.bodySmall,
                            color = RongInkSecondary
                        )
                    }
                    OutlinedTextField(
                        value = returnReason,
                        onValueChange = { returnReason = it },
                        label = { Text("Reason for Return") },
                        placeholder = { Text("Damaged item, wrong size, defective…") },
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val reason = returnReason.ifBlank { "Customer requested return" }
                        showReturnDialog = false
                        onRequestReturn(order, reason)
                        returnReason = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RongOrangeAccent)
                ) {
                    Text("Submit Return")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReturnDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = RongWhite,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.order_tracking_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = RongInk
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("tracking_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to orders",
                            tint = RongInk
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = RongWhite)
            )
        }
    ) { innerPadding ->
        if (order == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = RongBluePrimary)
            }
            return@Scaffold
        }

        val currentStatus = order.resolvedStatus

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = RongBluePrimary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = order.orderNumber,
                                style = MaterialTheme.typography.titleLarge,
                                color = RongWhite
                            )
                            Text(
                                text = "Tracking ID: ${order.trackingCode}",
                                style = MaterialTheme.typography.bodySmall,
                                color = RongWhite.copy(alpha = 0.85f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = RongOrangeAccent
                        ) {
                            Text(
                                text = currentStatus.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = RongWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = RongWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = order.estimatedDeliveryText.ifBlank { currentStatus.description },
                            style = MaterialTheme.typography.titleSmall,
                            color = RongWhite
                        )
                    }
                }
            }

            if (order.isWhatsAppOrder && currentStatus == OrderStatus.PENDING_WHATSAPP_CONFIRMATION) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = RongSuccessContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "WhatsApp Order Awaiting Confirmation",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = RongSuccess
                        )
                        Text(
                            text = "Your order is saved and will move forward once the store Admin manually verifies your WhatsApp message.",
                            style = MaterialTheme.typography.bodySmall,
                            color = RongInk
                        )
                    }
                }
            }

            if (!order.deliveryProblemNote.isNullOrBlank()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = RongOrangeContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Courier Delivery Update",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = RongOrangeAccent
                        )
                        Text(
                            text = order.deliveryProblemNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = RongInk
                        )
                    }
                }
            }

            if (currentStatus == OrderStatus.RETURN_REQUESTED || currentStatus == OrderStatus.REFUNDED) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (currentStatus == OrderStatus.REFUNDED) RongSuccessContainer else RongOrangeContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = currentStatus.label,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (currentStatus == OrderStatus.REFUNDED) RongSuccess else RongOrangeAccent
                        )
                        if (!order.returnReason.isNullOrBlank()) {
                            Text(
                                text = "Reason: ${order.returnReason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = RongInk
                            )
                        }
                        if (currentStatus == OrderStatus.REFUNDED && order.refundAmount > 0) {
                            Text(
                                text = "Refunded Amount: ${formatCurrency(order.refundAmount)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = RongSuccess
                            )
                        }
                    }
                }
            }

            if (order.deliverySafetyFlagged) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = RongErrorContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = RongError
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Delivery Route Safety Review",
                                style = MaterialTheme.typography.titleSmall,
                                color = RongError
                            )
                            Text(
                                text = order.safetyNote ?: "Our delivery & store team are coordinating safe access for your address.",
                                style = MaterialTheme.typography.bodySmall,
                                color = RongInk
                            )
                        }
                    }
                }
            }

            if (order.deliveryStaffName != null) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = RongOrangeContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.DeliveryDining,
                                contentDescription = null,
                                tint = RongOrangeAccent,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Assigned Delivery Partner",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RongInkMuted
                                )
                                Text(
                                    text = order.deliveryStaffName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = RongInk
                                )
                            }
                        }

                        if (order.locationSharingEnabled && order.deliveryLat != null && order.deliveryLng != null) {
                            HorizontalDivider(color = RongCardBorder)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = RongBluePrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = "Live GPS Active",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = RongBluePrimary
                                        )
                                        Text(
                                            text = String.format(
                                                Locale.US,
                                                "%.4f, %.4f",
                                                order.deliveryLat,
                                                order.deliveryLng
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = RongInkSecondary
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        val uri = Uri.parse("geo:${order.deliveryLat},${order.deliveryLng}?q=${order.deliveryLat},${order.deliveryLng}(Rong+Kart+Courier)")
                                        val intent = Intent(Intent.ACTION_VIEW, uri)
                                        runCatching { context.startActivity(intent) }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary)
                                ) {
                                    Text("View Map", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        } else if (currentStatus == OrderStatus.OUT_FOR_DELIVERY || currentStatus == OrderStatus.SHIPPED) {
                            Text(
                                text = "Courier location privacy mode: GPS updates appear once the courier enables live sharing.",
                                style = MaterialTheme.typography.bodySmall,
                                color = RongInkSecondary
                            )
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = RongWhite),
                border = BorderStroke(1.dp, RongCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "7-Stage Live Progress",
                        style = MaterialTheme.typography.titleMedium,
                        color = RongInk
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    if (currentStatus == OrderStatus.CANCELLED || currentStatus == OrderStatus.REJECTED) {
                        Text(
                            text = order.cancellationReason ?: currentStatus.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = RongError
                        )
                    } else {
                        val steps = OrderStatus.activeProgressSteps
                        steps.forEachIndexed { index, step ->
                            val reached = currentStatus.stepIndex >= step.stepIndex
                            val isCurrent = currentStatus == step
                            TrackingStepRow(
                                title = step.label,
                                subtitle = step.description,
                                reached = reached,
                                isCurrent = isCurrent,
                                isLast = index == steps.lastIndex
                            )
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = RongOffWhite),
                border = BorderStroke(1.dp, RongCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Shipping & Payment",
                        style = MaterialTheme.typography.titleMedium,
                        color = RongInk
                    )
                    Text(
                        text = "${order.shippingName} • ${order.shippingPhone}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = RongInk
                    )
                    Text(
                        text = listOf(order.shippingAddress, order.shippingCity, order.shippingPostalCode)
                            .filter { it.isNotBlank() }
                            .joinToString(", "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = RongInkSecondary
                    )
                    Text(
                        text = "Payment: ${order.resolvedPaymentMethod.label} • Channel: ${order.orderChannel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = RongInkMuted
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = RongWhite),
                border = BorderStroke(1.dp, RongCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Inventory2,
                            contentDescription = null,
                            tint = RongBluePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Items (${order.itemCount})",
                            style = MaterialTheme.typography.titleMedium,
                            color = RongInk
                        )
                    }
                    order.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProductImage(
                                imageUrl = item.imageUrl,
                                contentDescription = item.title,
                                category = "all",
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = RongInk
                                )
                                Text(
                                    text = "Qty ${item.quantity} • ${item.variant}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RongInkMuted
                                )
                            }
                            Text(
                                text = formatCurrency(item.unitPrice * item.quantity),
                                style = MaterialTheme.typography.titleSmall,
                                color = RongInk
                            )
                        }
                    }
                    HorizontalDivider(color = RongCardBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Order Total",
                            style = MaterialTheme.typography.titleMedium,
                            color = RongInk
                        )
                        Text(
                            text = formatCurrency(order.totalAmount),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = RongBluePrimary
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { onViewInvoice(order) },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RongBluePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("view_invoice_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = RongBluePrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "View & Share Order Invoice",
                    color = RongBluePrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            if ((currentStatus == OrderStatus.PENDING ||
                    currentStatus == OrderStatus.PENDING_WHATSAPP_CONFIRMATION ||
                    currentStatus == OrderStatus.ACCEPTED ||
                    currentStatus == OrderStatus.PROCESSING ||
                    currentStatus == OrderStatus.PACKED) &&
                !order.cancellationRequested
            ) {
                val isImmediate = currentStatus == OrderStatus.PENDING ||
                    currentStatus == OrderStatus.PENDING_WHATSAPP_CONFIRMATION
                OutlinedButton(
                    onClick = { showCancelDialog = true },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, RongError),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cancel_order_button")
                ) {
                    Text(
                        text = if (isImmediate) "Cancel Order" else "Request Cancellation",
                        color = RongError,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (order.cancellationRequested && currentStatus != OrderStatus.CANCELLED) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RongOrangeContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Cancellation request sent (${order.cancellationReason ?: "Under review"})",
                        style = MaterialTheme.typography.bodySmall,
                        color = RongOrangeAccent,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (currentStatus == OrderStatus.DELIVERED && !order.returnRequested) {
                OutlinedButton(
                    onClick = { showReturnDialog = true },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, RongOrangeAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("request_return_button")
                ) {
                    Text(
                        text = "Request Return & Refund",
                        color = RongOrangeAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackingStepRow(
    title: String,
    subtitle: String,
    reached: Boolean,
    isCurrent: Boolean,
    isLast: Boolean
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                shape = CircleShape,
                color = when {
                    isCurrent -> RongOrangeAccent
                    reached -> RongBluePrimary
                    else -> RongCardBorder
                },
                modifier = Modifier.size(26.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (reached) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = RongWhite,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(34.dp)
                        .background(if (reached) RongBluePrimary else RongCardBorder)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.padding(bottom = if (isLast) 0.dp else 14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = if (reached) RongInk else RongInkMuted
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (reached) RongInkSecondary else RongInkMuted
            )
        }
    }
}
