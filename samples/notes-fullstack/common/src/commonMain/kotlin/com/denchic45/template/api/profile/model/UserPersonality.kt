package com.denchic45.template.api.profile.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserPersonality(
    @SerialName("user_id")
    val userId: Long,
    val nickname: String
)