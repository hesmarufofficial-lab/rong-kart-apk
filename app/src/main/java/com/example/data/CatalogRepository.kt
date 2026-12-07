package com.example.data

import com.example.core.model.AppSettings
import com.example.core.model.BrandEntity
import com.example.core.model.CategoryEntity
import com.example.core.model.InventoryItem
import com.example.core.model.Product
import com.example.core.model.ProductCategory
import com.example.core.model.PromotionItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class CatalogRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        val path = "products"
        emitAll(
            db.collection(path).snapshots()
                .map { snap ->
                    snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCategories(): Flow<List<CategoryEntity>> = flow {
        val uid = requireUserId()
        val path = "categories"
        emitAll(
            db.collection(path).snapshots()
                .map { snap ->
                    snap.toObjects(CategoryEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeBrands(): Flow<List<BrandEntity>> = flow {
        val uid = requireUserId()
        val path = "brands"
        emitAll(
            db.collection(path).snapshots()
                .map { snap ->
                    snap.toObjects(BrandEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeInventory(): Flow<List<InventoryItem>> = flow {
        val uid = requireUserId()
        val path = "inventory"
        emitAll(
            db.collection(path).snapshots()
                .map { snap ->
                    snap.toObjects(InventoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePromotions(): Flow<List<PromotionItem>> = flow {
        val uid = requireUserId()
        val path = "promotions"
        emitAll(
            db.collection(path).snapshots()
                .map { snap ->
                    snap.toObjects(PromotionItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAppSettings(): Flow<AppSettings> = flow {
        val uid = requireUserId()
        val docRef = db.collection("appSettings").document("config")
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: AppSettings()
                    } else {
                        AppSettings()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, docRef.path)
                    }
                    emit(AppSettings())
                }
        )
    }

    suspend fun syncStarterCatalogIfEmpty(): Result<Unit> {
        return try {
            requireUserId()
            val existingProds = db.collection("products").limit(1).get().await()
            if (!existingProds.isEmpty) return Result.success(Unit)

            val batch = db.batch()
            ProductCategory.entries.filter { it != ProductCategory.ALL }.forEachIndexed { idx, cat ->
                val catRef = db.collection("categories").document(cat.id)
                batch.set(
                    catRef,
                    mapOf(
                        "slug" to cat.id,
                        "name" to cat.displayName,
                        "iconKey" to cat.id,
                        "sortOrder" to idx.toLong(),
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            CatalogDataSource.products
                .map { it.brand.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .forEach { brandName ->
                    val slug = brandName.lowercase().replace(Regex("[^a-z0-9_\\-]"), "_").take(60)
                    if (slug.isNotBlank()) {
                        batch.set(
                            db.collection("brands").document(slug),
                            mapOf(
                                "slug" to slug,
                                "name" to brandName.take(80),
                                "active" to true,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            CatalogDataSource.products.forEach { prod ->
                val prodRef = db.collection("products").document(prod.id)
                val productSku = prod.effectiveSku
                batch.set(
                    prodRef,
                    mapOf(
                        "sku" to productSku,
                        "title" to prod.title,
                        "brand" to prod.brand,
                        "category" to prod.category,
                        "subcategory" to prod.subcategory,
                        "description" to prod.description,
                        "price" to prod.price,
                        "originalPrice" to prod.originalPrice,
                        "rating" to prod.rating,
                        "reviewCount" to prod.reviewCount,
                        "stockCount" to prod.stockCount,
                        "available" to prod.available,
                        "imageUrl" to prod.imageUrl,
                        "imageUrls" to prod.galleryImages.ifEmpty { listOf(prod.imageUrl) },
                        "badge" to prod.badge,
                        "specs" to prod.specs,
                        "variants" to prod.variants,
                        "featured" to prod.featured,
                        "isBestSeller" to prod.isBestSeller,
                        "isNewArrival" to prod.isNewArrival,
                        "isFlashSale" to prod.isFlashSale,
                        "isSpecialOffer" to prod.isSpecialOffer,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val invRef = db.collection("inventory").document(prod.id)
                batch.set(
                    invRef,
                    mapOf(
                        "productId" to prod.id,
                        "productTitle" to prod.title,
                        "sku" to productSku,
                        "stockQuantity" to prod.stockCount,
                        "lowStockThreshold" to 10L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val promoRef = db.collection("promotions").document("promo_rong10")
            batch.set(
                promoRef,
                mapOf(
                    "code" to "RONG10",
                    "title" to "Flash Tech & Style Deal",
                    "subtitle" to "Save 10% across electronics and accessories",
                    "discountPercent" to 10L,
                    "minSubtotal" to 25.0,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val defaults = AppSettings()
            val settingsRef = db.collection("appSettings").document("config")
            batch.set(
                settingsRef,
                mapOf(
                    "codEnabled" to defaults.codEnabled,
                    "onlinePaymentReady" to defaults.onlinePaymentReady,
                    "freeDeliveryThreshold" to defaults.freeDeliveryThreshold,
                    "standardDeliveryFee" to defaults.standardDeliveryFee,
                    "defaultCourierPayout" to defaults.defaultCourierPayout,
                    "maintenanceMode" to defaults.maintenanceMode,
                    "serviceAvailable" to defaults.serviceAvailable,
                    "supportBanner" to defaults.supportBanner,
                    "shopName" to defaults.shopName,
                    "shopEmail" to defaults.shopEmail,
                    "shopAddress" to defaults.shopAddress,
                    "whatsappNumber" to defaults.whatsappNumber,
                    "deliveryAreas" to defaults.deliveryAreas,
                    "returnPolicyText" to defaults.returnPolicyText,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "products")
            Result.failure(e)
        }
    }

    suspend fun upsertProduct(
        productId: String?,
        title: String,
        brand: String,
        category: String,
        description: String,
        price: Double,
        originalPrice: Double,
        stockCount: Long,
        imageUrls: List<String>,
        badge: String,
        variants: List<String>,
        featured: Boolean,
        sku: String = "",
        subcategory: String = "",
        available: Boolean = true,
        isBestSeller: Boolean = false,
        isNewArrival: Boolean = false,
        isFlashSale: Boolean = false,
        isSpecialOffer: Boolean = false
    ): Result<Unit> {
        val docId = productId?.takeIf { it.isNotBlank() }
            ?: "prod_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "products/$docId"
        return try {
            requireUserId()
            require(title.trim().length >= 2) { "Product title must be at least 2 characters" }
            require(brand.trim().isNotBlank()) { "Brand is required" }
            require(price >= 0.0) { "Price cannot be negative" }
            val cleanImages = imageUrls.map { it.trim() }.filter { it.isNotBlank() }.take(10)
            val primaryImage = cleanImages.firstOrNull()
                ?: "https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=800&q=80"
            val effectiveSku = sku.trim().ifBlank { "RK-${docId.takeLast(6).uppercase()}" }.take(60)

            val prodRef = db.collection("products").document(docId)
            val invRef = db.collection("inventory").document(docId)
            val existing = prodRef.get().await()

            val batch = db.batch()
            if (existing.exists()) {
                val existingCreatedAt = existing.getTimestamp("createdAt")
                val payload = mutableMapOf<String, Any>(
                    "sku" to effectiveSku,
                    "title" to title.trim().take(160),
                    "brand" to brand.trim().take(80),
                    "category" to category.trim().take(60),
                    "subcategory" to subcategory.trim().take(60),
                    "description" to description.trim().take(2000),
                    "price" to price,
                    "originalPrice" to originalPrice.coerceAtLeast(price),
                    "rating" to (existing.getDouble("rating") ?: 4.7),
                    "reviewCount" to (existing.getLong("reviewCount") ?: 0L),
                    "stockCount" to stockCount.coerceAtLeast(0L),
                    "available" to available,
                    "imageUrl" to primaryImage.take(80000),
                    "imageUrls" to cleanImages.ifEmpty { listOf(primaryImage) },
                    "badge" to badge.trim().take(40),
                    "variants" to variants.filter { it.isNotBlank() }.take(12),
                    "featured" to featured,
                    "isBestSeller" to isBestSeller,
                    "isNewArrival" to isNewArrival,
                    "isFlashSale" to isFlashSale,
                    "isSpecialOffer" to isSpecialOffer,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (existingCreatedAt != null) {
                    payload["createdAt"] = existingCreatedAt
                } else {
                    payload["createdAt"] = FieldValue.serverTimestamp()
                }
                batch.set(prodRef, payload)
            } else {
                batch.set(
                    prodRef,
                    mapOf(
                        "sku" to effectiveSku,
                        "title" to title.trim().take(160),
                        "brand" to brand.trim().take(80),
                        "category" to category.trim().take(60),
                        "subcategory" to subcategory.trim().take(60),
                        "description" to description.trim().take(2000),
                        "price" to price,
                        "originalPrice" to originalPrice.coerceAtLeast(price),
                        "rating" to 4.8,
                        "reviewCount" to 0L,
                        "stockCount" to stockCount.coerceAtLeast(0L),
                        "available" to available,
                        "imageUrl" to primaryImage.take(80000),
                        "imageUrls" to cleanImages.ifEmpty { listOf(primaryImage) },
                        "badge" to badge.trim().take(40),
                        "specs" to listOf("Verified Quality", "Express Delivery"),
                        "variants" to variants.filter { it.isNotBlank() }.ifEmpty { listOf("Standard") }.take(12),
                        "featured" to featured,
                        "isBestSeller" to isBestSeller,
                        "isNewArrival" to isNewArrival,
                        "isFlashSale" to isFlashSale,
                        "isSpecialOffer" to isSpecialOffer,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                invRef,
                mapOf(
                    "productId" to docId,
                    "productTitle" to title.trim().take(160),
                    "sku" to effectiveSku,
                    "stockQuantity" to stockCount.coerceAtLeast(0L),
                    "lowStockThreshold" to 10L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.delete(db.collection("products").document(productId))
            batch.delete(db.collection("inventory").document(productId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStockQuantity(productId: String, productTitle: String, newStock: Long): Result<Unit> {
        val path = "inventory/$productId"
        return try {
            requireUserId()
            val safeStock = newStock.coerceAtLeast(0L)
            val batch = db.batch()
            batch.set(
                db.collection("inventory").document(productId),
                mapOf(
                    "productId" to productId,
                    "productTitle" to productTitle.take(160),
                    "sku" to "RK-${productId.takeLast(6).uppercase()}",
                    "stockQuantity" to safeStock,
                    "lowStockThreshold" to 10L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val prodSnap = db.collection("products").document(productId).get().await()
            if (prodSnap.exists()) {
                batch.update(
                    db.collection("products").document(productId),
                    mapOf("stockCount" to safeStock, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertCategory(name: String, slug: String, sortOrder: Long): Result<Unit> {
        val cleanSlug = slug.trim().lowercase().replace(Regex("[^a-z0-9_\\-]"), "_").take(60)
        val path = "categories/$cleanSlug"
        return try {
            requireUserId()
            require(cleanSlug.isNotBlank() && name.trim().length >= 2) { "Valid category name & slug required" }
            db.collection("categories").document(cleanSlug).set(
                mapOf(
                    "slug" to cleanSlug,
                    "name" to name.trim().take(60),
                    "iconKey" to cleanSlug,
                    "sortOrder" to sortOrder.coerceIn(0L, 1000L),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        val path = "categories/$categoryId"
        return try {
            requireUserId()
            db.collection("categories").document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertBrand(name: String, slug: String): Result<Unit> {
        val cleanSlug = slug.trim().ifBlank { name.trim() }
            .lowercase().replace(Regex("[^a-z0-9_\\-]"), "_").take(60)
        val path = "brands/$cleanSlug"
        return try {
            requireUserId()
            require(cleanSlug.isNotBlank() && name.trim().isNotBlank()) { "Valid brand name required" }
            db.collection("brands").document(cleanSlug).set(
                mapOf(
                    "slug" to cleanSlug,
                    "name" to name.trim().take(80),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBrand(brandId: String): Result<Unit> {
        val path = "brands/$brandId"
        return try {
            requireUserId()
            db.collection("brands").document(brandId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertPromotion(
        code: String,
        title: String,
        subtitle: String,
        discountPercent: Long,
        minSubtotal: Double,
        active: Boolean
    ): Result<Unit> {
        val cleanCode = code.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "").take(30)
        val docId = "promo_${cleanCode.lowercase()}"
        val path = "promotions/$docId"
        return try {
            requireUserId()
            require(cleanCode.length >= 2) { "Promo code must be at least 2 characters" }
            db.collection("promotions").document(docId).set(
                mapOf(
                    "code" to cleanCode,
                    "title" to title.trim().ifBlank { "$cleanCode Deal" }.take(100),
                    "subtitle" to subtitle.trim().ifBlank { "Save $discountPercent% on your order" }.take(200),
                    "discountPercent" to discountPercent.coerceIn(1L, 90L),
                    "minSubtotal" to minSubtotal.coerceAtLeast(0.0),
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAppSettings(settings: AppSettings): Result<Unit> {
        val path = "appSettings/config"
        return try {
            requireUserId()
            val cleanAreas = settings.deliveryAreas
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .take(50)
            db.collection("appSettings").document("config").set(
                mapOf(
                    "codEnabled" to settings.codEnabled,
                    "onlinePaymentReady" to settings.onlinePaymentReady,
                    "freeDeliveryThreshold" to settings.freeDeliveryThreshold.coerceIn(0.0, 10000.0),
                    "standardDeliveryFee" to settings.standardDeliveryFee.coerceIn(0.0, 1000.0),
                    "defaultCourierPayout" to settings.defaultCourierPayout.coerceIn(0.0, 1000.0),
                    "maintenanceMode" to settings.maintenanceMode,
                    "serviceAvailable" to settings.serviceAvailable,
                    "supportBanner" to settings.supportBanner.take(200),
                    "shopName" to settings.shopName.trim().ifBlank { "Rong Kart Official Store" }.take(80),
                    "shopEmail" to settings.shopEmail.trim().take(160),
                    "shopAddress" to settings.shopAddress.trim().take(240),
                    "whatsappNumber" to settings.whatsappNumber.trim().take(30),
                    "deliveryAreas" to cleanAreas,
                    "returnPolicyText" to settings.returnPolicyText.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
