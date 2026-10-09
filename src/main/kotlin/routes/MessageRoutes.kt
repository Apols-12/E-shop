package com.example.routes

import com.example.daos.*
import com.example.models.SendMessageRequest
import com.example.utils.getUserId
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route

fun Route.messageRoutes(messageDao: MessageDao) {
    route("/messages") {
        authenticate("auth-jwt") {
            //Send message path: protected
            post {
                val senderId = call.getUserId()
                val request = call.receive<SendMessageRequest>()
                val message = messageDao.sendMessage(senderId, request)
                call.respond(HttpStatusCode.Created, message)
            }

            //Get all user messages: protected
            get {
                val userId = call.getUserId()
                val messages = messageDao.getMessagesForUser(userId)
                call.respond(messages)
            }

            //Get all received messages by sender id: protected
            get("/conversation/{otherUserId}") {
                val userId = call.getUserId()
                val otherUserId = call.parameters["otherUserId"]?.toLongOrNull() ?: return@get call.respond(
                    HttpStatusCode.BadRequest)
                val messages = messageDao.getConversation(userId, otherUserId)
                call.respond(messages)
            }

            //Mark message as read: protected
            put("/{id}/read") {
                val userId = call.getUserId()
                val messageId = call.parameters["id"]?.toLongOrNull() ?: return@put call.respond(HttpStatusCode.BadRequest)
                messageDao.markMessageAsRead(messageId, userId)
                call.respond(HttpStatusCode.OK)
            }

            //Delete message by id: protected
            delete("/{id}") {
                val userId = call.getUserId()
                val messageId = call.parameters["id"]?.toLongOrNull() ?: return@delete call.respond(HttpStatusCode.BadRequest)
                messageDao.deleteMessage(messageId, userId)
                call.respond(HttpStatusCode.NoContent)
            }
        }
    }
}