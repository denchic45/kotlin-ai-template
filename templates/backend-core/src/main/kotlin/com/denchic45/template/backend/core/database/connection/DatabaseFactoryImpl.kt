package com.denchic45.template.backend.core.database.connection

import com.denchic45.template.backend.core.config.AppConfig
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.jetbrains.exposed.v1.core.DatabaseConfig
import org.jetbrains.exposed.v1.core.Slf4jSqlDebugLogger
import org.jetbrains.exposed.v1.jdbc.Database
import javax.sql.DataSource

class DatabaseFactoryImpl(private val appConfig: AppConfig) : DatabaseFactory {

    private val lazyDataSource = lazy { createHikari() }

    override val dataSource: DataSource
        get() = lazyDataSource.value

    override fun connect() {
        Database.connect(
            datasource = dataSource,
            databaseConfig = DatabaseConfig {
                sqlLogger = Slf4jSqlDebugLogger
            }
        )
    }

    override fun close() {
        if (lazyDataSource.isInitialized() && !lazyDataSource.value.isClosed) {
            lazyDataSource.value.close()
        }
    }

    private fun createHikari(): HikariDataSource {
        val db = appConfig.database ?: error("Database configuration is missing")
        val config = HikariConfig().apply {
            jdbcUrl = db.url
            username = db.user
            password = db.password
            maximumPoolSize = db.maxPoolSize
            connectionTimeout = db.connectionTimeoutMs
            isAutoCommit = false
            transactionIsolation = "TRANSACTION_REPEATABLE_READ"
        }
        config.validate()
        return HikariDataSource(config)
    }
}
