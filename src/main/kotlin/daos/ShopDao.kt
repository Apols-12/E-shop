package com.example.daos

import com.example.database.DatabaseFactory.dbQuery
import com.example.database.Shops
import com.example.models.AdminShopUpdateRequest
import com.example.models.CreateShopRequest
import com.example.models.ShopResponse
import com.example.models.UpdateShopRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.filter
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import java.time.LocalDateTime

class ShopDao {
    suspend fun createShop(ownerId: Long, request: CreateShopRequest): ShopResponse? = dbQuery {
        val id = Shops.insertAndGetId {
            it[Shops.ownerId] = ownerId
            it[name] = request.name
            it[description] = request.description
            it[country] = request.country
            it[city] = request.city
            it[address] = request.address
            it[phone] = request.phone
        }.value
        getShopById(id)
    }

    fun getShopById(id: Long): ShopResponse? = transaction {
        Shops.selectAll().where { Shops.id eq id }.mapNotNull { rowToShop(it) }.singleOrNull()
    }

    suspend fun getShopByUserId(id: Long): ShopResponse? = dbQuery {
        Shops.selectAll().where { Shops.ownerId eq id }.map { rowToShop(it) }.singleOrNull()
    }

    suspend fun getAllShops(): Flow<ShopResponse> = dbQuery {
        Shops.selectAll().map { rowToShop(it) }.asFlow().filter { SubscriptionDao().getActiveSubscriptionByShopId(it.id) != null }
    }

    suspend fun updateShop(id: Long, request: UpdateShopRequest): ShopResponse? = dbQuery {
        Shops.update({ Shops.id eq id }) {
            request.name?.let { name -> it[Shops.name] = name }
            request.description?.let { desc -> it[Shops.description] = desc }
            request.country?.let { country -> it[Shops.country] = country }
            request.city?.let { city -> it[Shops.city] = city }
            request.address?.let { address -> it[Shops.address] = address }
            request.phone?.let { phone -> it[Shops.phone] = phone }
            request.longitude?.let { lng -> it[Shops.longitude] = lng }
            request.latitude?.let { lat -> it[Shops.latitude] = lat }
            request.logoUrl?.let { url -> it[Shops.logoUrl] = url }
            request.bannerUrl?.let { url -> it[Shops.bannerUrl] = url }
            request.active?.let { active -> it[Shops.active] = active }
            it[updatedAt] = LocalDateTime.now()
        }
        getShopById(id)
    }

    suspend fun deleteShop(id: Long) = dbQuery {
        Shops.deleteWhere { Shops.id eq id }
    }

    suspend fun adminUpdateShop(id: Long, request: AdminShopUpdateRequest): ShopResponse? = dbQuery {
        Shops.update({ Shops.id eq id }) {
            request.active?.let { active -> it[Shops.active] = active }
            it[updatedAt] = LocalDateTime.now()
        }
        getShopById(id)
    }

    private fun rowToShop(row: ResultRow): ShopResponse = ShopResponse(
        id = row[Shops.id].value,
        ownerId = row[Shops.ownerId].value,
        name = row[Shops.name],
        description = row[Shops.description],
        country = row[Shops.country],
        city = row[Shops.city],
        address = row[Shops.address],
        logoUrl = row[Shops.logoUrl],
        bannerUrl = row[Shops.bannerUrl],
        active = row[Shops.active],
        phone = row[Shops.phone],
        createdAt = row[Shops.createdAt].toString(),
        updatedAt = row[Shops.updatedAt].toString()
    )

}