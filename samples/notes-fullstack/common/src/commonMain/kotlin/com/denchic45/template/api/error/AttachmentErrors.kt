package com.denchic45.template.api.error

import com.denchic45.template.api.attachment.model.AttachmentId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

sealed interface AttachmentError : ApiError {
    val attachmentId: AttachmentId
}

@SerialName("attachment_not_found")
@Serializable
data class AttachmentNotFound(override val attachmentId: AttachmentId) : NotFoundError, AttachmentError {
    override val message: String = "Attachment not found"
}
