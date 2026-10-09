package com.example.services

import com.example.database.Orders
import com.example.database.Shops
import com.example.database.Subscriptions
import com.example.database.Users
import com.example.models.StatisticsResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.math.BigDecimal

object StatisticsService {
    suspend fun getStatistics(): StatisticsResponse = withContext(Dispatchers.IO) {
        transaction {
            val totalUsers = Users.selectAll().count()
            val totalShops = Shops.selectAll().count()
            val totalOrders = Orders.selectAll().count()
            val totalRevenue = Orders.selectAll().where { Orders.paymentStatus eq "paid" }
                .sumOf { it[Orders.totalAmount] }
            val activeSubscriptions = Subscriptions.selectAll().where { Subscriptions.status eq "active" }.count()

            StatisticsResponse(
                totalUsers = totalUsers.toInt(),
                totalShops = totalShops.toInt(),
                totalOrders = totalOrders.toInt(),
                totalRevenue = totalRevenue.toDouble(),
                activeSubscriptions = activeSubscriptions.toInt()
            )
        }
    }
}
