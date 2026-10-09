package com.example.models

import kotlinx.serialization.*

@Serializable
data class UserRegisterRequest(
    val email: String,
    val password: String,
    val fullName: String,
    val role: String
)

@Serializable
data class UserUpdateRequest(
    val fullName: String? = null,
    val avatarUrl: String? = null
)

@Serializable
data class UserResponse(
    val id: Long,
    val email: String,
    val fullName: String,
    val avatarUrl: String?,
    val role: String,
    val emailVerified: Boolean,
    val createdAt: String,
    val updatedAt: String
)
