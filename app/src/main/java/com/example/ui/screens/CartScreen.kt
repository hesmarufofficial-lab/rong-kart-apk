package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.AppSettings
import com.example.core.model.CartItem
import com.example.core.model.CustomerAddress
import com.example.core.model.CustomerProfile
import com.example.data.UiState
import com.example.ui.components.ProductImage
import com.example.ui.components.WhatsAppOrderConfirmDialog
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
import com.example.ui.theme.RongSuccess
import com.example.ui.theme.RongWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    cartState: UiState<List<CartItem>>,
    appliedPromoCode: String,
    freeDeliveryThreshold: Double,
    standardDeliveryFee: Double,
    customerProfile: CustomerProfile?,
    savedAddresses: List<CustomerAddress>,
    fallbackName: String,
    appSettings: AppSettings,
    isBusy: Boolean,
    calculateDiscount: (Double, String) -> Double,
    onUpdateQuantity: (cartItemId: String, nextQuantity: Long) -> Unit,
    onRemoveItem: (cartItemId: String) -> Unit,
    onApplyPromo: (String) -> Unit,
    onCheckoutClick: () -> Unit,
    onOrderCartViaWhatsApp: (
        items: List<CartItem>,
        name: String,
        phone: String,
        address: String,
        city: String,
        postal: String,
        onUrlReady: (String) -> Unit
    ) -> Unit,
    onStartShoppingClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var promoInput by rememberSaveable(appliedPromoCode) { mutableStateOf(appliedPromoCode) }
    var showWhatsAppDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RongWhite)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Shopping Cart",
                    style = MaterialTheme.typography.headlineSmall,
                    color = RongInk
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = RongWhite)
        )

        when (cartState) {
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
                        text = cartState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = RongError,
                        textAlign = TextAlign.Center
                    )
                }
            }

            is UiState.Success -> {
                val items = cartState.data
                if (items.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.widthIn(max = 380.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_empty_cart_1796676624505),
                                contentDescription = "Empty shopping cart",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(210.dp)
                                    .clip(RoundedCornerShape(24.dp))
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.cart_empty_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = RongInk,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.cart_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = RongInkMuted,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(22.dp))
                            Button(
                                onClick = onStartShoppingClick,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("empty_cart_shop_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.cart_start_shopping),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    val subtotal = items.sumOf { it.lineTotal }
                    val threshold = freeDeliveryThreshold.coerceAtLeast(1.0)
                    val deliveryFee = if (subtotal >= freeDeliveryThreshold) 0.0 else standardDeliveryFee
                    val discount = calculateDiscount(subtotal, appliedPromoCode)
                    val total = (subtotal - discount + deliveryFee).coerceAtLeast(0.0)

                    if (showWhatsAppDialog) {
                        WhatsAppOrderConfirmDialog(
                            title = "Order Cart via WhatsApp",
                            itemSummary = "${items.sumOf { it.quantity }} item(s) • Total ${formatCurrency(total)}",
                            customerProfile = customerProfile,
                            savedAddresses = savedAddresses,
                            fallbackName = fallbackName,
                            appSettings = appSettings,
                            isBusy = isBusy,
                            onDismiss = { showWhatsAppDialog = false },
                            onConfirmAndLaunch = { name, phone, address, city, postal ->
                                onOrderCartViaWhatsApp(items, name, phone, address, city, postal) { waUrl ->
                                    showWhatsAppDialog = false
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)))
                                    }
                                }
                            }
                        )
                    }

                    Column(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item(key = "free_shipping_progress") {
                                val progress = (subtotal / threshold).toFloat().coerceIn(0f, 1f)
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = RongBlueContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = if (deliveryFee == 0.0) {
                                                "You unlocked FREE Express Delivery!"
                                            } else {
                                                "Add ${formatCurrency((freeDeliveryThreshold - subtotal).coerceAtLeast(0.0))} more for FREE Express Delivery"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = RongBluePrimary
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            color = if (deliveryFee == 0.0) RongSuccess else RongOrangeAccent,
                                            trackColor = RongWhite,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(50))
                                        )
                                    }
                                }
                            }

                            items(items, key = { it.id }) { cartItem ->
                                CartItemRow(
                                    item = cartItem,
                                    onIncrement = { onUpdateQuantity(cartItem.id, cartItem.quantity + 1L) },
                                    onDecrement = { onUpdateQuantity(cartItem.id, cartItem.quantity - 1L) },
                                    onRemove = { onRemoveItem(cartItem.id) }
                                )
                            }

                            item(key = "promo_box") {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = RongOffWhite),
                                    border = BorderStroke(1.dp, RongCardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocalOffer,
                                                contentDescription = null,
                                                tint = RongOrangeAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Have a promo code?",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = RongInk
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = promoInput,
                                                onValueChange = { promoInput = it },
                                                placeholder = { Text("RONG10 or WELCOME20") },
                                                singleLine = true,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("promo_code_input")
                                            )
                                            Button(
                                                onClick = { onApplyPromo(promoInput) },
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = RongOrangeAccent
                                                ),
                                                modifier = Modifier.height(52.dp)
                                            ) {
                                                Text("Apply", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        if (appliedPromoCode.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Active code: $appliedPromoCode",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = RongSuccess
                                                )
                                                TextButton(onClick = {
                                                    promoInput = ""
                                                    onApplyPromo("")
                                                }) {
                                                    Text("Remove", color = RongError)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Surface(
                            color = RongWhite,
                            shadowElevation = 10.dp,
                            border = BorderStroke(1.dp, RongCardBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp)
                            ) {
                                SummaryLine("Subtotal", formatCurrency(subtotal))
                                if (discount > 0.0) {
                                    SummaryLine(
                                        "Promo Discount ($appliedPromoCode)",
                                        "-${formatCurrency(discount)}",
                                        valueColor = RongSuccess
                                    )
                                }
                                SummaryLine(
                                    "Express Delivery",
                                    if (deliveryFee == 0.0) "FREE" else formatCurrency(deliveryFee),
                                    valueColor = if (deliveryFee == 0.0) RongSuccess else RongInk
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    color = RongCardBorder
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Total",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = RongInkMuted
                                        )
                                        Text(
                                            text = formatCurrency(total),
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = RongBluePrimary
                                        )
                                    }
                                    Button(
                                        onClick = onCheckoutClick,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = RongBluePrimary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                                        modifier = Modifier.testTag("proceed_checkout_button")
                                    ) {
                                        Text(
                                            text = "Checkout (${items.sumOf { it.quantity }})",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { showWhatsAppDialog = true },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, RongSuccess),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("order_cart_whatsapp_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Chat,
                                        contentDescription = null,
                                        tint = RongSuccess,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Order Cart via WhatsApp",
                                        color = RongSuccess,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartItemRow(
    item: CartItem,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = RongWhite),
        border = BorderStroke(1.dp, RongCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cart_item_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProductImage(
                imageUrl = item.productImageUrl,
                contentDescription = item.productTitle,
                category = "all",
                modifier = Modifier
                    .size(82.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.productBrand.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = RongBluePrimary
                        )
                        Text(
                            text = item.productTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = RongInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove ${item.productTitle}",
                            tint = RongInkMuted
                        )
                    }
                }
                if (item.selectedVariant.isNotBlank()) {
                    Text(
                        text = "Option: ${item.selectedVariant}",
                        style = MaterialTheme.typography.bodySmall,
                        color = RongInkMuted
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatCurrency(item.lineTotal),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = RongInk
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RongOffWhite,
                        border = BorderStroke(1.dp, RongCardBorder)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onDecrement,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Decrease quantity",
                                    tint = RongInk,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = item.quantity.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                color = RongInk,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            IconButton(
                                onClick = onIncrement,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Increase quantity",
                                    tint = RongBluePrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = RongInk
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = RongInkSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor
        )
    }
}
