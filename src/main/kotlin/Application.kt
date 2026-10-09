package com.example

import com.example.plugins.configureAuthentication
import com.example.plugins.configureDatabase
import com.example.plugins.configureEmail
import com.example.plugins.configurePayment
import com.example.plugins.configureRouting
import com.example.plugins.configureSerialization
import com.example.plugins.configureStatusPages
import com.example.plugins.configureUpload
import io.ktor.server.application.*

fun main(args: Array<String>) {
    io.ktor.server.netty.EngineMain.main(args)
}

fun Application.module() {
    configureDatabase()
    configureSerialization()
    configureAuthentication()
    configureStatusPages()
    configureEmail()
    configurePayment()
    configureUpload()
    configureHTTP()
    configureMonitoring()
    configureAdministration()
    configureRouting()
}
