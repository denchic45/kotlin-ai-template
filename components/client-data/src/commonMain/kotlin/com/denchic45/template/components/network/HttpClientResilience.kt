/*
 * @component: ktor-file-transfer
 * @module: components:client-data
 * @targets: common, android, jvm, ios
 * @requires: arrow-core, ktor-client-core, kotlinx-coroutines-core
 * @dependsOn: network-bound-resource
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.network

import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.http.HttpMethod
import kotlinx.io.IOException

const val DEFAULT_REQUEST_TIMEOUT_MS: Long = 30_000L
const val DEFAULT_CONNECT_TIMEOUT_MS: Long = 10_000L
const val DEFAULT_SOCKET_TIMEOUT_MS: Long = 30_000L
const val DEFAULT_MAX_RETRIES: Int = 2

private val RETRYABLE_METHODS = setOf(HttpMethod.Get, HttpMethod.Head)
private val RETRYABLE_STATUS_CODES = setOf(429, 502, 503, 504)

/**
 * Configures baseline [HttpTimeout] and idempotent-only [HttpRequestRetry] on a Ktor client.
 *
 * Only `GET` and `HEAD` requests are retried automatically to prevent duplicate mutations;
 * offline writes (`POST`/`PUT`/`DELETE`) should be retried by `SyncManager` instead.
 */
fun HttpClientConfig<*>.installDefaultResilience(
    requestTimeoutMs: Long = DEFAULT_REQUEST_TIMEOUT_MS,
    connectTimeoutMs: Long = DEFAULT_CONNECT_TIMEOUT_MS,
    socketTimeoutMs: Long = DEFAULT_SOCKET_TIMEOUT_MS,
    maxRetries: Int = DEFAULT_MAX_RETRIES,
) {
    install(HttpTimeout) {
        requestTimeoutMillis = requestTimeoutMs
        connectTimeoutMillis = connectTimeoutMs
        socketTimeoutMillis = socketTimeoutMs
    }

    install(HttpRequestRetry) {
        this.maxRetries = maxRetries
        exponentialDelay(base = 2.0, maxDelayMs = 4_000L, randomizationMs = 500L)

        retryIf { request, response ->
            request.method in RETRYABLE_METHODS &&
                response.status.value in RETRYABLE_STATUS_CODES
        }

        retryOnExceptionIf { request, cause ->
            request.method in RETRYABLE_METHODS &&
                (cause is IOException || cause is HttpRequestTimeoutException)
        }
    }
}
