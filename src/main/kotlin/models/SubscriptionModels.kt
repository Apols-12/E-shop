package com.example.models

import kotlinx.serialization.*

@Serializable
data class CreateSubscriptionRequest(
    val plan: String,
    val autoRenew: Boolean = true
)

@Serializable
data class SubscriptionResponse(
    val id: Long,
    val shopId: Long,
    val plan: String,
    val status: String,
    val startDate: String,
    val endDate: String,
    val payStackSubscriptionCode: String?,
    val payStackEmailCode: String?,
    val autoRenew: Boolean,
    val createdAt: String,
    val updatedAt: String
)
