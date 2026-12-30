package com.denchic45.template.backend.project

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val projectModule = module {
    singleOf(::ProjectRepository)
}
