package com.denchic45.template.core.notifications

import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.api.note.model.NoteResponse
import kotlinx.datetime.LocalDateTime

interface ReminderScheduler {
    fun schedule(noteId: NoteId, title: String, triggerAt: LocalDateTime)
    fun cancel(noteId: NoteId)
    fun cancelAll()
    fun rescheduleAll(notes: List<NoteResponse>)
}
