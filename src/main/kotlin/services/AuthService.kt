package com.example.services

import at.favre.lib.crypto.bcrypt.BCrypt
import com.example.daos.*
import com.example.models.LoginRequest
import com.example.models.LoginResponse
import com.example.models.UserRegisterRequest
import com.example.models.UserResponse
import com.example.utils.JwtUtils
import java.time.LocalDateTime

class AuthService(private val userDao: UserDao) {
    private val bcrypt = BCrypt.withDefaults()

    suspend fun register(request: UserRegisterRequest): UserResponse? {
        val existing = userDao.getUserByEmail(request.email)
        if (existing != null) return null

        val hashedPassword = bcrypt.hashToString(12, request.password.toCharArray())
        val user = userDao.createUser(request, hashedPassword) ?: return null

        val code = generateCode()
        val expiresAt = LocalDateTime.now().plusHours(24)
        userDao.createVerificationCode(user.id, code, "email_verification", expiresAt)
        EmailService.sendVerificationEmail(user.email, code)

        return user
    }

    suspend fun login(request: LoginRequest): LoginResponse? {
        val (userId, passwordHash) = userDao.getUserWithPasswordByEmail(request.email) ?: return null
        if (!verifyPassword(request.password, passwordHash)) return null

        val user = userDao.getUserById(userId) ?: return null
//        if (!user.emailVerified) return null

        val token = JwtUtils.generateToken(user.id.toString(), user.role)
        return LoginResponse(token, user)
    }

    suspend fun verifyEmail(userId: Long, code: String): Boolean {
        val valid = userDao.verifyCode(userId, code, "email_verification")
        if (valid) {
            userDao.markEmailVerified(userId)
            userDao.markCodeUsed(userId, code)
            return true
        }
        return false
    }

    suspend fun changePassword(userId: Long, currentPassword: String, newPassword: String): Boolean {
        val (_, passwordHash) = getUserWithPasswordById(userId) ?: return false
        if (!verifyPassword(currentPassword, passwordHash)) return false
        val newHash = bcrypt.hashToString(12, newPassword.toCharArray())
        userDao.changePassword(userId, newHash)
        return true
    }

    suspend fun requestPasswordReset(email: String): Boolean {
        val user = userDao.getUserByEmail(email) ?: return false
        val code = generateCode()
        val expiresAt = LocalDateTime.now().plusHours(1)
        userDao.createVerificationCode(user.id, code, "password_reset", expiresAt)
        EmailService.sendPasswordResetEmail(email, code)
        return true
    }

    suspend fun resetPassword(email: String, code: String, newPassword: String): Boolean {
        val user = userDao.getUserByEmail(email) ?: return false
        val valid = userDao.verifyCode(user.id, code, "password_reset")
        if (!valid) return false

        val newHash = bcrypt.hashToString(12, newPassword.toCharArray())
        userDao.changePassword(user.id, newHash)
        userDao.markCodeUsed(user.id, code)
        return true
    }

    private fun verifyPassword(plain: String, hash: String): Boolean {
        return BCrypt.verifyer().verify(plain.toCharArray(), hash).verified
    }

    private fun generateCode(): String {
        return (100000..999999).random().toString()
    }

    private suspend fun getUserWithPasswordById(id: Long): Pair<Long, String>? {
        return userDao.getUserPassHash(id)
    }
}
