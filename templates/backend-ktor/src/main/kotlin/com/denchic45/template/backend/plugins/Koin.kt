package com.denchic45.template.backend.plugins

import com.denchic45.template.backend.core.config.AppConfig
import com.denchic45.template.backend.core.database.databaseModule
import com.denchic45.template.backend.core.di.coreModule
import com.typesafe.config.ConfigFactory
import io.ktor.server.application.Application
import io.ktor.server.application.install
import org.koin.ktor.plugin.Koin
import org.koin.logger.slf4jLogger

fun Application.configureKoin(isTest: Boolean = false) {
    val appConfig = AppConfig(ConfigFactory.load(), requireDatabase = !isTest)

    install(Koin) {
        slf4jLogger()
        modules(
            coreModule(appConfig),
            databaseModule(isTest = isTest),
        )
    }
}
