package com.denchic45.template.backend.plugins

import com.denchic45.template.backend.core.config.AppConfig
import com.denchic45.template.backend.core.database.connection.DatabaseFactory
import com.denchic45.template.backend.core.database.initDatabase
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationStopped
import org.koin.ktor.ext.inject

fun Application.configureDatabase() {
    val databaseFactory by inject<DatabaseFactory>()
    val appConfig by inject<AppConfig>()
    val factory = databaseFactory

    initDatabase(
        databaseFactory = factory,
        migrateOnStart = appConfig.database?.migrateOnStart ?: true,
    )

    monitor.subscribe(ApplicationStopped) {
        factory.close()
    }
}
