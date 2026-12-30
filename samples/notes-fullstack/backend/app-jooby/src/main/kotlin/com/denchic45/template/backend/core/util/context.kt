package com.denchic45.template.backend.core.util

import io.jooby.Context
import io.jooby.MediaType
import kotlinx.serialization.json.Json


val defaultJson = Json { encodeDefaults = false }

inline fun <reified T> Context.sendJson(data: T): Context {
    this.responseType = MediaType.json
    return this.send(defaultJson.encodeToString(data))
}

inline fun <reified T : Any> Context.body(): T {
    return defaultJson.decodeFromString<T>(body().value())
}

inline fun <reified T : Any> Context.bodyOrNull(): T? {
    return if (this.body().size > 0) body<T>() else null
}