package com.denchic45.template.core.di

import com.denchic45.template.data.repository.NoteAttachmentRepository
import com.denchic45.template.data.repository.NoteRepository
import com.denchic45.template.data.repository.ProjectRepository
import com.denchic45.template.data.repository.TagRepository
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val repositoryModule = module {
    singleOf(::ProjectRepository)
    singleOf(::NoteRepository)
    singleOf(::NoteAttachmentRepository)
    singleOf(::TagRepository)
}
