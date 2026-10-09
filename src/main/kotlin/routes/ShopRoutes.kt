package com.example.routes

import com.example.daos.*
import com.example.models.CreateShopRequest
import com.example.models.UpdateShopRequest
import com.example.services.FileService
import com.example.utils.getUserId
import com.example.utils.requireRole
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
fun Route.shopRoutes(shopDao: ShopDao, userDao: UserDao, orderDao: OrderDao) {
    route("/shops") {
        authenticate("auth-jwt", optional = true) {
            //Get all shop: protected
            get {
                val shops = shopDao.getAllShops()
                call.respond(shops)
            }

            //Get shop by it id: protected
            get("/{id}") {
                val id = call.parameters["id"]?.toLongOrNull()
                id?.let {
                    val shop = shopDao.getShopById(it)
                    shop?.let { shopResp ->
                        call.respond(shopResp)
                    } ?: call.respond(HttpStatusCode.NotFound)
                } ?: call.respond(HttpStatusCode.BadRequest)
            }
        }

        authenticate("auth-jwt") {
            //Get shop's orders
            get("/orders") {
                val userId = call.getUserId()
                val user = userDao.getUserById(userId)
                if (!call.requireRole("shop")) {
                    return@get call.respond(HttpStatusCode.Forbidden)
                }
                if (!user.emailVerified) {
                    call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Email must be verified to create a shop"))
                    return@get
                }
                val ownerShop = shopDao.getShopByUserId(userId) ?: return@get call.respond(HttpStatusCode.NotFound)
                val orders = orderDao.getOrderByShop(ownerShop.id)

                call.respond(HttpStatusCode.OK, orders)
            }

            //Create new shop: protected
            post {
                val userId = call.getUserId()
                val user = userDao.getUserById(userId)
                if (!call.requireRole("shop")) {
                    return@post call.respond(HttpStatusCode.Forbidden)
                }
                if (!user.emailVerified) {
                    call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Email must be verified to create a shop"))
                    return@post
                }
                val request = call.receive<CreateShopRequest>()
                val shop = shopDao.createShop(userId, request)
                shop?.let {
                    call.respond(HttpStatusCode.Created, it)
                } ?: call.respond(HttpStatusCode.InternalServerError)
            }

            //Update shop by it id: protected
            put("/{id}") {
                val userId = call.getUserId()
                val shopId = call.parameters["id"]?.toLongOrNull() ?: return@put call.respond(HttpStatusCode.BadRequest)
                val shop = shopDao.getShopById(shopId) ?: return@put call.respond(HttpStatusCode.NotFound)
                if (shop.ownerId != userId && !call.requireRole("shop")) {
                    return@put call.respond(HttpStatusCode.Forbidden)
                }
                val request = call.receive<UpdateShopRequest>()
                val updated = shopDao.updateShop(shopId, request)
                call.respond(updated ?: return@put call.respond(HttpStatusCode.NotFound))
            }

            //Delete shop by it id: protected
            delete("/{id}") {
                val userId = call.getUserId()
                val shopId = call.parameters["id"]?.toLongOrNull() ?: return@delete call.respond(HttpStatusCode.BadRequest)
                val shop = shopDao.getShopById(shopId) ?: return@delete call.respond(HttpStatusCode.NotFound)
                if (shop.ownerId != userId || !call.requireRole("admin") || !call.requireRole("shop")) {
                    return@delete call.respond(HttpStatusCode.Forbidden)
                }
                shopDao.deleteShop(shopId)
                call.respond(HttpStatusCode.NoContent)
            }

            //Upload shop logo: protected
            post("/{id}/logo") {
                val userId = call.getUserId()
                val shopId = call.parameters["id"]?.toLongOrNull() ?: return@post call.respond(HttpStatusCode.BadRequest)
                val shop = shopDao.getShopById(shopId) ?: return@post call.respond(HttpStatusCode.NotFound)
                if (shop.ownerId != userId) return@post call.respond(HttpStatusCode.Forbidden)

                val multipart = call.receiveMultipart()
                val logoUrl = FileService.saveUploadedFile(multipart, "logo")
                if (logoUrl != null) {
                    shopDao.updateShop(shopId, UpdateShopRequest(logoUrl = logoUrl))
                    call.respond(HttpStatusCode.OK, mapOf("logoUrl" to logoUrl))
                } else {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "No file uploaded"))
                }
            }.describe {
                description = "Upload shop logo"

                requestBody = RequestBody(
                    description = "image",
                    content = mapOf(ContentType.Image.Any to MediaType())
                )

                responses {
                    HttpStatusCode.BadRequest {
                        description = "Missing params"
                        ContentType.Text.Plain
                    }
                    HttpStatusCode.NotFound {
                        description = "Shop not found"
                        ContentType.Text.Plain
                    }
                    HttpStatusCode.Forbidden {
                        description = "Access not granted"
                        ContentType.Text.Plain
                    }
                    HttpStatusCode.OK {
                        description = "Logo uploaded"
                        schema = jsonSchema<Map<String, String>>()
                    }
                }
            }

            //Upload shop's banner
            post("/{id}/banner") {
                val userId = call.getUserId()
                val shopId = call.parameters["id"]?.toLongOrNull() ?: return@post call.respond(HttpStatusCode.BadRequest)
                val shop = shopDao.getShopById(shopId) ?: return@post call.respond(HttpStatusCode.NotFound)
                if (shop.ownerId != userId) return@post call.respond(HttpStatusCode.Forbidden)

                val multipart = call.receiveMultipart()
                val bannerUrl = FileService.saveUploadedFile(multipart, "banner")
                if (bannerUrl != null) {
                    shopDao.updateShop(shopId, UpdateShopRequest(bannerUrl = bannerUrl))
                    call.respond(HttpStatusCode.OK, mapOf("bannerUrl" to bannerUrl))
                } else {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "No file uploaded"))
                }
            }.describe {
                description = "Upload shop banner"

                requestBody = RequestBody(
                    description = "image body",
                    content = mapOf(ContentType.Image.Any to MediaType())
                )

                responses {
                    HttpStatusCode.BadRequest {
                        description = "Missing params or internal error"
                        ContentType.Text.Plain
                    }
                    HttpStatusCode.NotFound {
                        description = "Shop not found"
                        ContentType.Text.Plain
                    }
                    HttpStatusCode.Forbidden {
                        description = "Access not granted"
                        ContentType.Text.Plain
                    }
                    HttpStatusCode.OK {
                        description = "Image uploaded"
                        schema = jsonSchema<Map<String, String>>()
                    }
                }
            }
        }
    }
}
