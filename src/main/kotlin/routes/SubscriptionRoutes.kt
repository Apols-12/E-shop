package com.example.routes

import com.example.daos.*
import com.example.models.CreateSubscriptionRequest
import com.example.services.PaymentService
import com.example.utils.getUserId
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.openapi.hide
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.utils.io.ExperimentalKtorApi

@OptIn(ExperimentalKtorApi::class)
fun Route.subscriptionRoutes(shopDao: ShopDao, userDao: UserDao, subscriptionDao: SubscriptionDao) {
    route("/shops/{shopId}/subscription") {
        authenticate("auth-jwt") {
            post {
                val userId = call.getUserId()
                val shopId = call.parameters["shopId"]?.toLongOrNull() ?: return@post call.respond(HttpStatusCode.BadRequest)
                val shop = shopDao.getShopById(shopId) ?: return@post call.respond(HttpStatusCode.NotFound)
                if (shop.ownerId != userId) return@post call.respond(HttpStatusCode.Forbidden)

                val request = call.receive<CreateSubscriptionRequest>()
                val user = userDao.getUserById(userId)

                val planCode = when (request.plan) {
                    "monthly" -> "PLN_monthly_shop"
                    "yearly" -> "PLN_yearly_shop"
                    else -> return@post call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid plan"))
                }

                val paystackResponse = PaymentService.createSubscription(
                    email = user.email,
                    planCode = planCode
                )
                if (paystackResponse?.status == true) {
                    val subscription = subscriptionDao.createSubscription(
                        shopId = shopId,
                        plan = request.plan,
                        paystackSubscriptionCode = paystackResponse.data?.subscriptionCode,
                        paystackEmailToken = paystackResponse.data?.emailToken
                    )
                    call.respond(HttpStatusCode.Created, subscription)
                } else {
                    call.respond(HttpStatusCode.InternalServerError, mapOf("error" to (paystackResponse?.message ?: "Subscription creation failed")))
                }
            }.hide()

            //Get user active subscription: protected
            get {
                val shopId = call.parameters["shopId"]?.toLongOrNull() ?: return@get call.respond(HttpStatusCode.BadRequest)
                val subscription = subscriptionDao.getActiveSubscriptionByShopId(shopId)
                subscription?.let {
                    call.respond(it)
                } ?: call.respond(HttpStatusCode.NotFound)
            }

            //Cancel subscription: protected
            delete {
                val userId = call.getUserId()
                val shopId = call.parameters["shopId"]?.toLongOrNull() ?: return@delete call.respond(HttpStatusCode.BadRequest)
                val shop = shopDao.getShopById(shopId) ?: return@delete call.respond(HttpStatusCode.NotFound)
                if (shop.ownerId != userId) return@delete call.respond(HttpStatusCode.Forbidden)

                val subscription = subscriptionDao.getActiveSubscriptionByShopId(shopId) ?: return@delete call.respond(HttpStatusCode.NotFound)
                val success = PaymentService.cancelSubscription(
                    subscriptionCode = subscription.payStackSubscriptionCode ?: "",
                    emailToken = subscription.payStackEmailCode ?: ""
                )
                if (success) {
                    subscriptionDao.cancelSubscription(shopId)
                    call.respond(HttpStatusCode.NoContent)
                } else {
                    call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Failed to cancel subscription"))
                }
            }
        }
    }
}
