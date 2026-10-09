package com.example.database

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.ktor.server.config.ApplicationConfig
import kotlinx.coroutines.Dispatchers
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.experimental.newSuspendedTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

@Suppress("Deprecation")
object DatabaseFactory {
    private lateinit var config: HikariConfig
    private lateinit var dataSource: HikariDataSource

    fun init(appConfig: ApplicationConfig) {

        /*config = HikariConfig().apply {
            jdbcUrl = appConfig.property("database.url").getString()
            driverClassName = appConfig.property("database.driver").getString()
            username = appConfig.property("database.user").getString()
            password = appConfig.property("database.password").getString()
            maximumPoolSize = appConfig.property("database.maximumPoolSize").getString().toInt()
            isAutoCommit = false
            transactionIsolation = "TRANSACTION_REPEATABLE_READ"
        }
        dataSource = HikariDataSource(config)
        Database.connect(dataSource)*/

        Database.connect("jdbc:h2:mem:test;DB_CLOSE_DELAY=-1", driver = "org.h2.Driver")

        transaction {
            SchemaUtils.create(
                Users, UserVerificationCodes, Shops, Products, ProductImages,
                Orders, OrderItems, Messages, Subscriptions, Payments
            )
        }
    }

    suspend fun <T> dbQuery(block: suspend () -> T): T =
        newSuspendedTransaction(Dispatchers.IO) { block() }
}
