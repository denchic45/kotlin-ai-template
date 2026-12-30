package com.denchic45.template.backend.core.database.table

import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.dao.LongEntity
import org.jetbrains.exposed.v1.dao.LongEntityClass
import org.jetbrains.exposed.v1.datetime.timestamp
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.time.Clock

object RefreshTokensTable : LongIdTable("refresh_tokens", "refresh_token_id") {
    val hash = text("token_hash").uniqueIndex()
    val userId = reference("user_id", UsersTable.id, onDelete = ReferenceOption.CASCADE)
    val expiresAt = timestamp("expires_at")
}

class RefreshTokenEntity(id: EntityID<Long>) : LongEntity(id) {
    companion object : LongEntityClass<RefreshTokenEntity>(RefreshTokensTable) {

        /** Поиск валидного токена по хэшу */
        fun findValidByHash(hash: String): RefreshTokenEntity? = transaction {
            find {
                RefreshTokensTable.hash eq hash and
                        (RefreshTokensTable.expiresAt greater Clock.System.now())
            }.singleOrNull()
        }

        fun deleteByHash(hash: String) = transaction {
            RefreshTokensTable.deleteWhere { RefreshTokensTable.hash eq hash }
        }

        /** Отзыв всех сессий пользователя (выход из всех устройств) */
        fun revokeByUserId(userId: EntityID<Long>) = transaction {
            RefreshTokensTable.deleteWhere { RefreshTokensTable.userId eq userId }
        }

        /** Очистка просроченных токенов (для фоновой задачи) */

        fun deleteExpired() = transaction {
            RefreshTokensTable.deleteWhere { RefreshTokensTable.expiresAt lessEq Clock.System.now() }
        }
    }

    var hash by RefreshTokensTable.hash
    var user by UserEntity.Companion referencedOn RefreshTokensTable.userId
    var expiresAt by RefreshTokensTable.expiresAt
}