package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.AppSettings
import com.example.core.model.Order
import com.example.ui.components.formatCurrency
import com.example.ui.theme.RongBlueContainer
import com.example.ui.theme.RongBlueDeep
import com.example.ui.theme.RongBluePrimary
import com.example.ui.theme.RongCardBorder
import com.example.ui.theme.RongInk
import com.example.ui.theme.RongInkMuted
import com.example.ui.theme.RongInkSecondary
import com.example.ui.theme.RongOffWhite
import com.example.ui.theme.RongOrangeAccent
import com.example.ui.theme.RongSuccess
import com.example.ui.theme.RongWhite
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderInvoiceScreen(
    order: Order?,
    appSettings: AppSettings,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = RongWhite,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Order Invoice",
                        style = MaterialTheme.typography.headlineSmall,
                        color = RongInk
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("invoice_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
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

        val dateFmt = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.US)
        val dateText = order.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Pending"

        val shareSummary = buildString {
            appendLine("${appSettings.shopName} — Tax Invoice")
            appendLine("Order #: ${order.orderNumber}")
            appendLine("Date: $dateText")
            appendLine("Channel: ${order.orderChannel} | Status: ${order.resolvedStatus.label}")
            appendLine("Customer: ${order.shippingName} (${order.shippingPhone})")
            appendLine("Delivery: ${order.shippingAddress}, ${order.shippingCity} ${order.shippingPostalCode}")
            appendLine()
            order.items.forEach {
                appendLine("${it.quantity}x ${it.title} (${it.variant}) = ${formatCurrency(it.unitPrice * it.quantity)}")
            }
            appendLine()
            appendLine("Subtotal: ${formatCurrency(order.subtotal)}")
            if (order.discount > 0.0) appendLine("Discount: -${formatCurrency(order.discount)}")
            appendLine("Delivery Fee: ${if (order.deliveryFee <= 0.0) "FREE" else formatCurrency(order.deliveryFee)}")
            appendLine("Grand Total: ${formatCurrency(order.totalAmount)}")
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = RongWhite),
                border = BorderStroke(1.dp, RongCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "RONG KART INVOICE",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = RongBluePrimary
                            )
                            Text(
                                text = appSettings.shopName,
                                style = MaterialTheme.typography.bodySmall,
                                color = RongInkSecondary
                            )
                            Text(
                                text = appSettings.shopAddress,
                                style = MaterialTheme.typography.bodySmall,
                                color = RongInkMuted
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = RongBlueContainer
                        ) {
                            Text(
                                text = order.orderNumber,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = RongBlueDeep,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = RongCardBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Billed & Shipped To", style = MaterialTheme.typography.labelSmall, color = RongInkMuted)
                            Text(order.shippingName, style = MaterialTheme.typography.titleSmall, color = RongInk)
                            Text(order.shippingPhone, style = MaterialTheme.typography.bodySmall, color = RongInkSecondary)
                            Text(
                                "${order.shippingAddress}, ${order.shippingCity} ${order.shippingPostalCode}".trim(),
                                style = MaterialTheme.typography.bodySmall,
                                color = RongInkSecondary
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RongOffWhite,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Order Date: $dateText", style = MaterialTheme.typography.bodySmall, color = RongInkSecondary)
                            Text("Tracking Code: ${order.trackingCode}", style = MaterialTheme.typography.bodySmall, color = RongInkSecondary)
                            Text("Payment: ${order.resolvedPaymentMethod.label} (${order.orderChannel})", style = MaterialTheme.typography.bodySmall, color = RongInkSecondary)
                            Text("Current Status: ${order.resolvedStatus.label}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = RongOrangeAccent)
                        }
                    }

                    HorizontalDivider(color = RongCardBorder)

                    Text("Itemized Summary", style = MaterialTheme.typography.titleSmall, color = RongInk)
                    order.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.bodyMedium, color = RongInk)
                                Text(
                                    "${item.quantity} x ${formatCurrency(item.unitPrice)} (${item.variant})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RongInkMuted
                                )
                            }
                            Text(
                                text = formatCurrency(item.unitPrice * item.quantity),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = RongInk
                            )
                        }
                    }

                    HorizontalDivider(color = RongCardBorder)

                    InvoiceTotalLine("Subtotal", formatCurrency(order.subtotal))
                    if (order.discount > 0.0) {
                        InvoiceTotalLine("Promo Discount", "-${formatCurrency(order.discount)}", RongSuccess)
                    }
                    InvoiceTotalLine(
                        "Delivery Charge",
                        if (order.deliveryFee <= 0.0) "FREE" else formatCurrency(order.deliveryFee)
                    )
                    if (order.refundAmount > 0.0) {
                        InvoiceTotalLine("Refunded", formatCurrency(order.refundAmount), RongOrangeAccent)
                    }

                    HorizontalDivider(color = RongCardBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Grand Total",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = RongInk
                        )
                        Text(
                            text = formatCurrency(order.totalAmount),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = RongBluePrimary
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Rong Kart Invoice ${order.orderNumber}")
                        putExtra(Intent.EXTRA_TEXT, shareSummary)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(shareIntent, "Share Invoice"))
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("share_invoice_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share / Save Invoice Receipt", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun InvoiceTotalLine(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = RongInk
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = RongInkSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = valueColor)
    }
}
