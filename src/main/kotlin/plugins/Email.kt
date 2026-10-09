package com.example.plugins

import com.example.services.EmailService
import io.ktor.server.application.Application

fun Application.configureEmail() {
    EmailService.init(environment.config)
}
