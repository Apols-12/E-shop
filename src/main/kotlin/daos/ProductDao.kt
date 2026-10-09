package com.example.daos

import com.example.database.DatabaseFactory.dbQuery
import com.example.database.ProductImages
import com.example.database.Products
import com.example.models.CreateProductRequest
import com.example.models.ProductImageResponse
import com.example.models.ProductResponse
import com.example.models.UpdateProductRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import java.time.LocalDateTime

class ProductDao {
    suspend fun createProduct(shopId: Long, request: CreateProductRequest): ProductResponse? = dbQuery {
        val id = Products.insertAndGetId {
            it[Products.shopId] = shopId
            it[name] = request.name
            it[description] = request.description
            it[price] = request.price.toBigDecimal()
            it[quantity] = request.quantity
            it[sku] = request.sku
        }.value
        getProductById(id)
    }

    fun getProductById(id: Long): ProductResponse? = transaction {
        Products.selectAll().where { Products.id eq id }.mapNotNull { rowToProduct(it) }.singleOrNull()
    }

    suspend fun getProductsByShop(shopId: Long): Flow<ProductResponse> = dbQuery {
        Products.selectAll().where { Products.shopId eq shopId }.map { rowToProduct(it) }.asFlow()
    }

    suspend fun updateProduct(id: Long, request: UpdateProductRequest): ProductResponse? = dbQuery {
        Products.update({ Products.id eq id }) {
            request.name?.let { name -> it[Products.name] = name }
            request.description?.let { desc -> it[Products.description] = desc }
            request.price?.let { price -> it[Products.price] = price.toBigDecimal() }
            request.quantity?.let { qty -> it[Products.quantity] = qty }
            request.sku?.let { sku -> it[Products.sku] = sku }
            request.active?.let { active -> it[Products.active] = active }
            it[updatedAt] = LocalDateTime.now()
        }
        getProductById(id)
    }

    suspend fun deleteProduct(id: Long) = dbQuery {
        Products.deleteWhere { Products.id eq id }
    }

    suspend fun addProductImage(productId: Long, imageUrl: String, isPrimary: Boolean): ProductImageResponse = dbQuery {
        val id = ProductImages.insertAndGetId {
            it[ProductImages.productId] = productId
            it[ProductImages.imageUrl] = imageUrl
            it[ProductImages.isPrimary] = isPrimary
        }.value
        ProductImageResponse(id, imageUrl, isPrimary, 0)
    }

    suspend fun deleteProductImage(imageId: Long) = dbQuery {
        ProductImages.deleteWhere { ProductImages.id eq imageId }
    }

    suspend fun updateProductQuantity(productId: Long, quantity: Int) = dbQuery {
        Products.update({ Products.id eq productId }) {
            it[Products.quantity] = quantity
            it[updatedAt] = LocalDateTime.now()
        }
    }

    private fun rowToProduct(row: ResultRow): ProductResponse {
        val productId = row[Products.id].value
        val images = transaction {
            ProductImages.selectAll().where { ProductImages.productId eq productId }
                .orderBy(ProductImages.sortOrder)
                .map { imgRow ->
                    ProductImageResponse(
                        id = imgRow[ProductImages.id].value,
                        imageUrl = imgRow[ProductImages.imageUrl],
                        isPrimary = imgRow[ProductImages.isPrimary],
                        sortOrder = imgRow[ProductImages.sortOrder]
                    )
                }
        }
        return ProductResponse(
            id = productId,
            shopId = row[Products.shopId].value,
            name = row[Products.name],
            description = row[Products.description],
            price = row[Products.price].toDouble(),
            quantity = row[Products.quantity],
            sku = row[Products.sku],
            active = row[Products.active],
            images = images,
            createdAt = row[Products.createdAt].toString(),
            updatedAt = row[Products.updatedAt].toString()
        )
    }
}