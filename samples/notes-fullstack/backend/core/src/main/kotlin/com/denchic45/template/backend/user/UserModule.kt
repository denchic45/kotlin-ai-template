package com.denchic45.template.backend.user

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val userModule = module {
    singleOf(::UserRepository)
    singleOf(::UserService)
}
