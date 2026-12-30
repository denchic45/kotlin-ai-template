package com.denchic45.template.backend

import com.denchic45.template.api.error.BadRequestError
import com.denchic45.template.api.error.InternalServerError
import com.denchic45.template.api.error.NotFoundError
import com.denchic45.template.api.error.UnknownError
import com.denchic45.template.backend.attachment.MAX_AUDIO_SIZE_BYTES
import com.denchic45.template.backend.attachment.SUPPORTED_ATTACHMENT_MIME_TYPES
import com.denchic45.template.backend.attachment.attachmentModule
import com.denchic45.template.backend.attachment.attachmentRoutes
import com.denchic45.template.backend.auth.authModule
import com.denchic45.template.backend.auth.authRoutes
import com.denchic45.template.backend.auth.jwt.jwtModule
import com.denchic45.template.backend.core.config.appConfig
import com.denchic45.template.backend.core.database.configureDatabase
import com.denchic45.template.backend.core.database.databaseModule
import com.denchic45.template.backend.core.database.cleanupExpiredRefreshTokens
import com.denchic45.template.backend.core.di.KoinKooby
import com.denchic45.template.backend.core.di.coreModule
import com.denchic45.template.backend.core.jobs.PeriodicJobRunner
import com.denchic45.template.backend.core.storage.FileStorage
import com.denchic45.template.backend.core.storage.LocalFileStorage
import com.denchic45.template.backend.core.util.sendJson
import com.denchic45.template.backend.note.noteModule
import com.denchic45.template.backend.note.noteRoutes
import com.denchic45.template.backend.project.projectModule
import com.denchic45.template.backend.project.projectRoutes
import com.denchic45.template.backend.tag.tagModule
import com.denchic45.template.backend.tag.tagRoutes
import com.denchic45.template.backend.user.userModule
import com.denchic45.template.backend.user.userRoutes
import io.jooby.ServerOptions
import io.jooby.StatusCode
import io.jooby.kt.Kooby
import io.jooby.kt.runApp
import io.jooby.netty.NettyServer
import org.koin.dsl.module
import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Path
import kotlin.time.Duration.Companion.hours

class Application(isTest: Boolean = false) : Kooby({
    install(KoinKooby.create(isTest) { testMode ->
        val config = appConfig(requireDatabase = !testMode)
        val storageDir = if (testMode) {
            Files.createTempDirectory("notes-jooby-test-storage-")
        } else {
            Path.of(config.storage.dir)
        }
        val storageModule = module {
            single<FileStorage> {
                LocalFileStorage(
                    baseDir = storageDir,
                    maxSizeBytes = MAX_AUDIO_SIZE_BYTES,
                    allowedContentTypes = SUPPORTED_ATTACHMENT_MIME_TYPES,
                )
            }
        }
        modules(
            coreModule(config),
            databaseModule(testMode),
            storageModule,
            jwtModule,
            authModule,
            userModule,
            noteModule,
            attachmentModule,
            projectModule,
            tagModule,
        )
    })

    error { ctx, cause, statusCode ->
        val router = ctx.router
        router.log.error("found `{}` error", statusCode.value(), cause)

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

    if (!isTest) {
        val jobsLog = LoggerFactory.getLogger("BackgroundJobs")
        val cleanupJob = PeriodicJobRunner(
            name = "refresh-token-cleanup",
            interval = 1.hours,
            onError = { ex -> jobsLog.warn("Refresh token cleanup failed", ex) },
            task = { cleanupExpiredRefreshTokens() },
        )
        cleanupJob.start()
        onStop {
            cleanupJob.stop()
        }
    }

    authRoutes()
    userRoutes()
    noteRoutes()
    attachmentRoutes()
    projectRoutes()
    tagRoutes()

    // Простая проверка статуса сервера
    get("/health") { "OK" }
})

const val LOCAL_IP = "0.0.0.0"

fun main(args: Array<String>) {
    val options = ServerOptions().setPort(8080).setHost(LOCAL_IP)
    runApp(
        args,
        NettyServer(options),
        ::Application
    )
}
