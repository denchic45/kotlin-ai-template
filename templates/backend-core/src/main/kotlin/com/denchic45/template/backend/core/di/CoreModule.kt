package com.denchic45.template.backend.core.di

import com.denchic45.template.backend.core.config.AppConfig
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.dsl.module

typealias ApplicationScope = CoroutineScope
typealias HeavyComputationScope = CoroutineScope

fun coreModule(appConfig: AppConfig) = module {
    single { appConfig }

    single<ApplicationScope> {
        CoroutineScope(SupervisorJob() + Dispatchers.IO + CoroutineName("AppBackgroundScope"))
    }

    single<HeavyComputationScope> {
        CoroutineScope(SupervisorJob() + Dispatchers.Default + CoroutineName("ComputationScope"))
    }
}
