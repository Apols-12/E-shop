package com.example.services

import io.ktor.http.content.MultiPartData
import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.util.cio.writeChannel
import io.ktor.utils.io.copyAndClose
import java.io.File
import java.util.UUID

object FileService {
    private const val UPLOAD_DIR = "uploads"
    private val ALLOWED_EXTENSIONS = setOf("jpg", "jpeg", "png", "gif")

    suspend fun saveUploadedFile(multipartData: MultiPartData, fieldName: String): String? {
        var fileName: String? = null
        multipartData.forEachPart { part ->
            when (part) {
                is PartData.FileItem -> {
                    if (part.name == fieldName) {
                        val ext = part.originalFileName?.substringAfterLast('.', "")?.lowercase()
                        if (ext !in ALLOWED_EXTENSIONS) {
                            throw IllegalArgumentException("File type not allowed")
                        }
                        fileName = "${UUID.randomUUID()}.$ext"
                        val file = File("$UPLOAD_DIR/$fileName")

                        part.provider().copyAndClose(file.writeChannel())

                    }
                    part.dispose()
                }
                else -> part.dispose()
            }
        }
        return fileName?.let { "/uploads/$it" }
    }

    fun deleteFile(filePath: String): Boolean {
        val fileName = filePath.substringAfterLast("/")
        val file = File("$UPLOAD_DIR/$fileName")
        return if (file.exists()) file.delete() else false
    }
}
