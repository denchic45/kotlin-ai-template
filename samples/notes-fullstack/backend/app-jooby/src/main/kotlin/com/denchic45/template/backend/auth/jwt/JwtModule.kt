package com.denchic45.template.backend.auth.jwt

import com.denchic45.template.backend.auth.JwtService
import com.denchic45.template.backend.core.config.AppConfig
import org.koin.dsl.module

val jwtModule = module {
    single { JoobyJwtService(get<AppConfig>().jwt.secret) }
    single<JwtService> { get<JoobyJwtService>() }
}
