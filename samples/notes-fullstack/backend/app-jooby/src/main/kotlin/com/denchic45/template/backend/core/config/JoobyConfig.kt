package com.denchic45.template.backend.core.config

import io.jooby.kt.Kooby

fun Kooby.appConfig(requireDatabase: Boolean = true): AppConfig =
    AppConfig(environment.config, requireDatabase = requireDatabase)
