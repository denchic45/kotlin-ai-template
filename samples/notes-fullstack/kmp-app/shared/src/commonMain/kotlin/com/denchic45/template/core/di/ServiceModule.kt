package com.denchic45.template.core.di

import com.denchic45.template.data.service.AuthService
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val serviceModule = module {
    singleOf(::AuthService)
}
