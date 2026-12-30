package com.denchic45.template.backend.plugins

import com.denchic45.template.backend.attachment.MAX_AUDIO_SIZE_BYTES
import com.denchic45.template.backend.attachment.SUPPORTED_ATTACHMENT_MIME_TYPES
import com.denchic45.template.backend.attachment.attachmentModule
import com.denchic45.template.backend.auth.authModule
import com.denchic45.template.backend.auth.jwtModule
import com.denchic45.template.backend.core.config.AppConfig
import com.denchic45.template.backend.core.database.databaseModule
import com.denchic45.template.backend.core.di.coreModule
import com.denchic45.template.backend.core.storage.FileStorage
import com.denchic45.template.backend.core.storage.LocalFileStorage
import com.denchic45.template.backend.note.noteModule
import com.denchic45.template.backend.project.projectModule
import com.denchic45.template.backend.tag.tagModule
import com.denchic45.template.backend.user.userModule
import com.typesafe.config.ConfigFactory
import io.ktor.server.application.*
import org.koin.dsl.module
import org.koin.ktor.plugin.Koin
import org.koin.logger.slf4jLogger
import java.nio.file.Files
import java.nio.file.Path

fun Application.configureKoin(isTest: Boolean = false) {
    val appConfig = AppConfig(ConfigFactory.load(), requireDatabase = !isTest)
    val storageDir = if (isTest) {
        Files.createTempDirectory("notes-test-storage-")
    } else {
        Path.of(appConfig.storage.dir)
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

    install(Koin) {
        slf4jLogger()
        modules(
            coreModule(appConfig),
            databaseModule(isTest = isTest),
            storageModule,
            jwtModule,
            authModule,
            userModule,
            noteModule,
            attachmentModule,
            projectModule,
            tagModule
        )
    }
}
