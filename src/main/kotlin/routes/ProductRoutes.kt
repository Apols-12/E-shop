package com.example.routes

import com.example.daos.*
import com.example.models.CreateProductRequest
import com.example.models.ProductImageResponse
import com.example.models.UpdateProductRequest
import com.example.services.FileService
import com.example.utils.getUserId
import com.example.utils.requireRole
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.openapi.JsonSchema
import io.ktor.openapi.JsonType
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
import io.ktor.server.routing.openapi.OpenApiDocSource
import io.ktor.server.routing.openapi.describe
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import io.ktor.utils.io.ExperimentalKtorApi

@OptIn(ExperimentalKtorApi::class)
fun Route.productRoutes(productDao: ProductDao, shopDao: ShopDao) {
    route("/shops/{shopId}/products") {
        authenticate("auth-jwt", optional = true) {
            //Get all shop's products by shop id: protected
            get {
                val shopId = call.parameters["shopId"]?.toLongOrNull() ?: return@get call.respond(HttpStatusCode.BadRequest)
                val products = productDao.getProductsByShop(shopId)
                call.respond(products)
            }

            //Get product detail by product id: protected
            get("/{productId}") {
                val productId = call.parameters["productId"]?.toLongOrNull() ?: return@get call.respond(HttpStatusCode.BadRequest)
                val product = productDao.getProductById(productId)
                if (product != null) {
                    call.respond(product)
                } else {
                    call.respond(HttpStatusCode.NotFound)
                }
            }
        }

        authenticate("auth-jwt") {
            //Create new shop product: protected
            post {
                val userId = call.getUserId()
                val shopId = call.parameters["shopId"]?.toLongOrNull() ?: return@post call.respond(HttpStatusCode.BadRequest)
                val shop = shopDao.getShopById(shopId) ?: return@post call.respond(HttpStatusCode.NotFound)
                if (shop.ownerId != userId || !call.requireRole("shop")) {
                    return@post call.respond(HttpStatusCode.Forbidden)
                }
                val request = call.receive<CreateProductRequest>()
                val product = productDao.createProduct(shopId, request)
                product?.let {
                    call.respond(HttpStatusCode.Created, it)
                } ?: call.respond(HttpStatusCode.InternalServerError)
            }

            //Update product by it id: protected
            put("/{productId}") {
                val userId = call.getUserId()
                val shopId = call.parameters["shopId"]?.toLongOrNull() ?: return@put call.respond(HttpStatusCode.BadRequest)
                val productId = call.parameters["productId"]?.toLongOrNull() ?: return@put call.respond(HttpStatusCode.BadRequest)
                val shop = shopDao.getShopById(shopId) ?: return@put call.respond(HttpStatusCode.NotFound)
                if (shop.ownerId != userId || !call.requireRole("shop")) {
                    return@put call.respond(HttpStatusCode.Forbidden)
                }
                val request = call.receive<UpdateProductRequest>()
                val updated = productDao.updateProduct(productId, request)
                call.respond(updated ?: return@put call.respond(HttpStatusCode.NotFound))
            }

            //Delete product by it id: protected
            delete("/{productId}") {
                val userId = call.getUserId()
                val shopId = call.parameters["shopId"]?.toLongOrNull() ?: return@delete call.respond(HttpStatusCode.BadRequest)
                val productId = call.parameters["productId"]?.toLongOrNull() ?: return@delete call.respond(
                    HttpStatusCode.BadRequest)
                val shop = shopDao.getShopById(shopId) ?: return@delete call.respond(HttpStatusCode.NotFound)
                if (shop.ownerId != userId && !call.requireRole("shop")) {
                    return@delete call.respond(HttpStatusCode.Forbidden)
                }
                productDao.deleteProduct(productId)
                call.respond(HttpStatusCode.NoContent)
            }

            post("/{productId}/images") {
                val userId = call.getUserId()
                val shopId = call.parameters["shopId"]?.toLongOrNull() ?: return@post call.respond(HttpStatusCode.BadRequest)
                val productId = call.parameters["productId"]?.toLongOrNull() ?: return@post call.respond(HttpStatusCode.BadRequest)
                val shop = shopDao.getShopById(shopId) ?: return@post call.respond(HttpStatusCode.NotFound)
                if (shop.ownerId != userId) return@post call.respond(HttpStatusCode.Forbidden)

                val multipart = call.receiveMultipart()
                val imageUrl = FileService.saveUploadedFile(multipart, "image")
                if (imageUrl != null) {
                    val isPrimary = call.request.queryParameters["primary"]?.toBoolean() ?: false
                    val image = productDao.addProductImage(productId, imageUrl, isPrimary)
                    call.respond(HttpStatusCode.Created, image)
                } else {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "No file uploaded"))
                }
            }.describe {
                description = "Upload product image"
                summary = "Allow you to upload product images"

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
                        description = "Product not found"
                        ContentType.Text.Plain
                    }
                    HttpStatusCode.Forbidden {
                        description = "Access not granted"
                        ContentType.Text.Plain
                    }
                    HttpStatusCode.Created {
                        description = "Product created"
                        schema = jsonSchema<ProductImageResponse>()
                    }
                }
            }

            //Delete product images: protected
            delete("/{productId}/images/{imageId}") {
                val userId = call.getUserId()
                val shopId = call.parameters["shopId"]?.toLongOrNull() ?: return@delete call.respond(HttpStatusCode.BadRequest)
                val productId = call.parameters["productId"]?.toLongOrNull() ?: return@delete call.respond(
                    HttpStatusCode.BadRequest)
                val imageId = call.parameters["imageId"]?.toLongOrNull() ?: return@delete call.respond(HttpStatusCode.BadRequest)
                val shop = shopDao.getShopById(shopId) ?: return@delete call.respond(HttpStatusCode.NotFound)
                if (shop.ownerId != userId) return@delete call.respond(HttpStatusCode.Forbidden)

                productDao.deleteProductImage(imageId)
                call.respond(HttpStatusCode.NoContent)
            }

            //Update product qty: protected
            patch("/{productId}/quantity") {
                val userId = call.getUserId()
                val shopId = call.parameters["shopId"]?.toLongOrNull() ?: return@patch call.respond(HttpStatusCode.BadRequest)
                val productId = call.parameters["productId"]?.toLongOrNull() ?: return@patch call.respond(HttpStatusCode.BadRequest)
                val shop = shopDao.getShopById(shopId) ?: return@patch call.respond(HttpStatusCode.NotFound)
                if (shop.ownerId != userId) return@patch call.respond(HttpStatusCode.Forbidden)

                val request = call.receive<Map<String, Int>>()
                val quantity = request["quantity"] ?: return@patch call.respond(HttpStatusCode.BadRequest)
                productDao.updateProductQuantity(productId, quantity)
                call.respond(HttpStatusCode.OK)
            }
        }
    }
}