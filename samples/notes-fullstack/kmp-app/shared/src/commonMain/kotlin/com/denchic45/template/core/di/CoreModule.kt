package com.denchic45.template.core.di

import com.denchic45.template.core.config.AppConfig
import com.denchic45.template.core.presentation.handlers.ErrorHandler
import com.denchic45.template.core.presentation.handlers.ErrorHandlerImpl
import com.denchic45.template.core.presentation.handlers.EventHandler
import com.denchic45.template.core.presentation.handlers.LoadingHandler
import com.denchic45.template.core.presentation.handlers.LoadingHandlerImpl
import com.denchic45.template.core.presentation.handlers.RefreshHandler
import com.denchic45.template.core.presentation.handlers.RefreshHandlerImpl
import com.denchic45.template.core.ui.navigation.Splash
import com.denchic45.template.core.ui.navigation.router.Router
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

typealias ApplicationScope = CoroutineScope

val coreModule = module {
    single<ApplicationScope> { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
//    factory { (tag: String) -> Logger.withTag(tag) }
    single { AppConfig() }
    single { Router(Splash) }
    singleOf(::EventHandler)
    singleOf(::LoadingHandlerImpl) { bind<LoadingHandler>() }
    singleOf(::ErrorHandlerImpl) { bind<ErrorHandler>() }
    factoryOf(::RefreshHandlerImpl) { bind<RefreshHandler>() }
}
