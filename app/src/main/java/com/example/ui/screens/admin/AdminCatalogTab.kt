package com.example.ui.screens.admin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import com.example.core.model.BrandEntity
import com.example.core.model.CategoryEntity
import com.example.core.model.InventoryItem
import com.example.core.model.Product
import com.example.core.model.ProductCategory
import com.example.core.model.PromotionItem
import com.example.ui.components.ProductImage
import com.example.ui.components.formatCurrency
import com.example.ui.theme.RongBlueContainer
import com.example.ui.theme.RongBluePrimary
import com.example.ui.theme.RongCardBorder
import com.example.ui.theme.RongError
import com.example.ui.theme.RongErrorContainer
import com.example.ui.theme.RongInk
import com.example.ui.theme.RongInkMuted
import com.example.ui.theme.RongOffWhite
import com.example.ui.theme.RongOrangeAccent
import com.example.ui.theme.RongSuccess
import com.example.ui.theme.RongWhite
import java.io.ByteArrayOutputStream

@Composable
fun AdminCatalogTab(
    products: List<Product>,
    categories: List<CategoryEntity>,
    brands: List<BrandEntity>,
    inventory: List<InventoryItem>,
    promotions: List<PromotionItem>,
    isBusy: Boolean,
    onSyncStarterCatalog: () -> Unit,
    onUpsertProduct: (
        productId: String?,
        title: String,
        brand: String,
        category: String,
        subcategory: String,
        sku: String,
        description: String,
        price: Double,
        originalPrice: Double,
        stockCount: Long,
        available: Boolean,
        imageUrls: List<String>,
        badge: String,
        variants: List<String>,
        featured: Boolean,
        isBestSeller: Boolean,
        isNewArrival: Boolean,
        isFlashSale: Boolean,
        isSpecialOffer: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onUpdateStock: (productId: String, title: String, newStock: Long) -> Unit,
    onUpsertCategory: (name: String, slug: String, sortOrder: Long) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onUpsertBrand: (name: String, slug: String) -> Unit,
    onDeleteBrand: (String) -> Unit,
    onUpsertPromotion: (code: String, title: String, subtitle: String, discountPercent: Long, minSubtotal: Double, active: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var section by rememberSaveable { mutableIntStateOf(0) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showProductDialog by remember { mutableStateOf(false) }

    if (showProductDialog) {
        ProductEditorDialog(
            existing = editingProduct,
            categories = categories,
            onDismiss = { showProductDialog = false },
            onSave = { id, title, brand, cat, subcat, sku, desc, price, origPrice, stock, avail, imgs, badge, vars, feat, best, newest, flash, offer ->
                onUpsertProduct(
                    id, title, brand, cat, subcat, sku, desc, price, origPrice,
                    stock, avail, imgs, badge, vars, feat, best, newest, flash, offer
                ) {
                    showProductDialog = false
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(RongWhite),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "catalog_subtabs") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Catalog & Inventory", style = MaterialTheme.typography.titleLarge, color = RongInk)
                if (products.isEmpty()) {
                    OutlinedButton(onClick = onSyncStarterCatalog, enabled = !isBusy) {
                        Text("Sync Starter")
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val tabs = listOf(
                    "Products (${products.size})",
                    "Inventory",
                    "Categories",
                    "Brands (${brands.size})",
                    "Discounts"
                )
                items(tabs.size) { idx ->
                    FilterChip(
                        selected = section == idx,
                        onClick = { section = idx },
                        label = { Text(tabs[idx]) }
                    )
                }
            }
        }

        when (section) {
            0 -> {
                item(key = "add_product_cta") {
                    Button(
                        onClick = {
                            editingProduct = null
                            showProductDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_add_product_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add New Product (Multi-Image)", fontWeight = FontWeight.Bold)
                    }
                }
                items(products, key = { it.id }) { prod ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = RongWhite),
                        border = BorderStroke(1.dp, RongCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProductImage(
                                imageUrl = prod.galleryImages.firstOrNull() ?: prod.imageUrl,
                                contentDescription = prod.title,
                                category = prod.category,
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prod.title, style = MaterialTheme.typography.titleSmall, color = RongInk)
                                Text(
                                    "${prod.effectiveSku} • ${formatCurrency(prod.price)} • Stock: ${prod.stockCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RongInkMuted
                                )
                            }
                            IconButton(onClick = {
                                editingProduct = prod
                                showProductDialog = true
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit product", tint = RongBluePrimary)
                            }
                            IconButton(onClick = { onDeleteProduct(prod.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete product", tint = RongError)
                            }
                        }
                    }
                }
            }

            1 -> {
                items(inventory, key = { it.productId.ifBlank { it.id } }) { item ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (item.isLowStock) RongErrorContainer.copy(alpha = 0.35f) else RongWhite
                        ),
                        border = BorderStroke(1.dp, RongCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.productTitle, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${item.sku} • ${if (item.isLowStock) "LOW STOCK" else "Healthy"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.isLowStock) RongError else RongSuccess
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        onUpdateStock(
                                            item.productId.ifBlank { item.id },
                                            item.productTitle,
                                            (item.stockQuantity - 5L).coerceAtLeast(0L)
                                        )
                                    }
                                ) { Icon(Icons.Rounded.Remove, contentDescription = "Decrease stock") }
                                Text("${item.stockQuantity}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                IconButton(
                                    onClick = {
                                        onUpdateStock(
                                            item.productId.ifBlank { item.id },
                                            item.productTitle,
                                            item.stockQuantity + 10L
                                        )
                                    }
                                ) { Icon(Icons.Rounded.Add, contentDescription = "Increase stock", tint = RongBluePrimary) }
                            }
                        }
                    }
                }
            }

            2 -> {
                item(key = "category_creator") {
                    CategoryCreatorCard(isBusy = isBusy, onSave = onUpsertCategory)
                }
                items(categories, key = { it.id }) { cat ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = RongOffWhite),
                        border = BorderStroke(1.dp, RongCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(cat.name, style = MaterialTheme.typography.titleSmall)
                                Text("slug: ${cat.slug}", style = MaterialTheme.typography.bodySmall, color = RongInkMuted)
                            }
                            IconButton(onClick = { onDeleteCategory(cat.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete category", tint = RongError)
                            }
                        }
                    }
                }
            }

            3 -> {
                item(key = "brand_creator") {
                    BrandCreatorCard(isBusy = isBusy, onSave = onUpsertBrand)
                }
                items(brands, key = { it.id.ifBlank { it.slug } }) { brand ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = RongOffWhite),
                        border = BorderStroke(1.dp, RongCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(brand.name, style = MaterialTheme.typography.titleSmall)
                                Text("slug: ${brand.slug}", style = MaterialTheme.typography.bodySmall, color = RongInkMuted)
                            }
                            IconButton(onClick = { onDeleteBrand(brand.id.ifBlank { brand.slug }) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete brand", tint = RongError)
                            }
                        }
                    }
                }
            }

            4 -> {
                item(key = "promo_creator") {
                    PromotionCreatorCard(isBusy = isBusy, onSave = onUpsertPromotion)
                }
                items(promotions, key = { it.id }) { promo ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = RongOffWhite),
                        border = BorderStroke(1.dp, RongCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${promo.code} • ${promo.discountPercent}% OFF", style = MaterialTheme.typography.titleSmall, color = RongOrangeAccent)
                                Text(promo.title, style = MaterialTheme.typography.bodyMedium)
                                Text("Min subtotal: ${formatCurrency(promo.minSubtotal)}", style = MaterialTheme.typography.bodySmall, color = RongInkMuted)
                            }
                            Text(
                                text = if (promo.active) "ACTIVE" else "PAUSED",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (promo.active) RongSuccess else RongInkMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandCreatorCard(
    isBusy: Boolean,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var slug by remember { mutableStateOf("") }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = RongWhite),
        border = BorderStroke(1.dp, RongCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Create Brand", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Brand Name (e.g. AetherSound)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = slug, onValueChange = { slug = it }, label = { Text("Slug (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    onSave(name, slug.ifBlank { name })
                    name = ""
                    slug = ""
                },
                enabled = !isBusy && name.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary)
            ) { Text("Save Brand") }
        }
    }
}

