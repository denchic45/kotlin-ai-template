package com.denchic45.template.backend.core.database

import com.denchic45.template.backend.core.database.connection.DatabaseFactory
import com.denchic45.template.backend.core.di.inject
import io.jooby.kt.Kooby

fun Kooby.configureDatabase() {
    val databaseFactory by inject<DatabaseFactory>()
    initDatabase(databaseFactory)
}
