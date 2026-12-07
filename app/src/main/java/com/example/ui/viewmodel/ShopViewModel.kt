package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.AppSettings
import com.example.core.model.BrandEntity
import com.example.core.model.CartItem
import com.example.core.model.CategoryEntity
import com.example.core.model.CustomerAddress
import com.example.core.model.CustomerProfile
import com.example.core.model.NotificationItem
import com.example.core.model.Order
import com.example.core.model.OrderStatus
import com.example.core.model.PaymentMethod
import com.example.core.model.Product
import com.example.core.model.ProductCategory
import com.example.core.model.PromoBanner
import com.example.core.model.PromotionItem
import com.example.core.model.RecentlyViewedItem
import com.example.core.model.Review
import com.example.core.model.StockAlert
import com.example.core.model.SupportTicket
import com.example.core.whatsapp.WhatsAppOrderFormatter
import com.example.data.CartRepository
import com.example.data.CatalogDataSource
import com.example.data.CatalogRepository
import com.example.data.CustomerRepository
import com.example.data.EngagementRepository
import com.example.data.OrderRepository
import com.example.data.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToInt

enum class PriceFilterRange(val label: String) {
    ALL("All Prices"),
    UNDER_50("Under $50"),
    FROM_50_TO_150("$50 – $150"),
    OVER_150("Over $150")
}

enum class CatalogSortOption(val label: String) {
    FEATURED("Featured"),
    PRICE_ASC("Price: Low–High"),
    PRICE_DESC("Price: High–Low"),
    TOP_RATED("Top Rated"),
    NEWEST("New Arrivals")
}

data class WhatsAppOrderLaunch(
    val orderId: String,
    val clickToChatUrl: String,
    val message: String
)