@Composable
private fun CategoryCreatorCard(
    isBusy: Boolean,
    onSave: (String, String, Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var slug by remember { mutableStateOf("") }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = RongWhite),
        border = BorderStroke(1.dp, RongCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Create Category", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = slug, onValueChange = { slug = it }, label = { Text("Slug (e.g. smart_home)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    onSave(name, slug.ifBlank { name }, 10L)
                    name = ""
                    slug = ""
                },
                enabled = !isBusy && name.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary)
            ) { Text("Save Category") }
        }
    }
}

@Composable
private fun PromotionCreatorCard(
    isBusy: Boolean,
    onSave: (String, String, String, Long, Double, Boolean) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var percent by remember { mutableStateOf("15") }
    var minSub by remember { mutableStateOf("40") }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = RongWhite),
        border = BorderStroke(1.dp, RongCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Create Discount / Promo Code", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code (SAVE15)") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = percent, onValueChange = { percent = it }, label = { Text("% Off") }, singleLine = true, modifier = Modifier.weight(0.7f))
            }
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Banner Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = minSub, onValueChange = { minSub = it }, label = { Text("Min Order ($)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    onSave(code, title, "Save $percent% with code $code", percent.toLongOrNull() ?: 10L, minSub.toDoubleOrNull() ?: 0.0, true)
                    code = ""
                    title = ""
                },
                enabled = !isBusy && code.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = RongOrangeAccent)
            ) { Text("Publish Discount") }
        }
    }
}

