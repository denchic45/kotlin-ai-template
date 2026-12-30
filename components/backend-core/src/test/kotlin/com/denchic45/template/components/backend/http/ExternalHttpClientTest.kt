package com.denchic45.template.components.backend.http

import arrow.core.Either
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import org.junit.jupiter.api.Test
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ExternalHttpClientTest {

    @Serializable
    private data class ItemDto(val id: Int, val title: String)

    private class SampleProviderApi(private val client: io.ktor.client.HttpClient) {
        suspend fun getItem(id: Int): Either<ExternalHttpError, ItemDto> =
            externalCall { client.get("https://api.example.com/items/$id") }
    }

    @Test
    fun deserializesSuccessfulResponseThroughProviderApiWrapper() = runBlocking {
        val engine = MockEngine {
            respond(
                content = """{"id": 7, "title": "hello", "extra": true}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        createExternalHttpClient(engine = engine, maxRetries = 0).use { client ->
            val api = SampleProviderApi(client)
            val result = api.getItem(7)
            val right = assertIs<Either.Right<ItemDto>>(result)
            assertEquals(ItemDto(7, "hello"), right.value)
        }
    }

    @Test
    fun retries5xxAndSucceeds() = runBlocking {
        val attempts = AtomicInteger(0)
        val engine = MockEngine {
            if (attempts.incrementAndGet() == 1) {
                respond(content = "temporary error", status = HttpStatusCode.BadGateway)
            } else {
                respond(
                    content = """{"id": 1, "title": "recovered"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        }
        createExternalHttpClient(engine = engine, maxRetries = 2).use { client ->
            val result = externalCall<ItemDto> { client.get("https://api.example.com/items/1") }
            val right = assertIs<Either.Right<ItemDto>>(result)
            assertEquals("recovered", right.value.title)
            assertEquals(2, attempts.get())
        }
    }

    @Test
    fun doesNotRetry4xxClientErrors() = runBlocking {
        val attempts = AtomicInteger(0)
        val engine = MockEngine {
            attempts.incrementAndGet()
            respond(content = """{"error":"not found"}""", status = HttpStatusCode.NotFound)
        }
        createExternalHttpClient(engine = engine, maxRetries = 2).use { client ->
            val result = externalCall<ItemDto> { client.get("https://api.example.com/items/99") }
            val left = assertIs<Either.Left<ExternalHttpError>>(result)
            val httpErr = assertIs<ExternalHttpError.HttpStatus>(left.value)
            assertEquals(404, httpErr.statusCode)
            assertEquals("""{"error":"not found"}""", httpErr.body)
            assertEquals(1, attempts.get())
        }
    }

    @Test
    fun mapsTimeoutNetworkAndSerializationErrors() = runBlocking {
        val timeoutEngine = MockEngine {
            throw HttpRequestTimeoutException("https://api.example.com/slow", 100L)
        }
        createExternalHttpClient(engine = timeoutEngine, maxRetries = 0).use { client ->
            val left = assertIs<Either.Left<ExternalHttpError>>(
                externalCall<ItemDto> { client.get("https://api.example.com/slow") }
            )
            assertIs<ExternalHttpError.Timeout>(left.value)
        }

        val networkEngine = MockEngine {
            throw IOException("connection refused")
        }
        createExternalHttpClient(engine = networkEngine, maxRetries = 0).use { client ->
            val left = assertIs<Either.Left<ExternalHttpError>>(
                externalCall<ItemDto> { client.get("https://api.example.com/down") }
            )
            assertIs<ExternalHttpError.Network>(left.value)
        }

        val badJsonEngine = MockEngine {
            respond(
                content = """{"wrong": "shape"}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        createExternalHttpClient(engine = badJsonEngine, maxRetries = 0).use { client ->
            val left = assertIs<Either.Left<ExternalHttpError>>(
                externalCall<ItemDto> { client.get("https://api.example.com/bad") }
            )
            assertIs<ExternalHttpError.Serialization>(left.value)
        }
    }
}
