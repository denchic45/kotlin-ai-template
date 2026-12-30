package com.denchic45.template

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import co.touchlab.kermit.Logger
import co.touchlab.kermit.koin.KermitKoinLogger
import com.denchic45.template.core.di.appModules
import com.denchic45.template.core.util.initLogging
import org.koin.core.context.startKoin

fun main() {
    initLogging(isDebug = true)
    startKoin {
        logger(KermitKoinLogger(Logger.withTag("koin")))
        modules(appModules)
    }

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Template"
        ) {
            App()
        }
    }
}
