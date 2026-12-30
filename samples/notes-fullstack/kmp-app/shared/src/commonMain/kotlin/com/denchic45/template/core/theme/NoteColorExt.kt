package com.denchic45.template.core.theme

import androidx.compose.ui.graphics.Color
import com.denchic45.template.api.note.model.NoteColor

fun NoteColor?.toBackgroundColor(isDark: Boolean, fallback: Color): Color = when (this) {
    null -> fallback
    NoteColor.CORAL -> Color(if (isDark) 0xFF4A2C2F else 0xFFFFEBEE)
    NoteColor.PEACH -> Color(if (isDark) 0xFF4A3826 else 0xFFFFF3E0)
    NoteColor.YELLOW -> Color(if (isDark) 0xFF474429 else 0xFFFFFDE7)
    NoteColor.MINT -> Color(if (isDark) 0xFF284232 else 0xFFE8F5E9)
    NoteColor.AQUA -> Color(if (isDark) 0xFF234146 else 0xFFE0F7FA)
    NoteColor.SKY -> Color(if (isDark) 0xFF26384A else 0xFFE3F2FD)
    NoteColor.LAVENDER -> Color(if (isDark) 0xFF3E2D45 else 0xFFF3E5F5)
}

val noteColorOptions: List<NoteColor?> = listOf(null) + NoteColor.entries
