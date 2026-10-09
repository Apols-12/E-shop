package com.example.models

import kotlinx.serialization.*

@Serializable
data class CreateOrderRequest(
    val shopId: Long,
    val items: List<OrderItemRequest>,
    val shippingAddress: String
)

@Serializable
data class OrderItemRequest(
    val productId: Long,
    val quantity: Int
)

@Serializable
data class OrderResponse(
    val id: Long,
    val userId: Long,
    val shopId: Long,
    val orderNumber: String,
    val totalAmount: Double,
    val status: String,
    val paymentStatus: String,
    val shippingAddress: String,
    val items: List<OrderItemResponse>,
    val createdAt: String,
    val updatedAt: String
)

@Serializable
data class OrderItemResponse(
    val id: Long,
    val productId: Long,
    val productName: String,
    val quantity: Int,
    val unitPrice: Double,
    val totalPrice: Double
)

@Serializable
data class UpdateOrderStatusRequest(
    val status: String
)
