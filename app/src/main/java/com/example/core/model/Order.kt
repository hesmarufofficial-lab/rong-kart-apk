package com.example.core.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class OrderStatus(val label: String, val stepIndex: Int, val description: String) {
    PENDING("Pending", 0, "Awaiting confirmation from Rong Kart store team."),
    PENDING_WHATSAPP_CONFIRMATION(
        "Pending WhatsApp Confirmation",
        0,
        "WhatsApp order saved. Waiting for customer message & manual store Admin confirmation."
    ),
    ACCEPTED("Accepted", 1, "Order accepted and queued for fulfillment."),
    PROCESSING("Processing", 2, "Items are being picked and quality-checked."),
    PACKED("Packed", 3, "Order sealed, labeled, and ready for courier dispatch."),
    SHIPPED("Shipped", 4, "Dispatched from hub and assigned to a delivery courier."),
    OUT_FOR_DELIVERY("Out for Delivery", 5, "Courier is actively heading to your doorstep."),
    DELIVERED("Delivered", 6, "Package delivered safely. Thank you for shopping with Rong Kart!"),
    CANCELLED("Cancelled", -1, "This order was cancelled."),
    RETURN_REQUESTED("Return Requested", -1, "Return & refund request submitted for Admin review."),
    REFUNDED("Refunded", -1, "Refund processed by Rong Kart store Admin."),
    REJECTED("Rejected", -1, "Order could not be fulfilled.");

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING

        val activeProgressSteps = listOf(
            PENDING,
            ACCEPTED,
            PROCESSING,
            PACKED,
            SHIPPED,
            OUT_FOR_DELIVERY,
            DELIVERED
        )
    }
}

enum class StaffAssignmentStatus(val label: String) {
    UNASSIGNED("Unassigned"),
    ASSIGNED("Awaiting Staff Acceptance"),
    ACCEPTED("Accepted by Courier"),
    REJECTED("Declined by Courier");

    companion object {
        fun fromRaw(raw: String?): StaffAssignmentStatus =
            entries.firstOrNull { it.name == raw } ?: UNASSIGNED
    }
}

enum class PaymentMethod(val code: String, val label: String, val subtitle: String, val isAvailable: Boolean) {
    COD("COD", "Cash on Delivery", "Pay securely in cash or UPI upon package arrival", true),
    ONLINE("ONLINE", "Online Payment (Gateway Ready)", "Card / UPI gateway ready once merchant live keys are connected", false);

    companion object {
        fun fromCode(code: String?): PaymentMethod =
            entries.firstOrNull { it.code == code && it.isAvailable } ?: COD
    }
}

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val productId: String = "",
    val title: String = "",
    val imageUrl: String = "",
    val variant: String = "",
    val unitPrice: Double = 0.0,
    val quantity: Long = 1L
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "title" to title,
        "imageUrl" to imageUrl,
        "variant" to variant,
        "unitPrice" to unitPrice,
        "quantity" to quantity
    )
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val status: String = OrderStatus.PENDING.name,
    val paymentMethod: String = PaymentMethod.COD.code,
    val orderChannel: String = "IN_APP",
    val whatsappMessage: String? = null,
    val subtotal: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val discount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val itemCount: Long = 0L,
    val items: List<OrderLineItem> = emptyList(),
    val shippingName: String = "",
    val shippingPhone: String = "",
    val shippingAddress: String = "",
    val shippingCity: String = "",
    val shippingPostalCode: String = "",
    val trackingCode: String = "",
    val estimatedDeliveryText: String = "",
    val promoCode: String? = null,
    val cancellationRequested: Boolean = false,
    val cancellationReason: String? = null,
    val returnRequested: Boolean = false,
    val returnReason: String? = null,
    val refundAmount: Double = 0.0,
    val deliveryStaffId: String? = null,
    val deliveryStaffName: String? = null,
    val staffAssignmentStatus: String = StaffAssignmentStatus.UNASSIGNED.name,
    val deliveryLat: Double? = null,
    val deliveryLng: Double? = null,
    val locationSharingEnabled: Boolean = false,
    val deliverySafetyFlagged: Boolean = false,
    val safetyConfirmed: Boolean = false,
    val safetyNote: String? = null,
    val deliveryProblemNote: String? = null,
    val deliveryEarnings: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedStatus: OrderStatus
        get() = OrderStatus.fromRaw(status)

    val resolvedPaymentMethod: PaymentMethod
        get() = PaymentMethod.fromCode(paymentMethod)

    val resolvedStaffAssignmentStatus: StaffAssignmentStatus
        get() = StaffAssignmentStatus.fromRaw(staffAssignmentStatus)

    val isWhatsAppOrder: Boolean
        get() = orderChannel == "WHATSAPP" || resolvedStatus == OrderStatus.PENDING_WHATSAPP_CONFIRMATION
}
