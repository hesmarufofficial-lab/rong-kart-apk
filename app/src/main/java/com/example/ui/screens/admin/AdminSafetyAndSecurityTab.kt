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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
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
import com.example.core.model.AdminDeviceSession
import com.example.core.model.DeliveryLocationSafety
import com.example.core.model.SafetyResolutionStatus
import com.example.core.model.SafetyRiskLevel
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
import com.example.ui.theme.RongWhite

@Composable
fun AdminSafetyAndSecurityTab(
    isOwnerAdmin: Boolean,
    currentSessionId: String,
    adminName: String,
    safetyLocations: List<DeliveryLocationSafety>,
    adminSessions: List<AdminDeviceSession>,
    isBusy: Boolean,
    onReportSafetyLocation: (orderId: String?, areaName: String, address: String, riskLevel: SafetyRiskLevel, reason: String, reporterName: String) -> Unit,
    onResolveSafetyLocation: (DeliveryLocationSafety, String, SafetyResolutionStatus, Boolean) -> Unit,
    onRevokeSession: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var areaName by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var riskLevel by remember { mutableStateOf(SafetyRiskLevel.CAUTION) }
    var reviewTarget by remember { mutableStateOf<DeliveryLocationSafety?>(null) }

    if (reviewTarget != null) {
        val target = reviewTarget!!
        var note by remember { mutableStateOf(target.discussionNote) }
        AlertDialog(
            onDismissRequest = { reviewTarget = null },
            title = { Text("Safety Discussion & Decision", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${target.areaName} — ${target.address}", style = MaterialTheme.typography.titleSmall)
                    Text("Reported: ${target.reason}", style = MaterialTheme.typography.bodySmall, color = RongError)
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Team Discussion & Safety Confirmation Note") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResolveSafetyLocation(target, note, SafetyResolutionStatus.CONFIRMED_SAFE, true)
                        reviewTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RongSuccess)
                ) { Text("Confirm Safe") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            onResolveSafetyLocation(target, note, SafetyResolutionStatus.REROUTED_OR_CANCELLED, false)
                            reviewTarget = null
                        }
                    ) { Text("Reroute / Cancel", color = RongError) }
                    TextButton(onClick = { reviewTarget = null }) { Text("Close") }
                }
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
        item(key = "safety_header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = RongOrangeAccent)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delivery Safety Center (${safetyLocations.size})", style = MaterialTheme.typography.titleLarge, color = RongInk)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = RongOffWhite),
                border = BorderStroke(1.dp, RongCardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Flag Hazardous or Inaccessible Delivery Zone", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(value = areaName, onValueChange = { areaName = it }, label = { Text("Area / Neighborhood") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Street / Landmark") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SafetyRiskLevel.entries.forEach { level ->
                            FilterChip(
                                selected = riskLevel == level,
                                onClick = { riskLevel = level },
                                label = { Text(level.label) }
                            )
                        }
                    }
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Safety Concern / Access Issue") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onReportSafetyLocation(null, areaName, address, riskLevel, reason, adminName)
                            areaName = ""; address = ""; reason = ""
                        },
                        enabled = !isBusy && areaName.trim().length >= 2 && address.trim().length >= 3 && reason.trim().length >= 3,
                        colors = ButtonDefaults.buttonColors(containerColor = RongOrangeAccent)
                    ) { Text("Flag Delivery Location") }
                }
            }
        }

        items(safetyLocations, key = { "loc_${it.id}" }) { loc ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (loc.adminConfirmed) RongWhite else RongErrorContainer.copy(alpha = 0.25f)
                ),
                border = BorderStroke(1.dp, RongCardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(loc.areaName, style = MaterialTheme.typography.titleSmall)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (loc.adminConfirmed) RongBlueContainer else RongOrangeContainer
                        ) {
                            Text(
                                text = loc.resolvedStatus.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (loc.adminConfirmed) RongBluePrimary else RongOrangeAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(loc.address, style = MaterialTheme.typography.bodySmall, color = RongInkSecondary)
                    Text("${loc.resolvedRiskLevel.label}: ${loc.reason}", style = MaterialTheme.typography.bodySmall, color = RongError)
                    if (loc.discussionNote.isNotBlank()) {
                        Text("Note: ${loc.discussionNote}", style = MaterialTheme.typography.bodySmall, color = RongInkMuted)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(onClick = { reviewTarget = loc }) {
                        Text("Discuss / Confirm Safety")
                    }
                }
            }
        }

        item(key = "sessions_header") {
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Devices, contentDescription = null, tint = RongBluePrimary)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Multi-Device Admin Sessions (${adminSessions.size})", style = MaterialTheme.typography.titleLarge, color = RongInk)
            }
        }

        items(adminSessions, key = { "sess_${it.id}" }) { sess ->
            val isThisDevice = sess.id == currentSessionId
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
                        Text(
                            text = sess.deviceName.ifBlank { "Admin Device" } + if (isThisDevice) " (This Phone)" else "",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text("${sess.email} • ${sess.platform}", style = MaterialTheme.typography.bodySmall, color = RongInkMuted)
                        Text(
                            text = if (sess.revoked) "REVOKED" else "Active Session",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sess.revoked) RongError else RongSuccess
                        )
                    }
                    if (isOwnerAdmin && !sess.revoked) {
                        OutlinedButton(onClick = { onRevokeSession(sess.id) }) {
                            Text("Revoke", color = RongError)
                        }
                    }
                }
            }
        }

        item(key = "console_security_card") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = RongOffWhite,
                border = BorderStroke(1.dp, RongCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = RongBluePrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Account Security & Firebase Setup", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        "• Google Sign-In + Firestore role enforcement (/admins, /deliveryStaff) are active.\n" +
                            "• To enable Email/Password login, Password Reset, Email Verification, SMS/TOTP MFA, Cloud Storage for large HD uploads, and FCM push alerts, enable those providers in Firebase Console for project gen-lang-client-0318723423.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RongInkSecondary
                    )
                }
            }
        }
    }
}
