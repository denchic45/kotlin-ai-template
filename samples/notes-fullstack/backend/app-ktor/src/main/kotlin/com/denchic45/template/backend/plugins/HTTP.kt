package com.denchic45.template.backend.plugins

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.plugins.partialcontent.*

fun Application.configureHTTP() {
    val allowedHosts = System.getenv("CORS_ALLOWED_HOSTS")
        ?.split(',')
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?.takeIf { it.isNotEmpty() }
        ?: listOf("localhost:8080", "127.0.0.1:8080")

    install(CORS) {
        allowMethod(HttpMethod.Options)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
        allowMethod(HttpMethod.Patch)
        allowHeader(HttpHeaders.Authorization)
        allowHeader(HttpHeaders.ContentType)
        allowedHosts.forEach { host ->
            allowHost(host, schemes = listOf("http", "https"))
        }
    }
    install(PartialContent) {
        maxRangeCount = 10
    }
}
