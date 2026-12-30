package com.denchic45.template.backend.core.database.connection

import javax.sql.DataSource

interface DatabaseFactory : AutoCloseable {
    val dataSource: DataSource
    fun connect()
    override fun close()
}
