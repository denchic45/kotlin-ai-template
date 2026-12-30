/*
 * @component: ktor-openapi
 * @module: components:backend-ktor
 * @targets: jvm
 * @requires: ktor-server-core, ktor-server-openapi, ktor-server-swagger, ktor-server-routing-openapi
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.ktor

import io.ktor.http.ContentType
import io.ktor.openapi.OpenApiDoc
import io.ktor.openapi.OpenApiInfo
import io.ktor.server.plugins.openapi.openAPI
import io.ktor.server.plugins.swagger.swaggerUI
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.openapi.OpenApiDocSource
import io.ktor.server.routing.openapi.hide
import io.ktor.server.routing.routingRoot
import io.ktor.utils.io.ExperimentalKtorApi

@OptIn(ExperimentalKtorApi::class)
fun Route.swaggerRoutes(
    title: String = "Backend API",
    version: String = "1.0.0",
    description: String = "REST API documentation"
) {
    val apiInfo = OpenApiInfo(
        title = title,
        version = version,
        description = description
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
        val text = docSource.read(call.application, OpenApiDoc(info = apiInfo))
        call.respondText(text.content, ContentType.Application.Json)
    }.hide()
}
