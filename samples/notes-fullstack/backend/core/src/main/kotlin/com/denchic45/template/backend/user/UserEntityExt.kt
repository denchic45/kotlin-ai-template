package com.denchic45.template.backend.user

import arrow.core.raise.Raise
import arrow.core.raise.ensureNotNull
import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.error.UserNotFound
import com.denchic45.template.backend.core.database.table.UserEntity

context(raise: Raise<ApiError>)
fun UserEntity.Companion.get(userId: Long): UserEntity =
    raise.ensureNotNull(findById(userId)) { UserNotFound(userId) }

context(raise: Raise<ApiError>)
fun UserEntity.Companion.requireExists(userId: Long): Unit {
    get(userId)
}
