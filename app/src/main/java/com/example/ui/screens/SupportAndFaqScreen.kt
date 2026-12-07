package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.AppSettings
import com.example.core.model.DefaultFaqs
import com.example.core.model.Order
import com.example.core.model.SupportTicket
import com.example.core.model.SupportTicketStatus
import com.example.core.whatsapp.WhatsAppOrderFormatter
import com.example.ui.theme.RongBlueContainer
import com.example.ui.theme.RongBlueDeep
import com.example.ui.theme.RongBluePrimary
import com.example.ui.theme.RongCardBorder
import com.example.ui.theme.RongError
import com.example.ui.theme.RongInk
import com.example.ui.theme.RongInkMuted
import com.example.ui.theme.RongInkSecondary
import com.example.ui.theme.RongOffWhite
import com.example.ui.theme.RongOrangeAccent
import com.example.ui.theme.RongOrangeContainer
import com.example.ui.theme.RongSuccess
import com.example.ui.theme.RongSuccessContainer
import com.example.ui.theme.RongWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportAndFaqScreen(
    customerName: String,
    customerEmail: String,
    appSettings: AppSettings,
    orders: List<Order>,
    tickets: List<SupportTicket>,
    isBusy: Boolean,
    onCreateTicket: (
        category: String,
        subject: String,
        message: String,
        orderId: String?,
        orderNumber: String?,
        onClear: () -> Unit
    ) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var category by rememberSaveable { mutableStateOf("ORDER_HELP") }
    var subject by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var selectedOrderId by rememberSaveable { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var expandedFaqId by rememberSaveable { mutableStateOf<String?>(DefaultFaqs.items.first().id) }

    val categories = listOf(
        "ORDER_HELP" to "Order Help",
        "DELIVERY" to "Delivery",
        "RETURN_REFUND" to "Returns",
        "COMPLAINT" to "Complaint"
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = RongWhite,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Help, Support & FAQ",
                        style = MaterialTheme.typography.headlineSmall,
                        color = RongInk
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("support_back_button")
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(RongWhite),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "whatsapp_support_banner") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = RongBlueContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.SupportAgent,
                                contentDescription = null,
                                tint = RongBluePrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${appSettings.shopName} Care",
                                style = MaterialTheme.typography.titleMedium,
                                color = RongBlueDeep
                            )
                        }
                        Text(
                            text = "Need fast help with an order, return policy, or delivery status? Chat directly with our official WhatsApp Business desk or open a support ticket below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = RongInkSecondary
                        )
                        OutlinedButton(
                            onClick = {
                                val url = WhatsAppOrderFormatter.buildSupportChatUrl(
                                    shopWhatsAppNumber = appSettings.whatsappNumber,
                                    customerName = customerName.ifBlank { "Customer" }
                                )
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RongSuccess),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("whatsapp_support_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Chat,
                                contentDescription = null,
                                tint = RongSuccess,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Contact Support on WhatsApp",
                                color = RongSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item(key = "new_ticket_form") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = RongOffWhite),
                    border = BorderStroke(1.dp, RongCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Submit a Ticket or Complaint",
                            style = MaterialTheme.typography.titleMedium,
                            color = RongInk
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            categories.forEach { (key, label) ->
                                FilterChip(
                                    selected = category == key,
                                    onClick = { category = key },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RongBluePrimary,
                                        selectedLabelColor = RongWhite
                                    )
                                )
                            }
                        }

                        if (orders.isNotEmpty()) {
                            Text(
                                text = "Link an Order (Optional)",
                                style = MaterialTheme.typography.labelSmall,
                                color = RongInkMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                orders.take(3).forEach { ord ->
                                    FilterChip(
                                        selected = selectedOrderId == ord.id,
                                        onClick = {
                                            selectedOrderId = if (selectedOrderId == ord.id) "" else ord.id
                                        },
                                        label = { Text(ord.orderNumber) }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("Subject") },
                            placeholder = { Text("e.g., Missing accessory or address update") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("support_subject_input")
                        )

                        OutlinedTextField(
                            value = message,
                            onValueChange = { message = it },
                            label = { Text("Describe your issue") },
                            minLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("support_message_input")
                        )

                        if (validationError != null) {
                            Text(
                                text = validationError ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = RongError
                            )
                        }

                        Button(
                            onClick = {
                                when {
                                    subject.trim().length < 3 -> validationError = "Please enter a clear subject."
                                    message.trim().length < 5 -> validationError = "Please enter at least 5 characters."
                                    else -> {
                                        validationError = null
                                        val matchedOrder = orders.firstOrNull { it.id == selectedOrderId }
                                        onCreateTicket(
                                            category,
                                            subject,
                                            message,
                                            matchedOrder?.id,
                                            matchedOrder?.orderNumber
                                        ) {
                                            subject = ""
                                            message = ""
                                            selectedOrderId = ""
                                        }
                                    }
                                }
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RongOrangeAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("submit_support_ticket_button")
                        ) {
                            Text("Send Support Ticket", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (tickets.isNotEmpty()) {
                item(key = "my_tickets_header") {
                    Text(
                        text = "Your Support Tickets (${tickets.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = RongInk
                    )
                }
                items(tickets, key = { "tkt_${it.id}" }) { ticket ->
                    val status = ticket.resolvedStatus
                    val (bg, fg) = when (status) {
                        SupportTicketStatus.OPEN -> RongOrangeContainer to RongOrangeAccent
                        SupportTicketStatus.IN_PROGRESS -> RongBlueContainer to RongBlueDeep
                        SupportTicketStatus.RESOLVED, SupportTicketStatus.CLOSED -> RongSuccessContainer to RongSuccess
                    }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = RongWhite),
                        border = BorderStroke(1.dp, RongCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ticket.subject,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = RongInk,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(shape = RoundedCornerShape(50), color = bg) {
                                    Text(
                                        text = status.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = fg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (!ticket.orderNumber.isNullOrBlank()) {
                                Text(
                                    text = "Order: ${ticket.orderNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RongBluePrimary
                                )
                            }
                            Text(
                                text = ticket.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = RongInkSecondary
                            )
                            if (ticket.adminResponse.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = RongBlueContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Admin Reply: ${ticket.adminResponse}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RongBlueDeep,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "faq_header") {
                Text(
                    text = "Frequently Asked Questions",
                    style = MaterialTheme.typography.titleMedium,
                    color = RongInk
                )
            }

            items(DefaultFaqs.items, key = { it.id }) { faq ->
                val expanded = expandedFaqId == faq.id
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = RongOffWhite),
                    border = BorderStroke(1.dp, RongCardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedFaqId = if (expanded) null else faq.id }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = faq.question,
                                style = MaterialTheme.typography.titleSmall,
                                color = RongInk,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (expanded) "Collapse" else "Expand",
                                tint = RongBluePrimary
                            )
                        }
                        if (expanded) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = faq.answer,
                                style = MaterialTheme.typography.bodySmall,
                                color = RongInkSecondary
                            )
                        }
                    }
                }
            }

            if (appSettings.returnPolicyText.isNotBlank()) {
                item(key = "return_policy_footer") {
                    Text(
                        text = "Store Return Policy: ${appSettings.returnPolicyText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = RongInkMuted
                    )
                }
            }
        }
    }
}
