package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.example.core.model.CategoryEntity
import com.example.core.model.Product
import com.example.core.model.ProductCategory
import com.example.core.model.PromoBanner
import com.example.ui.components.CategoryChipRow
import com.example.ui.components.ProductCard
import com.example.ui.components.PromoBannerCarousel
import com.example.ui.components.RongKartTopHeader
import com.example.ui.theme.RongBlueContainer
import com.example.ui.theme.RongBlueDeep
import com.example.ui.theme.RongBluePrimary
import com.example.ui.theme.RongCardBorder
import com.example.ui.theme.RongInk
import com.example.ui.theme.RongInkMuted
import com.example.ui.theme.RongOffWhite
import com.example.ui.theme.RongOrangeAccent
import com.example.ui.theme.RongOrangeContainer
import com.example.ui.theme.RongWhite
import com.example.ui.viewmodel.CatalogSortOption
import com.example.ui.viewmodel.PriceFilterRange

@Composable
fun HomeScreen(
    customerFirstName: String,
    cartCount: Int,
    unreadNotifications: Int,
    appSettings: AppSettings,
    searchQuery: String,
    searchSuggestions: List<String>,
    selectedCategorySlug: String,
    selectedBrand: String,
    availableBrands: List<String>,
    priceFilter: PriceFilterRange,
    sortOption: CatalogSortOption,
    dynamicCategories: List<CategoryEntity>,
    banners: List<PromoBanner>,
    products: List<Product>,
    allProducts: List<Product>,
    recentlyViewedProducts: List<Product>,
    wishlistIds: Set<String>,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategorySlug: (String) -> Unit,
    onSelectBrand: (String) -> Unit,
    onSelectPriceFilter: (PriceFilterRange) -> Unit,
    onSelectSortOption: (CatalogSortOption) -> Unit,
    onResetFilters: () -> Unit,
    onBannerClick: (PromoBanner) -> Unit,
    onProductClick: (Product) -> Unit,
    onAddToCart: (Product) -> Unit,
    onToggleWishlist: (String) -> Unit,
    onNotificationsClick: () -> Unit,
    onCartClick: () -> Unit,
    onViewAllCategories: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showFiltersBar by rememberSaveable { mutableStateOf(false) }

    val hasActiveFilter = searchQuery.isNotBlank() ||
        selectedCategorySlug != ProductCategory.ALL.id ||
        selectedBrand.isNotBlank() ||
        priceFilter != PriceFilterRange.ALL

    val flashSales = allProducts.filter { it.isFlashSale }
    val specialOffers = allProducts.filter { it.isSpecialOffer }
    val bestSellers = allProducts.filter { it.isBestSeller }
    val newArrivals = allProducts.filter { it.isNewArrival }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(RongWhite)
    ) {
        val columns = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }
        val chunkedProducts = products.chunked(columns)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item(key = "header") {
                RongKartTopHeader(
                    customerFirstName = customerFirstName,
                    cartCount = cartCount,
                    unreadNotifications = unreadNotifications,
                    freeThreshold = appSettings.freeDeliveryThreshold,
                    onNotificationsClick = onNotificationsClick,
                    onCartClick = onCartClick
                )
            }

            if (appSettings.supportBanner.isNotBlank()) {
                item(key = "support_banner") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RongBlueContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalShipping,
                                contentDescription = null,
                                tint = RongBluePrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = appSettings.supportBanner,
                                style = MaterialTheme.typography.labelMedium,
                                color = RongBlueDeep
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            item(key = "search_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = RongInkMuted
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search products",
                                tint = RongBluePrimary
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.testTag("clear_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search",
                                        tint = RongInkMuted
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RongOffWhite,
                            unfocusedContainerColor = RongOffWhite,
                            focusedBorderColor = RongBluePrimary,
                            unfocusedBorderColor = RongCardBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_search_input")
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (showFiltersBar || selectedBrand.isNotBlank() || priceFilter != PriceFilterRange.ALL) {
                            RongBluePrimary
                        } else {
                            RongOffWhite
                        },
                        modifier = Modifier
                            .size(54.dp)
                            .clickable { showFiltersBar = !showFiltersBar }
                            .testTag("toggle_filters_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = "Toggle brand & price filters",
                            tint = if (showFiltersBar || selectedBrand.isNotBlank() || priceFilter != PriceFilterRange.ALL) {
                                RongWhite
                            } else {
                                RongBluePrimary
                            },
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                if (searchSuggestions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(searchSuggestions, key = { "sug_$it" }) { suggestion ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = RongOffWhite,
                                modifier = Modifier.clickable { onSearchQueryChange(suggestion) }
                            ) {
                                Text(
                                    text = suggestion,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RongBlueDeep,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (showFiltersBar) {
                item(key = "advanced_filters") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (availableBrands.isNotEmpty()) {
                            Text(
                                text = "Filter by Brand",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = RongInk,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(availableBrands, key = { "brand_$it" }) { brand ->
                                    FilterChip(
                                        selected = selectedBrand.equals(brand, ignoreCase = true),
                                        onClick = { onSelectBrand(brand) },
                                        label = { Text(brand) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = RongBluePrimary,
                                            selectedLabelColor = RongWhite
                                        )
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Price Range & Sorting",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = RongInk,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(PriceFilterRange.entries, key = { "price_${it.name}" }) { range ->
                                FilterChip(
                                    selected = priceFilter == range,
                                    onClick = { onSelectPriceFilter(range) },
                                    label = { Text(range.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RongOrangeAccent,
                                        selectedLabelColor = RongWhite
                                    )
                                )
                            }
                            items(CatalogSortOption.entries, key = { "sort_${it.name}" }) { option ->
                                FilterChip(
                                    selected = sortOption == option,
                                    onClick = { onSelectSortOption(option) },
                                    label = { Text(option.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RongBluePrimary,
                                        selectedLabelColor = RongWhite
                                    )
                                )
                            }
                        }
                    }
                }
            }

            if (searchQuery.isBlank()) {
                item(key = "promo_banners") {
                    PromoBannerCarousel(
                        banners = banners,
                        onBannerClick = onBannerClick
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            item(key = "categories") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Categories",
                        style = MaterialTheme.typography.titleLarge,
                        color = RongInk
                    )
                    TextButton(onClick = onViewAllCategories) {
                        Text(
                            text = "Browse All",
                            color = RongBluePrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                CategoryChipRow(
                    selectedCategorySlug = selectedCategorySlug,
                    dynamicCategories = dynamicCategories,
                    onSelectCategorySlug = onSelectCategorySlug
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (!hasActiveFilter) {
                if (flashSales.isNotEmpty()) {
                    item(key = "shelf_flash_sales") {
                        ProductShelfSection(
                            title = "Flash Sales",
                            badgeText = "HOT",
                            badgeIcon = Icons.Rounded.FlashOn,
                            products = flashSales,
                            wishlistIds = wishlistIds,
                            onProductClick = onProductClick,
                            onAddToCart = onAddToCart,
                            onToggleWishlist = onToggleWishlist
                        )
                    }
                }

                if (bestSellers.isNotEmpty()) {
                    item(key = "shelf_best_sellers") {
                        ProductShelfSection(
                            title = "Best Sellers",
                            badgeText = "TOP",
                            badgeIcon = Icons.Rounded.TrendingUp,
                            products = bestSellers,
                            wishlistIds = wishlistIds,
                            onProductClick = onProductClick,
                            onAddToCart = onAddToCart,
                            onToggleWishlist = onToggleWishlist
                        )
                    }
                }

                if (specialOffers.isNotEmpty()) {
                    item(key = "shelf_special_offers") {
                        ProductShelfSection(
                            title = "Special Offers",
                            badgeText = "DEALS",
                            badgeIcon = Icons.Rounded.LocalOffer,
                            products = specialOffers,
                            wishlistIds = wishlistIds,
                            onProductClick = onProductClick,
                            onAddToCart = onAddToCart,
                            onToggleWishlist = onToggleWishlist
                        )
                    }
                }

                if (newArrivals.isNotEmpty()) {
                    item(key = "shelf_new_arrivals") {
                        ProductShelfSection(
                            title = "New Arrivals",
                            badgeText = "NEW",
                            badgeIcon = Icons.Rounded.AutoAwesome,
                            products = newArrivals,
                            wishlistIds = wishlistIds,
                            onProductClick = onProductClick,
                            onAddToCart = onAddToCart,
                            onToggleWishlist = onToggleWishlist
                        )
                    }
                }

                if (recentlyViewedProducts.isNotEmpty()) {
                    item(key = "shelf_recently_viewed") {
                        ProductShelfSection(
                            title = "Recently Viewed",
                            badgeText = "RECENT",
                            badgeIcon = Icons.Rounded.History,
                            products = recentlyViewedProducts,
                            wishlistIds = wishlistIds,
                            onProductClick = onProductClick,
                            onAddToCart = onAddToCart,
                            onToggleWishlist = onToggleWishlist
                        )
                    }
                }
            }

            item(key = "catalog_heading") {
                val categoryTitle = dynamicCategories.firstOrNull { it.slug.equals(selectedCategorySlug, ignoreCase = true) }?.name
                    ?: ProductCategory.fromId(selectedCategorySlug).displayName
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            selectedBrand.isNotBlank() -> "$selectedBrand Collection"
                            selectedCategorySlug != ProductCategory.ALL.id -> categoryTitle
                            else -> "Recommended for You"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = RongInk
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (hasActiveFilter) {
                            TextButton(onClick = onResetFilters) {
                                Text("Reset", color = RongOrangeAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            text = "${products.size} items",
                            style = MaterialTheme.typography.labelMedium,
                            color = RongInkMuted
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (products.isEmpty()) {
                item(key = "empty_search") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SearchOff,
                            contentDescription = null,
                            tint = RongBluePrimary.copy(alpha = 0.5f),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No matching products",
                            style = MaterialTheme.typography.titleMedium,
                            color = RongInk
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Try a different keyword or reset the active filters.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = RongInkMuted
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        TextButton(onClick = onResetFilters) {
                            Text("Reset Filters", color = RongBluePrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                items(chunkedProducts.size, key = { idx -> "row_$idx" }) { rowIdx ->
                    val rowItems = chunkedProducts[rowIdx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (colIdx in 0 until columns) {
                            val item = rowItems.getOrNull(colIdx)
                            if (item != null) {
                                ProductCard(
                                    product = item,
                                    isWishlisted = wishlistIds.contains(item.id),
                                    onProductClick = { onProductClick(item) },
                                    onAddToCartClick = { onAddToCart(item) },
                                    onToggleWishlist = { onToggleWishlist(item.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductShelfSection(
    title: String,
    badgeText: String,
    badgeIcon: androidx.compose.ui.graphics.vector.ImageVector,
    products: List<Product>,
    wishlistIds: Set<String>,
    onProductClick: (Product) -> Unit,
    onAddToCart: (Product) -> Unit,
    onToggleWishlist: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = RongInk
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = RongOrangeContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = RongOrangeAccent,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = RongOrangeAccent
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(products, key = { "${title}_${it.id}" }) { product ->
                ProductCard(
                    product = product,
                    isWishlisted = wishlistIds.contains(product.id),
                    onProductClick = { onProductClick(product) },
                    onAddToCartClick = { onAddToCart(product) },
                    onToggleWishlist = { onToggleWishlist(product.id) },
                    modifier = Modifier.width(174.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
    }
}
