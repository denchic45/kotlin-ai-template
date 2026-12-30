package com.denchic45.template.api.profile.model

import kotlinx.serialization.Serializable

@Serializable
data class UserResponse(
    val personality: UserPersonality,
)