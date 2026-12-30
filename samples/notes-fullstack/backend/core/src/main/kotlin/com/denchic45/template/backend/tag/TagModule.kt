package com.denchic45.template.backend.tag

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val tagModule = module {
    singleOf(::TagRepository)
}
