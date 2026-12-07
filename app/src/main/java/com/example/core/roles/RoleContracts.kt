package com.example.core.roles

import com.example.core.model.Order
import com.example.core.model.OrderStatus
import com.example.core.model.Product
import com.example.core.model.UserRole
import kotlinx.coroutines.flow.Flow

/**
 * Architectural extension contracts preparing Rong Kart for multi-role expansion:
 * - Admin Dashboard: Manage catalog products, inventory, and assign orders to delivery staff.
 * - Delivery Staff App/Mode: View assigned deliveries and advance live order tracking states.
 *
 * Security rules in `firestore.rules` already enforce role boundaries via `/admins/{uid}`
 * and `/deliveryStaff/{uid}` collections.
 */
data class RoleSessionInfo(
    val userId: String,
    val role: UserRole
)

interface AdminCatalogManager {
    fun observeAllCatalogProducts(): Flow<List<Product>>
    suspend fun upsertProduct(product: Product): Result<Unit>
    suspend fun deleteProduct(productId: String): Result<Unit>
}

interface AdminOrderCoordinator {
    fun observeAllOrders(): Flow<List<Order>>
    suspend fun assignDeliveryStaff(
        orderId: String,
        staffId: String,
        staffName: String
    ): Result<Unit>
    suspend fun updateOrderStatus(orderId: String, nextStatus: OrderStatus): Result<Unit>
}

interface DeliveryStaffCoordinator {
    fun observeAssignedDeliveries(staffId: String): Flow<List<Order>>
    suspend fun updateDeliveryProgress(
        orderId: String,
        nextStatus: OrderStatus,
        estimatedDeliveryText: String
    ): Result<Unit>
}
