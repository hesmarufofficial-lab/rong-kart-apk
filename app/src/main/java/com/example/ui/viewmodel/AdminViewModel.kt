package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.AdminDeviceSession
import com.example.core.model.AdminRecord
import com.example.core.model.AppSettings
import com.example.core.model.BrandEntity
import com.example.core.model.CategoryEntity
import com.example.core.model.CustomerProfile
import com.example.core.model.DeliveryLocationSafety
import com.example.core.model.DeliveryStaffRecord
import com.example.core.model.InventoryItem
import com.example.core.model.Order
import com.example.core.model.OrderStatus
import com.example.core.model.Product
import com.example.core.model.PromotionItem
import com.example.core.model.SafetyResolutionStatus
import com.example.core.model.SafetyRiskLevel
import com.example.core.model.SupportTicket
import com.example.core.model.SupportTicketStatus
import com.example.data.CatalogRepository
import com.example.data.EngagementRepository
import com.example.data.OrderRepository
import com.example.data.RoleSessionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AdminAnalyticsSummary(
    val totalRevenue: Double = 0.0,
    val totalOrders: Int = 0,
    val pendingOrders: Int = 0,
    val whatsappPendingCount: Int = 0,
    val returnRequestedCount: Int = 0,
    val deliveredOrders: Int = 0,
    val lowStockCount: Int = 0,
    val openSafetyAlerts: Int = 0,
    val openTicketsCount: Int = 0,
    val totalCustomers: Int = 0,
    val activeStaffCount: Int = 0
)