@OptIn(ExperimentalCoroutinesApi::class)
class ShopViewModel(
    private val customerRepository: CustomerRepository,
    private val cartRepository: CartRepository,
    private val orderRepository: OrderRepository,
    private val catalogRepository: CatalogRepository,
    private val engagementRepository: EngagementRepository,
    private val currentUserId: String
) : ViewModel() {

    val banners: List<PromoBanner> = CatalogDataSource.banners

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow(ProductCategory.ALL)
    val selectedCategory: StateFlow<ProductCategory> = _selectedCategory.asStateFlow()

    private val _selectedCategorySlug = MutableStateFlow(ProductCategory.ALL.id)
    val selectedCategorySlug: StateFlow<String> = _selectedCategorySlug.asStateFlow()

    private val _selectedBrand = MutableStateFlow("")
    val selectedBrand: StateFlow<String> = _selectedBrand.asStateFlow()

    private val _priceFilter = MutableStateFlow(PriceFilterRange.ALL)
    val priceFilter: StateFlow<PriceFilterRange> = _priceFilter.asStateFlow()

    private val _sortOption = MutableStateFlow(CatalogSortOption.FEATURED)
    val sortOption: StateFlow<CatalogSortOption> = _sortOption.asStateFlow()

    private val _appliedPromoCode = MutableStateFlow("")
    val appliedPromoCode: StateFlow<String> = _appliedPromoCode.asStateFlow()

    private val _activeReviewProductId = MutableStateFlow("")
    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val allProductsState: StateFlow<List<Product>> = catalogRepository.observeProducts()
        .map { remote -> if (remote.isEmpty()) CatalogDataSource.products else remote }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Using fallback catalog after Firestore read error", error)
            emit(CatalogDataSource.products)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CatalogDataSource.products
        )

    val categoriesState: StateFlow<List<CategoryEntity>> = catalogRepository.observeCategories()
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing categories", error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val brandsState: StateFlow<List<BrandEntity>> = catalogRepository.observeBrands()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val promotionsState: StateFlow<List<PromotionItem>> = catalogRepository.observePromotions()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val appSettings: StateFlow<AppSettings> = catalogRepository.observeAppSettings()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(AppSettings())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AppSettings()
        )

    val availableBrands: StateFlow<List<String>> = combine(allProductsState, brandsState) { prods, brands ->
        (prods.map { it.brand } + brands.filter { it.active }.map { it.name })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val searchSuggestions: StateFlow<List<String>> = combine(allProductsState, _searchQuery) { prods, query ->
        val trimmed = query.trim().lowercase()
        val keywords = (prods.flatMap { listOf(it.brand, it.subcategory, it.title.split(" ").firstOrNull() ?: "") })
            .map { it.trim() }
            .filter { it.length >= 3 }
            .distinct()
        if (trimmed.isEmpty()) {
            listOf("Headphones", "Smartwatch", "Sneakers", "Coffee", "Skincare", "Backpack")
        } else {
            keywords.filter { it.lowercase().contains(trimmed) && !it.equals(trimmed, ignoreCase = true) }
                .take(6)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = listOf("Headphones", "Smartwatch", "Sneakers")
    )

    val filteredProducts: StateFlow<List<Product>> = combine(
        allProductsState,
        _searchQuery,
        _selectedCategorySlug,
        _selectedBrand,
        _priceFilter,
        _sortOption
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val products = arr[0] as List<Product>
        val query = arr[1] as String
        val categorySlug = arr[2] as String
        val brand = arr[3] as String
        val priceRange = arr[4] as PriceFilterRange
        val sort = arr[5] as CatalogSortOption

        val trimmed = query.trim().lowercase()
        val filtered = products.filter { product ->
            val categoryMatch = categorySlug == ProductCategory.ALL.id ||
                product.category.equals(categorySlug, ignoreCase = true)
            val brandMatch = brand.isBlank() || product.brand.equals(brand, ignoreCase = true)
            val priceMatch = when (priceRange) {
                PriceFilterRange.ALL -> true
                PriceFilterRange.UNDER_50 -> product.price < 50.0
                PriceFilterRange.FROM_50_TO_150 -> product.price in 50.0..150.0
                PriceFilterRange.OVER_150 -> product.price > 150.0
            }
            val searchMatch = trimmed.isEmpty() ||
                product.title.lowercase().contains(trimmed) ||
                product.brand.lowercase().contains(trimmed) ||
                product.category.lowercase().contains(trimmed) ||
                product.subcategory.lowercase().contains(trimmed) ||
                product.effectiveSku.lowercase().contains(trimmed) ||
                product.description.lowercase().contains(trimmed)
            categoryMatch && brandMatch && priceMatch && searchMatch
        }

        when (sort) {
            CatalogSortOption.FEATURED -> filtered.sortedByDescending { it.featured }
            CatalogSortOption.PRICE_ASC -> filtered.sortedBy { it.price }
            CatalogSortOption.PRICE_DESC -> filtered.sortedByDescending { it.price }
            CatalogSortOption.TOP_RATED -> filtered.sortedByDescending { it.rating }
            CatalogSortOption.NEWEST -> filtered.sortedByDescending { it.isNewArrival }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = CatalogDataSource.products
    )

    val customerProfileState: StateFlow<UiState<CustomerProfile?>> =
        customerRepository.observeCustomerProfile(currentUserId)
            .map<CustomerProfile?, UiState<CustomerProfile?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing profile", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val addressesState: StateFlow<List<CustomerAddress>> =
        customerRepository.observeAddresses(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val recentlyViewedState: StateFlow<List<RecentlyViewedItem>> =
        customerRepository.observeRecentlyViewed(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val cartState: StateFlow<UiState<List<CartItem>>> =
        cartRepository.observeCartItems(currentUserId)
            .map<List<CartItem>, UiState<List<CartItem>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing cart", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load cart"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val wishlistIds: StateFlow<Set<String>> =
        cartRepository.observeWishlistIds(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing wishlist", firestoreError ?: error)
                emit(emptySet())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptySet()
            )

    val ordersState: StateFlow<UiState<List<Order>>> =
        orderRepository.observeCustomerOrders(currentUserId)
            .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing orders", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load orders"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val notificationsState: StateFlow<List<NotificationItem>> =
        engagementRepository.observeNotifications(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing notifications", error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val supportTicketsState: StateFlow<List<SupportTicket>> =
        engagementRepository.observeMySupportTickets(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val myStockAlertsState: StateFlow<List<StockAlert>> =
        engagementRepository.observeMyStockAlerts(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val activeProductReviews: StateFlow<List<Review>> =
        _activeReviewProductId
            .flatMapLatest { productId ->
                if (productId.isBlank()) flowOf(emptyList())
                else engagementRepository.observeProductReviews(productId)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing reviews", error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    fun setActiveReviewProduct(productId: String) {
        if (_activeReviewProductId.value != productId) {
            _activeReviewProductId.value = productId
        }
    }

    fun recordRecentlyViewed(product: Product) {
        viewModelScope.launch {
            customerRepository.recordRecentlyViewed(product)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: ProductCategory) {
        _selectedCategory.value = category
        _selectedCategorySlug.value = category.id
    }

    fun selectCategorySlug(slug: String) {
        _selectedCategorySlug.value = slug
        _selectedCategory.value = ProductCategory.fromId(slug)
    }

    fun selectBrand(brand: String) {
        _selectedBrand.value = if (_selectedBrand.value == brand) "" else brand
    }

    fun selectPriceFilter(range: PriceFilterRange) {
        _priceFilter.value = range
    }

    fun selectSortOption(option: CatalogSortOption) {
        _sortOption.value = option
    }

    fun resetCatalogFilters() {
        _searchQuery.value = ""
        _selectedCategory.value = ProductCategory.ALL
        _selectedCategorySlug.value = ProductCategory.ALL.id
        _selectedBrand.value = ""
        _priceFilter.value = PriceFilterRange.ALL
        _sortOption.value = CatalogSortOption.FEATURED
    }

    fun findProductById(productId: String): Product? =
        allProductsState.value.firstOrNull { it.id == productId }
            ?: CatalogDataSource.products.firstOrNull { it.id == productId }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun applyPromoCode(code: String) {
        val clean = code.trim().uppercase()
        if (clean.isEmpty()) {
            _appliedPromoCode.value = ""
            return
        }
        val dynamicPromo = promotionsState.value.firstOrNull {
            it.active && it.code.equals(clean, ignoreCase = true)
        }
        when {
            dynamicPromo != null -> {
                _appliedPromoCode.value = dynamicPromo.code
                _actionMessage.value = "Promo ${dynamicPromo.code} applied (${dynamicPromo.discountPercent}% off)"
            }
            clean == "RONG10" -> {
                _appliedPromoCode.value = clean
                _actionMessage.value = "Promo RONG10 applied (10% off)"
            }
            clean == "WELCOME20" -> {
                _appliedPromoCode.value = clean
                _actionMessage.value = "Promo WELCOME20 applied (\$20 off orders \$100+)"
            }
            else -> {
                _actionMessage.value = "Promo not recognized. Try RONG10 or WELCOME20."
            }
        }
    }

    fun calculateDiscount(subtotal: Double, promoCode: String): Double {
        val clean = promoCode.trim().uppercase()
        if (clean.isEmpty()) return 0.0
        val dynamicPromo = promotionsState.value.firstOrNull {
            it.active && it.code.equals(clean, ignoreCase = true)
        }
        if (dynamicPromo != null) {
            if (subtotal < dynamicPromo.minSubtotal) return 0.0
            return ((subtotal * (dynamicPromo.discountPercent / 100.0)) * 100.0).roundToInt() / 100.0
        }
        return when (clean) {
            "RONG10" -> ((subtotal * 0.10) * 100.0).roundToInt() / 100.0
            "WELCOME20" -> if (subtotal >= 100.0) 20.0 else 0.0
            else -> 0.0
        }
    }

    fun addToCart(product: Product, selectedVariant: String, quantity: Long = 1L) {
        viewModelScope.launch {
            if (!product.inStock) {
                _actionMessage.value = "${product.title} is currently out of stock"
                return@launch
            }
            val result = cartRepository.addToCart(product, selectedVariant, quantity)
            result.onSuccess {
                _actionMessage.value = "${product.title} added to cart"
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Could not add item to cart"
            }
        }
    }

    fun updateCartQuantity(cartItemId: String, nextQuantity: Long) {
        viewModelScope.launch {
            cartRepository.updateCartQuantity(cartItemId, nextQuantity)
                .onFailure { err ->
                    _actionMessage.value = err.message ?: "Could not update quantity"
                }
        }
    }

    fun removeCartItem(cartItemId: String) {
        viewModelScope.launch {
            cartRepository.removeCartItem(cartItemId)
                .onSuccess { _actionMessage.value = "Item removed from cart" }
                .onFailure { err -> _actionMessage.value = err.message ?: "Failed to remove item" }
        }
    }

    fun toggleWishlist(productId: String) {
        viewModelScope.launch {
            val saved = wishlistIds.value.contains(productId)
            cartRepository.toggleWishlist(productId, saved)
                .onSuccess {
                    _actionMessage.value = if (saved) "Removed from wishlist" else "Saved to wishlist"
                }
                .onFailure { err ->
                    _actionMessage.value = err.message ?: "Failed to update wishlist"
                }
        }
    }

    fun subscribeStockAlert(product: Product, email: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = engagementRepository.subscribeStockAlert(product.id, product.title, email)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "We'll notify you when ${product.title} is back in stock."
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Could not subscribe to stock alert"
            }
        }
    }

    fun submitReview(productId: String, authorName: String, rating: Int, comment: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = engagementRepository.submitReview(
                productId = productId,
                authorName = authorName,
                rating = rating,
                comment = comment
            )
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Review published! Thank you for your feedback."
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Could not publish review"
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            engagementRepository.markNotificationRead(notificationId)
        }
    }

    fun saveCustomerProfile(
        displayName: String,
        email: String,
        phone: String,
        defaultAddress: String,
        city: String,
        postalCode: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = customerRepository.saveCustomerProfile(
                displayName = displayName,
                email = email,
                phone = phone,
                defaultAddress = defaultAddress,
                city = city,
                postalCode = postalCode
            )
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Profile saved"
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to save profile"
            }
        }
    }

    fun updateProfilePhoto(photoDataUri: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = customerRepository.updateProfilePhoto(photoDataUri)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Profile photo updated"
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Could not update profile photo"
            }
        }
    }

    fun saveAddress(address: CustomerAddress, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = customerRepository.saveAddress(address)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Delivery address saved"
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Could not save address"
            }
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            customerRepository.deleteAddress(addressId)
                .onSuccess { _actionMessage.value = "Address deleted" }
                .onFailure { err -> _actionMessage.value = err.message ?: "Could not delete address" }
        }
    }

    fun placeOrder(
        cartItems: List<CartItem>,
        shippingName: String,
        shippingPhone: String,
        shippingAddress: String,
        shippingCity: String,
        shippingPostalCode: String = "",
        paymentMethod: PaymentMethod,
        onOrderPlaced: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val settings = appSettings.value
            val activeCode = _appliedPromoCode.value.takeIf { it.isNotBlank() }
            val matchedPromo = promotionsState.value.firstOrNull {
                it.active && it.code.equals(activeCode, ignoreCase = true)
            }
            val subtotal = cartItems.sumOf { it.lineTotal }
            val dynamicDiscountPct = if (matchedPromo != null && subtotal >= matchedPromo.minSubtotal) {
                matchedPromo.discountPercent.toInt()
            } else null

            val result = orderRepository.placeOrder(
                cartItems = cartItems,
                shippingName = shippingName,
                shippingPhone = shippingPhone,
                shippingAddress = shippingAddress,
                shippingCity = shippingCity,
                shippingPostalCode = shippingPostalCode,
                paymentMethod = paymentMethod,
                promoCode = activeCode,
                freeDeliveryThreshold = settings.freeDeliveryThreshold,
                standardDeliveryFee = settings.standardDeliveryFee,
                discountPercentOverride = dynamicDiscountPct,
                orderChannel = "IN_APP",
                clearCart = true
            )
            _isBusy.value = false
            result.onSuccess { orderId ->
                _appliedPromoCode.value = ""
                _actionMessage.value = "Order placed successfully!"
                onOrderPlaced(orderId)
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Order placement failed"
            }
        }
    }

    fun placeWhatsAppOrder(
        items: List<CartItem>,
        shippingName: String,
        shippingPhone: String,
        shippingAddress: String,
        shippingCity: String,
        shippingPostalCode: String,
        clearCart: Boolean,
        onLaunch: (WhatsAppOrderLaunch) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val settings = appSettings.value
            val activeCode = _appliedPromoCode.value.takeIf { it.isNotBlank() }
            val matchedPromo = promotionsState.value.firstOrNull {
                it.active && it.code.equals(activeCode, ignoreCase = true)
            }
            val subtotal = items.sumOf { it.lineTotal }
            val dynamicDiscountPct = if (matchedPromo != null && subtotal >= matchedPromo.minSubtotal) {
                matchedPromo.discountPercent.toInt()
            } else null
            val discount = calculateDiscount(subtotal, activeCode ?: "")
            val deliveryCharge = if (subtotal >= settings.freeDeliveryThreshold) 0.0 else settings.standardDeliveryFee
            val totalAmount = ((subtotal - discount + deliveryCharge).coerceAtLeast(0.0) * 100.0).roundToInt() / 100.0
            val formattedAddress = listOf(shippingAddress, shippingCity, shippingPostalCode)
                .filter { it.isNotBlank() }
                .joinToString(", ")

            val draftRef = "RK-WA-${(1000..9999).random()}"
            val message = WhatsAppOrderFormatter.buildOrderMessage(
                orderNumber = draftRef,
                customerName = shippingName.trim(),
                customerPhone = shippingPhone.trim(),
                items = items,
                subtotal = subtotal,
                discount = discount,
                deliveryCharge = deliveryCharge,
                totalAmount = totalAmount,
                deliveryAddress = formattedAddress,
                promoCode = activeCode
            )

            val result = orderRepository.placeOrder(
                cartItems = items,
                shippingName = shippingName,
                shippingPhone = shippingPhone,
                shippingAddress = shippingAddress,
                shippingCity = shippingCity,
                shippingPostalCode = shippingPostalCode,
                paymentMethod = PaymentMethod.COD,
                promoCode = activeCode,
                freeDeliveryThreshold = settings.freeDeliveryThreshold,
                standardDeliveryFee = settings.standardDeliveryFee,
                discountPercentOverride = dynamicDiscountPct,
                orderChannel = "WHATSAPP",
                whatsappMessage = message,
                clearCart = clearCart
            )
            _isBusy.value = false
            result.onSuccess { orderId ->
                if (clearCart) {
                    _appliedPromoCode.value = ""
                }
                val clickToChatUrl = WhatsAppOrderFormatter.buildClickToChatUrl(
                    shopWhatsAppNumber = settings.whatsappNumber,
                    message = message
                )
                _actionMessage.value = "Order saved as Pending WhatsApp Confirmation."
                onLaunch(
                    WhatsAppOrderLaunch(
                        orderId = orderId,
                        clickToChatUrl = clickToChatUrl,
                        message = message
                    )
                )
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Could not prepare WhatsApp order"
            }
        }
    }

    fun cancelOrRequestCancellation(order: Order, reason: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = orderRepository.cancelOrRequestCancellation(order, reason)
            _isBusy.value = false
            result.onSuccess {
                val st = order.resolvedStatus
                _actionMessage.value = if (st == OrderStatus.PENDING || st == OrderStatus.PENDING_WHATSAPP_CONFIRMATION) {
                    "Order cancelled"
                } else {
                    "Cancellation request sent to store admin"
                }
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Unable to update cancellation"
            }
        }
    }

    fun requestReturnAndRefund(order: Order, reason: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = orderRepository.requestReturnAndRefund(order, reason)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Return & refund request submitted for review"
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Could not submit return request"
            }
        }
    }

    fun createSupportTicket(
        customerName: String,
        customerEmail: String,
        category: String,
        subject: String,
        message: String,
        orderId: String? = null,
        orderNumber: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = engagementRepository.createSupportTicket(
                customerName = customerName,
                customerEmail = customerEmail,
                category = category,
                subject = subject,
                message = message,
                orderId = orderId,
                orderNumber = orderNumber
            )
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Support ticket submitted. Our team will respond shortly."
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Could not submit ticket"
            }
        }
    }

    fun deleteAccount(onComplete: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val wipeResult = customerRepository.deleteCustomerAccountData()
            if (wipeResult.isSuccess) {
                runCatching { Firebase.auth.currentUser?.delete()?.await() }
                _isBusy.value = false
                onComplete()
            } else {
                _isBusy.value = false
                _actionMessage.value = wipeResult.exceptionOrNull()?.message ?: "Could not delete account data"
            }
        }
    }

    private companion object {
        const val TAG = "ShopViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
