package com.example.routes

import com.example.daos.*
import com.example.services.PaymentService
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receiveText
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.openapi.hide
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.utils.io.ExperimentalKtorApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@OptIn(ExperimentalKtorApi::class)
fun Route.paymentRoutes(orderDao: OrderDao) {
    route("/payment") {
        get("/verify") {
            val reference = call.request.queryParameters["reference"]
            if (reference.isNullOrBlank()) {
                return@get call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Missing reference"))
            }
            val verification = PaymentService.verifyTransaction(reference)
            if (verification?.status == true && verification.data?.status == "success") {
                val orderId = verification.data.metadata?.get("orderId")?.toLongOrNull()
                if (orderId != null) {
                    orderDao.updateOrderPaymentStatus(orderId, "paid", reference)
                }
                call.respond(HttpStatusCode.OK, mapOf("message" to "Payment verified successfully"))
            } else {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Payment verification failed"))
            }
        }.hide()

        post("/webhook") {
            val payload = call.receiveText()
            val json = Json.parseToJsonElement(payload).jsonObject
            val event = json["event"]?.jsonPrimitive?.content
            if (event == "charge.success") {
                val data = json["data"]?.jsonObject
                val reference = data?.get("reference")?.jsonPrimitive?.content
                if (reference != null) {
                    val order =orderDao. getOrderByPaymentReference(reference)
                    if (order != null) {
                        orderDao.updateOrderPaymentStatus(order.id, "paid", reference)
                    }
                }
            }
            call.respond(HttpStatusCode.OK)
        }.hide()
    }
}
