package com.denchic45.template.api.error

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

sealed interface UserError : ApiError {
    val userId: Long
}

@SerialName("user_not_found")
@Serializable
data class UserNotFound(override val userId: Long) : NotFoundError, UserError {
    override val message: String = "User not Found"
}