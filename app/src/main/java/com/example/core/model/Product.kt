package com.example.core.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ProductCategory(val id: String, val displayName: String, val subcategories: List<String>) {
    ALL("all", "All", emptyList()),
    ELECTRONICS("electronics", "Electronics", listOf("Audio", "Wearables", "Peripherals")),
    FASHION("fashion", "Fashion", listOf("Footwear", "Outerwear", "Essentials")),
    HOME("home", "Home & Living", listOf("Kitchen", "Lighting", "Decor")),
    SPORTS("sports", "Sports", listOf("Fitness", "Hydration", "Outdoor")),
    BEAUTY("beauty", "Beauty", listOf("Skincare", "Serums")),
    ACCESSORIES("accessories", "Accessories", listOf("Eyewear", "Bags"));

    companion object {
        fun fromId(id: String?): ProductCategory =
            entries.firstOrNull { it.id == id } ?: ALL
    }
}

@Keep
@IgnoreExtraProperties
data class CategoryEntity(
    @DocumentId val id: String = "",
    val slug: String = "",
    val name: String = "",
    val iconKey: String = "apps",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BrandEntity(
    @DocumentId val id: String = "",
    val slug: String = "",
    val name: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val sku: String = "",
    val title: String = "",
    val brand: String = "",
    val category: String = ProductCategory.ELECTRONICS.id,
    val subcategory: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val originalPrice: Double = 0.0,
    val rating: Double = 4.6,
    val reviewCount: Long = 0L,
    val stockCount: Long = 0L,
    val available: Boolean = true,
    val imageUrl: String = "",
    val imageUrls: List<String> = emptyList(),
    val badge: String = "",
    val specs: List<String> = emptyList(),
    val variants: List<String> = emptyList(),
    val featured: Boolean = false,
    val isBestSeller: Boolean = false,
    val isNewArrival: Boolean = false,
    val isFlashSale: Boolean = false,
    val isSpecialOffer: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val discountPercent: Int
        get() = if (originalPrice > price && originalPrice > 0.0) {
            (((originalPrice - price) / originalPrice) * 100).toInt()
        } else 0

    val inStock: Boolean
        get() = available && stockCount > 0L

    val effectiveSku: String
        get() = sku.ifBlank { "RK-${id.takeLast(6).uppercase()}" }

    val galleryImages: List<String>
        get() = buildList {
            if (imageUrl.isNotBlank()) add(imageUrl)
            imageUrls.forEach { if (it.isNotBlank() && it != imageUrl) add(it) }
        }
}

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    val productTitle: String = "",
    val sku: String = "",
    val stockQuantity: Long = 0L,
    val lowStockThreshold: Long = 10L,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isLowStock: Boolean
        get() = stockQuantity <= lowStockThreshold
}

@Keep
@IgnoreExtraProperties
data class StockAlert(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productTitle: String = "",
    val email: String = "",
    val notified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PromotionItem(
    @DocumentId val id: String = "",
    val code: String = "",
    val title: String = "",
    val subtitle: String = "",
    val discountPercent: Long = 10L,
    val minSubtotal: Double = 0.0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val codEnabled: Boolean = true,
    val onlinePaymentReady: Boolean = false,
    val freeDeliveryThreshold: Double = 50.0,
    val standardDeliveryFee: Double = 5.99,
    val defaultCourierPayout: Double = 4.50,
    val maintenanceMode: Boolean = false,
    val serviceAvailable: Boolean = true,
    val supportBanner: String = "Express Doorstep Delivery • Cash on Delivery & WhatsApp Orders",
    val shopName: String = "Rong Kart Official Store",
    val shopEmail: String = "hesmarufofficial@gmail.com",
    val shopAddress: String = "Rong Kart Fulfillment Hub, 420 Commerce Way",
    val whatsappNumber: String = "+15550109988",
    val deliveryAreas: List<String> = listOf("San Francisco", "Oakland", "San Jose", "Dhaka", "Chattogram"),
    val returnPolicyText: String = "30-day easy returns on unused items in original packaging.",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isCityServiceable(city: String): Boolean {
        if (!serviceAvailable) return false
        if (deliveryAreas.isEmpty()) return true
        val trimmed = city.trim()
        if (trimmed.isEmpty()) return true
        return deliveryAreas.any { it.equals(trimmed, ignoreCase = true) || trimmed.contains(it, ignoreCase = true) }
    }
}

data class PromoBanner(
    val id: String,
    val tag: String,
    val title: String,
    val subtitle: String,
    val ctaText: String,
    val targetCategory: ProductCategory,
    val drawableRes: Int,
    val promoCode: String
)
