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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.AdminRecord
import com.example.core.model.CustomerProfile
import com.example.core.model.DeliveryStaffRecord
import com.example.core.model.SupportTicket
import com.example.core.model.SupportTicketStatus
import com.example.core.model.UserRole
import com.example.ui.theme.RongBlueContainer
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

@Composable
fun AdminTeamAndSafetyTab(
    isOwnerAdmin: Boolean,
    customers: List<CustomerProfile>,
    deliveryStaff: List<DeliveryStaffRecord>,
    admins: List<AdminRecord>,
    supportTickets: List<SupportTicket>,
    isBusy: Boolean,
    onRegisterStaff: (uid: String, email: String, name: String, phone: String, vehicle: String, active: Boolean) -> Unit,
    onGrantAdmin: (uid: String, email: String, name: String) -> Unit,
    onSetAdminActive: (uid: String, active: Boolean) -> Unit,
    onRespondToTicket: (SupportTicket, SupportTicketStatus, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var staffUid by remember { mutableStateOf("") }
    var staffEmail by remember { mutableStateOf("") }
    var staffName by remember { mutableStateOf("") }
    var staffPhone by remember { mutableStateOf("") }
    var staffVehicle by remember { mutableStateOf("Scooter") }

    var adminUid by remember { mutableStateOf("") }
    var adminEmail by remember { mutableStateOf("") }
    var adminName by remember { mutableStateOf("") }

    var activeTicket by remember { mutableStateOf<SupportTicket?>(null) }

    if (activeTicket != null) {
        val target = activeTicket!!
        var replyText by remember { mutableStateOf(target.adminResponse) }
        var nextStatus by remember { mutableStateOf(SupportTicketStatus.RESOLVED) }

        AlertDialog(
            onDismissRequest = { activeTicket = null },
            title = { Text("Reply to Support Ticket", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${target.subject} • ${target.customerName}", style = MaterialTheme.typography.titleSmall)
                    Text(target.message, style = MaterialTheme.typography.bodySmall, color = RongInkSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SupportTicketStatus.entries.forEach { st ->
                            FilterChip(
                                selected = nextStatus == st,
                                onClick = { nextStatus = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        label = { Text("Response to Customer") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRespondToTicket(target, nextStatus, replyText)
                        activeTicket = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary)
                ) { Text("Send Reply") }
            },
            dismissButton = {
                TextButton(onClick = { activeTicket = null }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(RongWhite),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "tickets_header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = RongBluePrimary)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Customer Support Inbox (${supportTickets.size})", style = MaterialTheme.typography.titleLarge, color = RongInk)
            }
        }

        if (supportTickets.isEmpty()) {
            item(key = "no_tickets") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RongOffWhite,
                    border = BorderStroke(1.dp, RongCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No support tickets submitted by customers yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RongInkMuted,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(supportTickets.take(25), key = { "tkt_${it.id}" }) { ticket ->
                val resolved = ticket.resolvedStatus
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = RongWhite),
                    border = BorderStroke(1.dp, RongCardBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(ticket.subject, style = MaterialTheme.typography.titleSmall, color = RongInk)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (resolved == SupportTicketStatus.RESOLVED) RongSuccessContainer else RongOrangeContainer
                            ) {
                                Text(
                                    text = resolved.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (resolved == SupportTicketStatus.RESOLVED) RongSuccess else RongOrangeAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = "${ticket.customerName} (${ticket.customerEmail}) • ${ticket.category}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RongInkMuted
                        )
                        if (!ticket.orderNumber.isNullOrBlank()) {
                            Text(
                                text = "Order: ${ticket.orderNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                color = RongBluePrimary
                            )
                        }
                        Text(ticket.message, style = MaterialTheme.typography.bodySmall, color = RongInkSecondary)
                        if (ticket.adminResponse.isNotBlank()) {
                            Text(
                                text = "Replied: ${ticket.adminResponse}",
                                style = MaterialTheme.typography.bodySmall,
                                color = RongSuccess
                            )
                        }
                        OutlinedButton(onClick = { activeTicket = ticket }) {
                            Text("Respond / Update")
                        }
                    }
                }
            }
        }

        item(key = "staff_header") {
            Spacer(modifier = Modifier.height(6.dp))
            Text("Delivery Staff Management (${deliveryStaff.size})", style = MaterialTheme.typography.titleLarge, color = RongInk)
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = RongOffWhite),
                border = BorderStroke(1.dp, RongCardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Authorize / Update Delivery Staff", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Ask the courier to copy their Account Reference ID from Account screen and enter it below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RongInkMuted
                    )
                    OutlinedTextField(value = staffUid, onValueChange = { staffUid = it }, label = { Text("Courier Firebase UID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = staffEmail, onValueChange = { staffEmail = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = staffName, onValueChange = { staffName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = staffPhone, onValueChange = { staffPhone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = staffVehicle, onValueChange = { staffVehicle = it }, label = { Text("Vehicle (Scooter, Van, Bike)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onRegisterStaff(staffUid, staffEmail, staffName, staffPhone, staffVehicle, true)
                            staffUid = ""; staffEmail = ""; staffName = ""; staffPhone = ""
                        },
                        enabled = !isBusy && staffUid.isNotBlank() && staffName.length >= 2 && staffEmail.contains("@"),
                        colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary)
                    ) { Text("Save Delivery Staff") }
                }
            }
        }

        items(deliveryStaff, key = { "staff_${it.userId}" }) { staff ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = RongWhite),
                border = BorderStroke(1.dp, RongCardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(staff.displayName, style = MaterialTheme.typography.titleSmall)
                        Text("${staff.email} • ${staff.vehicleType}", style = MaterialTheme.typography.bodySmall, color = RongInkMuted)
                        Text(
                            text = if (staff.active) "Active Courier" else "Deactivated",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (staff.active) RongSuccess else RongError
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            onRegisterStaff(staff.userId, staff.email, staff.displayName, staff.phone, staff.vehicleType, !staff.active)
                        }
                    ) { Text(if (staff.active) "Disable" else "Enable") }
                }
            }
        }

        item(key = "admins_header") {
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = RongOrangeAccent)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Administrator Roles (${admins.size})", style = MaterialTheme.typography.titleLarge, color = RongInk)
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (!isOwnerAdmin) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RongOrangeContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = RongOrangeAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Only the Owner Admin can authorize or deactivate administrators.",
                            style = MaterialTheme.typography.bodySmall,
                            color = RongInk
                        )
                    }
                }
            } else {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = RongOffWhite),
                    border = BorderStroke(1.dp, RongCardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Owner-Only: Authorize New Admin", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(value = adminUid, onValueChange = { adminUid = it }, label = { Text("Target User UID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = adminEmail, onValueChange = { adminEmail = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = adminName, onValueChange = { adminName = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                onGrantAdmin(adminUid, adminEmail, adminName)
                                adminUid = ""; adminEmail = ""; adminName = ""
                            },
                            enabled = !isBusy && adminUid.isNotBlank() && adminName.length >= 2 && adminEmail.contains("@"),
                            colors = ButtonDefaults.buttonColors(containerColor = RongOrangeAccent)
                        ) { Text("Grant Admin Role") }
                    }
                }
            }
        }

        items(admins, key = { "adm_${it.userId}" }) { adm ->
            val isOwnerDoc = adm.role == UserRole.OWNER_ADMIN.name
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = RongWhite),
                border = BorderStroke(1.dp, RongCardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${adm.displayName} (${adm.role})", style = MaterialTheme.typography.titleSmall)
                        Text(adm.email, style = MaterialTheme.typography.bodySmall, color = RongInkMuted)
                    }
                    if (isOwnerAdmin && !isOwnerDoc) {
                        OutlinedButton(onClick = { onSetAdminActive(adm.userId, !adm.active) }) {
                            Text(if (adm.active) "Revoke" else "Restore", color = if (adm.active) RongError else RongBluePrimary)
                        }
                    } else if (isOwnerDoc) {
                        Surface(shape = RoundedCornerShape(50), color = RongBlueContainer) {
                            Text("PRIMARY", style = MaterialTheme.typography.labelSmall, color = RongBluePrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
            }
        }

        item(key = "customers_header") {
            Spacer(modifier = Modifier.height(6.dp))
            Text("Registered Customers (${customers.size})", style = MaterialTheme.typography.titleLarge, color = RongInk)
        }

        items(customers.take(40), key = { "cust_${it.userId}" }) { cust ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = RongOffWhite),
                border = BorderStroke(1.dp, RongCardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    Text(cust.displayName.ifBlank { "Shopper" }, style = MaterialTheme.typography.titleSmall)
                    Text("${cust.email} • ${cust.phone.ifBlank { "No phone" }}", style = MaterialTheme.typography.bodySmall, color = RongInkSecondary)
                    Text("UID: ${cust.userId}", style = MaterialTheme.typography.labelSmall, color = RongInkMuted)
                }
            }
        }
    }
}
