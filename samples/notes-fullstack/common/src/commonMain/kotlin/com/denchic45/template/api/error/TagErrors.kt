package com.denchic45.template.api.error

import com.denchic45.template.api.tag.model.TagId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

sealed interface TagError : ApiError {
    val tagId: TagId
}

@SerialName("tag_not_found")
@Serializable
data class TagNotFound(override val tagId: TagId) : NotFoundError, TagError {
    override val message: String = "Tag not Found"
}
