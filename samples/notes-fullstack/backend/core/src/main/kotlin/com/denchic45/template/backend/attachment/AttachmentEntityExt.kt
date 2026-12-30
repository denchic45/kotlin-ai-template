package com.denchic45.template.backend.attachment

import arrow.core.raise.Raise
import arrow.core.raise.ensureNotNull
import com.denchic45.template.api.attachment.model.AttachmentId
import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.error.AttachmentNotFound
import com.denchic45.template.backend.core.database.table.NoteAttachmentEntity

context(raise: Raise<ApiError>)
fun NoteAttachmentEntity.Companion.get(userId: Long, id: AttachmentId): NoteAttachmentEntity {
    return raise.ensureNotNull(findByUser(id.value, userId)) { AttachmentNotFound(id) }
}
