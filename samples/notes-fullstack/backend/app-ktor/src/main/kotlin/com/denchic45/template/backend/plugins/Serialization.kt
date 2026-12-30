package com.denchic45.template.backend.plugins

import com.denchic45.template.backend.core.util.json
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*

fun Application.configureSerialization() {
    install(ContentNegotiation) {
        json(json)
    }
}
