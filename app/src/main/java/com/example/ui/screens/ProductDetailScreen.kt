package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.core.model.AppSettings
import com.example.core.model.CartItem
import com.example.core.model.CustomerAddress
import com.example.core.model.CustomerProfile
import com.example.core.model.Product
import com.example.core.model.Review
import com.example.core.whatsapp.WhatsAppOrderFormatter
import com.example.ui.components.ProductCard
import com.example.ui.components.ProductImage
import com.example.ui.components.WhatsAppOrderConfirmDialog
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
import com.example.ui.theme.RongStarGold
import com.example.ui.theme.RongSuccess
import com.example.ui.theme.RongSuccessContainer
import com.example.ui.theme.RongWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductDetailScreen(
    product: Product,
    relatedProducts: List<Product>,
    wishlistIds: Set<String>,
    isWishlisted: Boolean,
    isStockAlertSubscribed: Boolean,
    reviews: List<Review>,
    customerProfile: CustomerProfile?,
    savedAddresses: List<CustomerAddress>,
    fallbackName: String,
    fallbackEmail: String,
    appSettings: AppSettings,
    isBusy: Boolean,
    onObserveReviews: (String) -> Unit,
    onProductViewed: (Product) -> Unit,
    onSubscribeStockAlert: (Product, String) -> Unit,
    onSubmitReview: (rating: Int, comment: String, onClear: () -> Unit) -> Unit,
    onBack: () -> Unit,
    onToggleWishlist: (String) -> Unit,
    onRelatedProductClick: (Product) -> Unit,
    onAddToCart: (variant: String, quantity: Long) -> Unit,
    onQuickAddRelated: (Product) -> Unit,
    onBuyNow: (variant: String, quantity: Long) -> Unit,
    onOrderViaWhatsApp: (
        items: List<CartItem>,
        name: String,
        phone: String,
        address: String,
        city: String,
        postal: String,
        onUrlReady: (String) -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LaunchedEffect(product.id) {
        onObserveReviews(product.id)
        onProductViewed(product)
    }

    var selectedVariant by rememberSaveable(product.id) {
        mutableStateOf(product.variants.firstOrNull() ?: "Standard")
    }
    var quantity by rememberSaveable(product.id) { mutableLongStateOf(1L) }
    var reviewRating by rememberSaveable(product.id) { mutableIntStateOf(5) }
    var reviewComment by rememberSaveable(product.id) { mutableStateOf("") }
    var reviewError by remember { mutableStateOf<String?>(null) }
    var showWhatsAppDialog by remember { mutableStateOf(false) }

    val gallery = remember(product.id, product.imageUrl, product.imageUrls) {
        product.galleryImages.ifEmpty { listOf(product.imageUrl) }
    }
    val pagerState = rememberPagerState(pageCount = { gallery.size })

    val liveAverageRating = if (reviews.isNotEmpty()) {
        val avg = reviews.map { it.rating.toDouble() }.average()
        String.format(java.util.Locale.US, "%.1f", avg)
    } else {
        product.rating.toString()
    }
    val totalReviewsDisplay = product.reviewCount + reviews.size

    if (showWhatsAppDialog) {
        val singleItem = CartItem(
            id = "",
            userId = customerProfile?.userId ?: "",
            productId = product.id,
            productTitle = product.title,
            productBrand = product.brand,
            productImageUrl = product.galleryImages.firstOrNull() ?: product.imageUrl,
            unitPrice = product.price,
            selectedVariant = selectedVariant,
            quantity = quantity
        )
        WhatsAppOrderConfirmDialog(
            title = "Order via WhatsApp",
            itemSummary = "${quantity}x ${product.title} ($selectedVariant) — ${formatCurrency(product.price * quantity)}",
            customerProfile = customerProfile,
            savedAddresses = savedAddresses,
            fallbackName = fallbackName,
            appSettings = appSettings,
            isBusy = isBusy,
            onDismiss = { showWhatsAppDialog = false },
            onConfirmAndLaunch = { name, phone, address, city, postal ->
                onOrderViaWhatsApp(
                    listOf(singleItem),
                    name,
                    phone,
                    address,
                    city,
                    postal
                ) { url ->
                    showWhatsAppDialog = false
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = RongWhite,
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
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onAddToCart(selectedVariant, quantity) },
                        enabled = product.inStock,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, if (product.inStock) RongBluePrimary else RongCardBorder),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_add_to_cart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingCart,
                            contentDescription = null,
                            tint = if (product.inStock) RongBluePrimary else RongInkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (product.inStock) "Add to Cart" else "Out of Stock",
                            color = if (product.inStock) RongBluePrimary else RongInkMuted,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = { onBuyNow(selectedVariant, quantity) },
                        enabled = product.inStock,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RongOrangeAccent,
                            contentColor = RongWhite
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_buy_now_button")
                    ) {
                        Text(
                            text = "Buy • ${formatCurrency(product.price * quantity)}",
                            fontWeight = FontWeight.Bold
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
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.1f)
                    .background(RongOffWhite)
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    ProductImage(
                        imageUrl = gallery[page],
                        contentDescription = "${product.title} photo ${page + 1}",
                        category = product.category,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (gallery.size > 1) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                            .clip(RoundedCornerShape(50))
                            .background(RongWhite.copy(alpha = 0.85f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        repeat(gallery.size) { index ->
                            val selected = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(if (selected) 18.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) RongOrangeAccent else RongInkMuted.copy(alpha = 0.4f))
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = CircleShape,
                        color = RongWhite.copy(alpha = 0.92f),
                        shadowElevation = 3.dp,
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = RongInk
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = RongWhite.copy(alpha = 0.92f),
                        shadowElevation = 3.dp,
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = { onToggleWishlist(product.id) },
                            modifier = Modifier.testTag("detail_wishlist_button")
                        ) {
                            Icon(
                                imageVector = if (isWishlisted) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Toggle wishlist",
                                tint = if (isWishlisted) RongOrangeAccent else RongInk
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = RongBlueContainer
                        ) {
                            Text(
                                text = product.brand.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = RongBlueDeep,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (product.subcategory.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = RongOffWhite,
                                border = BorderStroke(1.dp, RongCardBorder)
                            ) {
                                Text(
                                    text = product.subcategory,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RongInkSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (product.inStock) RongSuccessContainer else RongErrorContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (product.inStock) RongSuccess else RongError,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (product.inStock) "In Stock (${product.stockCount})" else "Out of Stock",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (product.inStock) RongSuccess else RongError
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "SKU: ${product.effectiveSku}",
                    style = MaterialTheme.typography.labelSmall,
                    color = RongInkMuted
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = product.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = RongInk
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = RongStarGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = liveAverageRating,
                        style = MaterialTheme.typography.titleSmall,
                        color = RongInk
                    )
                    Text(
                        text = " ($totalReviewsDisplay verified reviews)",
                        style = MaterialTheme.typography.bodySmall,
                        color = RongInkMuted
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = formatCurrency(product.price),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = RongBluePrimary
                    )
                    if (product.originalPrice > product.price) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = formatCurrency(product.originalPrice),
                            style = MaterialTheme.typography.titleMedium.copy(
                                textDecoration = TextDecoration.LineThrough
                            ),
                            color = RongInkMuted
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = RongOrangeContainer
                        ) {
                            Text(
                                text = "SAVE ${product.discountPercent}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = RongOrangeAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (!product.inStock) {
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = { onSubscribeStockAlert(product, customerProfile?.email ?: fallbackEmail) },
                        enabled = !isBusy && !isStockAlertSubscribed,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, RongOrangeAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("notify_stock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = RongOrangeAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isStockAlertSubscribed) {
                                "Back-in-Stock Alert Active"
                            } else {
                                "Notify Me When Back in Stock"
                            },
                            color = RongOrangeAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (product.variants.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "Select Option",
                        style = MaterialTheme.typography.titleSmall,
                        color = RongInk
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        product.variants.forEach { variant ->
                            val selected = variant == selectedVariant
                            FilterChip(
                                selected = selected,
                                onClick = { selectedVariant = variant },
                                label = { Text(variant) },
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

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quantity",
                        style = MaterialTheme.typography.titleSmall,
                        color = RongInk
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = RongOffWhite,
                        border = BorderStroke(1.dp, RongCardBorder)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (quantity > 1L) quantity-- },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Decrease quantity",
                                    tint = RongInk
                                )
                            }
                            Text(
                                text = quantity.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                color = RongInk,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            IconButton(
                                onClick = { if (quantity < 99L) quantity++ },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Increase quantity",
                                    tint = RongBluePrimary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = { showWhatsAppDialog = true },
                    enabled = product.inStock && !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, if (product.inStock) RongSuccess else RongCardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("detail_whatsapp_order_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Chat,
                        contentDescription = null,
                        tint = if (product.inStock) RongSuccess else RongInkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Order via WhatsApp (${formatCurrency(product.price * quantity)})",
                        color = if (product.inStock) RongSuccess else RongInkMuted,
                        fontWeight = FontWeight.Bold
                    )
                }

                TextButton(
                    onClick = {
                        val url = WhatsAppOrderFormatter.buildSupportChatUrl(
                            shopWhatsAppNumber = appSettings.whatsappNumber,
                            customerName = customerProfile?.displayName?.ifBlank { fallbackName } ?: fallbackName
                        )
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = "Ask Store Question on WhatsApp",
                        color = RongBluePrimary,
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = RongCardBorder)
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "About this item",
                    style = MaterialTheme.typography.titleMedium,
                    color = RongInk
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = RongInkSecondary
                )

                if (product.specs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        product.specs.forEach { spec ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = RongOffWhite,
                                border = BorderStroke(1.dp, RongCardBorder)
                            ) {
                                Text(
                                    text = spec,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RongInk,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RongOffWhite,
                    border = BorderStroke(1.dp, RongCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocalShipping,
                                contentDescription = null,
                                tint = RongBluePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Cash on Delivery & express doorstep tracking",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RongInk
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = RongOrangeAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = appSettings.returnPolicyText.ifBlank {
                                    "100% Authentic guarantee • 30-day easy returns"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = RongInk
                            )
                        }
                    }
                }

                if (relatedProducts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        text = "Related Products",
                        style = MaterialTheme.typography.titleMedium,
                        color = RongInk
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(relatedProducts, key = { "rel_${it.id}" }) { rel ->
                            ProductCard(
                                product = rel,
                                isWishlisted = wishlistIds.contains(rel.id),
                                onProductClick = { onRelatedProductClick(rel) },
                                onAddToCartClick = { onQuickAddRelated(rel) },
                                onToggleWishlist = { onToggleWishlist(rel.id) },
                                modifier = Modifier.width(168.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))
                HorizontalDivider(color = RongCardBorder)
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Ratings & Customer Reviews (${reviews.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = RongInk
                )
                Spacer(modifier = Modifier.height(10.dp))

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = RongOffWhite),
                    border = BorderStroke(1.dp, RongCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Write a Review",
                            style = MaterialTheme.typography.titleSmall,
                            color = RongInk
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Rating:",
                                style = MaterialTheme.typography.bodySmall,
                                color = RongInkSecondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            (1..5).forEach { star ->
                                Icon(
                                    imageVector = if (star <= reviewRating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "Rate $star stars",
                                    tint = if (star <= reviewRating) RongStarGold else RongInkMuted,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clickable { reviewRating = star }
                                        .padding(2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = reviewComment,
                            onValueChange = { reviewComment = it },
                            placeholder = { Text("Share your experience with quality, fit, or delivery…") },
                            minLines = 2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("review_comment_input")
                        )
                        if (reviewError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = reviewError ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = RongError
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (reviewComment.trim().length < 2) {
                                    reviewError = "Please write at least 2 characters."
                                } else {
                                    reviewError = null
                                    onSubmitReview(reviewRating, reviewComment) {
                                        reviewComment = ""
                                        reviewRating = 5
                                    }
                                }
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary),
                            modifier = Modifier.testTag("submit_review_button")
                        ) {
                            Text("Publish Review", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (reviews.isEmpty()) {
                    Text(
                        text = "No customer reviews yet. Be the first to review this item!",
                        style = MaterialTheme.typography.bodySmall,
                        color = RongInkMuted
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        reviews.forEach { rev ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = RongWhite),
                                border = BorderStroke(1.dp, RongCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = rev.authorName.ifBlank { "Verified Shopper" },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = RongInk
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            repeat(rev.rating.toInt().coerceIn(1, 5)) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Star,
                                                    contentDescription = null,
                                                    tint = RongStarGold,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = rev.comment,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = RongInkSecondary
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
