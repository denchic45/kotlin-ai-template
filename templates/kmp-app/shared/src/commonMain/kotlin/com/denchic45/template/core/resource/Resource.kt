package com.denchic45.template.core.resource

import arrow.core.Either
import com.denchic45.template.core.presentation.error.Failure
import com.denchic45.template.core.presentation.error.UiError
import com.denchic45.template.core.presentation.error.toUiError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface Resource<out T> {
    data object Loading : Resource<Nothing>
    data class Success<out T>(val value: T) : Resource<T>
    data class Failed(val error: UiError) : Resource<Nothing>
}

inline fun <T, V> Resource<T>.map(transform: (T) -> V): Resource<V> = when (this) {
    Resource.Loading -> Resource.Loading
    is Resource.Success -> Resource.Success(transform(value))
    is Resource.Failed -> this
}

fun <T> Either<Failure, T>.toResource(
    localHandler: ((Failure) -> UiError?)? = null
): Resource<T> = fold(
    ifLeft = { Resource.Failed(it.toUiError(localHandler)) },
    ifRight = { Resource.Success(it) }
)

fun <T> Flow<Either<Failure, T>>.stateInResource(
    scope: CoroutineScope,
    started: SharingStarted = SharingStarted.WhileSubscribed(5_000),
    initialValue: Resource<T> = Resource.Loading,
    localHandler: ((Failure) -> UiError?)? = null
): StateFlow<Resource<T>> = map { it.toResource(localHandler) }
    .stateIn(scope, started, initialValue)
