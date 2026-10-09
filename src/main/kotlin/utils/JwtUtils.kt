package com.example.utils

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import io.ktor.server.application.ApplicationCall
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import io.ktor.server.config.ApplicationConfig
import java.util.Date

object JwtUtils {
    private lateinit var secret: String
    private lateinit var issuer: String
    private lateinit var audience: String
    private var expiration: Long = 86400

    fun init(config: ApplicationConfig) {
        secret = config.property("jwt.secret").getString()
        issuer = config.property("jwt.issuer").getString()
        audience = config.property("jwt.audience").getString()
        expiration = config.property("jwt.expiration").getString().toLong()
    }

    fun generateToken(userId: String, role: String): String {
        return JWT.create()
            .withAudience(audience)
            .withIssuer(issuer)
            .withClaim("userId", userId)
            .withClaim("role", role)
            .withExpiresAt(Date(System.currentTimeMillis() + expiration * 1000))
            .sign(Algorithm.HMAC256(secret))
    }
}

fun ApplicationCall.getUserId(): Long {
    val principal = principal<JWTPrincipal>()
    return principal?.payload?.getClaim("userId")?.asString()?.toLong()
        ?: throw IllegalStateException("User ID not found in token")
}

fun ApplicationCall.requireRole(role: String): Boolean {
    val principal = principal<JWTPrincipal>() ?: return false
    val userRole = principal.payload.getClaim("role").asString()
    return userRole == role
}
