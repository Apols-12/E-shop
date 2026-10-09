package com.example.models

import kotlinx.serialization.*

@Serializable
data class SendMessageRequest(
    val receiverId: Long,
    val subject: String,
    val content: String
)

@Serializable
data class MessageResponse(
    val id: Long,
    val senderId: Long,
    val receiverId: Long,
    val subject: String,
    val content: String,
    val read: Boolean,
    val deletedBySender: Boolean,
    val deletedByReceiver: Boolean,
    val createdAt: String
)
