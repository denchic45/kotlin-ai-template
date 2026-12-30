package com.denchic45.template.backend.core.util

import arrow.core.raise.Raise
import arrow.core.raise.either
import com.denchic45.template.api.error.ApiError
import io.jooby.Context
import io.jooby.StatusCode
import io.jooby.kt.HandlerContext


inline fun <reified A : Any> HandlerContext.routeEither(
    successStatus: StatusCode = StatusCode.OK,
    block: Raise<ApiError>.() -> A
): Context = with(ctx) {
    either(block).respond(successStatus)
}
