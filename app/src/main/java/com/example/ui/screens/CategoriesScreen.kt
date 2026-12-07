package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.core.model.CategoryEntity
import com.example.core.model.Product
import com.example.core.model.ProductCategory
import com.example.ui.components.ProductCard
import com.example.ui.components.categoryIcon
import com.example.ui.theme.RongBlueContainer
import com.example.ui.theme.RongBluePrimary
import com.example.ui.theme.RongCardBorder
import com.example.ui.theme.RongInk
import com.example.ui.theme.RongInkMuted
import com.example.ui.theme.RongOffWhite
import com.example.ui.theme.RongOrangeAccent
import com.example.ui.theme.RongWhite

private enum class SortOption(val label: String) {
    FEATURED("Featured"),
    PRICE_ASC("Price: Low to High"),
    PRICE_DESC("Price: High to Low"),
    TOP_RATED("Top Rated"),
    NEWEST("New Arrivals")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    allProducts: List<Product>,
    dynamicCategories: List<CategoryEntity>,
    selectedCategorySlug: String,
    wishlistIds: Set<String>,
    onSelectCategorySlug: (String) -> Unit,
    onProductClick: (Product) -> Unit,
    onAddToCart: (Product) -> Unit,
    onToggleWishlist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var sortOption by rememberSaveable { mutableStateOf(SortOption.FEATURED) }
    var selectedSubcategory by rememberSaveable(selectedCategorySlug) { mutableStateOf("") }

    val categoriesList = remember(dynamicCategories) {
        val base = ProductCategory.entries.map { it.id to it.displayName }.toMutableList()
        dynamicCategories.filter { it.active }.forEach { custom ->
            if (base.none { it.first.equals(custom.slug, ignoreCase = true) }) {
                base.add(custom.slug to custom.name)
            }
        }
        base
    }

    val subcategoriesList = remember(selectedCategorySlug, allProducts) {
        val defaults = ProductCategory.fromId(selectedCategorySlug).subcategories
        val dynamicSubs = allProducts
            .filter { selectedCategorySlug == ProductCategory.ALL.id || it.category.equals(selectedCategorySlug, ignoreCase = true) }
            .map { it.subcategory.trim() }
            .filter { it.isNotBlank() }
        (defaults + dynamicSubs).distinct()
    }

    val filtered = allProducts
        .filter { selectedCategorySlug == ProductCategory.ALL.id || it.category.equals(selectedCategorySlug, ignoreCase = true) }
        .filter { selectedSubcategory.isBlank() || it.subcategory.equals(selectedSubcategory, ignoreCase = true) }
        .let { list ->
            when (sortOption) {
                SortOption.FEATURED -> list.sortedByDescending { it.featured }
                SortOption.PRICE_ASC -> list.sortedBy { it.price }
                SortOption.PRICE_DESC -> list.sortedByDescending { it.price }
                SortOption.TOP_RATED -> list.sortedByDescending { it.rating }
                SortOption.NEWEST -> list.sortedByDescending { it.isNewArrival }
            }
        }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RongWhite)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Explore Categories",
                    style = MaterialTheme.typography.headlineSmall,
                    color = RongInk
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = RongWhite)
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val columns = when {
                maxWidth >= 900.dp -> 4
                maxWidth >= 600.dp -> 3
                else -> 2
            }
            val rows = filtered.chunked(columns)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item(key = "category_cards") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(categoriesList, key = { it.first }) { (slug, displayName) ->
                            val isSelected = slug.equals(selectedCategorySlug, ignoreCase = true)
                            val count = if (slug == ProductCategory.ALL.id) {
                                allProducts.size
                            } else {
                                allProducts.count { it.category.equals(slug, ignoreCase = true) }
                            }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) RongBluePrimary else RongOffWhite
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) RongBluePrimary else RongCardBorder
                                ),
                                modifier = Modifier
                                    .width(126.dp)
                                    .clickable {
                                        selectedSubcategory = ""
                                        onSelectCategorySlug(slug)
                                    }
                                    .testTag("cat_directory_$slug")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) RongWhite.copy(alpha = 0.2f) else RongBlueContainer,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = categoryIcon(ProductCategory.fromId(slug)),
                                                contentDescription = null,
                                                tint = if (isSelected) RongWhite else RongBluePrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isSelected) RongWhite else RongInk,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "$count items",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) RongWhite.copy(alpha = 0.8f) else RongInkMuted
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (subcategoriesList.isNotEmpty()) {
                    item(key = "subcategories_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "sub_all") {
                                val allSelected = selectedSubcategory.isBlank()
                                FilterChip(
                                    selected = allSelected,
                                    onClick = { selectedSubcategory = "" },
                                    label = { Text("All Types") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RongBluePrimary,
                                        selectedLabelColor = RongWhite
                                    )
                                )
                            }
                            items(subcategoriesList, key = { "sub_$it" }) { sub ->
                                val active = selectedSubcategory.equals(sub, ignoreCase = true)
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        selectedSubcategory = if (active) "" else sub
                                    },
                                    label = { Text(sub) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RongBluePrimary,
                                        selectedLabelColor = RongWhite
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                item(key = "sort_bar") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = null,
                            tint = RongOrangeAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SortOption.entries, key = { it.name }) { option ->
                                val active = sortOption == option
                                FilterChip(
                                    selected = active,
                                    onClick = { sortOption = option },
                                    label = { Text(option.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RongOrangeAccent,
                                        selectedLabelColor = RongWhite,
                                        containerColor = RongOffWhite,
                                        labelColor = RongInk
                                    )
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                items(rows.size, key = { idx -> "cat_row_$idx" }) { rowIdx ->
                    val rowItems = rows[rowIdx]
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
