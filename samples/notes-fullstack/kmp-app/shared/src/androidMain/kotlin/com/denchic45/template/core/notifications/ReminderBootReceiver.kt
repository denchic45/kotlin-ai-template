package com.denchic45.template.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.denchic45.template.data.database.dao.NoteDao
import com.denchic45.template.data.mapper.toNoteResponses
import com.denchic45.template.data.storage.AppSettingsStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class ReminderBootReceiver : BroadcastReceiver(), KoinComponent {

    private val noteDao: NoteDao by inject()
    private val appSettingsStorage: AppSettingsStorage by inject()
    private val reminderScheduler: ReminderScheduler by inject()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val notificationsEnabled = appSettingsStorage.settings.first().notificationsEnabled
                if (notificationsEnabled) {
                    val notes = noteDao.getActiveWithReminders().toNoteResponses()
                    reminderScheduler.rescheduleAll(notes)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
