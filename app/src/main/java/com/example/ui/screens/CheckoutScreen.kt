package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.AppSettings
import com.example.core.model.CartItem
import com.example.core.model.CustomerAddress
import com.example.core.model.CustomerProfile
import com.example.core.model.PaymentMethod
import com.example.ui.components.formatCurrency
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    cartItems: List<CartItem>,
    customerProfile: CustomerProfile?,
    savedAddresses: List<CustomerAddress>,
    fallbackName: String,
    appliedPromoCode: String,
    appSettings: AppSettings,
    calculateDiscount: (Double, String) -> Double,
    isPlacingOrder: Boolean,
    onBack: () -> Unit,
    onPlaceOrder: (
        shippingName: String,
        shippingPhone: String,
        shippingAddress: String,
        shippingCity: String,
        shippingPostalCode: String,
        paymentMethod: PaymentMethod
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val defaultAddr = remember(savedAddresses, customerProfile) {
        savedAddresses.firstOrNull { it.isDefault } ?: savedAddresses.firstOrNull()
    }
    var recipientName by rememberSaveable(defaultAddr?.recipientName, customerProfile?.displayName) {
        mutableStateOf(
            defaultAddr?.recipientName?.ifBlank { null }
                ?: customerProfile?.displayName?.ifBlank { fallbackName }
                ?: fallbackName
        )
    }
    var phone by rememberSaveable(defaultAddr?.phone, customerProfile?.phone) {
        mutableStateOf(defaultAddr?.phone?.ifBlank { null } ?: customerProfile?.phone ?: "")
    }
    var address by rememberSaveable(defaultAddr?.streetAddress, customerProfile?.defaultAddress) {
        mutableStateOf(defaultAddr?.streetAddress?.ifBlank { null } ?: customerProfile?.defaultAddress ?: "")
    }
    var city by rememberSaveable(defaultAddr?.city, customerProfile?.city) {
        mutableStateOf(defaultAddr?.city?.ifBlank { null } ?: customerProfile?.city ?: "")
    }
    var postalCode by rememberSaveable(defaultAddr?.postalCode, customerProfile?.postalCode) {
        mutableStateOf(defaultAddr?.postalCode?.ifBlank { null } ?: customerProfile?.postalCode ?: "")
    }
    var selectedPayment by rememberSaveable { mutableStateOf(PaymentMethod.COD) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val subtotal = cartItems.sumOf { it.lineTotal }
    val deliveryFee = if (subtotal >= appSettings.freeDeliveryThreshold) 0.0 else appSettings.standardDeliveryFee
    val discount = calculateDiscount(subtotal, appliedPromoCode)
    val totalAmount = (subtotal - discount + deliveryFee).coerceAtLeast(0.0)
    val checkoutBlocked = appSettings.maintenanceMode || !appSettings.codEnabled || !appSettings.serviceAvailable
    val cityServiceable = appSettings.isCityServiceable(city)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = RongWhite,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.checkout_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = RongInk
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("checkout_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to cart",
                            tint = RongInk
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = RongWhite)
            )
        },
        bottomBar = {
            Surface(
                color = RongWhite,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, RongCardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Payable on Delivery",
                            style = MaterialTheme.typography.labelMedium,
                            color = RongInkMuted
                        )
                        Text(
                            text = formatCurrency(totalAmount),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = RongBluePrimary
                        )
                    }

                    Button(
                        onClick = {
                            when {
                                checkoutBlocked -> validationError = "Checkout is temporarily paused by store settings."
                                selectedPayment != PaymentMethod.COD -> validationError = "Online payment requires live gateway keys. Please choose Cash on Delivery."
                                cartItems.isEmpty() -> validationError = "Your cart is empty."
                                recipientName.trim().length < 2 -> validationError = "Recipient name must be at least 2 characters."
                                phone.trim().length < 5 -> validationError = "Please enter a valid contact phone number."
                                address.trim().length < 5 -> validationError = "Please enter a complete street address."
                                city.trim().length < 2 -> validationError = "Please enter your city."
                                else -> {
                                    validationError = null
                                    onPlaceOrder(recipientName, phone, address, city, postalCode, selectedPayment)
                                }
                            }
                        },
                        enabled = !isPlacingOrder && cartItems.isNotEmpty() && !checkoutBlocked,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RongOrangeAccent,
                            contentColor = RongWhite
                        ),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("place_order_button")
                    ) {
                        if (isPlacingOrder) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = RongWhite,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = if (isPlacingOrder) "Confirming…" else stringResource(R.string.checkout_place_order),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (checkoutBlocked) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RongErrorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when {
                            appSettings.maintenanceMode -> "Store is currently in maintenance mode. Checkout is temporarily paused."
                            !appSettings.serviceAvailable -> "Delivery dispatch service is temporarily paused by Store Admin."
                            else -> "Cash on Delivery is currently disabled by store settings."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = RongError,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = RongWhite),
                border = BorderStroke(1.dp, RongCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = RongBluePrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Delivery Address",
                            style = MaterialTheme.typography.titleMedium,
                            color = RongInk
                        )
                    }

                    if (savedAddresses.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Saved Addresses",
                            style = MaterialTheme.typography.labelSmall,
                            color = RongInkMuted
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            savedAddresses.forEach { saved ->
                                val selected = address == saved.streetAddress && city == saved.city
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        recipientName = saved.recipientName
                                        phone = saved.phone
                                        address = saved.streetAddress
                                        city = saved.city
                                        postalCode = saved.postalCode
                                    },
                                    label = { Text(saved.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RongBluePrimary,
                                        selectedLabelColor = RongWhite
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = recipientName,
                        onValueChange = { recipientName = it },
                        label = { Text("Recipient Full Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_name_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number") },
                        placeholder = { Text("+1 555 234 5678") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_phone_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Street Address & Apt") },
                        placeholder = { Text("42 Market Street, Apt 8B") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_address_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text("City") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("checkout_city_input")
                        )
                        OutlinedTextField(
                            value = postalCode,
                            onValueChange = { postalCode = it },
                            label = { Text("Postal Code") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("checkout_postal_input")
                        )
                    }
                    if (city.isNotBlank() && !cityServiceable) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = RongOrangeContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Zone notice: Standard zones are ${appSettings.deliveryAreas.joinToString()}. Store Admin will confirm delivery coverage for $city.",
                                style = MaterialTheme.typography.bodySmall,
                                color = RongOrangeAccent,
                                modifier = Modifier.padding(10.dp)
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
                        text = "Payment Method",
                        style = MaterialTheme.typography.titleMedium,
                        color = RongInk
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    PaymentMethod.entries.forEach { method ->
                        val isCodActive = method == PaymentMethod.COD && appSettings.codEnabled
                        val selected = selectedPayment == method && isCodActive
                        val icon = when (method) {
                            PaymentMethod.COD -> Icons.Rounded.Payments
                            PaymentMethod.ONLINE -> Icons.Rounded.CreditCard
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                !isCodActive -> RongOffWhite.copy(alpha = 0.7f)
                                selected -> RongBlueContainer
                                else -> RongOffWhite
                            },
                            border = BorderStroke(
                                1.5.dp,
                                if (selected) RongBluePrimary else RongCardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable(enabled = isCodActive) { selectedPayment = method }
                                .testTag("payment_option_${method.code}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) RongBluePrimary else RongInkMuted
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = method.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isCodActive) RongInk else RongInkMuted
                                        )
                                        if (method == PaymentMethod.ONLINE) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = RongOrangeContainer
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.LockClock,
                                                        contentDescription = null,
                                                        tint = RongOrangeAccent,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        text = "GATEWAY READY",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = RongOrangeAccent
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = method.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RongInkMuted
                                    )
                                }
                                RadioButton(
                                    selected = selected,
                                    enabled = isCodActive,
                                    onClick = { if (isCodActive) selectedPayment = method },
                                    colors = RadioButtonDefaults.colors(selectedColor = RongBluePrimary)
                                )
                            }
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
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Order Summary (${cartItems.sumOf { it.quantity }} items)",
                        style = MaterialTheme.typography.titleMedium,
                        color = RongInk
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    cartItems.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${item.quantity}x ${item.productTitle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = RongInkSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = formatCurrency(item.lineTotal),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = RongInk
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = RongCardBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Delivery", style = MaterialTheme.typography.bodyMedium, color = RongInkSecondary)
                        Text(
                            text = if (deliveryFee == 0.0) "FREE" else formatCurrency(deliveryFee),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (deliveryFee == 0.0) RongSuccess else RongInk
                        )
                    }
                    if (discount > 0.0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Promo ($appliedPromoCode)", style = MaterialTheme.typography.bodyMedium, color = RongSuccess)
                            Text(
                                text = "-${formatCurrency(discount)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = RongSuccess
                            )
                        }
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RongError
                )
            }
        }
    }
}
