package com.example.routes

import com.example.daos.*
import com.example.models.CreateOrderRequest
import com.example.models.UpdateOrderStatusRequest
import com.example.services.PaymentService
import com.example.utils.getUserId
import com.example.utils.requireRole
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.plugins.origin
import io.ktor.server.request.host
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import java.util.UUID

fun Route.orderRoutes(shopDao: ShopDao, subscriptionDao: SubscriptionDao, orderDao: OrderDao, userDao: UserDao) {
    route("/orders") {
        authenticate("auth-jwt") {
            //Create order: protected
            post {
                val userId = call.getUserId()
                val request = call.receive<CreateOrderRequest>()
                val shop = shopDao.getShopById(request.shopId)
                if (shop == null || !shop.active) {
                    return@post call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Shop not available"))
                }

                subscriptionDao.getActiveSubscriptionByShopId(request.shopId) ?: return@post call.respond(
                        HttpStatusCode.BadRequest,
                        mapOf("error" to "Shop subscription inactive")
                    )

                val order = orderDao.createOrder(userId, request)
                if(order != null) {
                    call.respond(HttpStatusCode.Created, "Order has been created: ${order.orderNumber}:${order.id}:${order.totalAmount}")
                } else {
                    call.respond(HttpStatusCode.BadRequest)
                }

                /*if (order != null) {
                    val user = userDao.getUserById(userId)!!
                    val reference = "ORD-${UUID.randomUUID()}"
                    val callbackUrl = "${call.request.origin.scheme}://${call.request.host()}/payment/verify"
                    val metadata = mapOf("orderId" to order.id.toString())
                    val paymentResponse = PaymentService.initializeTransaction(
                        email = user.email,
                        amount = order.totalAmount,
                        reference = reference,
                        callbackUrl = callbackUrl,
                        metadata = metadata
                    )
                    if (paymentResponse?.status == true) {
                        orderDao.updateOrderPaymentReference(order.id, reference)
                        call.respond(
                            HttpStatusCode.Created,
                            mapOf(
                                "order" to order,
                                "paymentUrl" to paymentResponse.data?.authorizationUrl
                            )
                        )
                    } else {
                        call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Payment initialization failed"))
                    }
                } else {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid order items"))
                }*/
            }

            //Get all user orders: protected
            get {
                val userId = call.getUserId()
                val orders = if (call.requireRole("admin")) {
                    orderDao.getAllOrders()
                } else {
                    orderDao.getOrdersByUser(userId)
                }
                call.respond(orders)
            }

            //Get user order by id: protected
            get("/{id}") {
                val userId = call.getUserId()
                val orderId = call.parameters["id"]?.toLongOrNull() ?: return@get call.respond(HttpStatusCode.BadRequest)
                val order = orderDao.getOrderById(orderId) ?: return@get call.respond(HttpStatusCode.NotFound)
                val shop = shopDao.getShopById(order.shopId)
                if (order.userId != userId || shop?.ownerId != userId || !call.requireRole("admin")) {
                    return@get call.respond(HttpStatusCode.Forbidden)
                }
                call.respond(order)
            }

            //Update user order status
            put("/{id}/status") {
                val userId = call.getUserId()
                val orderId = call.parameters["id"]?.toLongOrNull() ?: return@put call.respond(HttpStatusCode.BadRequest)
                val order = orderDao.getOrderById(orderId) ?: return@put call.respond(HttpStatusCode.NotFound)
                val shop = shopDao.getShopById(order.shopId) ?: return@put call.respond(HttpStatusCode.NotFound)
                if (shop.ownerId != userId || !call.requireRole("admin")) {
                    return@put call.respond(HttpStatusCode.Forbidden)
                }
                val request = call.receive<UpdateOrderStatusRequest>()
                val updated = orderDao.updateOrderStatus(orderId, request.status)
                call.respond(updated ?: return@put call.respond(HttpStatusCode.NotFound))
            }


            //Cancel user order: only order owner and admin
            delete("/{id}") {
                val userId = call.getUserId()
                val orderId = call.parameters["id"]?.toLongOrNull() ?: return@delete call.respond(HttpStatusCode.BadRequest)
                val order = orderDao.getOrderById(orderId) ?: return@delete call.respond(HttpStatusCode.NotFound)
                if (order.userId != userId || !call.requireRole("admin")) {
                    return@delete call.respond(HttpStatusCode.Forbidden)
                }
                if (order.status != "pending" && order.status == "paid") {
                    return@delete call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Cannot cancel order in current status"))
                }
                orderDao.cancelOrder(orderId)
                call.respond(HttpStatusCode.NoContent)
            }
        }
    }
}
