package com.denchic45.template.backend

import com.denchic45.template.backend.plugins.configureDatabase
import com.denchic45.template.backend.plugins.configureHTTP
import com.denchic45.template.backend.plugins.configureKoin
import com.denchic45.template.backend.plugins.configureMonitoring
import com.denchic45.template.backend.plugins.configureRouting
import com.denchic45.template.backend.plugins.configureSerialization
import com.denchic45.template.backend.plugins.configureStatusPages
import io.ktor.server.application.Application
import io.ktor.server.netty.EngineMain

fun main(args: Array<String>) {
    EngineMain.main(args)
}

fun Application.module() {
    configureApp(isTest = false)
}

fun Application.configureApp(isTest: Boolean = false) {
    configureKoin(isTest)
    configureSerialization()
    configureStatusPages()
    configureMonitoring()
    configureHTTP()
    configureDatabase()
    configureRouting()
}
