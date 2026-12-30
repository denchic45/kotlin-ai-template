package com.denchic45.template.core.di

import com.denchic45.template.data.sync.AttachmentOfflineHandler
import com.denchic45.template.data.sync.NoteOfflineHandler
import com.denchic45.template.data.sync.OfflineEntityHandler
import com.denchic45.template.data.sync.SyncManager
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val syncModule = module {
    singleOf(::NoteOfflineHandler)
    singleOf(::AttachmentOfflineHandler)

    single(createdAtStart = true) {
        val noteHandler = get<NoteOfflineHandler>()
        val attachmentHandler = get<AttachmentOfflineHandler>()
        val handlers = mapOf<String, OfflineEntityHandler<*, *>>(
            noteHandler.key to noteHandler,
            attachmentHandler.key to attachmentHandler,
        )
        SyncManager(
            handlers,
            get(),
            get(),
            get(),
            get(),
            get(),
        )
    }
}