class AdminViewModel(
    private val catalogRepository: CatalogRepository,
    private val orderRepository: OrderRepository,
    private val roleSessionRepository: RoleSessionRepository,
    private val engagementRepository: EngagementRepository,
    private val currentUserId: String,
    val isOwnerAdmin: Boolean
) : ViewModel() {

    val localSessionId: String = roleSessionRepository.generateLocalDeviceSessionId(currentUserId)

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            roleSessionRepository.registerAdminDeviceSession(localSessionId)
            catalogRepository.syncStarterCatalogIfEmpty()
        }
    }

    val isSessionRevoked: StateFlow<Boolean> =
        roleSessionRepository.observeDeviceSessionRevocation(localSessionId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(false)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val allOrders: StateFlow<List<Order>> = orderRepository.observeAllOrdersForAdmin()
        .catch { e ->
            if (e is CancellationException) throw e
            Log.w(TAG, "Admin orders error", e)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allProducts: StateFlow<List<Product>> = catalogRepository.observeProducts()
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allCategories: StateFlow<List<CategoryEntity>> = catalogRepository.observeCategories()
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allBrands: StateFlow<List<BrandEntity>> = catalogRepository.observeBrands()
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allInventory: StateFlow<List<InventoryItem>> = catalogRepository.observeInventory()
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val promotions: StateFlow<List<PromotionItem>> = catalogRepository.observePromotions()
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val appSettings: StateFlow<AppSettings> = catalogRepository.observeAppSettings()
        .catch { e ->
            if (e is CancellationException) throw e
            emit(AppSettings())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettings())

    val allCustomers: StateFlow<List<CustomerProfile>> = roleSessionRepository.observeAllCustomers()
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allDeliveryStaff: StateFlow<List<DeliveryStaffRecord>> = roleSessionRepository.observeAllDeliveryStaff()
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allAdmins: StateFlow<List<AdminRecord>> = roleSessionRepository.observeAllAdmins()
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminSessions: StateFlow<List<AdminDeviceSession>> = roleSessionRepository.observeAdminSessions()
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val deliverySafetyLocations: StateFlow<List<DeliveryLocationSafety>> =
        engagementRepository.observeDeliverySafetyLocations()
            .catch { e ->
                if (e is CancellationException) throw e
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val supportTickets: StateFlow<List<SupportTicket>> =
        engagementRepository.observeAllSupportTickets()
            .catch { e ->
                if (e is CancellationException) throw e
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val analytics: StateFlow<AdminAnalyticsSummary> = combine(
        allOrders,
        allInventory,
        deliverySafetyLocations,
        allCustomers,
        allDeliveryStaff,
        supportTickets
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val orders = arr[0] as List<Order>
        @Suppress("UNCHECKED_CAST")
        val inventory = arr[1] as List<InventoryItem>
        @Suppress("UNCHECKED_CAST")
        val safetyList = arr[2] as List<DeliveryLocationSafety>
        @Suppress("UNCHECKED_CAST")
        val customers = arr[3] as List<CustomerProfile>
        @Suppress("UNCHECKED_CAST")
        val staff = arr[4] as List<DeliveryStaffRecord>
        @Suppress("UNCHECKED_CAST")
        val tickets = arr[5] as List<SupportTicket>

        val validOrders = orders.filter {
            val st = it.resolvedStatus
            st != OrderStatus.CANCELLED && st != OrderStatus.REJECTED && st != OrderStatus.REFUNDED
        }
        AdminAnalyticsSummary(
            totalRevenue = validOrders.sumOf { it.totalAmount },
            totalOrders = orders.size,
            pendingOrders = orders.count {
                it.resolvedStatus == OrderStatus.PENDING ||
                    it.resolvedStatus == OrderStatus.PENDING_WHATSAPP_CONFIRMATION
            },
            whatsappPendingCount = orders.count { it.resolvedStatus == OrderStatus.PENDING_WHATSAPP_CONFIRMATION },
            returnRequestedCount = orders.count { it.resolvedStatus == OrderStatus.RETURN_REQUESTED },
            deliveredOrders = orders.count { it.resolvedStatus == OrderStatus.DELIVERED },
            lowStockCount = inventory.count { it.isLowStock },
            openSafetyAlerts = safetyList.count {
                it.resolvedStatus == SafetyResolutionStatus.OPEN ||
                    it.resolvedStatus == SafetyResolutionStatus.DISCUSSED
            },
            openTicketsCount = tickets.count { it.resolvedStatus != SupportTicketStatus.RESOLVED },
            totalCustomers = customers.size,
            activeStaffCount = staff.count { it.active }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminAnalyticsSummary())

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun syncStarterCatalog() {
        runAction("Starter catalog synced") {
            catalogRepository.syncStarterCatalogIfEmpty()
        }
    }

    fun upsertProduct(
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
        onDone: () -> Unit = {}
    ) {
        runAction(if (productId == null) "Product created" else "Product updated", onDone) {
            catalogRepository.upsertProduct(
                productId = productId,
                title = title,
                brand = brand,
                category = category,
                description = description,
                price = price,
                originalPrice = originalPrice,
                stockCount = stockCount,
                imageUrls = imageUrls,
                badge = badge,
                variants = variants,
                featured = featured,
                sku = sku,
                subcategory = subcategory,
                available = available,
                isBestSeller = isBestSeller,
                isNewArrival = isNewArrival,
                isFlashSale = isFlashSale,
                isSpecialOffer = isSpecialOffer
            )
        }
    }

    fun deleteProduct(productId: String) {
        runAction("Product deleted") { catalogRepository.deleteProduct(productId) }
    }

    fun updateStock(productId: String, title: String, newStock: Long) {
        runAction("Stock updated to $newStock") {
            catalogRepository.updateStockQuantity(productId, title, newStock)
        }
    }

    fun upsertCategory(name: String, slug: String, sortOrder: Long) {
        runAction("Category saved") { catalogRepository.upsertCategory(name, slug, sortOrder) }
    }

    fun deleteCategory(categoryId: String) {
        runAction("Category deleted") { catalogRepository.deleteCategory(categoryId) }
    }

    fun upsertBrand(name: String, slug: String) {
        runAction("Brand saved") { catalogRepository.upsertBrand(name, slug) }
    }

    fun deleteBrand(brandId: String) {
        runAction("Brand deleted") { catalogRepository.deleteBrand(brandId) }
    }

    fun upsertPromotion(
        code: String,
        title: String,
        subtitle: String,
        discountPercent: Long,
        minSubtotal: Double,
        active: Boolean
    ) {
        runAction("Promotion saved") {
            catalogRepository.upsertPromotion(code, title, subtitle, discountPercent, minSubtotal, active)
        }
    }

    fun updateAppSettings(settings: AppSettings) {
        runAction("Store settings saved") { catalogRepository.updateAppSettings(settings) }
    }

    fun updateOrderStatus(order: Order, nextStatus: OrderStatus, etaText: String? = null) {
        runAction("Order ${order.orderNumber} marked ${nextStatus.label}") {
            orderRepository.adminUpdateOrderStatus(order, nextStatus, etaText)
        }
    }

    fun processRefund(order: Order, approve: Boolean, refundAmount: Double, note: String) {
        runAction(if (approve) "Refund approved for ${order.orderNumber}" else "Return declined") {
            orderRepository.adminProcessRefund(order, approve, refundAmount, note)
        }
    }

    fun assignDeliveryStaff(order: Order, staffUid: String, staffName: String) {
        runAction("Assigned ${order.orderNumber} to $staffName") {
            orderRepository.adminAssignDeliveryStaff(order, staffUid, staffName)
        }
    }

    fun registerDeliveryStaff(
        targetUid: String,
        email: String,
        displayName: String,
        phone: String,
        vehicleType: String,
        active: Boolean
    ) {
        runAction("Delivery staff saved") {
            roleSessionRepository.registerOrUpdateDeliveryStaff(
                targetUid, email, displayName, phone, vehicleType, active
            )
        }
    }

    fun grantAdminAccess(targetUid: String, email: String, displayName: String) {
        if (!isOwnerAdmin) {
            _actionMessage.value = "Only the Owner Admin can authorize new administrators."
            return
        }
        runAction("Admin authorization granted") {
            roleSessionRepository.grantAdminAccess(targetUid, email, displayName)
        }
    }

    fun setAdminActive(targetUid: String, active: Boolean) {
        if (!isOwnerAdmin) {
            _actionMessage.value = "Only the Owner Admin can modify administrator status."
            return
        }
        runAction(if (active) "Admin restored" else "Admin deactivated") {
            roleSessionRepository.setAdminActive(targetUid, active)
        }
    }

    fun revokeAdminSession(sessionId: String) {
        if (!isOwnerAdmin) {
            _actionMessage.value = "Only the Owner Admin can revoke device sessions."
            return
        }
        runAction("Device session revoked") {
            roleSessionRepository.revokeAdminSession(sessionId)
        }
    }

    fun reportSafetyLocation(
        orderId: String?,
        areaName: String,
        address: String,
        riskLevel: SafetyRiskLevel,
        reason: String,
        reporterName: String
    ) {
        runAction("Safety zone flagged") {
            engagementRepository.reportDeliveryLocationSafety(
                orderId = orderId,
                areaName = areaName,
                address = address,
                riskLevel = riskLevel,
                reason = reason,
                reporterName = reporterName,
                isAdminReporter = true
            )
        }
    }

    fun resolveSafetyLocation(
        location: DeliveryLocationSafety,
        discussionNote: String,
        nextStatus: SafetyResolutionStatus,
        adminConfirmed: Boolean
    ) {
        runAction("Safety review updated: ${nextStatus.label}") {
            engagementRepository.updateSafetyLocationDiscussion(
                locationId = location.id,
                orderId = location.orderId,
                discussionNote = discussionNote,
                nextStatus = nextStatus,
                adminConfirmed = adminConfirmed
            )
        }
    }

    fun respondToSupportTicket(
        ticket: SupportTicket,
        nextStatus: SupportTicketStatus,
        adminResponse: String
    ) {
        runAction("Ticket updated: ${nextStatus.label}") {
            engagementRepository.adminRespondToTicket(ticket, nextStatus, adminResponse)
        }
    }

    private fun runAction(
        successMessage: String,
        onDone: () -> Unit = {},
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = successMessage
                onDone()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Action failed"
            }
        }
    }

    private companion object {
        const val TAG = "AdminViewModel"
    }
}
