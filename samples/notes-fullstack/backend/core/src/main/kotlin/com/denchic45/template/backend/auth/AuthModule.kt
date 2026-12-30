package com.denchic45.template.backend.auth

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val authModule = module {
    singleOf(::AuthService)
}
