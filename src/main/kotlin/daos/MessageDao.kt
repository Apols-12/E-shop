package com.example.daos

import com.example.database.DatabaseFactory.dbQuery
import com.example.database.Messages
import com.example.models.MessageResponse
import com.example.models.SendMessageRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update

class MessageDao {
    suspend fun sendMessage(senderId: Long, request: SendMessageRequest): MessageResponse = dbQuery {
        val id = Messages.insertAndGetId {
            it[Messages.senderId] = senderId
            it[Messages.receiverId] = request.receiverId
            it[subject] = request.subject
            it[content] = request.content
        }.value
        Messages.selectAll().where { Messages.id eq id }.map { rowToMessage(it) }.single()
    }

    suspend fun getMessagesForUser(userId: Long): Flow<MessageResponse> = dbQuery {
        Messages.selectAll().where {
            ((Messages.senderId eq userId) and (Messages.deletedBySender eq false)) or
                    ((Messages.receiverId eq userId) and (Messages.deletedByReceiver eq false))
        }.orderBy(Messages.createdAt, SortOrder.DESC).map { rowToMessage(it) }.asFlow()
    }

    suspend fun getConversation(userId: Long, otherUserId: Long): Flow<MessageResponse> = dbQuery {
        Messages.selectAll().where {
            ((Messages.senderId eq userId) and (Messages.receiverId eq otherUserId) and (Messages.deletedBySender eq false)) or
                    ((Messages.senderId eq otherUserId) and (Messages.receiverId eq userId) and (Messages.deletedByReceiver eq false))
        }.orderBy(Messages.createdAt).map { rowToMessage(it) }.asFlow()
    }

    suspend fun markMessageAsRead(messageId: Long, userId: Long) = dbQuery {
        Messages.update({ (Messages.id eq messageId) and (Messages.receiverId eq userId) }) {
            it[read] = true
        }
    }

    suspend fun deleteMessage(messageId: Long, userId: Long) = dbQuery {
        val isSender = Messages.selectAll().where { (Messages.id eq messageId) and (Messages.senderId eq userId) }.count() >  0
        val isReceiver = Messages.selectAll().where { (Messages.id eq messageId) and (Messages.receiverId eq userId) }.count() >  0

        if (isSender) {
            Messages.update({ Messages.id eq messageId }) { it[deletedBySender] = true }
        } else if (isReceiver) {
            Messages.update({ Messages.id eq messageId }) { it[deletedByReceiver] = true }
        }
    }

    suspend fun getAllMessages(): Flow<MessageResponse> = dbQuery {
        Messages.selectAll().orderBy(Messages.createdAt, SortOrder.DESC).map { rowToMessage(it) }.asFlow()
    }

    private fun rowToMessage(row: ResultRow): MessageResponse = MessageResponse(
        id = row[Messages.id].value,
        senderId = row[Messages.senderId].value,
        receiverId = row[Messages.receiverId].value,
        subject = row[Messages.subject],
        content = row[Messages.content],
        read = row[Messages.read],
        deletedBySender = row[Messages.deletedBySender],
        deletedByReceiver = row[Messages.deletedByReceiver],
        createdAt = row[Messages.createdAt].toString()
    )
}