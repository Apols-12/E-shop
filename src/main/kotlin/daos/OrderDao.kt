package com.example.daos

import com.example.database.DatabaseFactory.dbQuery
import com.example.database.OrderItems
import com.example.database.Orders
import com.example.database.Products
import com.example.models.CreateOrderRequest
import com.example.models.OrderItemResponse
import com.example.models.OrderResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.minus
import org.jetbrains.exposed.v1.core.plus
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID

class OrderDao {
    suspend fun createOrder(userId: Long, request: CreateOrderRequest): OrderResponse? = dbQuery {
        var total = BigDecimal.ZERO
        val itemsToSave = mutableListOf<Pair<Long, Int>>()
        for (item in request.items) {
            val product = Products.selectAll().where { Products.id eq item.productId }.singleOrNull() ?: return@dbQuery null
            if (product[Products.quantity] < item.quantity) return@dbQuery null
            total += product[Products.price] * BigDecimal(item.quantity)
            itemsToSave.add(item.productId to item.quantity)
        }

        // Deduct stock
        itemsToSave.forEach { (productId, qty) ->
            Products.update({ Products.id eq productId }) {
                it[Products.quantity] = Products.quantity - qty
            }
        }

        val orderNumber = "ORD-${UUID.randomUUID()}"
        val orderId = Orders.insertAndGetId {
            it[Orders.userId] = userId
            it[Orders.shopId] = request.shopId
            it[Orders.orderNumber] = orderNumber
            it[Orders.totalAmount] = total
            it[Orders.shippingAddress] = request.shippingAddress
        }.value

        itemsToSave.forEach { (productId, qty) ->
            val product = Products.selectAll().where { Products.id eq productId }.single()
            OrderItems.insert {
                it[OrderItems.orderId] = orderId
                it[OrderItems.productId] = productId
                it[quantity] = qty
                it[unitPrice] = product[Products.price]
                it[totalPrice] = product[Products.price] * BigDecimal(qty)
            }
        }

        getOrderById(orderId)
    }

    fun getOrderById(id: Long): OrderResponse? = transaction {
        Orders.selectAll().where { Orders.id eq id }.mapNotNull { rowToOrder(it) }.singleOrNull()
    }

    suspend fun getOrdersByUser(userId: Long): Flow<OrderResponse> = dbQuery {
        Orders.selectAll().where { Orders.userId eq userId }.orderBy(Orders.createdAt, SortOrder.DESC).map { rowToOrder(it) }.asFlow()
    }

    suspend fun getOrderByShop(shopId: Long): Flow<OrderResponse> = dbQuery {
        Orders.selectAll().where { Orders.shopId eq shopId }.map { rowToOrder(it) }.asFlow()
    }

    suspend fun getAllOrders(): Flow<OrderResponse> = dbQuery {
        Orders.selectAll().orderBy(Orders.createdAt, SortOrder.DESC).map { rowToOrder(it) }.asFlow()
    }

    suspend fun updateOrderStatus(id: Long, status: String): OrderResponse? = dbQuery {
        Orders.update({ Orders.id eq id }) {
            it[Orders.status] = status
            it[updatedAt] = LocalDateTime.now()
        }
        getOrderById(id)
    }

    suspend fun updateOrderPaymentStatus(id: Long, paymentStatus: String, reference: String) = dbQuery {
        Orders.update({ Orders.id eq id }) {
            it[Orders.paymentStatus] = paymentStatus
            it[Orders.paymentReference] = reference
            it[updatedAt] = LocalDateTime.now()
        }
    }

    suspend fun updateOrderPaymentReference(id: Long, reference: String) = dbQuery {
        Orders.update({ Orders.id eq id }) {
            it[Orders.paymentReference] = reference
        }
    }

    suspend fun cancelOrder(id: Long) = dbQuery {
        val items = OrderItems.selectAll().where { OrderItems.orderId eq id }
        items.forEach { item ->
            Products.update({ Products.id eq item[OrderItems.productId] }) {
                it[Products.quantity] = Products.quantity + item[OrderItems.quantity]
            }
        }
        Orders.update({ Orders.id eq id }) {
            it[status] = "cancelled"
            it[updatedAt] = LocalDateTime.now()
        }
    }

    suspend fun getOrderByPaymentReference(reference: String): OrderResponse? = dbQuery {
        Orders.selectAll().where { Orders.paymentReference eq reference }.mapNotNull { rowToOrder(it) }.singleOrNull()
    }

    private fun rowToOrder(row: ResultRow): OrderResponse {
        val orderId = row[Orders.id].value
        val items = OrderItems.selectAll().where { OrderItems.orderId eq orderId }.map { itemRow ->
            val product = Products.selectAll().where { Products.id eq itemRow[OrderItems.productId] }.single()
            OrderItemResponse(
                id = itemRow[OrderItems.id].value,
                productId = itemRow[OrderItems.productId].value,
                productName = product[Products.name],
                quantity = itemRow[OrderItems.quantity],
                unitPrice = itemRow[OrderItems.unitPrice].toDouble(),
                totalPrice = itemRow[OrderItems.totalPrice].toDouble()
            )
        }
        return OrderResponse(
            id = orderId,
            userId = row[Orders.userId].value,
            shopId = row[Orders.shopId].value,
            orderNumber = row[Orders.orderNumber],
            totalAmount = row[Orders.totalAmount].toDouble(),
            status = row[Orders.status],
            paymentStatus = row[Orders.paymentStatus],
            shippingAddress = row[Orders.shippingAddress],
            items = items,
            createdAt = row[Orders.createdAt].toString(),
            updatedAt = row[Orders.updatedAt].toString()
        )
    }
}