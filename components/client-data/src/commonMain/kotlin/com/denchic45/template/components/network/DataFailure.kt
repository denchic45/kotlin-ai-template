/*
 * @component: network-bound-resource
 * @module: components:client-data
 * @targets: common, android, jvm, ios
 * @requires: arrow-core, ktor-client-core, kotlinx-coroutines-core
 * @dependsOn: none
 * @docs: components/docs/resource-wrappers.md
 */
package com.denchic45.template.components.network

import arrow.core.Either
import arrow.core.getOrElse
import arrow.core.left
import arrow.core.right
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.io.IOException

sealed interface DataFailure {
    data object NoConnection : DataFailure
    data object Timeout : DataFailure
    data class HttpFailure(
        val code: Int,
        val message: String? = null,
        val rawBody: String? = null
    ) : DataFailure
    data class UnknownFailure(val cause: Throwable) : DataFailure
}

typealias RequestResult<T> = Either<DataFailure, T>
typealias EmptyRequestResult = RequestResult<Unit>

fun <T> RequestResult<T>.toEmptyRequestResult(): EmptyRequestResult = fold(
    ifLeft = { it.left() },
    ifRight = { Unit.right() }
)

fun <T> RequestResult<T>.getOrThrow(): T = getOrElse { failure ->
    throw failure.asThrowable()
}

fun DataFailure.asThrowable(): Throwable = when (this) {
    DataFailure.NoConnection -> IOException("No internet connection")
    DataFailure.Timeout -> HttpRequestTimeoutException("Request timed out", 0L)
    is DataFailure.HttpFailure -> IllegalStateException("HTTP $code: ${message.orEmpty()}")
    is DataFailure.UnknownFailure -> cause
}

fun Throwable.isNetworkIssue(): Boolean = when (this) {
    is IOException,
    is HttpRequestTimeoutException,
    is ConnectTimeoutException -> true
    else -> cause?.isNetworkIssue() == true ||
        message?.contains("NSURLErrorDomain") == true
}

fun Throwable.asDataFailure(): DataFailure = when {
    this is HttpRequestTimeoutException || this is ConnectTimeoutException -> DataFailure.Timeout
    isNetworkIssue() -> DataFailure.NoConnection
    else -> DataFailure.UnknownFailure(this)
}
