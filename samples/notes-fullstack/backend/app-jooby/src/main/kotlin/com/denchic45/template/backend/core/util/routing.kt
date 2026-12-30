package com.denchic45.template.backend.core.util

import io.jooby.Route
import io.jooby.kt.HandlerContext
import io.jooby.kt.Kooby
import io.jooby.kt.RouterDsl


fun Kooby.get(handler: HandlerContext.() -> Any): Route {
    return get("/", handler)
}

fun Kooby.post(handler: HandlerContext.() -> Any): Route {
    return post("/", handler)
}

fun Kooby.put(handler: HandlerContext.() -> Any): Route {
    return put("/", handler)
}

fun Kooby.delete(handler: HandlerContext.() -> Any): Route {
    return delete("/", handler)
}