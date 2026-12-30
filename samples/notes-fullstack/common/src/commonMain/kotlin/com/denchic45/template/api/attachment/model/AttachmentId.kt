package com.denchic45.template.api.attachment.model

import kotlinx.serialization.Serializable
import kotlin.jvm.JvmInline
import kotlin.uuid.Uuid

@Serializable
@JvmInline
value class AttachmentId(val value: Uuid) {
    companion object {
        fun random(): AttachmentId = AttachmentId(Uuid.random())
    }
}
