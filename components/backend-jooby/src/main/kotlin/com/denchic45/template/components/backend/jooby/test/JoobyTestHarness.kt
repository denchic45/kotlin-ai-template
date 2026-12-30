/*
 * @component: jooby-test-harness
 * @module: components:backend-jooby
 * @targets: jvm
 * @requires: jooby-kotlin, jooby-test, koin-core, kotlinx-serialization-json
 * @dependsOn: jooby-utils
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.jooby.test

import com.denchic45.template.components.backend.jooby.util.defaultJson
import io.jooby.kt.Kooby
import io.jooby.test.MockContext
import io.jooby.test.MockRouter
import kotlinx.serialization.json.Json
import org.koin.core.context.stopKoin
import java.nio.charset.StandardCharsets

/**
 * Runs [block] against a [MockRouter] wrapping [app] (with `fullExecution = true` by default
 * so `Route.Filter` and error handlers execute), always calling [stopKoin] in `finally`.
 */
inline fun withJoobyTest(
    app: Kooby,
    fullExecution: Boolean = true,
    block: (MockRouter) -> Unit,
) {
    try {
        val router = MockRouter(app).setFullExecution(fullExecution)
        block(router)
    } finally {
        stopKoin()
    }
}

/** Case-insensitive lookup for a response header on [MockResponse]. */
fun io.jooby.test.MockResponse.headerValue(name: String): String? =
    headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.toString()

/** Decodes the response value (String or ByteArray) as JSON using [json]. */
inline fun <reified T> io.jooby.test.MockResponse.jsonBody(json: Json = defaultJson): T {
    val raw = when (val v = value()) {
        is String -> v
        is ByteArray -> String(v, StandardCharsets.UTF_8)
        else -> v?.toString() ?: error("MockResponse value is null")
    }
    return json.decodeFromString(raw)
}

/** Sends a JSON `POST` request via [MockRouter]. */
inline fun <reified B : Any> MockRouter.postJson(
    path: String,
    body: B,
    json: Json = defaultJson,
    crossinline consumer: (io.jooby.test.MockResponse) -> Unit,
) {
    val context = MockContext()
        .setRequestHeader("Content-Type", "application/json")
        .setBody(json.encodeToString(body))
    post(path, context) { rsp -> consumer(rsp) }
}

/** Sends a JSON `PUT` request via [MockRouter]. */
inline fun <reified B : Any> MockRouter.putJson(
    path: String,
    body: B,
    json: Json = defaultJson,
    crossinline consumer: (io.jooby.test.MockResponse) -> Unit,
) {
    val context = MockContext()
        .setRequestHeader("Content-Type", "application/json")
        .setBody(json.encodeToString(body))
    put(path, context) { rsp -> consumer(rsp) }
}
