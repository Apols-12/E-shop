package com.example.plugins

import io.ktor.server.application.Application
import java.io.File

fun Application.configureUpload() {
    val uploadDir = environment.config.property("upload.directory").getString()
    File(uploadDir).mkdirs()
}
