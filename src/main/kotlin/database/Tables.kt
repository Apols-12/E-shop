package com.example.database

import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.javatime.datetime
import java.time.LocalDateTime

object Users : LongIdTable("users") {
    val email = varchar("email", 255).uniqueIndex()
    val passwordHash = varchar("password_hash", 255)
    val fullName = varchar("full_name", 255)
    val avatarUrl = varchar("avatar_url", 500).nullable()
    val role = varchar("role", 20).default("user") // shop, user, admin
    val emailVerified = bool("email_verified").default(false)
    val createdAt = datetime("created_at").default(LocalDateTime.now())
    val updatedAt = datetime("updated_at").default(LocalDateTime.now())
}

object UserVerificationCodes : LongIdTable("user_verification_codes") {
    val userId = reference("user_id", Users, onDelete = ReferenceOption.CASCADE)
    val code = varchar("code", 10)
    val type = varchar("type", 20)
    val expiresAt = datetime("expires_at")
    val used = bool("used").default(false)
}

object Shops : LongIdTable("shops") {
    val ownerId = reference("owner_id", Users, onDelete = ReferenceOption.CASCADE)
    val name = varchar("name", 255)
    val description = text("description")
    val address = text("address")
    val country = varchar("country", 100)
    val city = varchar("city", 100)
    val phone = varchar("phone", 200)
    val longitude = double("longitude").nullable()
    val latitude = double("latitude").nullable()
    val logoUrl = varchar("logo_url", 500).nullable()
    val bannerUrl = varchar("banner_url", 500).nullable()
    val active = bool("active").default(true)
    val createdAt = datetime("created_at").default(LocalDateTime.now())
    val updatedAt = datetime("updated_at").default(LocalDateTime.now())
}

object Products : LongIdTable("products") {
    val shopId = reference("shop_id", Shops, onDelete = ReferenceOption.CASCADE)
    val name = varchar("name", 255)
    val description = text("description")
    val price = decimal("price", 10, 2)
    val quantity = integer("quantity")
    val sku = varchar("sku", 100).nullable().uniqueIndex()
    val active = bool("active").default(true)
    val createdAt = datetime("created_at").default(LocalDateTime.now())
    val updatedAt = datetime("updated_at").default(LocalDateTime.now())
}

object ProductImages : LongIdTable("product_images") {
    val productId = reference("product_id", Products, onDelete = ReferenceOption.CASCADE)
    val imageUrl = varchar("image_url", 500)
    val isPrimary = bool("is_primary").default(false)
    val sortOrder = integer("sort_order").default(0)
}

object Orders : LongIdTable("orders") {
    val userId = reference("user_id", Users)
    val shopId = reference("shop_id", Shops)
    val orderNumber = varchar("order_number", 50).uniqueIndex()
    val totalAmount = decimal("total_amount", 10, 2)
    val status = varchar("status", 30).default("pending")
    val paymentStatus = varchar("payment_status", 30).default("pending")
    val paymentReference = varchar("payment_reference", 255).nullable()
    val shippingAddress = text("shipping_address")
    val createdAt = datetime("created_at").default(LocalDateTime.now())
    val updatedAt = datetime("updated_at").default(LocalDateTime.now())
}

object OrderItems : LongIdTable("order_items") {
    val orderId = reference("order_id", Orders, onDelete = ReferenceOption.CASCADE)
    val productId = reference("product_id", Products)
    val quantity = integer("quantity")
    val unitPrice = decimal("unit_price", 10, 2)
    val totalPrice = decimal("total_price", 10, 2)
}

object Messages : LongIdTable("messages") {
    val senderId = reference("sender_id", Users)
    val receiverId = reference("receiver_id", Users)
    val subject = varchar("subject", 255)
    val content = text("content")
    val read = bool("read").default(false)
    val createdAt = datetime("created_at").default(LocalDateTime.now())
    val deletedBySender = bool("deleted_by_sender").default(false)
    val deletedByReceiver = bool("deleted_by_receiver").default(false)
}

object Subscriptions : LongIdTable("subscriptions") {
    val shopId = reference("shop_id", Shops).uniqueIndex()
    val plan = varchar("plan", 50)
    val status = varchar("status", 30)
    val startDate = datetime("start_date")
    val endDate = datetime("end_date")
    val autoRenew = bool("auto_renew").default(true)
    val paystackSubscriptionCode = varchar("paystack_subscription_code", 255).nullable()
    val paystackEmailToken = varchar("paystack_email_token", 255).nullable()
    val createdAt = datetime("created_at").default(LocalDateTime.now())
    val updatedAt = datetime("updated_at").default(LocalDateTime.now())
}

object Payments : LongIdTable("payments") {
    val userId = reference("user_id", Users)
    val orderId = reference("order_id", Orders).nullable()
    val subscriptionId = reference("subscription_id", Subscriptions).nullable()
    val amount = decimal("amount", 10, 2)
    val currency = varchar("currency", 3).default("NGN")
    val reference = varchar("reference", 255).uniqueIndex()
    val status = varchar("status", 30)
    val paystackResponse = text("paystack_response").nullable()
    val createdAt = datetime("created_at").default(LocalDateTime.now())
}
