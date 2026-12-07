package com.example.core.whatsapp

import com.example.core.model.CartItem
import java.net.URLEncoder
import java.text.NumberFormat
import java.util.Locale

object WhatsAppOrderFormatter {

    fun sanitizePhoneDigits(phoneNumber: String): String =
        phoneNumber.filter { it.isDigit() }

    fun buildOrderMessage(
        orderNumber: String,
        customerName: String,
        customerPhone: String,
        items: List<CartItem>,
        subtotal: Double,
        discount: Double,
        deliveryCharge: Double,
        totalAmount: Double,
        deliveryAddress: String,
        promoCode: String? = null
    ): String {
        val currency = NumberFormat.getCurrencyInstance(Locale.US)
        val itemLines = items.joinToString("\n") { item ->
            val variantSuffix = if (item.selectedVariant.isNotBlank()) " (${item.selectedVariant})" else ""
            val lineTotal = currency.format(item.unitPrice * item.quantity)
            val unitPrice = currency.format(item.unitPrice)
            "• ${item.productTitle}$variantSuffix x${item.quantity} @ $unitPrice = $lineTotal"
        }

        return buildString {
            appendLine("*RONG KART – NEW WHATSAPP ORDER*")
            appendLine("Order Ref: $orderNumber")
            appendLine("Customer: $customerName")
            appendLine("Phone: $customerPhone")
            appendLine()
            appendLine("*Order Items:*")
            appendLine(itemLines)
            appendLine()
            appendLine("Subtotal: ${currency.format(subtotal)}")
            if (discount > 0.0) {
                val codeSuffix = if (!promoCode.isNullOrBlank()) " ($promoCode)" else ""
                appendLine("Discount$codeSuffix: -${currency.format(discount)}")
            }
            appendLine("Delivery Charge: ${if (deliveryCharge <= 0.0) "FREE" else currency.format(deliveryCharge)}")
            appendLine("*Total Amount: ${currency.format(totalAmount)}*")
            appendLine()
            appendLine("*Delivery Address:*")
            appendLine(deliveryAddress)
            appendLine()
            append("Status: Pending WhatsApp Confirmation. Please reply to confirm this order.")
        }
    }

    fun buildClickToChatUrl(shopWhatsAppNumber: String, message: String): String {
        val cleanNumber = sanitizePhoneDigits(shopWhatsAppNumber)
        val encoded = URLEncoder.encode(message, "UTF-8").replace("+", "%20")
        return if (cleanNumber.isNotBlank()) {
            "https://wa.me/$cleanNumber?text=$encoded"
        } else {
            "https://wa.me/?text=$encoded"
        }
    }

    fun buildSupportChatUrl(shopWhatsAppNumber: String, customerName: String): String {
        val msg = "Hello RONG KART Support, I am $customerName and I need assistance with my order."
        return buildClickToChatUrl(shopWhatsAppNumber, msg)
    }
}
