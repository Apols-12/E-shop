package com.example.routes

import com.example.daos.*
import com.example.models.UserUpdateRequest
import com.example.services.FileService
import com.example.utils.getUserId
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.openapi.MediaType
import io.ktor.openapi.RequestBody
import io.ktor.openapi.jsonSchema
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.request.receiveMultipart
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.openapi.describe
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import io.ktor.utils.io.ExperimentalKtorApi

@OptIn(ExperimentalKtorApi::class)
fun Route.userRoutes(userDao: UserDao) {
    route("/users") {
        authenticate("auth-jwt") {
            //Get user profile: protected
            get("/me") {
                val userId = call.getUserId()
                val user = userDao.getUserById(userId)
                user.let {
                    call.respond(it)
                }
            }

            //Update user profile: protected
            put("/me") {
                val userId = call.getUserId()
                val request = call.receive<UserUpdateRequest>()
                val updated = userDao.updateUser(userId, request)
                updated.let {
                    call.respond(it)
                }
            }

            //Delete user
            delete("/me") {
                val userId = call.getUserId()
                userDao.deleteUser(userId)
                call.respond(HttpStatusCode.NoContent)
            }

            post("/me/avatar") {
                val userId = call.getUserId()
                val multipart = call.receiveMultipart()
                val avatarUrl = FileService.saveUploadedFile(multipart, "avatar")
                if (avatarUrl != null) {
                    val updated = userDao.updateUser(userId, UserUpdateRequest(avatarUrl = avatarUrl))
                    call.respond(HttpStatusCode.OK, updated)
                } else {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "No file uploaded"))
                }
            }.describe {
                description = "Upload user avatar"

                requestBody = RequestBody(
                    description = "avatar image",
                    content = mapOf(ContentType.Image.Any to MediaType())
                )

                responses {
                    HttpStatusCode.BadRequest {
                        description = "internal service failure"
                        ContentType.Text.Plain
                    }

                    HttpStatusCode.OK {
                        description = "Avatar uploaded"
                        schema = jsonSchema<Map<String, String>>()
                    }
                }
            }
        }
    }
}
