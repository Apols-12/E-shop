package com.example.routes

import com.example.daos.*
import com.example.models.AdminShopUpdateRequest
import com.example.models.AdminUserUpdateRequest
import com.example.services.*
import com.example.utils.requireRole
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.createRouteScopedPlugin
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.put
import io.ktor.server.routing.route

val AdminPlugin = createRouteScopedPlugin("WhiteList") {
    onCall { call ->
        if (!call.requireRole("admin")) {
            call.respond(HttpStatusCode.Forbidden)
        }
    }
}

fun Route.adminRoutes(userDao: UserDao, shopDao: ShopDao, messageDao: MessageDao) {
    route("/admin") {
        install(AdminPlugin)
        authenticate("auth-jwt") {
            // Get platform statistic for admin: protected
            get("/statistics") {
                val stats = StatisticsService.getStatistics()
                call.respond(stats)
            }

            // Get all user: only admin
            get("/users") {
                val users = userDao.getAllUsers()
                call.respond(users)
            }

            // Get user by id: only admin
            get("/users/{id}") {
                val id = call.parameters["id"]?.toLongOrNull() ?: return@get call.respond(HttpStatusCode.BadRequest)
                val user = userDao.getUserById(id)
                user.let {
                    call.respond(it)
                }
            }

            // Update user role: only admin
            put("/users/{id}") {
                val id = call.parameters["id"]?.toLongOrNull() ?: return@put call.respond(HttpStatusCode.BadRequest)
                val request = call.receive<AdminUserUpdateRequest>()
                val updated = userDao.adminUpdateUser(id, request)
                call.respond(updated)
            }

            // Delete user by id: only admin
            delete("/users/{id}") {
                val id = call.parameters["id"]?.toLongOrNull() ?: return@delete call.respond(HttpStatusCode.BadRequest)
                userDao.deleteUser(id)
                call.respond(HttpStatusCode.NoContent)
            }

            // Get all shops: only admin
            get("/shops") {
                val shops = shopDao.getAllShops()
                call.respond(shops)
            }

            //Deactivate shop by id: only admin
            put("/shops/{id}") {
                val id = call.parameters["id"]?.toLongOrNull() ?: return@put call.respond(HttpStatusCode.BadRequest)
                val request = call.receive<AdminShopUpdateRequest>()
                val updated = shopDao.adminUpdateShop(id, request)
                call.respond(updated ?: return@put call.respond(HttpStatusCode.NotFound))
            }

            //Get all messages: only admin
            get("/messages") {
                val messages = messageDao.getAllMessages()
                call.respond(messages)
            }
        }
    }
}
