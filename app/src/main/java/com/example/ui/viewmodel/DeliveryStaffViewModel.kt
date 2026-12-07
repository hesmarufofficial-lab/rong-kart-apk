package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.AppSettings
import com.example.core.model.DeliveryLocationSafety
import com.example.core.model.DeliveryStaffRecord
import com.example.core.model.NotificationItem
import com.example.core.model.Order
import com.example.core.model.OrderStatus
import com.example.core.model.SafetyRiskLevel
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

class DeliveryStaffViewModel(
    private val orderRepository: OrderRepository,
    private val roleSessionRepository: RoleSessionRepository,
    private val engagementRepository: EngagementRepository,
    private val catalogRepository: CatalogRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val assignedOrders: StateFlow<List<Order>> =
        orderRepository.observeAssignedOrdersForStaff(currentUserId)
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Staff assigned orders error", e)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val appSettings: StateFlow<AppSettings> =
        catalogRepository.observeAppSettings()
            .catch { e ->
                if (e is CancellationException) throw e
                emit(AppSettings())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettings())

    val deliveredCount: StateFlow<Int> =
        assignedOrders
            .map { orders -> orders.count { it.resolvedStatus == OrderStatus.DELIVERED } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val totalEarnings: StateFlow<Double> =
        assignedOrders
            .map { orders ->
                orders.filter { it.resolvedStatus == OrderStatus.DELIVERED }
                    .sumOf { it.deliveryEarnings.coerceAtLeast(0.0) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0.0)

    val staffProfile: StateFlow<DeliveryStaffRecord?> =
        roleSessionRepository.observeMyDeliveryStaffProfile(currentUserId)
            .catch { e ->
                if (e is CancellationException) throw e
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val deliverySafetyLocations: StateFlow<List<DeliveryLocationSafety>> =
        engagementRepository.observeDeliverySafetyLocations()
            .catch { e ->
                if (e is CancellationException) throw e
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<NotificationItem>> =
        engagementRepository.observeNotifications(currentUserId)
            .catch { e ->
                if (e is CancellationException) throw e
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun respondToTask(order: Order, accept: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = orderRepository.staffRespondToTask(order, accept)
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = if (accept) {
                    "Accepted delivery ${order.orderNumber}"
                } else {
                    "Declined delivery ${order.orderNumber}"
                }
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to update task"
            }
        }
    }

    fun updateDeliveryStatus(order: Order, nextStatus: OrderStatus, etaText: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val payout = if (nextStatus == OrderStatus.DELIVERED) {
                appSettings.value.defaultCourierPayout.coerceAtLeast(0.0)
            } else {
                0.0
            }
            val res = orderRepository.staffUpdateDeliveryProgress(
                order = order,
                nextStatus = nextStatus,
                etaText = etaText,
                payoutEarnings = payout
            )
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = if (nextStatus == OrderStatus.DELIVERED && payout > 0.0) {
                    String.format(
                        Locale.US,
                        "Delivered %s (+$%.2f courier payout earned)",
                        order.orderNumber,
                        payout
                    )
                } else {
                    "Updated ${order.orderNumber} to ${nextStatus.label}"
                }
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Unable to update delivery status"
            }
        }
    }

    fun reportDeliveryProblem(orderId: String, problemNote: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = orderRepository.staffReportDeliveryProblem(orderId, problemNote)
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = "Delivery problem reported to customer & store Admin"
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Unable to report delivery problem"
            }
        }
    }

    fun updateLiveLocation(orderId: String, latitude: Double?, longitude: Double?, sharingEnabled: Boolean) {
        viewModelScope.launch {
            val res = orderRepository.staffUpdateLiveLocation(orderId, latitude, longitude, sharingEnabled)
            res.onSuccess {
                _actionMessage.value = if (sharingEnabled) {
                    "Live GPS location shared for customer & admin"
                } else {
                    "Live location sharing paused"
                }
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Unable to update live location"
            }
        }
    }

    fun reportUnsafeLocation(
        order: Order?,
        areaName: String,
        address: String,
        riskLevel: SafetyRiskLevel,
        reason: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val name = staffProfile.value?.displayName ?: "Delivery Courier"
            val res = engagementRepository.reportDeliveryLocationSafety(
                orderId = order?.id,
                areaName = areaName,
                address = address,
                riskLevel = riskLevel,
                reason = reason,
                reporterName = name,
                isAdminReporter = false
            )
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = "Unsafe location reported. Admin confirmation required before attempting delivery."
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to report safety concern"
            }
        }
    }

    fun updateAvailability(phone: String, vehicleType: String, available: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = roleSessionRepository.updateOwnStaffAvailability(phone, vehicleType, available)
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = "Staff profile updated"
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Failed to update staff profile"
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            engagementRepository.markNotificationRead(id)
        }
    }

    private companion object {
        const val TAG = "DeliveryStaffViewModel"
    }
}
