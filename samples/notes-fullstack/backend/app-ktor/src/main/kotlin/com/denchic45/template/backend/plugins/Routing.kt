package com.denchic45.template.backend.plugins

import com.denchic45.template.backend.attachment.attachmentRoutes
import com.denchic45.template.backend.auth.authRoutes
import com.denchic45.template.backend.note.noteRoutes
import com.denchic45.template.backend.project.projectRoutes
import com.denchic45.template.backend.tag.tagRoutes
import com.denchic45.template.backend.user.userRoutes
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.hide
import io.ktor.utils.io.*

@OptIn(ExperimentalKtorApi::class)
fun Application.configureRouting(enableSwagger: Boolean = true) {
    routing {
        if (enableSwagger) {
            swaggerRoutes()
        }
        get("/health") {
            call.respondText("OK")
        }.hide()
        authRoutes()
        userRoutes()
        noteRoutes()
        attachmentRoutes()
        projectRoutes()
        tagRoutes()
    }
}
