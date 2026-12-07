package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.unit.dp
import com.example.core.model.AppSettings
import com.example.core.model.CustomerAddress
import com.example.core.model.CustomerProfile
import com.example.ui.theme.RongBlueContainer
import com.example.ui.theme.RongBlueDeep
import com.example.ui.theme.RongError
import com.example.ui.theme.RongInkMuted
import com.example.ui.theme.RongSuccess
import java.io.ByteArrayOutputStream

@Composable
fun WhatsAppOrderConfirmDialog(
    title: String,
    itemSummary: String,
    customerProfile: CustomerProfile?,
    savedAddresses: List<CustomerAddress>,
    fallbackName: String,
    appSettings: AppSettings,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmAndLaunch: (
        name: String,
        phone: String,
        address: String,
        city: String,
        postal: String
    ) -> Unit
) {
    val defaultAddr = savedAddresses.firstOrNull { it.isDefault } ?: savedAddresses.firstOrNull()
    var name by remember {
        mutableStateOf(
            defaultAddr?.recipientName?.ifBlank { null }
                ?: customerProfile?.displayName?.ifBlank { fallbackName }
                ?: fallbackName
        )
    }
    var phone by remember {
        mutableStateOf(defaultAddr?.phone?.ifBlank { null } ?: customerProfile?.phone ?: "")
    }
    var address by remember {
        mutableStateOf(defaultAddr?.streetAddress?.ifBlank { null } ?: customerProfile?.defaultAddress ?: "")
    }
    var city by remember {
        mutableStateOf(defaultAddr?.city?.ifBlank { null } ?: customerProfile?.city ?: "")
    }
    var postal by remember {
        mutableStateOf(defaultAddr?.postalCode?.ifBlank { null } ?: customerProfile?.postalCode ?: "")
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    val serviceable = appSettings.isCityServiceable(city)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(title, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RongBlueContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "$itemSummary\n\nThis order will be saved as Pending WhatsApp Confirmation, then WhatsApp will open for you to review & send.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RongBlueDeep,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                if (savedAddresses.isNotEmpty()) {
                    Text(
                        text = "Quick Select Saved Address:",
                        style = MaterialTheme.typography.labelSmall,
                        color = RongInkMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        savedAddresses.take(3).forEach { saved ->
                            FilterChip(
                                selected = address == saved.streetAddress && city == saved.city,
                                onClick = {
                                    name = saved.recipientName
                                    phone = saved.phone
                                    address = saved.streetAddress
                                    city = saved.city
                                    postal = saved.postalCode
                                },
                                label = { Text(saved.label) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Recipient Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone / WhatsApp Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Street Address") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = postal,
                        onValueChange = { postal = it },
                        label = { Text("Postal") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (city.isNotBlank() && !serviceable) {
                    Text(
                        text = "Note: Delivery to $city may be outside active zones (${appSettings.deliveryAreas.joinToString()}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = RongError
                    )
                }
                if (errorText != null) {
                    Text(
                        text = errorText ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = RongError
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        name.trim().length < 2 -> errorText = "Recipient name must be at least 2 characters."
                        phone.trim().length < 5 -> errorText = "Please enter a valid phone number."
                        address.trim().length < 5 -> errorText = "Complete street address is required."
                        city.trim().length < 2 -> errorText = "City is required."
                        else -> {
                            errorText = null
                            onConfirmAndLaunch(name, phone, address, city, postal)
                        }
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = RongSuccess),
                modifier = Modifier.testTag("confirm_whatsapp_order_button")
            ) {
                Text("Open WhatsApp & Send")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

fun encodeCompactImageDataUri(context: Context, uri: Uri, maxDim: Int = 360): String? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val decoded = BitmapFactory.decodeStream(stream) ?: return null
            val ratio = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height, 1f)
            val scaled = Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * ratio).toInt().coerceAtLeast(1),
                (decoded.height * ratio).toInt().coerceAtLeast(1),
                true
            )
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 78, baos)
            val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            "data:image/jpeg;base64,$encoded"
        }
    }.getOrNull()
}
