package com.denchic45.template.backend.attachment

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val attachmentModule = module {
    singleOf(::AttachmentRepository)
}
