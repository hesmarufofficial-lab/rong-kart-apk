package com.example.data

import com.example.core.model.DeliveryLocationSafety
import com.example.core.model.NotificationItem
import com.example.core.model.Review
import com.example.core.model.SafetyResolutionStatus
import com.example.core.model.SafetyRiskLevel
import com.example.core.model.StockAlert
import com.example.core.model.SupportTicket
import com.example.core.model.SupportTicketStatus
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

class EngagementRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProductReviews(productId: String): Flow<List<Review>> = flow {
        val uid = requireUserId()
        val path = "reviews"
        emitAll(
            db.collection(path)
                .whereEqualTo("productId", productId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Review::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun submitReview(
        productId: String,
        authorName: String,
        rating: Int,
        comment: String
    ): Result<Unit> {
        val reviewId = "rev_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "reviews/$reviewId"
        return try {
            val uid = requireUserId()
            require(comment.trim().length >= 2) { "Please write at least 2 characters in your review." }
            db.collection("reviews").document(reviewId).set(
                mapOf(
                    "productId" to productId.take(128),
                    "userId" to uid,
                    "authorName" to authorName.trim().ifBlank { "Rong Kart Shopper" }.take(80),
                    "rating" to rating.coerceIn(1, 5).toLong(),
                    "comment" to comment.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeNotifications(userId: String): Flow<List<NotificationItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "notifications"
        emitAll(
            db.collection(path)
                .whereEqualTo("recipientUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun createNotification(
        recipientUid: String,
        title: String,
        message: String,
        category: String,
        relatedOrderId: String? = null
    ): Result<Unit> {
        val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "notifications/$notifId"
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any>(
                "recipientUid" to recipientUid.take(128),
                "title" to title.take(120),
                "message" to message.take(400),
                "category" to category.take(40),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!relatedOrderId.isNullOrBlank()) {
                payload["relatedOrderId"] = relatedOrderId.take(128)
            }
            db.collection("notifications").document(notifId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId).update(
                mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMyStockAlerts(userId: String): Flow<List<StockAlert>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "stockAlerts"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StockAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun subscribeStockAlert(
        productId: String,
        productTitle: String,
        email: String
    ): Result<Unit> {
        var path = "stockAlerts"
        return try {
            val uid = requireUserId()
            val cleanProdId = productId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(50)
            val cleanUid = uid.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40)
            val alertId = "alert_${cleanUid}_${cleanProdId}".take(128)
            path = "stockAlerts/$alertId"
            val cleanEmail = email.trim().ifBlank { auth.currentUser?.email ?: "shopper@rongkart.com" }.take(160)
            db.collection("stockAlerts").document(alertId).set(
                mapOf(
                    "userId" to uid,
                    "productId" to productId.take(128),
                    "productTitle" to productTitle.trim().take(160),
                    "email" to cleanEmail,
                    "notified" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeMySupportTickets(userId: String): Flow<List<SupportTicket>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "supportTickets"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeAllSupportTickets(): Flow<List<SupportTicket>> = flow {
        val uid = requireUserId()
        val path = "supportTickets"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun createSupportTicket(
        customerName: String,
        customerEmail: String,
        category: String,
        subject: String,
        message: String,
        orderId: String? = null,
        orderNumber: String? = null
    ): Result<Unit> {
        val ticketId = "tkt_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "supportTickets/$ticketId"
        return try {
            val uid = requireUserId()
            require(subject.trim().length >= 3) { "Subject must be at least 3 characters." }
            require(message.trim().length >= 5) { "Message must be at least 5 characters." }

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "customerName" to customerName.trim().ifBlank { "Rong Kart Shopper" }.take(80),
                "customerEmail" to customerEmail.trim().take(160),
                "category" to category.trim().ifBlank { "ORDER_HELP" }.take(40),
                "subject" to subject.trim().take(120),
                "message" to message.trim().take(1000),
                "status" to SupportTicketStatus.OPEN.name,
                "adminResponse" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!orderId.isNullOrBlank()) {
                payload["orderId"] = orderId.take(128)
            }
            if (!orderNumber.isNullOrBlank()) {
                payload["orderNumber"] = orderNumber.take(32)
            }
            db.collection("supportTickets").document(ticketId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminRespondToTicket(
        ticket: SupportTicket,
        nextStatus: SupportTicketStatus,
        adminResponse: String
    ): Result<Unit> {
        val path = "supportTickets/${ticket.id}"
        return try {
            requireUserId()
            val cleanReply = adminResponse.trim().take(1000)
            val batch = db.batch()
            batch.update(
                db.collection("supportTickets").document(ticket.id),
                mapOf(
                    "status" to nextStatus.name,
                    "adminResponse" to cleanReply,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (cleanReply.isNotBlank()) {
                val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(14)}"
                batch.set(
                    db.collection("notifications").document(notifId),
                    mapOf(
                        "recipientUid" to ticket.userId,
                        "title" to "Support Update: ${ticket.subject.take(60)}",
                        "message" to cleanReply.take(400),
                        "category" to "SUPPORT",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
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

    fun observeDeliverySafetyLocations(): Flow<List<DeliveryLocationSafety>> = flow {
        val uid = requireUserId()
        val path = "deliveryLocations"
        emitAll(
            db.collection(path).snapshots()
                .map { snap ->
                    snap.toObjects(DeliveryLocationSafety::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun reportDeliveryLocationSafety(
        orderId: String?,
        areaName: String,
        address: String,
        riskLevel: SafetyRiskLevel,
        reason: String,
        reporterName: String,
        isAdminReporter: Boolean
    ): Result<Unit> {
        val locId = "loc_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "deliveryLocations/$locId"
        return try {
            val uid = requireUserId()
            require(areaName.trim().length >= 2) { "Area name must be at least 2 characters" }
            require(address.trim().length >= 3) { "Address is required" }
            require(reason.trim().length >= 3) { "Safety reason is required" }

            val payload = mutableMapOf<String, Any>(
                "areaName" to areaName.trim().take(100),
                "address" to address.trim().take(240),
                "riskLevel" to riskLevel.name,
                "reason" to reason.trim().take(300),
                "discussionNote" to if (isAdminReporter) "Flagged by Admin for courier caution" else "Reported by courier; discussion required before attempt.",
                "status" to SafetyResolutionStatus.OPEN.name,
                "adminConfirmed" to false,
                "reportedByUid" to uid,
                "reportedByName" to reporterName.trim().ifBlank { "Rong Kart Staff" }.take(80),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!orderId.isNullOrBlank()) {
                payload["orderId"] = orderId.take(128)
            }

            val batch = db.batch()
            batch.set(db.collection("deliveryLocations").document(locId), payload)
            if (!orderId.isNullOrBlank()) {
                batch.update(
                    db.collection("orders").document(orderId),
                    mapOf(
                        "deliverySafetyFlagged" to true,
                        "safetyNote" to reason.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSafetyLocationDiscussion(
        locationId: String,
        orderId: String?,
        discussionNote: String,
        nextStatus: SafetyResolutionStatus,
        adminConfirmed: Boolean
    ): Result<Unit> {
        val path = "deliveryLocations/$locationId"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("deliveryLocations").document(locationId),
                mapOf(
                    "discussionNote" to discussionNote.trim().take(500),
                    "status" to nextStatus.name,
                    "adminConfirmed" to adminConfirmed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (!orderId.isNullOrBlank()) {
                val orderUpdates = mutableMapOf<String, Any>(
                    "safetyNote" to discussionNote.trim().take(300),
                    "safetyConfirmed" to adminConfirmed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (nextStatus == SafetyResolutionStatus.CONFIRMED_SAFE) {
                    orderUpdates["deliverySafetyFlagged"] = false
                }
                batch.update(db.collection("orders").document(orderId), orderUpdates)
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
}
