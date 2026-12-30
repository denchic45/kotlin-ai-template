package com.denchic45.template.api.profile.model

import kotlinx.serialization.Serializable

@Serializable
data class TokensResponse(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long
)