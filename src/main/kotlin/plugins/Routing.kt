package com.example.plugins

import com.example.daos.*
import com.example.routes.adminRoutes
import com.example.routes.authRoutes
import com.example.routes.messageRoutes
import com.example.routes.orderRoutes
import com.example.routes.paymentRoutes
import com.example.routes.productRoutes
import com.example.routes.shopRoutes
import com.example.routes.subscriptionRoutes
import com.example.routes.userRoutes
import com.example.services.AuthService
import com.example.utils.JwtUtils
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.http.content.staticResources
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import io.ktor.server.routing.routing

fun Application.configureRouting() {
    JwtUtils.init(environment.config)

    val userDao = UserDao()
    val shopDao = ShopDao()
    val orderDao = OrderDao()
    val subscriptionDao = SubscriptionDao()
    val productDao = ProductDao()
    val messageDao = MessageDao()
    val authService = AuthService(userDao)

    routing {
        authRoutes(authService)
        userRoutes(userDao)
        shopRoutes(shopDao, userDao)
        productRoutes(productDao, shopDao)
        orderRoutes(shopDao, subscriptionDao, orderDao, userDao)
        messageRoutes(messageDao)
        subscriptionRoutes(shopDao, userDao, subscriptionDao)
        paymentRoutes(orderDao)
        adminRoutes(userDao, shopDao, messageDao)
        staticResources("/uploads", "uploads")

        route("/haelth") {
            get {
                call.respond(HttpStatusCode.OK, "Server up and running")
            }
        }
    }
}
