package com.example.models

import kotlinx.serialization.*

@Serializable
data class CreateShopRequest(
    val name: String,
    val description: String,
    val country: String,
    val city: String,
    val address: String,
    val phone: String
)

@Serializable
data class UpdateShopRequest(
    val name: String? = null,
    val description: String? = null,
    val country: String? = null,
    val city: String? = null,
    val address: String? = null,
    val phone: String? = null,
    val longitude: Double? = null,
    val latitude: Double? = null,
    val logoUrl: String? = null,
    val bannerUrl: String? = null,
    val active: Boolean? = null
)

@Serializable
data class ShopResponse(
    val id: Long,
    val ownerId: Long,
    val name: String,
    val description: String,
    val address: String,
    val country: String,
    val city: String,
    val phone: String,
    val logoUrl: String?,
    val bannerUrl: String?,
    val active: Boolean,
    val createdAt: String,
    val updatedAt: String
)
