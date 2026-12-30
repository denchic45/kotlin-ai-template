package com.denchic45.template.backend.plugins

import com.denchic45.template.backend.core.database.connection.DatabaseFactory
import com.denchic45.template.backend.core.database.isDatabaseReady
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.ktor.ext.inject

fun Application.configureRouting() {
    val databaseFactory by inject<DatabaseFactory>()

    routing {
        get("/health") {
            call.respondText("OK")
        }
        get("/health/live") {
            call.respondText("OK")
        }
        get("/health/ready") {
            val ready = withContext(Dispatchers.IO) {
                isDatabaseReady(databaseFactory)
            }
            if (ready) {
                call.respondText("OK", status = HttpStatusCode.OK)
            } else {
                call.respondText("UNAVAILABLE", status = HttpStatusCode.ServiceUnavailable)
            }
        }
    }
}
