package com.denchic45.template.backend.core.di

import io.jooby.Extension
import io.jooby.Jooby
import io.jooby.kt.Kooby
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.parameter.ParametersDefinition
import org.koin.core.qualifier.Qualifier
import org.koin.mp.KoinPlatform.getKoin

class KoinKooby private constructor(
    private val koinApp: KoinApplication
) : Extension {

    companion object {
        fun create(
            isTest: Boolean = false,
            configure: KoinApplication.(isTest: Boolean) -> Unit
        ): KoinKooby {
            return KoinKooby(startKoin { configure(isTest) })
        }
    }

    override fun install(app: Jooby) {
        app.onStop {
            stopKoin()
        }
    }
}

inline fun <reified T : Any> Kooby.get(
    qualifier: Qualifier? = null,
    noinline parameters: ParametersDefinition? = null
) = getKoin().get<T>(qualifier, parameters)

inline fun <reified T : Any> Kooby.inject(
    qualifier: Qualifier? = null,
    noinline parameters: ParametersDefinition? = null
) = lazy { get<T>(qualifier, parameters) }