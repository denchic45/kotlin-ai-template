package com.denchic45.template.backend.user.mapper

import com.denchic45.template.api.profile.model.UserPersonality
import com.denchic45.template.api.profile.model.UserResponse
import com.denchic45.template.backend.core.database.table.UserEntity

fun UserEntity.toResponse(): UserResponse = UserResponse(
    personality = UserPersonality(
        userId = id.value,
        nickname = nickname
    )
)
