package com.example.core.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = UserRole.ADMIN.name,
    val active: Boolean = true,
    val grantedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminDeviceSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val deviceName: String = "",
    val platform: String = "Android",
    val revoked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val lastActiveAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeliveryStaffRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val phone: String = "",
    val vehicleType: String = "Bike / Scooter",
    val active: Boolean = true,
    val available: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val productId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val recipientUid: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "ORDER",
    val relatedOrderId: String? = null,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class SafetyRiskLevel(val label: String) {
    LOW("Low Risk"),
    CAUTION("Caution"),
    UNSAFE("Unsafe / Inaccessible");

    companion object {
        fun fromRaw(raw: String?): SafetyRiskLevel =
            entries.firstOrNull { it.name == raw } ?: CAUTION
    }
}

enum class SafetyResolutionStatus(val label: String) {
    OPEN("Open Review"),
    DISCUSSED("Discussed with Team"),
    CONFIRMED_SAFE("Confirmed Safe to Deliver"),
    REROUTED_OR_CANCELLED("Rerouted / Cancelled");

    companion object {
        fun fromRaw(raw: String?): SafetyResolutionStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class DeliveryLocationSafety(
    @DocumentId val id: String = "",
    val orderId: String? = null,
    val areaName: String = "",
    val address: String = "",
    val riskLevel: String = SafetyRiskLevel.CAUTION.name,
    val reason: String = "",
    val discussionNote: String = "",
    val status: String = SafetyResolutionStatus.OPEN.name,
    val adminConfirmed: Boolean = false,
    val reportedByUid: String = "",
    val reportedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedRiskLevel: SafetyRiskLevel
        get() = SafetyRiskLevel.fromRaw(riskLevel)

    val resolvedStatus: SafetyResolutionStatus
        get() = SafetyResolutionStatus.fromRaw(status)
}

enum class SupportTicketStatus(val label: String) {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved"),
    CLOSED("Closed");

    companion object {
        fun fromRaw(raw: String?): SupportTicketStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val orderId: String? = null,
    val orderNumber: String? = null,
    val category: String = "ORDER_HELP",
    val subject: String = "",
    val message: String = "",
    val status: String = SupportTicketStatus.OPEN.name,
    val adminResponse: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedStatus: SupportTicketStatus
        get() = SupportTicketStatus.fromRaw(status)
}

data class FaqItem(
    val id: String,
    val question: String,
    val answer: String
)

object DefaultFaqs {
    val items = listOf(
        FaqItem(
            id = "faq_whatsapp",
            question = "How does Order via WhatsApp work?",
            answer = "Tap Order via WhatsApp on any product or your cart. We save the order in Pending WhatsApp Confirmation status and open WhatsApp with your complete itemized message. Review and tap Send—our Admin confirms it once received."
        ),
        FaqItem(
            id = "faq_tracking",
            question = "How do I track my delivery courier live?",
            answer = "Open any active order from Orders or Account. You can follow all 7 stages from Pending to Delivered, and view the live GPS map link once the courier turns on location sharing during Out for Delivery."
        ),
        FaqItem(
            id = "faq_returns",
            question = "How do returns and refunds work?",
            answer = "Within 30 days of delivery, open your Delivered order and tap Request Return & Refund. Our Admin team reviews the request and updates your order status to Refunded once approved."
        ),
        FaqItem(
            id = "faq_payment",
            question = "What payment methods are accepted?",
            answer = "Cash on Delivery (COD) is currently active across all serviceable delivery zones. Card/UPI online checkout is gateway-ready for live merchant keys."
        )
    )
}
