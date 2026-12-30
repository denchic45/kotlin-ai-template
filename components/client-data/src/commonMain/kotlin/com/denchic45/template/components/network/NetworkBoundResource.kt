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
import arrow.core.Ior
import arrow.core.bothIor
import arrow.core.left
import arrow.core.rightIor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

suspend inline fun <T> safeFetch(
    request: suspend () -> RequestResult<T>
): RequestResult<T> = try {
    request()
} catch (t: Throwable) {
    t.asDataFailure().left()
}

suspend inline fun <E, T> safeFetchMapped(
    crossinline mapError: (E) -> DataFailure,
    request: suspend () -> Either<E, T>
): RequestResult<T> = try {
    request().mapLeft(mapError)
} catch (t: Throwable) {
    t.asDataFailure().left()
}

inline fun <T> safeObserve(
    crossinline request: () -> Flow<RequestResult<T>>
): Flow<RequestResult<T>> = try {
    request().catch { t -> emit(t.asDataFailure().left()) }
} catch (_: Throwable) {
    emptyFlow()
}

fun <T> observeData(
    query: Flow<T>,
    fetch: suspend () -> RequestResult<*>,
    shouldFetch: (T) -> Boolean = { true },
    waitFetchResult: Boolean = false
): Flow<Ior<DataFailure, T>> = flow {
    val first = query.first()

    if (!waitFetchResult) {
        emit(Ior.Right(first))
    }

    if (shouldFetch(first)) {
        val networkResult = safeFetch { fetch() }
        networkResult.fold(
            ifLeft = { failure ->
                emitAll(query.map { Ior.Both(failure, it) })
            },
            ifRight = {
                emitAll(query.map { Ior.Right(it) })
            }
        )
    } else {
        emitAll(query.map { Ior.Right(it) })
    }
}.distinctUntilChanged()

suspend fun <T> findData(
    query: suspend () -> T,
    fetch: suspend () -> RequestResult<*>,
    shouldFetch: (T) -> Boolean = { true }
): Ior<DataFailure, T> {
    val localData = query()
    return if (shouldFetch(localData)) {
        val networkResult = safeFetch { fetch() }
        networkResult.fold(
            ifLeft = { failure -> (failure to localData).bothIor() },
            ifRight = { query().rightIor() }
        )
    } else {
        localData.rightIor()
    }
}
