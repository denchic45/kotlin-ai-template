package com.denchic45.template.backend.auth

import org.koin.dsl.module

val jwtModule = module {
    single { KtorJwtService(get()) }
    single<JwtService> { get<KtorJwtService>() }
}
