package com.denchic45.template.api.tag.model

import kotlinx.serialization.Serializable

@Serializable
data class TagResponse(
    val id: TagId,
    val name: String
)