@Composable
private fun ProductEditorDialog(
    existing: Product?,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (
        productId: String?,
        title: String,
        brand: String,
        category: String,
        subcategory: String,
        sku: String,
        description: String,
        price: Double,
        originalPrice: Double,
        stockCount: Long,
        available: Boolean,
        imageUrls: List<String>,
        badge: String,
        variants: List<String>,
        featured: Boolean,
        isBestSeller: Boolean,
        isNewArrival: Boolean,
        isFlashSale: Boolean,
        isSpecialOffer: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var brand by remember { mutableStateOf(existing?.brand ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: ProductCategory.ELECTRONICS.id) }
    var subcategory by remember { mutableStateOf(existing?.subcategory ?: "") }
    var sku by remember { mutableStateOf(existing?.sku ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var price by remember { mutableStateOf(existing?.price?.toString() ?: "") }
    var originalPrice by remember { mutableStateOf(existing?.originalPrice?.toString() ?: "") }
    var stock by remember { mutableStateOf((existing?.stockCount ?: 25L).toString()) }
    var available by remember { mutableStateOf(existing?.available ?: true) }
    var badge by remember { mutableStateOf(existing?.badge ?: "New") }
    var variantsText by remember { mutableStateOf(existing?.variants?.joinToString(", ") ?: "Standard") }
    var featured by remember { mutableStateOf(existing?.featured ?: false) }
    var isBestSeller by remember { mutableStateOf(existing?.isBestSeller ?: false) }
    var isNewArrival by remember { mutableStateOf(existing?.isNewArrival ?: true) }
    var isFlashSale by remember { mutableStateOf(existing?.isFlashSale ?: false) }
    var isSpecialOffer by remember { mutableStateOf(existing?.isSpecialOffer ?: false) }
    var imageList by remember { mutableStateOf(existing?.galleryImages?.toList() ?: emptyList()) }
    var customUrlInput by remember { mutableStateOf("") }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris: List<Uri> ->
        val encoded = uris.mapNotNull { encodeResizedImageDataUri(context, it) }
        if (encoded.isNotEmpty()) {
            imageList = (imageList + encoded).take(10)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Product" else "Edit Product", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Product Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Brand") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("SKU") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                val availableCats = (ProductCategory.entries.filter { it != ProductCategory.ALL }.map { it.id } + categories.map { it.slug }).distinct()
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(availableCats) { slug ->
                        FilterChip(
                            selected = category == slug,
                            onClick = { category = slug },
                            label = { Text(slug) }
                        )
                    }
                }
                OutlinedTextField(value = subcategory, onValueChange = { subcategory = it }, label = { Text("Subcategory (e.g. Audio, Footwear)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Sale Price ($)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = originalPrice, onValueChange = { originalPrice = it }, label = { Text("Regular MRP ($)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = stock, onValueChange = { stock = it }, label = { Text("Stock Qty") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = badge, onValueChange = { badge = it }, label = { Text("Badge") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Available for Sale", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = available, onCheckedChange = { available = it })
                }
                OutlinedTextField(value = variantsText, onValueChange = { variantsText = it }, label = { Text("Size / Color Variants (comma-separated)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                OutlinedButton(
                    onClick = {
                        multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick Product Photos (${imageList.size}/10)")
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = customUrlInput,
                        onValueChange = { customUrlInput = it },
                        label = { Text("Or paste HTTPS image URL") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (customUrlInput.isNotBlank()) {
                                imageList = (imageList + customUrlInput.trim()).take(10)
                                customUrlInput = ""
                            }
                        }
                    ) { Text("Add") }
                }

                if (imageList.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(imageList.size) { idx ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = RongBlueContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Photo ${idx + 1}", style = MaterialTheme.typography.labelSmall)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { imageList = imageList.filterIndexed { i, _ -> i != idx } },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove photo", modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = featured, onCheckedChange = { featured = it })
                    Text("Featured Product", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isFlashSale, onCheckedChange = { isFlashSale = it })
                    Text("Flash Sale Shelf", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isBestSeller, onCheckedChange = { isBestSeller = it })
                    Text("Best Sellers Shelf", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isNewArrival, onCheckedChange = { isNewArrival = it })
                    Text("New Arrivals Shelf", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isSpecialOffer, onCheckedChange = { isSpecialOffer = it })
                    Text("Special Offers Shelf", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = price.toDoubleOrNull() ?: 19.99
                    val orig = originalPrice.toDoubleOrNull() ?: p
                    val st = stock.toLongOrNull() ?: 10L
                    onSave(
                        existing?.id,
                        title,
                        brand,
                        category,
                        subcategory,
                        sku,
                        description,
                        p,
                        orig,
                        st,
                        available,
                        imageList,
                        badge,
                        variantsText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                        featured,
                        isBestSeller,
                        isNewArrival,
                        isFlashSale,
                        isSpecialOffer
                    )
                },
                enabled = title.trim().length >= 2 && brand.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RongBluePrimary)
            ) { Text("Save Product") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun encodeResizedImageDataUri(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val decoded = BitmapFactory.decodeStream(stream) ?: return@runCatching null
            val maxDim = 360
            val scale = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height, 1f)
            val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
            val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 72, baos)
            val base64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            "data:image/jpeg;base64,$base64"
        }
    }.getOrNull()
}
