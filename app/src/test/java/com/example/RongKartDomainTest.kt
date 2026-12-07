package com.example

import com.example.core.model.AppSettings
import com.example.core.model.CartItem
import com.example.core.model.Order
import com.example.core.model.OrderStatus
import com.example.core.model.PaymentMethod
import com.example.core.model.Product
import com.example.core.model.UserRole
import com.example.core.whatsapp.WhatsAppOrderFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RongKartDomainTest {

    @Test
    fun orderStatusHasSevenActiveTrackingStages() {
        val steps = OrderStatus.activeProgressSteps
        assertEquals(7, steps.size)
        assertEquals(
            listOf(
                OrderStatus.PENDING,
                OrderStatus.ACCEPTED,
                OrderStatus.PROCESSING,
                OrderStatus.PACKED,
                OrderStatus.SHIPPED,
                OrderStatus.OUT_FOR_DELIVERY,
                OrderStatus.DELIVERED
            ),
            steps
        )
        assertEquals(OrderStatus.PENDING_WHATSAPP_CONFIRMATION, OrderStatus.fromRaw("PENDING_WHATSAPP_CONFIRMATION"))
        assertEquals(OrderStatus.RETURN_REQUESTED, OrderStatus.fromRaw("RETURN_REQUESTED"))
        assertEquals(OrderStatus.REFUNDED, OrderStatus.fromRaw("REFUNDED"))
    }

    @Test
    fun onlinePaymentRemainsDisabledUntilGatewayConfigured() {
        assertTrue(PaymentMethod.COD.isAvailable)
        assertFalse(PaymentMethod.ONLINE.isAvailable)
        assertEquals(PaymentMethod.COD, PaymentMethod.fromCode("ONLINE"))
    }

    @Test
    fun productGallerySkuAndAvailabilityBehavior() {
        val product = Product(
            id = "prod_abc123",
            sku = "",
            title = "Headphones",
            price = 100.0,
            originalPrice = 125.0,
            stockCount = 5L,
            available = true,
            imageUrl = "https://example.com/a.jpg",
            imageUrls = listOf("https://example.com/a.jpg", "https://example.com/b.jpg")
        )
        assertEquals(20, product.discountPercent)
        assertEquals("RK-ABC123", product.effectiveSku)
        assertTrue(product.inStock)
        assertEquals(
            listOf("https://example.com/a.jpg", "https://example.com/b.jpg"),
            product.galleryImages
        )

        val unavailable = product.copy(sku = "CUSTOM-99", available = false)
        assertEquals("CUSTOM-99", unavailable.effectiveSku)
        assertFalse(unavailable.inStock)
    }

    @Test
    fun userRoleMappingCoversAllSystems() {
        assertEquals(UserRole.OWNER_ADMIN, UserRole.fromRaw("OWNER_ADMIN"))
        assertEquals(UserRole.DELIVERY_STAFF, UserRole.fromRaw("DELIVERY_STAFF"))
        assertEquals(UserRole.CUSTOMER, UserRole.fromRaw("unknown"))
    }

    @Test
    fun whatsAppOrderFormatterBuildsStructuredMessageAndClickToChatUrl() {
        val items = listOf(
            CartItem(
                id = "c1",
                productId = "p1",
                productTitle = "AeroPods Pro",
                selectedVariant = "Midnight",
                unitPrice = 79.0,
                quantity = 2L
            )
        )
        val message = WhatsAppOrderFormatter.buildOrderMessage(
            orderNumber = "RK-102030",
            customerName = "Amina Rahman",
            customerPhone = "+880 1711-000111",
            items = items,
            subtotal = 158.0,
            discount = 15.8,
            deliveryCharge = 0.0,
            totalAmount = 142.2,
            deliveryAddress = "House 12, Road 4, Dhaka 1205",
            promoCode = "RONG10"
        )
        assertTrue(message.contains("RK-102030"))
        assertTrue(message.contains("Amina Rahman"))
        assertTrue(message.contains("AeroPods Pro (Midnight) x2"))
        assertTrue(message.contains("RONG10"))
        assertTrue(message.contains("Delivery Charge: FREE"))
        assertTrue(message.contains("Pending WhatsApp Confirmation"))

        val url = WhatsAppOrderFormatter.buildClickToChatUrl("+1 (555) 010-9988", message)
        assertTrue(url.startsWith("https://wa.me/15550109988?text="))
        assertFalse(url.contains("+"))

        val supportUrl = WhatsAppOrderFormatter.buildSupportChatUrl("+8801711000111", "Amina")
        assertTrue(supportUrl.startsWith("https://wa.me/8801711000111?text="))
        assertTrue(supportUrl.contains("Amina"))
    }

    @Test
    fun appSettingsChecksCityServiceabilityAndMaintenance() {
        val settings = AppSettings(
            serviceAvailable = true,
            deliveryAreas = listOf("San Francisco", "Dhaka", "Chattogram")
        )
        assertTrue(settings.isCityServiceable("dhaka"))
        assertTrue(settings.isCityServiceable("South San Francisco"))
        assertFalse(settings.isCityServiceable("Mars Colony"))

        val paused = settings.copy(serviceAvailable = false)
        assertFalse(paused.isCityServiceable("Dhaka"))
    }

    @Test
    fun orderWhatsAppFlagMatchesChannelOrStatus() {
        val waByChannel = Order(orderChannel = "WHATSAPP", status = OrderStatus.ACCEPTED.name)
        val waByStatus = Order(orderChannel = "IN_APP", status = OrderStatus.PENDING_WHATSAPP_CONFIRMATION.name)
        val regular = Order(orderChannel = "IN_APP", status = OrderStatus.PENDING.name)
        assertTrue(waByChannel.isWhatsAppOrder)
        assertTrue(waByStatus.isWhatsAppOrder)
        assertFalse(regular.isWhatsAppOrder)
    }
}
