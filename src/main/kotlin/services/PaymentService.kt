package com.example.services

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.config.ApplicationConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.*
import java.math.BigDecimal

object PaymentService {
    private lateinit var secretKey: String
    private lateinit var baseUrl: String
    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    fun init(config: ApplicationConfig) {
        secretKey = config.property("paystack.secretKey").getString()
        baseUrl = config.property("paystack.baseUrl").getString()
    }

    @Serializable
    data class InitializeTransactionRequest(
        val email: String,
        val amount: String,
        val reference: String,
        val callbackUrl: String? = null,
        val metadata: Map<String, String>? = null
    )

    @Serializable
    data class InitializeTransactionResponse(
        val status: Boolean,
        val message: String,
        val data: Data? = null
    ) {
        @Serializable
        data class Data(
            val authorizationUrl: String,
            val accessCode: String,
            val reference: String
        )
    }

    @Serializable
    data class VerifyTransactionResponse(
        val status: Boolean,
        val message: String,
        val data: Data? = null
    ) {
        @Serializable
        data class Data(
            val status: String,
            val reference: String,
            val amount: Int,
            val metadata: Map<String, String>?
        )
    }

    @Serializable
    data class CreateSubscriptionRequest(
        val customer: String,
        val plan: String,
        val authorization: String? = null
    )

    @Serializable
    data class SubscriptionResponse(
        val status: Boolean,
        val message: String,
        val data: Data? = null
    ) {
        @Serializable
        data class Data(
            val subscriptionCode: String,
            val emailToken: String,
            val status: String
        )
    }

    suspend fun initializeTransaction(
        email: String,
        amount: Double,
        reference: String,
        callbackUrl: String? = null,
        metadata: Map<String, String>? = null
    ): InitializeTransactionResponse? {
        val amountInKobo = (amount*100).toInt()
        return try {
            val response = client.post("$baseUrl/transaction/initialize") {
                header("Authorization", "Bearer $secretKey")
                contentType(ContentType.Application.Json)
                setBody(
                    InitializeTransactionRequest(
                        email = email,
                        amount = amountInKobo.toString(),
                        reference = reference,
                        callbackUrl = callbackUrl,
                        metadata = metadata
                    )
                )
            }
            response.body<InitializeTransactionResponse>()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun verifyTransaction(reference: String): VerifyTransactionResponse? {
        return try {
            val response = client.get("$baseUrl/transaction/verify/$reference") {
                header("Authorization", "Bearer $secretKey")
            }
            response.body<VerifyTransactionResponse>()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun createSubscription(
        email: String,
        planCode: String,
        authorization: String? = null
    ): SubscriptionResponse? {
        return try {
            val response = client.post("$baseUrl/subscription") {
                header("Authorization", "Bearer $secretKey")
                contentType(ContentType.Application.Json)
                setBody(
                    CreateSubscriptionRequest(
                        customer = email,
                        plan = planCode,
                        authorization = authorization
                    )
                )
            }
            response.body<SubscriptionResponse>()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun cancelSubscription(subscriptionCode: String, emailToken: String): Boolean {
        return try {
            val response = client.post("$baseUrl/subscription/disable") {
                header("Authorization", "Bearer $secretKey")
                contentType(ContentType.Application.Json)
                setBody(
                    mapOf(
                        "code" to subscriptionCode,
                        "token" to emailToken
                    )
                )
            }
            response.status.isSuccess()
        } catch (e: Exception) {
            false
        }
    }
}
