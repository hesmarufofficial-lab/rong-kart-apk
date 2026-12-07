package com.example.core.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val title: String) {
    CUSTOMER("Customer"),
    ADMIN("Administrator"),
    OWNER_ADMIN("Owner Admin"),
    DELIVERY_STAFF("Delivery Staff");

    val isAdminFamily: Boolean
        get() = this == ADMIN || this == OWNER_ADMIN

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

@Keep
@IgnoreExtraProperties
data class CustomerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val defaultAddress: String = "",
    val city: String = "",
    val postalCode: String = "",
    val photoUrl: String = "",
    val role: String = UserRole.CUSTOMER.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isProfileComplete: Boolean
        get() = displayName.isNotBlank() && phone.isNotBlank() && defaultAddress.isNotBlank() && city.isNotBlank()

    val resolvedRole: UserRole
        get() = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class CustomerAddress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "Home",
    val recipientName: String = "",
    val phone: String = "",
    val streetAddress: String = "",
    val city: String = "",
    val postalCode: String = "",
    val isDefault: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val formattedSummary: String
        get() = listOf(streetAddress, city, postalCode).filter { it.isNotBlank() }.joinToString(", ")
}

@Keep
@IgnoreExtraProperties
data class RecentlyViewedItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val title: String = "",
    val price: Double = 0.0,
    val imageUrl: String = "",
    val category: String = "",
    @ServerTimestamp val viewedAt: Timestamp? = null
)
