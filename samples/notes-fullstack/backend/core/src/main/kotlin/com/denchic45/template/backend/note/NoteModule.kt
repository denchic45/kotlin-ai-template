package com.denchic45.template.backend.note

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val noteModule = module {
    singleOf(::NoteRepository)
    singleOf(::NoteService)
}
