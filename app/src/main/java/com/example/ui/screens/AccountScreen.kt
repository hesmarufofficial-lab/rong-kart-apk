package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.CustomerAddress
import com.example.core.model.CustomerProfile
import com.example.core.model.Product
import com.example.ui.components.ProductImage
import com.example.ui.components.encodeCompactImageDataUri
import com.example.ui.components.formatCurrency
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    currentUserId: String,
    profile: CustomerProfile?,
    authName: String,
    authEmail: String,
    savedAddresses: List<CustomerAddress>,
    savedProducts: List<Product>,
    ordersCount: Int,
    unreadNotifications: Int,
    isSaving: Boolean,
    onSaveProfile: (name: String, email: String, phone: String, address: String, city: String, postalCode: String) -> Unit,
    onUpdateProfilePhoto: (String) -> Unit,
    onSaveAddress: (CustomerAddress, () -> Unit) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onProductClick: (Product) -> Unit,
    onOpenOrders: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSupport: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copiedUid by remember { mutableStateOf(false) }

    var name by rememberSaveable(profile?.displayName) {
        mutableStateOf(profile?.displayName?.ifBlank { authName } ?: authName)
    }
    var email by rememberSaveable(profile?.email) {
        mutableStateOf(profile?.email?.ifBlank { authEmail } ?: authEmail)
    }
    var phone by rememberSaveable(profile?.phone) { mutableStateOf(profile?.phone ?: "") }
    var address by rememberSaveable(profile?.defaultAddress) { mutableStateOf(profile?.defaultAddress ?: "") }
    var city by rememberSaveable(profile?.city) { mutableStateOf(profile?.city ?: "") }
    var postalCode by rememberSaveable(profile?.postalCode) { mutableStateOf(profile?.postalCode ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showAddAddressDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = encodeCompactImageDataUri(context, uri, maxDim = 280)
            if (encoded != null) {
                onUpdateProfilePhoto(encoded)
            }
        }
    }

    if (showAddAddressDialog) {
        AddAddressDialog(
            defaultName = name,
            defaultPhone = phone,
            onDismiss = { showAddAddressDialog = false },
            onSave = { newAddress ->
                onSaveAddress(newAddress) {
                    showAddAddressDialog = false
                }
            }
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Delete Account?", fontWeight = FontWeight.Bold, color = RongError) },
            text = {
                Text(
                    text = "This permanently removes your profile, saved delivery addresses, wishlist, and cart items from Rong Kart and signs you out.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RongInkSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountDialog = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RongError)
                ) {
                    Text("Delete Permanently")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RongWhite)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Customer Account",
                    style = MaterialTheme.typography.headlineSmall,
                    color = RongInk
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = RongWhite)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = RongBluePrimary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        if (!profile?.photoUrl.isNullOrBlank()) {
                            ProductImage(
                                imageUrl = profile?.photoUrl.orEmpty(),
                                contentDescription = "Profile photo",
                                category = "all",
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = RongOrangeAccent,
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = (name.firstOrNull() ?: 'R').uppercase(),
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = RongWhite
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = RongWhite,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .size(24.dp)
                                .clickable {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("change_profile_photo_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = "Update profile picture",
                                    tint = RongBluePrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = name.ifBlank { "Rong Kart Shopper" },
                            style = MaterialTheme.typography.titleLarge,
                            color = RongWhite
                        )
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodySmall,
                            color = RongWhite.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = RongWhite.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "${profile?.resolvedRole?.title ?: "Customer"} Account",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = RongWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = RongOffWhite),
                    border = BorderStroke(1.dp, RongCardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenOrders)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = RongBluePrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "$ordersCount",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = RongInk
                            )
                            Text(
                                text = "Orders",
                                style = MaterialTheme.typography.bodySmall,
                                color = RongInkMuted
                            )
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = RongOffWhite),
                    border = BorderStroke(1.dp, RongCardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenNotifications)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = RongOrangeAccent
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "$unreadNotifications",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = RongInk
                            )
                            Text(
                                text = "Alerts",
                                style = MaterialTheme.typography.bodySmall,
                                color = RongInkMuted
                            )
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = RongOffWhite),
                    border = BorderStroke(1.dp, RongCardBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = RongOrangeAccent
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "${savedProducts.size}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = RongInk
                            )
                            Text(
                                text = "Saved",
                                style = MaterialTheme.typography.bodySmall,
                                color = RongInkMuted
                            )
                        }
                    }
                }
            }

            if (savedProducts.isNotEmpty()) {
                Column {
                    Text(
                        text = "Saved Wishlist",
                        style = MaterialTheme.typography.titleMedium,
                        color = RongInk
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(savedProducts, key = { it.id }) { product ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = RongWhite),
                                border = BorderStroke(1.dp, RongCardBorder),
                                modifier = Modifier
                                    .width(140.dp)
                                    .clickable { onProductClick(product) }
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    ProductImage(
                                        imageUrl = product.imageUrl,
                                        contentDescription = product.title,
                                        category = product.category,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(92.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = product.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = RongInk,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = formatCurrency(product.price),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = RongBluePrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenSupport,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RongBluePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_support_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SupportAgent,
                    contentDescription = null,
                    tint = RongBluePrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Help Center, Support Tickets & FAQ",
                    color = RongBluePrimary,
                    fontWeight = FontWeight.Bold
                )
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = RongBluePrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Saved Delivery Addresses",
                                style = MaterialTheme.typography.titleMedium,
                                color = RongInk
                            )
                        }
                        TextButton(
                            onClick = { showAddAddressDialog = true },
                            modifier = Modifier.testTag("add_address_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddLocationAlt,
                                contentDescription = null,
                                tint = RongOrangeAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add", color = RongOrangeAccent, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (savedAddresses.isEmpty()) {
                        Text(
                            text = "No extra addresses saved yet. Add Home, Work, or gift delivery addresses for 1-tap checkout.",
                            style = MaterialTheme.typography.bodySmall,
                            color = RongInkMuted
                        )
                    } else {
                        savedAddresses.forEach { saved ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RongOffWhite,
                                border = BorderStroke(1.dp, RongCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = saved.label,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = RongInk
                                            )
                                            if (saved.isDefault) {
                                                Surface(shape = RoundedCornerShape(50), color = RongSuccessContainer) {
                                                    Text(
                                                        text = "Default",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = RongSuccess,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${saved.recipientName} • ${saved.phone}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = RongInkSecondary
                                        )
                                        Text(
                                            text = saved.formattedSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = RongInkMuted
                                        )
                                    }
                                    IconButton(onClick = { onDeleteAddress(saved.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete address",
                                            tint = RongError
                                        )
                                    }
                                }
                            }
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
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = RongBluePrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Profile & Delivery Details",
                            style = MaterialTheme.typography.titleMedium,
                            color = RongInk
                        )
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Default Street Address") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text("City") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = postalCode,
                            onValueChange = { postalCode = it },
                            label = { Text("Postal") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (errorText != null) {
                        Text(
                            text = errorText ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = RongError
                        )
                    }

                    Button(
                        onClick = {
                            when {
                                name.trim().length < 2 -> errorText = "Full name must be at least 2 characters."
                                email.trim().length < 3 -> errorText = "Valid email is required."
                                else -> {
                                    errorText = null
                                    onSaveProfile(name, email, phone, address, city, postalCode)
                                }
                            }
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_account_profile_button")
                    ) {
                        Text(
                            text = if (isSaving) "Saving…" else "Update Profile",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RongOffWhite,
                border = BorderStroke(1.dp, RongCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (copiedUid) "Account ID copied" else "Account Reference ID",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = RongInkSecondary
                        )
                        Text(
                            text = currentUserId,
                            style = MaterialTheme.typography.bodySmall,
                            color = RongInkMuted
                        )
                    }
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(currentUserId))
                            copiedUid = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy Account ID",
                            tint = RongBluePrimary
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RongError),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    tint = RongError,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.sign_out),
                    color = RongError,
                    fontWeight = FontWeight.Bold
                )
            }

            TextButton(
                onClick = { showDeleteAccountDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("delete_account_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    tint = RongError,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Delete Account & Personal Data",
                    color = RongError,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun AddAddressDialog(
    defaultName: String,
    defaultPhone: String,
    onDismiss: () -> Unit,
    onSave: (CustomerAddress) -> Unit
) {
    var label by remember { mutableStateOf("Home") }
    var recipient by remember { mutableStateOf(defaultName) }
    var phone by remember { mutableStateOf(defaultPhone) }
    var street by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var postal by remember { mutableStateOf("") }
    var isDefault by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Delivery Address", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label (Home, Work)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = recipient, onValueChange = { recipient = it }, label = { Text("Recipient Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = street, onValueChange = { street = it }, label = { Text("Street Address") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1.2f))
                    OutlinedTextField(value = postal, onValueChange = { postal = it }, label = { Text("Postal") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isDefault, onCheckedChange = { isDefault = it })
                    Text("Set as default address", style = MaterialTheme.typography.bodySmall)
                }
                if (error != null) {
                    Text(text = error ?: "", color = RongError, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        label.isBlank() -> error = "Label is required"
                        recipient.trim().length < 2 -> error = "Recipient name is required"
                        street.trim().length < 4 -> error = "Street address is required"
                        city.trim().length < 2 -> error = "City is required"
                        else -> {
                            onSave(
                                CustomerAddress(
                                    label = label.trim(),
                                    recipientName = recipient.trim(),
                                    phone = phone.trim(),
                                    streetAddress = street.trim(),
                                    city = city.trim(),
                                    postalCode = postal.trim(),
                                    isDefault = isDefault
                                )
                            )
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary)
            ) {
                Text("Save Address")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
