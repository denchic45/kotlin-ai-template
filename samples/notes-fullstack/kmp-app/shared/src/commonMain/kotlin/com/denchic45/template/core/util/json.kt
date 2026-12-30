package com.denchic45.template.core.util

import kotlinx.serialization.json.Json

val appJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    prettyPrint = true
}

val prettyJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    isLenient = true
    prettyPrint = true
}

inline fun <reified T> String.fromJson(): T = appJson.decodeFromString(this)

inline fun <reified T> T.toJson(): String = appJson.encodeToString(this)

inline fun <reified T> String.fromJsonOrNull(): T? = runCatching {
    appJson.decodeFromString<T>(this)
}.getOrNull()
