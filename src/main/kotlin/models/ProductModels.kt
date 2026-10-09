package com.example.models

import kotlinx.serialization.*

@Serializable
data class CreateProductRequest(
    val name: String,
    val description: String,
    val price: Double,
    val quantity: Int,
    val sku: String? = null
)

@Serializable
data class UpdateProductRequest(
    val name: String? = null,
    val description: String? = null,
    val price: Double? = null,
    val quantity: Int? = null,
    val sku: String? = null,
    val active: Boolean? = null
)

@Serializable
data class ProductResponse(
    val id: Long,
    val shopId: Long,
    val name: String,
    val description: String,
    val price: Double,
    val quantity: Int,
    val sku: String?,
    val active: Boolean,
    val images: List<ProductImageResponse>,
    val createdAt: String,
    val updatedAt: String
)

@Serializable
data class ProductImageResponse(
    val id: Long,
    val imageUrl: String,
    val isPrimary: Boolean,
    val sortOrder: Int
)
