package com.example.daos

import com.example.database.DatabaseFactory.dbQuery
import com.example.database.UserVerificationCodes
import com.example.database.Users
import com.example.models.AdminUserUpdateRequest
import com.example.models.UserRegisterRequest
import com.example.models.UserResponse
import com.example.models.UserUpdateRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import java.time.LocalDateTime

class UserDao {
    fun createUser(user: UserRegisterRequest, hashedPassword: String): UserResponse = transaction {
        try {
            val userId = Users.insert {
                it[email] = user.email
                it[passwordHash] = hashedPassword
                it[fullName] = user.fullName
                it[role] = user.role
            }[Users.id].value
            getUserById(userId)

        } catch (e: Exception) {
            e.printStackTrace()
            throw e
        }
    }

    suspend fun getUserByEmail(email: String): UserResponse? = dbQuery {
        Users.selectAll().where { Users.email eq email }
            .mapNotNull { rowToUser(it) }
            .singleOrNull()
    }

    fun getUserById(id: Long): UserResponse = transaction {
        Users.selectAll().where { Users.id eq id }
            .map { rowToUser(it) }
            .single()
    }

    suspend fun getUserPassHash(id: Long): Pair<Long, String>? = dbQuery {
        Users.selectAll().where { Users.id eq id }
            .map { Pair(it[Users.id].value, it[Users.passwordHash])}
            .singleOrNull()
    }

    suspend fun updateUser(id: Long, request: UserUpdateRequest): UserResponse = dbQuery {
        Users.update({ Users.id eq id }) {
            request.fullName?.let { name -> it[fullName] = name }
            request.avatarUrl?.let { url -> it[avatarUrl] = url }
            it[updatedAt] = LocalDateTime.now()
        }
        getUserById(id)
    }

    suspend fun changePassword(userId: Long, newPasswordHash: String) = dbQuery {
        Users.update({ Users.id eq userId }) {
            it[passwordHash] = newPasswordHash
            it[updatedAt] = LocalDateTime.now()
        }
    }

    suspend fun deleteUser(id: Long) = dbQuery {
        Users.deleteWhere { Users.id eq id }
    }

    suspend fun markEmailVerified(userId: Long) = dbQuery {
        Users.update({ Users.id eq userId }) {
            it[emailVerified] = true
        }
    }

    suspend fun createVerificationCode(userId: Long, code: String, type: String, expiresAt: LocalDateTime) = dbQuery {
        UserVerificationCodes.insert {
            it[UserVerificationCodes.userId] = userId
            it[UserVerificationCodes.code] = code
            it[UserVerificationCodes.type] = type
            it[UserVerificationCodes.expiresAt] = expiresAt
        }
    }

    suspend fun verifyCode(userId: Long, code: String, type: String): Boolean = dbQuery {
        UserVerificationCodes.selectAll().where {
            (UserVerificationCodes.userId eq userId) and
                    (UserVerificationCodes.code eq code) and
                    (UserVerificationCodes.type eq type) and
                    (UserVerificationCodes.used eq false) and
                    (UserVerificationCodes.expiresAt greater LocalDateTime.now())
        }.firstOrNull() != null
    }

    suspend fun markCodeUsed(userId: Long, code: String) = dbQuery {
        UserVerificationCodes.update({
            (UserVerificationCodes.userId eq userId) and
                    (UserVerificationCodes.code eq code)
        }) {
            it[used] = true
        }
    }

    suspend fun getAllUsers(): Flow<UserResponse> = dbQuery {
        Users.selectAll().map { rowToUser(it) }.asFlow()
    }

    suspend fun adminUpdateUser(id: Long, request: AdminUserUpdateRequest): UserResponse = dbQuery {
        Users.update({ Users.id eq id }) {
            request.role?.let { role -> it[Users.role] = role }
            request.emailVerified?.let { verified -> it[emailVerified] = verified }
            it[updatedAt] = LocalDateTime.now()
        }
        getUserById(id)
    }

    private fun rowToUser(row: ResultRow): UserResponse = UserResponse(
        id = row[Users.id].value,
        email = row[Users.email],
        fullName = row[Users.fullName],
        avatarUrl = row[Users.avatarUrl],
        role = row[Users.role],
        emailVerified = row[Users.emailVerified],
        createdAt = row[Users.createdAt].toString(),
        updatedAt = row[Users.updatedAt].toString()
    )

    // For AuthService internal use
    suspend fun getUserWithPasswordByEmail(email: String): Pair<Long, String>? = dbQuery {
        Users.selectAll().where { Users.email eq email }
            .map { Pair(it[Users.id].value, it[Users.passwordHash])}
            .singleOrNull()
    }
}