package com.denchic45.template.backend.user.model

data class UserAuthData(
    val id: Long,
    val email: String,
    val passwordHash: String,
    val nickname: String
)
