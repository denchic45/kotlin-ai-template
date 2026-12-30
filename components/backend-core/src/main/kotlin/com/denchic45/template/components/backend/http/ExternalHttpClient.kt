/*
 * @component: external-http-client
 * @module: components:backend-core
 * @targets: jvm
 * @requires: arrow-core, ktor-client-core, ktor-client-content-negotiation, ktor-serialization-kotlinx-json, kotlinx-serialization-json
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.http

import arrow.core.Either
import arrow.core.raise.Raise
import arrow.core.raise.either
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import io.ktor.serialization.ContentConvertException
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException

const val DEFAULT_MAX_ERROR_BODY_LENGTH = 2_000

sealed interface ExternalHttpError {
    data class HttpStatus(
        val statusCode: Int,
        val body: String?,
    ) : ExternalHttpError

    data class Timeout(val cause: Throwable) : ExternalHttpError
    data class Network(val cause: Throwable) : ExternalHttpError
    data class Serialization(val cause: Throwable) : ExternalHttpError
}

/**
 * Creates a Ktor [HttpClient] configured for backend-to-backend / external API calls:
 * - JSON content negotiation (`ignoreUnknownKeys = true`);
 * - connect / request / socket timeouts;
 * - retries ONLY on `5xx` responses, timeouts, and network exceptions (never on `4xx`).
 *
 * Pass a concrete [engine] (e.g., `CIO.create()`, `OkHttp.create()`, or `MockEngine` in tests).
 */
fun createExternalHttpClient(
    engine: HttpClientEngine,
    json: Json = Json { ignoreUnknownKeys = true },
    connectTimeoutMs: Long = 5_000L,
    requestTimeoutMs: Long = 15_000L,
    socketTimeoutMs: Long = 15_000L,
    maxRetries: Int = 2,
): HttpClient = HttpClient(engine) {
    expectSuccess = false
    install(ContentNegotiation) {
        json(json)
    }
    install(HttpTimeout) {
        this.connectTimeoutMillis = connectTimeoutMs
        this.requestTimeoutMillis = requestTimeoutMs
        this.socketTimeoutMillis = socketTimeoutMs
    }
    if (maxRetries > 0) {
        install(HttpRequestRetry) {
            retryOnServerErrors(maxRetries = maxRetries)
            retryOnException(maxRetries = maxRetries, retryOnTimeout = true)
            exponentialDelay(base = 2.0, maxDelayMs = 2_000L, randomizationMs = 0L)
        }
    }
}

/**
 * Executes an outbound HTTP call inside a [Raise] context, mapping timeouts, network failures,
 * non-2xx responses, and deserialization errors via [onError].
 *
 * Always rethrows [CancellationException].
 */
context(raise: Raise<E>)
suspend inline fun <reified T, E> safeExternalCall(
    onError: (ExternalHttpError) -> E,
    maxErrorBodyLength: Int = DEFAULT_MAX_ERROR_BODY_LENGTH,
    crossinline block: suspend () -> HttpResponse,
): T {
    val response = try {
        block()
    } catch (ce: CancellationException) {
        throw ce
    } catch (e: HttpRequestTimeoutException) {
        raise.raise(onError(ExternalHttpError.Timeout(e)))
    } catch (e: IOException) {
        raise.raise(onError(ExternalHttpError.Network(e)))
    }

    if (!response.status.isSuccess()) {
        val errorBody = try {
            response.bodyAsText().take(maxErrorBodyLength).ifEmpty { null }
        } catch (_: Throwable) {
            null
        }
        raise.raise(onError(ExternalHttpError.HttpStatus(response.status.value, errorBody)))
    }

    return try {
        response.body<T>()
    } catch (e: SerializationException) {
        raise.raise(onError(ExternalHttpError.Serialization(e)))
    } catch (e: ContentConvertException) {
        raise.raise(onError(ExternalHttpError.Serialization(e)))
    }
}

/**
 * Convenience wrapper returning [Either<ExternalHttpError, T>] for `<Provider>Api` classes
 * (mirroring the client `*Api` pattern such as `ProjectApi`).
 */
suspend inline fun <reified T> externalCall(
    maxErrorBodyLength: Int = DEFAULT_MAX_ERROR_BODY_LENGTH,
    crossinline block: suspend () -> HttpResponse,
): Either<ExternalHttpError, T> = either {
    safeExternalCall(
        onError = { it },
        maxErrorBodyLength = maxErrorBodyLength,
        block = block,
    )
}

/**
 * Convenience wrapper for `<Provider>Api` classes that want to map errors into a custom provider error type [E].
 */
suspend inline fun <reified T, E> externalCallMapped(
    crossinline onError: (ExternalHttpError) -> E,
    maxErrorBodyLength: Int = DEFAULT_MAX_ERROR_BODY_LENGTH,
    crossinline block: suspend () -> HttpResponse,
): Either<E, T> = either {
    safeExternalCall(
        onError = onError,
        maxErrorBodyLength = maxErrorBodyLength,
        block = block,
    )
}

/**
 * Parses an already-received [HttpResponse] into [Either<E, T>] with a custom HTTP error parser
 * (useful when an external provider returns its own structured error JSON).
 */
suspend inline fun <reified T, E> HttpResponse.toExternalResult(
    maxErrorBodyLength: Int = DEFAULT_MAX_ERROR_BODY_LENGTH,
    crossinline onHttpError: (statusCode: Int, body: String?) -> E,
    crossinline onSerializationError: (Throwable) -> E,
): Either<E, T> = either {
    if (!status.isSuccess()) {
        val errorBody = try {
            bodyAsText().take(maxErrorBodyLength).ifEmpty { null }
        } catch (_: Throwable) {
            null
        }
        raise(onHttpError(status.value, errorBody))
    }
    try {
        body<T>()
    } catch (e: SerializationException) {
        raise(onSerializationError(e))
    } catch (e: ContentConvertException) {
        raise(onSerializationError(e))
    }
}
