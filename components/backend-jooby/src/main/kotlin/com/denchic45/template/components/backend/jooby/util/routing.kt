/*
 * @component: jooby-utils
 * @module: components:backend-jooby
 * @targets: jvm
 * @requires: jooby-kotlin
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.jooby.util

import io.jooby.Route
import io.jooby.kt.HandlerContext
import io.jooby.kt.Kooby

fun Kooby.get(handler: HandlerContext.() -> Any): Route = get("/", handler)
fun Kooby.post(handler: HandlerContext.() -> Any): Route = post("/", handler)
fun Kooby.put(handler: HandlerContext.() -> Any): Route = put("/", handler)
fun Kooby.delete(handler: HandlerContext.() -> Any): Route = delete("/", handler)
