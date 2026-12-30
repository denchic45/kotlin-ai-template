package com.denchic45.template.backend

import com.denchic45.template.backend.core.database.cleanupExpiredRefreshTokens
import com.denchic45.template.backend.core.jobs.PeriodicJobRunner
import com.denchic45.template.backend.plugins.*
import io.ktor.server.application.*
import io.ktor.server.netty.*
import org.slf4j.LoggerFactory
import kotlin.time.Duration.Companion.hours

private val jobsLog = LoggerFactory.getLogger("BackgroundJobs")

fun main(args: Array<String>) {
    EngineMain.main(args)
}

fun Application.module() {
    configureApp(isTest = false, enableSwagger = true)
}

fun Application.configureApp(
    isTest: Boolean = false,
    enableSwagger: Boolean = !isTest
) {
    configureKoin(isTest)
    configureSecurity()
    configureSerialization()
    configureStatusPages()
    configureMonitoring()
    configureHTTP()
    configureDatabase()
    configureRouting(enableSwagger)

    if (!isTest) {
        val cleanupJob = PeriodicJobRunner(
            name = "refresh-token-cleanup",
            interval = 1.hours,
            onError = { ex -> jobsLog.warn("Refresh token cleanup failed", ex) },
            task = { cleanupExpiredRefreshTokens() },
        )
        cleanupJob.start()
        monitor.subscribe(ApplicationStopped) {
            cleanupJob.stop()
        }
    }
}
