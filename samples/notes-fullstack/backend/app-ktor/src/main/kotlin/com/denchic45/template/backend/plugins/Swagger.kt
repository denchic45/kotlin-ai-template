package com.denchic45.template.backend.plugins

import io.ktor.http.*
import io.ktor.openapi.*
import io.ktor.server.plugins.openapi.*
import io.ktor.server.plugins.swagger.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.*
import io.ktor.utils.io.*

@OptIn(ExperimentalKtorApi::class)
fun Route.swaggerRoutes() {
    val apiInfo = OpenApiInfo(
        title = "KMP Fullstack Backend API",
        version = "1.0.0",
        description = "REST API для KMP приложения заметок и проектов"
    )

    openAPI(path = "openapi") {
        info = apiInfo
        source = OpenApiDocSource.Routing(ContentType.Application.Json) {
            routingRoot.descendants()
        }
    }

    swaggerUI(path = "swagger") {
        info = apiInfo
        source = OpenApiDocSource.Routing(ContentType.Application.Json) {
            routingRoot.descendants()
        }
    }

    get("/openapi.json") {
        val docSource = OpenApiDocSource.Routing(ContentType.Application.Json) {
            routingRoot.descendants()
        }
        val text = docSource.read(application, OpenApiDoc(info = apiInfo))
        call.respondText(text.content, ContentType.Application.Json)
    }.hide()
}
