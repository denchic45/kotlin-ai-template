/*
 * @component: network-bound-resource
 * @module: components:client-data
 * @targets: common, android, jvm, ios
 * @requires: arrow-core, kotlinx-coroutines-core
 * @dependsOn: none
 * @docs: components/docs/resource-wrappers.md
 */
package com.denchic45.template.components.resource

import arrow.core.Ior
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * UI-agnostic offline-first state wrapper parameterized by value [T] and error [E].
 *
 * Keep `DataFailure` inside `:client-data` / repositories, and map to `UiError`
 * inside ViewModels via [toCacheableResource] or [stateInCacheableResource].
 */
sealed interface CacheableResource<out T, out E> {
    data object Loading : CacheableResource<Nothing, Nothing>
    data class Newest<out T>(val value: T) : CacheableResource<T, Nothing>
    data class Failed<out E>(val error: E) : CacheableResource<Nothing, E>
    data class Cached<out T, out E>(val error: E, val value: T) : CacheableResource<T, E>
}

fun <T, E> CacheableResource<T, E>.hasResult(): Boolean = this !is CacheableResource.Loading
fun <T, E> CacheableResource<T, E>.isLoading(): Boolean = this is CacheableResource.Loading

fun <T, E> CacheableResource<T, E>.getValueOrNull(): T? = when (this) {
    is CacheableResource.Newest -> value
    is CacheableResource.Cached -> value
    else -> null
}

fun <T, E> CacheableResource<T, E>.getErrorOrNull(): E? = when (this) {
    is CacheableResource.Failed -> error
    is CacheableResource.Cached -> error
    else -> null
}

inline fun <T, E, V> CacheableResource<T, E>.map(transform: (T) -> V): CacheableResource<V, E> =
    when (this) {
        is CacheableResource.Loading -> this
        is CacheableResource.Failed -> CacheableResource.Failed(error)
        is CacheableResource.Newest -> CacheableResource.Newest(transform(value))
        is CacheableResource.Cached -> CacheableResource.Cached(error, transform(value))
    }

inline fun <T, E, R> CacheableResource<T, E>.mapError(transform: (E) -> R): CacheableResource<T, R> =
    when (this) {
        is CacheableResource.Loading -> this
        is CacheableResource.Failed -> CacheableResource.Failed(transform(error))
        is CacheableResource.Newest -> this
        is CacheableResource.Cached -> CacheableResource.Cached(transform(error), value)
    }

fun <F, T, E> Ior<F, T>.toCacheableResource(
    errorMapper: (F) -> E
): CacheableResource<T, E> = when (this) {
    is Ior.Left -> CacheableResource.Failed(errorMapper(value))
    is Ior.Right -> CacheableResource.Newest(value)
    is Ior.Both -> CacheableResource.Cached(errorMapper(leftValue), rightValue)
}

fun <T, E> Ior<E, T>.toCacheableResource(): CacheableResource<T, E> =
    toCacheableResource { it }

fun <F, T, E> Flow<Ior<F, T>>.stateInCacheableResource(
    scope: CoroutineScope,
    errorMapper: (F) -> E,
    started: SharingStarted = SharingStarted.WhileSubscribed(5_000),
    initialValue: CacheableResource<T, E> = CacheableResource.Loading
): StateFlow<CacheableResource<T, E>> = map { it.toCacheableResource(errorMapper) }
    .stateIn(scope, started, initialValue)

fun <T, E> Flow<Ior<E, T>>.stateInCacheableResource(
    scope: CoroutineScope,
    started: SharingStarted = SharingStarted.WhileSubscribed(5_000),
    initialValue: CacheableResource<T, E> = CacheableResource.Loading
): StateFlow<CacheableResource<T, E>> = stateInCacheableResource(
    scope = scope,
    errorMapper = { it },
    started = started,
    initialValue = initialValue
)
