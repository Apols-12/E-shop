package com.example.plugins

import com.example.services.PaymentService
import io.ktor.server.application.Application

fun Application.configurePayment() {
    PaymentService.init(environment.config)
}
