package com.example.data

import com.example.core.model.CartItem
import com.example.core.model.Order
import com.example.core.model.OrderLineItem
import com.example.core.model.OrderStatus
import com.example.core.model.PaymentMethod
import com.example.core.model.StaffAssignmentStatus
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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
import kotlin.math.roundToInt

class OrderRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeCustomerOrders(userId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user orders observation." }
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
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

    fun observeAllOrdersForAdmin(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        val path = "orders"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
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

    fun observeAssignedOrdersForStaff(staffId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        check(uid == staffId) { "Refusing cross-staff order observation." }
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("deliveryStaffId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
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

    suspend fun placeOrder(
        cartItems: List<CartItem>,
        shippingName: String,
        shippingPhone: String,
        shippingAddress: String,
        shippingCity: String,
        paymentMethod: PaymentMethod,
        promoCode: String?,
        freeDeliveryThreshold: Double,
        standardDeliveryFee: Double,
        discountPercentOverride: Int? = null,
        shippingPostalCode: String = "",
        orderChannel: String = "IN_APP",
        whatsappMessage: String? = null,
        clearCart: Boolean = true
    ): Result<String> {
        var docPath = "orders"
        return try {
            val uid = requireUserId()
            require(paymentMethod == PaymentMethod.COD) {
                "Only Cash on Delivery is active. Online payment requires server gateway setup."
            }
            require(cartItems.isNotEmpty() && cartItems.size <= 50) {
                "Cart must contain between 1 and 50 items to place an order."
            }
            val cleanName = shippingName.trim().take(80)
            val cleanPhone = shippingPhone.trim().take(30)
            val cleanAddress = shippingAddress.trim().take(240)
            val cleanCity = shippingCity.trim().take(80)
            val cleanPostal = shippingPostalCode.trim().take(24)
            val cleanChannel = if (orderChannel == "WHATSAPP") "WHATSAPP" else "IN_APP"

            require(cleanName.length >= 2) { "Recipient name must be at least 2 characters." }
            require(cleanPhone.length >= 5) { "Valid phone number is required." }
            require(cleanAddress.length >= 5) { "Complete street address is required." }
            require(cleanCity.length >= 2) { "City is required." }

            val subtotal = cartItems.sumOf { it.lineTotal }
            val deliveryFee = if (subtotal >= freeDeliveryThreshold) 0.0 else standardDeliveryFee
            val normalizedPromo = promoCode?.trim()?.uppercase()?.take(30)?.takeIf { it.isNotEmpty() }
            val discount = when {
                discountPercentOverride != null && discountPercentOverride > 0 ->
                    ((subtotal * (discountPercentOverride / 100.0)) * 100.0).roundToInt() / 100.0
                normalizedPromo == "RONG10" -> ((subtotal * 0.10) * 100.0).roundToInt() / 100.0
                normalizedPromo == "WELCOME20" -> if (subtotal >= 100.0) 20.0 else 0.0
                else -> 0.0
            }
            val totalAmount = ((subtotal - discount + deliveryFee).coerceAtLeast(0.0) * 100.0).roundToInt() / 100.0
            val itemCount = cartItems.sumOf { it.quantity }.coerceIn(1L, 500L)

            val orderId = "ord_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val orderNumber = "RK-${(100000..999999).random()}"
            val trackingCode = "RKT-${UUID.randomUUID().toString().uppercase().take(8)}"

            val initialStatus = if (cleanChannel == "WHATSAPP") {
                OrderStatus.PENDING_WHATSAPP_CONFIRMATION
            } else {
                OrderStatus.PENDING
            }
            val initialEta = if (cleanChannel == "WHATSAPP") {
                "Pending WhatsApp confirmation by Admin"
            } else {
                "Pending confirmation • Est. 2 business days"
            }

            val lineItems = cartItems.map { cart ->
                OrderLineItem(
                    productId = cart.productId,
                    title = cart.productTitle,
                    imageUrl = cart.productImageUrl,
                    variant = cart.selectedVariant,
                    unitPrice = cart.unitPrice,
                    quantity = cart.quantity
                ).toFirestoreMap()
            }

            val orderRef = db.collection("orders").document(orderId)
            docPath = orderRef.path

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "orderNumber" to orderNumber,
                "status" to initialStatus.name,
                "paymentMethod" to PaymentMethod.COD.code,
                "orderChannel" to cleanChannel,
                "subtotal" to subtotal,
                "deliveryFee" to deliveryFee,
                "discount" to discount,
                "totalAmount" to totalAmount,
                "itemCount" to itemCount,
                "items" to lineItems,
                "shippingName" to cleanName,
                "shippingPhone" to cleanPhone,
                "shippingAddress" to cleanAddress,
                "shippingCity" to cleanCity,
                "shippingPostalCode" to cleanPostal,
                "trackingCode" to trackingCode,
                "estimatedDeliveryText" to initialEta,
                "cancellationRequested" to false,
                "returnRequested" to false,
                "refundAmount" to 0.0,
                "staffAssignmentStatus" to StaffAssignmentStatus.UNASSIGNED.name,
                "locationSharingEnabled" to false,
                "deliverySafetyFlagged" to false,
                "safetyConfirmed" to false,
                "deliveryEarnings" to 0.0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!whatsappMessage.isNullOrBlank()) {
                payload["whatsappMessage"] = whatsappMessage.trim().take(2500)
            }
            if (normalizedPromo != null && discount > 0.0) {
                payload["promoCode"] = normalizedPromo
            }

            val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val notifRef = db.collection("notifications").document(notifId)

            val batch = db.batch()
            batch.set(orderRef, payload)
            batch.set(
                notifRef,
                mapOf(
                    "recipientUid" to uid,
                    "title" to if (cleanChannel == "WHATSAPP") {
                        "WhatsApp Order $orderNumber Saved"
                    } else {
                        "Order $orderNumber Placed"
                    },
                    "message" to if (cleanChannel == "WHATSAPP") {
                        "Send your pre-filled WhatsApp message. Store Admin will confirm upon receipt."
                    } else {
                        "Your Cash on Delivery order is pending store confirmation."
                    },
                    "category" to "ORDER",
                    "relatedOrderId" to orderId,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (clearCart) {
                cartItems.forEach { cartItem ->
                    if (cartItem.id.isNotBlank()) {
                        val cartRef = db.collection("users").document(uid)
                            .collection("cartItems").document(cartItem.id)
                        batch.delete(cartRef)
                    }
                }
            }
            batch.commit().await()

            Result.success(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelOrRequestCancellation(
        order: Order,
        reason: String
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            requireUserId()
            val cleanReason = reason.trim().ifBlank { "Customer requested cancellation" }.take(240)
            val status = order.resolvedStatus
            val updates = if (status == OrderStatus.PENDING || status == OrderStatus.PENDING_WHATSAPP_CONFIRMATION) {
                mapOf(
                    "status" to OrderStatus.CANCELLED.name,
                    "cancellationRequested" to true,
                    "cancellationReason" to cleanReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "cancellationRequested" to true,
                    "cancellationReason" to cleanReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.collection("orders").document(order.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestReturnAndRefund(
        order: Order,
        reason: String
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            requireUserId()
            require(order.resolvedStatus == OrderStatus.DELIVERED) {
                "Returns can only be requested for delivered orders."
            }
            val cleanReason = reason.trim().ifBlank { "Customer requested return & refund" }.take(300)
            val batch = db.batch()
            batch.update(
                db.collection("orders").document(order.id),
                mapOf(
                    "status" to OrderStatus.RETURN_REQUESTED.name,
                    "returnRequested" to true,
                    "returnReason" to cleanReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            batch.set(
                db.collection("notifications").document(notifId),
                mapOf(
                    "recipientUid" to order.userId,
                    "title" to "Return Requested: ${order.orderNumber}",
                    "message" to "Your return request is under Admin review.",
                    "category" to "ORDER",
                    "relatedOrderId" to order.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateOrderStatus(
        order: Order,
        nextStatus: OrderStatus,
        estimatedText: String? = null
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            requireUserId()
            val nextEta = estimatedText?.trim()?.takeIf { it.isNotBlank() }
                ?: when (nextStatus) {
                    OrderStatus.PENDING_WHATSAPP_CONFIRMATION -> "Awaiting WhatsApp confirmation"
                    OrderStatus.ACCEPTED -> "Order accepted • Preparing items"
                    OrderStatus.PROCESSING -> "Picking & verifying items at hub"
                    OrderStatus.PACKED -> "Packed & sealed • Ready for courier dispatch"
                    OrderStatus.SHIPPED -> "Dispatched with courier"
                    OrderStatus.OUT_FOR_DELIVERY -> "Courier en route to your address"
                    OrderStatus.DELIVERED -> "Delivered successfully"
                    OrderStatus.CANCELLED -> "Order cancelled"
                    OrderStatus.RETURN_REQUESTED -> "Return request under review"
                    OrderStatus.REFUNDED -> "Refund issued to customer"
                    OrderStatus.REJECTED -> "Order rejected by store"
                    OrderStatus.PENDING -> "Pending confirmation"
                }

            val batch = db.batch()
            val updates = mutableMapOf<String, Any>(
                "status" to nextStatus.name,
                "estimatedDeliveryText" to nextEta.take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (nextStatus == OrderStatus.REFUNDED) {
                updates["refundAmount"] = order.totalAmount.coerceAtLeast(0.0)
            }
            batch.update(db.collection("orders").document(order.id), updates)
            val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            batch.set(
                db.collection("notifications").document(notifId),
                mapOf(
                    "recipientUid" to order.userId,
                    "title" to "Order ${order.orderNumber}: ${nextStatus.label}",
                    "message" to nextEta.take(400),
                    "category" to "ORDER",
                    "relatedOrderId" to order.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminProcessRefund(
        order: Order,
        approve: Boolean,
        refundAmount: Double,
        note: String
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            requireUserId()
            val nextStatus = if (approve) OrderStatus.REFUNDED else OrderStatus.DELIVERED
            val safeRefund = if (approve) refundAmount.coerceIn(0.0, order.totalAmount.coerceAtLeast(0.0)) else 0.0
            val etaMessage = note.trim().ifBlank {
                if (approve) "Refund of $${String.format("%.2f", safeRefund)} approved" else "Return request declined"
            }.take(120)

            val batch = db.batch()
            batch.update(
                db.collection("orders").document(order.id),
                mapOf(
                    "status" to nextStatus.name,
                    "refundAmount" to safeRefund,
                    "estimatedDeliveryText" to etaMessage,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            batch.set(
                db.collection("notifications").document(notifId),
                mapOf(
                    "recipientUid" to order.userId,
                    "title" to "Order ${order.orderNumber}: ${nextStatus.label}",
                    "message" to etaMessage,
                    "category" to "ORDER",
                    "relatedOrderId" to order.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminAssignDeliveryStaff(
        order: Order,
        staffUid: String,
        staffName: String
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            val status = order.resolvedStatus
            val nextStatus = if (
                status == OrderStatus.PENDING ||
                status == OrderStatus.PENDING_WHATSAPP_CONFIRMATION ||
                status == OrderStatus.ACCEPTED ||
                status == OrderStatus.PROCESSING ||
                status == OrderStatus.PACKED
            ) {
                OrderStatus.SHIPPED.name
            } else {
                order.status
            }
            batch.update(
                db.collection("orders").document(order.id),
                mapOf(
                    "deliveryStaffId" to staffUid.take(128),
                    "deliveryStaffName" to staffName.take(80),
                    "staffAssignmentStatus" to StaffAssignmentStatus.ASSIGNED.name,
                    "status" to nextStatus,
                    "estimatedDeliveryText" to "Assigned to courier $staffName",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val staffNotifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            batch.set(
                db.collection("notifications").document(staffNotifId),
                mapOf(
                    "recipientUid" to staffUid,
                    "title" to "New Delivery Assigned: ${order.orderNumber}",
                    "message" to "Deliver to ${order.shippingName} (${order.shippingCity})",
                    "category" to "DELIVERY",
                    "relatedOrderId" to order.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminConfirmOrderSafety(
        orderId: String,
        confirmed: Boolean,
        safetyNote: String
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "safetyConfirmed" to confirmed,
                    "deliverySafetyFlagged" to !confirmed,
                    "safetyNote" to safetyNote.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun staffRespondToTask(
        order: Order,
        accept: Boolean
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            requireUserId()
            val assignmentStatus = if (accept) StaffAssignmentStatus.ACCEPTED.name else StaffAssignmentStatus.REJECTED.name
            val etaText = if (accept) "Courier accepted delivery task" else "Courier declined task; awaiting reassignment"
            db.collection("orders").document(order.id).update(
                mapOf(
                    "staffAssignmentStatus" to assignmentStatus,
                    "estimatedDeliveryText" to etaText,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun staffUpdateDeliveryProgress(
        order: Order,
        nextStatus: OrderStatus,
        etaText: String,
        payoutEarnings: Double = 0.0
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            requireUserId()
            if (order.deliverySafetyFlagged && !order.safetyConfirmed) {
                return Result.failure(
                    IllegalStateException("Safety confirmation with Admin is required before attempting flagged delivery.")
                )
            }
            val updates = mutableMapOf<String, Any>(
                "status" to nextStatus.name,
                "estimatedDeliveryText" to etaText.trim().take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (nextStatus == OrderStatus.DELIVERED) {
                updates["locationSharingEnabled"] = false
                if (payoutEarnings > 0.0) {
                    updates["deliveryEarnings"] = payoutEarnings.coerceIn(0.0, 10000.0)
                }
            }
            val batch = db.batch()
            batch.update(db.collection("orders").document(order.id), updates)
            val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            batch.set(
                db.collection("notifications").document(notifId),
                mapOf(
                    "recipientUid" to order.userId,
                    "title" to "Order ${order.orderNumber}: ${nextStatus.label}",
                    "message" to etaText.take(400),
                    "category" to "DELIVERY",
                    "relatedOrderId" to order.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun staffReportDeliveryProblem(
        orderId: String,
        problemNote: String
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            val cleanProblem = problemNote.trim().take(400)
            require(cleanProblem.length >= 3) { "Please describe the delivery issue." }
            db.collection("orders").document(orderId).update(
                mapOf(
                    "deliveryProblemNote" to cleanProblem,
                    "estimatedDeliveryText" to "Delivery delay reported: ${cleanProblem.take(70)}",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun staffUpdateLiveLocation(
        orderId: String,
        latitude: Double?,
        longitude: Double?,
        sharingEnabled: Boolean
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "locationSharingEnabled" to sharingEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (sharingEnabled && latitude != null && longitude != null) {
                updates["deliveryLat"] = latitude.coerceIn(-90.0, 90.0)
                updates["deliveryLng"] = longitude.coerceIn(-180.0, 180.0)
            }
            db.collection("orders").document(orderId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
