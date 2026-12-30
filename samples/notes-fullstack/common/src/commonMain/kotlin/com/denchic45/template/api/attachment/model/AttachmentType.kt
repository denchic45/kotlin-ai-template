package com.denchic45.template.api.attachment.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class AttachmentType {
    @SerialName("image")
    IMAGE,

    @SerialName("audio")
    AUDIO,
}
