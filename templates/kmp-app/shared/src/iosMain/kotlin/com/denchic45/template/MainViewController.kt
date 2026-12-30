package com.denchic45.template

import androidx.compose.ui.window.ComposeUIViewController
import co.touchlab.kermit.Logger
import co.touchlab.kermit.koin.KermitKoinLogger
import com.denchic45.template.core.di.appModules
import com.denchic45.template.core.util.initLogging
import org.koin.core.context.startKoin
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform

@OptIn(ExperimentalNativeApi::class)
fun MainViewController() = ComposeUIViewController {
    initLogging(isDebug = Platform.isDebugBinary)
    runCatching {
        startKoin {
            logger(KermitKoinLogger(Logger.withTag("koin")))
            modules(appModules)
        }
    }
    App()
}
