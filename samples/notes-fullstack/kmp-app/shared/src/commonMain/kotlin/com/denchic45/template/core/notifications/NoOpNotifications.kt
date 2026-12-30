package com.denchic45.template.core.notifications

import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.api.note.model.NoteResponse
import kotlinx.datetime.LocalDateTime

class NoOpReminderScheduler : ReminderScheduler {
    override fun schedule(noteId: NoteId, title: String, triggerAt: LocalDateTime) = Unit
    override fun cancel(noteId: NoteId) = Unit
    override fun cancelAll() = Unit
    override fun rescheduleAll(notes: List<NoteResponse>) = Unit
}

class NoOpNotificationPermissionManager : NotificationPermissionManager {
    override fun hasPermission(): Boolean = true
    override suspend fun requestPermission(): Boolean = true
}
