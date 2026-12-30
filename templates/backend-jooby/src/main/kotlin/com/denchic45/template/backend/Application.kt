package com.denchic45.template.backend

import com.denchic45.template.api.error.BadRequestError
import com.denchic45.template.api.error.InternalServerError
import com.denchic45.template.api.error.NotFoundError
import com.denchic45.template.api.error.UnknownError
import com.denchic45.template.backend.core.config.appConfig
import com.denchic45.template.backend.core.database.configureDatabase
import com.denchic45.template.backend.core.database.connection.DatabaseFactory
import com.denchic45.template.backend.core.database.databaseModule
import com.denchic45.template.backend.core.database.isDatabaseReady
import com.denchic45.template.backend.core.di.KoinKooby
import com.denchic45.template.backend.core.di.coreModule
import com.denchic45.template.backend.core.di.get
import com.denchic45.template.backend.core.util.sendJson
import io.jooby.Route
import io.jooby.ServerOptions
import io.jooby.StatusCode
import io.jooby.kt.Kooby
import io.jooby.kt.runApp
import io.jooby.netty.NettyServer
import org.slf4j.MDC
import kotlin.uuid.Uuid

class Application(isTest: Boolean = false) : Kooby({
    install(KoinKooby.create(isTest) { testMode ->
        modules(
            coreModule(appConfig(requireDatabase = !testMode)),
            databaseModule(testMode),
        )
    })

    use(Route.Filter { next ->
        Route.Handler { ctx ->
            val requestId = ctx.header("X-Request-Id").valueOrNull()
                ?.takeIf { it.isNotBlank() && it.length <= 128 }
                ?: Uuid.random().toString()
            ctx.setResponseHeader("X-Request-Id", requestId)
            MDC.put("requestId", requestId)
            try {
                next.apply(ctx)
            } finally {
                MDC.remove("requestId")
            }
        }
    })

    error { ctx, cause, statusCode ->
        ctx.router.log.error("found `{}` error", statusCode.value(), cause)
        val message = cause.message.orEmpty()
        val response = when (statusCode) {
            StatusCode.BAD_REQUEST -> BadRequestError(message)
            StatusCode.NOT_FOUND -> NotFoundError(message)
            StatusCode.SERVER_ERROR -> InternalServerError(message)
            else -> UnknownError(statusCode.value(), message)
        }
        ctx.sendJson(response)
    }

    configureDatabase()

    val databaseFactory = get<DatabaseFactory>()

    get("/health") { "OK" }
    get("/health/live") { "OK" }
    get("/health/ready") {
        if (isDatabaseReady(databaseFactory)) {
            ctx.setResponseCode(StatusCode.OK)
            "OK"
        } else {
            ctx.setResponseCode(StatusCode.SERVICE_UNAVAILABLE)
            "UNAVAILABLE"
        }
    }
})

const val LOCAL_IP = "0.0.0.0"

fun main(args: Array<String>) {
    val options = ServerOptions().setPort(8080).setHost(LOCAL_IP)
    runApp(args, NettyServer(options), ::Application)
}
