package com.denchic45.template.backend.core.config

import com.typesafe.config.Config

data class AppConfig(
    val jwt: JwtConfig,
    val database: DbConfig?,
    val storage: StorageConfig = StorageConfig(dir = "./data/storage"),
) {
    constructor(config: Config, requireDatabase: Boolean = true) : this(
        jwt = JwtConfig(
            audience = config.getString("jwt.audience"),
            secret = config.getString("jwt.secret")
        ),
        database = if (requireDatabase) {
            DbConfig(
                url = config.getString("database.url"),
                user = config.getString("database.user"),
                password = config.getString("database.password")
            )
        } else {
            null
        },
        storage = StorageConfig(
            dir = if (config.hasPath("storage.dir")) config.getString("storage.dir") else "./data/storage"
        )
    )
}

data class JwtConfig(val audience: String, val secret: String)
data class VkConfig(val protectedKey: String, val serviceKey: String)
data class DbConfig(val url: String, val user: String, val password: String)
data class StorageConfig(val dir: String)
