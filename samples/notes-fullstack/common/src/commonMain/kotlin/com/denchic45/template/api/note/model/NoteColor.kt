package com.denchic45.template.api.note.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class NoteColor {
    @SerialName("coral")
    CORAL,

    @SerialName("peach")
    PEACH,

    @SerialName("yellow")
    YELLOW,

    @SerialName("mint")
    MINT,

    @SerialName("aqua")
    AQUA,

    @SerialName("sky")
    SKY,

    @SerialName("lavender")
    LAVENDER,
}
