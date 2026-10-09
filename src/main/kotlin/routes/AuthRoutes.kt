package com.example.routes

import com.example.models.ChangePasswordRequest
import com.example.models.LoginRequest
import com.example.models.ResetPasswordConfirmRequest
import com.example.models.ResetPasswordRequest
import com.example.models.UserRegisterRequest
import com.example.models.VerifyEmailRequest
import com.example.services.*
import com.example.utils.getUserId
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.authRoutes(authService: AuthService) {
    route("/auth") {
        //Registration path: public, no auth
        post("/register") {
            val request = call.receive<UserRegisterRequest>()
            if (request.role == "admin") return@post call.respond(HttpStatusCode.Forbidden)
            try {
                val user = authService.register(request)
                if (user != null) {
                    call.respond(HttpStatusCode.Created, user)
                } else {
                    call.respond(HttpStatusCode.Conflict, mapOf("error" to "Email already exists"))
                }

            } catch (e: Exception) {
                e.printStackTrace()
                call.respond(HttpStatusCode.InternalServerError)
            }
        }

        //Login user: public, no auth
        post("/login") {
            val request = call.receive<LoginRequest>()
            val response = authService.login(request)
            if (response != null) {
                call.respond(response)
            } else {
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Invalid credentials or email not verified"))
            }
        }

        authenticate("auth-jwt") {
            //Verify email: protected
            post("/verify-email") {
                val userId = call.getUserId()
                val request = call.receive<VerifyEmailRequest>()
                val success = authService.verifyEmail(userId, request.code)
                if (success) {
                    call.respond(HttpStatusCode.OK, mapOf("message" to "Email verified"))
                } else {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid or expired code"))
                }
            }

            //Change password: protected
            post("/change-password") {
                val userId = call.getUserId()
                val request = call.receive<ChangePasswordRequest>()
                val success = authService.changePassword(userId, request.currentPassword, request.newPassword)
                if (success) {
                    call.respond(HttpStatusCode.OK, mapOf("message" to "Password changed"))
                } else {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Current password is incorrect"))
                }
            }
        }

        //Reset password request: protected
        post("/reset-password/request") {
            val request = call.receive<ResetPasswordRequest>()
            authService.requestPasswordReset(request.email)
            call.respond(HttpStatusCode.OK, mapOf("message" to "If the email exists, a reset code has been sent"))
        }

        //Confirm password reset: protected
        post("/reset-password/confirm") {
            val request = call.receive<ResetPasswordConfirmRequest>()
            val success = authService.resetPassword(request.email, request.code, request.newPassword)
            if (success) {
                call.respond(HttpStatusCode.OK, mapOf("message" to "Password reset successful"))
            } else {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid or expired code"))
            }
        }
    }
}
