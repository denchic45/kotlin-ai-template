/*
 * @component: jwt-auth-core
 * @module: components:backend-core
 * @targets: jvm
 * @requires: exposed-core, exposed-dao, exposed-jdbc, exposed-kotlin-datetime
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.auth

import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.lessEq
import org.jetbrains.exposed.v1.dao.LongEntity
import org.jetbrains.exposed.v1.dao.LongEntityClass
import org.jetbrains.exposed.v1.datetime.timestamp
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.time.Clock

/**
 * Reusable refresh-token table decoupled from any specific `UsersTable`.
 * When copying into a project, optionally convert `userId` to `reference("user_id", UsersTable.id, onDelete = ReferenceOption.CASCADE)`.
 */
object RefreshTokensTable : LongIdTable("refresh_tokens") {
    val hash = text("token_hash").uniqueIndex()
    val userId = long("user_id").index()
    val expiresAt = timestamp("expires_at")
}

class RefreshTokenEntity(id: EntityID<Long>) : LongEntity(id) {
    companion object : LongEntityClass<RefreshTokenEntity>(RefreshTokensTable) {

        fun findValidByHash(hash: String): RefreshTokenEntity? = transaction {
            find {
                (RefreshTokensTable.hash eq hash) and
                    (RefreshTokensTable.expiresAt greater Clock.System.now())
            }.singleOrNull()
        }

        fun deleteByHash(hash: String): Int = transaction {
            RefreshTokensTable.deleteWhere { RefreshTokensTable.hash eq hash }
        }

        fun revokeByUserId(userId: Long): Int = transaction {
            RefreshTokensTable.deleteWhere { RefreshTokensTable.userId eq userId }
        }

        fun deleteExpired(): Int = transaction {
            RefreshTokensTable.deleteWhere { RefreshTokensTable.expiresAt lessEq Clock.System.now() }
        }
    }

    var hash by RefreshTokensTable.hash
    var userId by RefreshTokensTable.userId
    var expiresAt by RefreshTokensTable.expiresAt
}
