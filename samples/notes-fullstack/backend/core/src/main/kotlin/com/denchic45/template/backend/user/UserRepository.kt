package com.denchic45.template.backend.user

import arrow.core.raise.Raise
import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.profile.model.UserResponse
import com.denchic45.template.backend.core.database.table.UserEntity
import com.denchic45.template.backend.core.database.transaction.dbQuery
import com.denchic45.template.backend.core.database.transaction.dbTransaction
import com.denchic45.template.backend.user.mapper.toResponse
import com.denchic45.template.backend.user.model.UserAuthData
import kotlin.time.Clock

class UserRepository {

    context(raise: Raise<ApiError>)
    fun requireExists(userId: Long): Unit = dbQuery {
        UserEntity.requireExists(userId)
    }

    fun checkExists(userId: Long): Boolean = dbQuery {
        UserEntity.findById(userId) != null
    }

    context(raise: Raise<ApiError>)
    fun findById(userId: Long): UserResponse = dbQuery {
        UserEntity.get(userId).toResponse()
    }

    fun findAuthByEmailOrNull(email: String): UserAuthData? = dbQuery {
        UserEntity.findByEmail(email)?.let {
            UserAuthData(
                id = it.id.value,
                email = it.email,
                passwordHash = it.passwordHash,
                nickname = it.nickname
            )
        }
    }

    fun checkExistsByEmail(email: String): Boolean = dbQuery {
        UserEntity.existByEmail(email)
    }

    fun existByEmail(email: String): Boolean = checkExistsByEmail(email)

    fun add(email: String, passwordHash: String, nickname: String): UserResponse = dbTransaction {
        val now = Clock.System.now()
        val user = UserEntity.new {
            this.email = email
            this.passwordHash = passwordHash
            this.nickname = nickname
            this.createdAt = now
            this.updatedAt = now
        }
        user.toResponse()
    }
}
