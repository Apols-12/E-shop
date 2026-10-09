package com.example.daos

import com.example.database.DatabaseFactory.dbQuery
import com.example.database.Subscriptions
import com.example.models.SubscriptionResponse
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import java.time.LocalDateTime

class SubscriptionDao {
    suspend fun createSubscription(
        shopId: Long,
        plan: String,
        paystackSubscriptionCode: String?,
        paystackEmailToken: String?
    ): SubscriptionResponse = dbQuery {
        Subscriptions.update({ (Subscriptions.shopId eq shopId) and (Subscriptions.status eq "active") }) {
            it[status] = "cancelled"
        }

        val now = LocalDateTime.now()
        val endDate = when (plan) {
            "monthly" -> now.plusMonths(1)
            "yearly" -> now.plusYears(1)
            else -> now.plusMonths(1)
        }
        val id = Subscriptions.insertAndGetId {
            it[Subscriptions.shopId] = shopId
            it[Subscriptions.plan] = plan
            it[status] = "active"
            it[startDate] = now
            it[Subscriptions.endDate] = endDate
            it[Subscriptions.paystackSubscriptionCode] = paystackSubscriptionCode
            it[Subscriptions.paystackEmailToken] = paystackEmailToken
        }.value
        rowToSubscription(Subscriptions.selectAll().where { Subscriptions.id eq id }.single())
    }

    suspend fun getActiveSubscriptionByShopId(shopId: Long): SubscriptionResponse? = dbQuery {
        Subscriptions.selectAll().where {
            (Subscriptions.shopId eq shopId) and (Subscriptions.status eq "active") and
                    (Subscriptions.endDate greater LocalDateTime.now())
        }.map { rowToSubscription(it) }.singleOrNull()
    }

    suspend fun cancelSubscription(shopId: Long) = dbQuery {
        Subscriptions.update({ (Subscriptions.shopId eq shopId) and (Subscriptions.status eq "active") }) {
            it[status] = "cancelled"
            it[updatedAt] = LocalDateTime.now()
        }
    }

    private fun rowToSubscription(row: ResultRow): SubscriptionResponse = SubscriptionResponse(
        id = row[Subscriptions.id].value,
        shopId = row[Subscriptions.shopId].value,
        plan = row[Subscriptions.plan],
        status = row[Subscriptions.status],
        startDate = row[Subscriptions.startDate].toString(),
        endDate = row[Subscriptions.endDate].toString(),
        autoRenew = row[Subscriptions.autoRenew],
        createdAt = row[Subscriptions.createdAt].toString(),
        payStackSubscriptionCode = row[Subscriptions.paystackSubscriptionCode],
        payStackEmailCode = row[Subscriptions.paystackEmailToken],
        updatedAt = row[Subscriptions.updatedAt].toString()
    )
}