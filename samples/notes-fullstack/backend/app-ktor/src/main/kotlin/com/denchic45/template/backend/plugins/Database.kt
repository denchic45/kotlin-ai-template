package com.denchic45.template.backend.plugins

import com.denchic45.template.backend.core.database.connection.DatabaseFactory
import com.denchic45.template.backend.core.database.initDatabase
import io.ktor.server.application.*
import org.koin.ktor.ext.inject

fun Application.configureDatabase() {
    val databaseFactory by inject<DatabaseFactory>()
    initDatabase(databaseFactory)
}
