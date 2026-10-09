package com.example.models

import kotlinx.serialization.*

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class LoginResponse(val token: String, val user: UserResponse)

@Serializable
data class ChangePasswordRequest(val currentPassword: String, val newPassword: String)

@Serializable
data class ResetPasswordRequest(val email: String)

@Serializable
data class ResetPasswordConfirmRequest(val email: String, val code: String, val newPassword: String)

@Serializable
data class VerifyEmailRequest(val code: String)
