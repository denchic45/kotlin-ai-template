package com.denchic45.template.core.di

import com.denchic45.template.core.presentation.handlers.ErrorHandler
import com.denchic45.template.core.presentation.handlers.ErrorHandlerImpl
import com.denchic45.template.core.presentation.handlers.EventHandler
import com.denchic45.template.core.presentation.handlers.LoadingHandler
import com.denchic45.template.core.presentation.handlers.LoadingHandlerImpl
import com.denchic45.template.core.presentation.handlers.RefreshHandler
import com.denchic45.template.core.presentation.handlers.RefreshHandlerImpl
import com.denchic45.template.core.ui.navigation.Home
import com.denchic45.template.core.ui.navigation.router.Router
import com.denchic45.template.features.home.HomeViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val coreModule = module {
    single { Router(initialTab = Home) }
    singleOf(::EventHandler)
    singleOf(::LoadingHandlerImpl) bind LoadingHandler::class
    singleOf(::ErrorHandlerImpl) bind ErrorHandler::class
    factoryOf(::RefreshHandlerImpl) bind RefreshHandler::class
}

val viewModelModule = module {
    viewModelOf(::HomeViewModel)
}

val appModules: List<Module>
    get() = listOf(coreModule, viewModelModule)
