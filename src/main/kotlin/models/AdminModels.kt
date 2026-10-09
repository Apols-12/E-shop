package com.example.models
import kotlinx.serialization.*

@Serializable
data class StatisticsResponse(
    val totalUsers: Int,
    val totalShops: Int,
    val totalOrders: Int,
    val totalRevenue: Double,
    val activeSubscriptions: Int
)

@Serializable
data class AdminUserUpdateRequest(
    val role: String? = null,
    val emailVerified: Boolean? = null
)

@Serializable
data class AdminShopUpdateRequest(
    val active: Boolean? = null
)
