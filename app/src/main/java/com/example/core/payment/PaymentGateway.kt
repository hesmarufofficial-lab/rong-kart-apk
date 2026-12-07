package com.example.core.payment

/**
 * Payment Gateway Abstraction preparing Rong Kart for future server-verified
 * online payment processing (e.g. Stripe PaymentSheet, Razorpay, Google Pay PSP).
 *
 * Security Invariant: Online payments MUST be created and verified via a trusted
 * backend webhook/Cloud Function. Client apps must NEVER simulate a successful
 * online payment response.
 */
sealed interface OnlinePaymentResult {
    data class NotConfigured(val reason: String) : OnlinePaymentResult
    data class PendingBackendVerification(val transactionRef: String) : OnlinePaymentResult
    data class Failed(val errorMessage: String) : OnlinePaymentResult
}

interface OnlinePaymentGateway {
    val isConfigured: Boolean
    val providerName: String

    suspend fun initiateCheckoutSession(
        orderId: String,
        amountInMinorUnits: Long,
        currencyCode: String
    ): OnlinePaymentResult
}

class UnconfiguredOnlinePaymentGateway : OnlinePaymentGateway {
    override val isConfigured: Boolean = false
    override val providerName: String = "Online Payment Gateway (Pending Merchant Setup)"

    override suspend fun initiateCheckoutSession(
        orderId: String,
        amountInMinorUnits: Long,
        currencyCode: String
    ): OnlinePaymentResult {
        return OnlinePaymentResult.NotConfigured(
            "Online payment gateway requires server merchant keys and webhook verification. Use Cash on Delivery."
        )
    }
}
