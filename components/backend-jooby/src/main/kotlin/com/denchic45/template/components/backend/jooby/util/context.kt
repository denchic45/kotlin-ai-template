/*
 * @component: jooby-utils
 * @module: components:backend-jooby
 * @targets: jvm
 * @requires: jooby-kotlin, kotlinx-serialization-json
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.jooby.util

import io.jooby.Context
import io.jooby.MediaType
import kotlinx.serialization.json.Json

val defaultJson: Json = Json { encodeDefaults = false }

inline fun <reified T> Context.sendJson(data: T, json: Json = defaultJson): Context {
    responseType = MediaType.json
    return send(json.encodeToString(data))
}

inline fun <reified T : Any> Context.body(json: Json = defaultJson): T =
    json.decodeFromString(body().value())

inline fun <reified T : Any> Context.bodyOrNull(json: Json = defaultJson): T? =
    if (body().size > 0) body<T>(json) else null
