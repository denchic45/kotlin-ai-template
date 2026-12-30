package com.denchic45.template.core.di

import org.koin.core.module.Module

val appModules: List<Module>
    get() = listOf(
        platformModule(),
        coreModule,
        viewModelModule,
    )
