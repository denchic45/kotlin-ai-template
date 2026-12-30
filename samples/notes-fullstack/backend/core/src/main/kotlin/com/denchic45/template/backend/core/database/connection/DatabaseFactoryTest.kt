package com.denchic45.template.backend.core.database.connection

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.jetbrains.exposed.v1.jdbc.Database
import javax.sql.DataSource

class DatabaseFactoryTest(
    private val dbName: String = "testdb",
) : DatabaseFactory {

    private val lazyDataSource = lazy {
        val config = HikariConfig().apply {
            jdbcUrl = "jdbc:h2:mem:$dbName;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE"
            driverClassName = "org.h2.Driver"
            maximumPoolSize = 3
            isAutoCommit = false
            transactionIsolation = "TRANSACTION_REPEATABLE_READ"
        }
        config.validate()
        HikariDataSource(config)
    }

    override val dataSource: DataSource
        get() = lazyDataSource.value

    override fun connect() {
        Database.connect(dataSource)
    }

    override fun close() {
        if (lazyDataSource.isInitialized() && !lazyDataSource.value.isClosed) {
            lazyDataSource.value.close()
        }
    }
}
