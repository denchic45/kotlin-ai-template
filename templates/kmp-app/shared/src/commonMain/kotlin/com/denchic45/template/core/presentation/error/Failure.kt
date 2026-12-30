package com.denchic45.template.core.presentation.error

import arrow.core.Either

sealed interface Failure {
    data class Unknown(val message: String) : Failure
    data class ThrowableFailure(val cause: Throwable) : Failure
}

typealias RequestResult<T> = Either<Failure, T>
