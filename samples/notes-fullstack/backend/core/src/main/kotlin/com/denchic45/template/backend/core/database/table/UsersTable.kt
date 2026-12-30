package com.denchic45.template.backend.core.database.table

import com.denchic45.template.backend.core.database.util.exists
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.dao.LongEntity
import org.jetbrains.exposed.v1.dao.LongEntityClass
import org.jetbrains.exposed.v1.datetime.timestamp
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object UsersTable : LongIdTable("users", "user_id") {
    val email = text("email").uniqueIndex()
    val passwordHash = text("password_hash")
    val nickname = text("nickname")

    val createdAt = timestamp("created_at")
    val updatedAt = timestamp("updated_at")
}

class UserEntity(id: EntityID<Long>) : LongEntity(id) {
    companion object : LongEntityClass<UserEntity>(UsersTable) {
        fun findByEmail(email: String): UserEntity? = transaction {
            find { UsersTable.email eq email.trim().lowercase() }.singleOrNull()
        }

        fun existByEmail(email: String): Boolean = transaction {
            UsersTable.exists { UsersTable.email eq email.trim().lowercase() }
        }
    }

    var email by UsersTable.email
    var passwordHash by UsersTable.passwordHash
    var nickname by UsersTable.nickname

    var createdAt by UsersTable.createdAt
    var updatedAt by UsersTable.updatedAt
}
