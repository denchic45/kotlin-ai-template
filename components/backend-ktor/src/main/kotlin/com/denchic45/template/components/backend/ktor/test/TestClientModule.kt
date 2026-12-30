/*
 * @component: ktor-test-harness
 * @module: components:backend-ktor
 * @targets: jvm
 * @requires: ktor-client-core, koin-core
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.ktor.test

import io.ktor.client.HttpClient
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Helper to register the test [HttpClient] alongside project-specific KMP API clients.
 */
fun testClientModule(
    client: HttpClient,
    configure: Module.() -> Unit = {}
): Module = module {
    single { client }
    configure()
}
