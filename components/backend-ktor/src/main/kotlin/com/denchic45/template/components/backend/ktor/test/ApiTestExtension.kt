/*
 * @component: ktor-test-harness
 * @module: components:backend-ktor
 * @targets: jvm
 * @requires: ktor-server-test-host, ktor-client-content-negotiation, ktor-serialization-kotlinx-json, koin-core, junit-jupiter
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.ktor.test

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.plugin
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.testing.TestApplication
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.extension.AfterAllCallback
import org.junit.jupiter.api.extension.BeforeAllCallback
import org.junit.jupiter.api.extension.BeforeEachCallback
import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.api.extension.TestInstancePostProcessor
import org.koin.core.KoinApplication
import org.koin.core.module.Module
import org.koin.dsl.koinApplication

class ApiTestExtension(
    private val configureApplication: Application.() -> Unit,
    private val clientModules: (HttpClient) -> List<Module> = { emptyList() },
    private val jsonConfig: Json = Json { ignoreUnknownKeys = true },
    private val resetState: () -> Unit = {}
) : BeforeAllCallback,
    BeforeEachCallback,
    AfterAllCallback,
    TestInstancePostProcessor {

    class TokenHolder {
        var accessToken: String? = null
    }

    private class ApiTestHolder(
        val testApp: TestApplication,
        val client: HttpClient,
        val koinApp: KoinApplication,
        val tokenHolder: TokenHolder
    )

    override fun beforeAll(context: ExtensionContext) {
        val store = context.getStore(NAMESPACE)
        if (store.get(HOLDER_KEY, ApiTestHolder::class.java) != null) return

        val testApp = TestApplication {
            application { configureApplication() }
        }
        runBlocking { testApp.start() }

        val tokenHolder = TokenHolder()
        val client = testApp.createClient {
            install(ContentNegotiation) {
                json(jsonConfig)
            }
        }.apply {
            plugin(HttpSend).intercept { request ->
                tokenHolder.accessToken?.let { token ->
                    if (!request.headers.contains(HttpHeaders.Authorization)) {
                        request.headers.append(HttpHeaders.Authorization, "Bearer $token")
                    }
                }
                execute(request)
            }
        }
        val koinApp = koinApplication {
            modules(clientModules(client))
        }

        store.put(HOLDER_KEY, ApiTestHolder(testApp, client, koinApp, tokenHolder))
    }

    override fun postProcessTestInstance(testInstance: Any, context: ExtensionContext) {
        if (testInstance is BaseApiTest) {
            val holder = context.getStore(NAMESPACE).get(HOLDER_KEY, ApiTestHolder::class.java)
                ?: error("ApiTestHolder is not initialized")
            testInstance.initContext(holder.client, holder.koinApp.koin, holder.tokenHolder)
        }
    }

    override fun beforeEach(context: ExtensionContext) {
        context.getStore(NAMESPACE).get(HOLDER_KEY, ApiTestHolder::class.java)?.tokenHolder?.accessToken = null
        resetState()
    }

    override fun afterAll(context: ExtensionContext) {
        val holder = context.getStore(NAMESPACE).remove(HOLDER_KEY, ApiTestHolder::class.java) ?: return
        holder.koinApp.close()
        runBlocking { holder.testApp.stop() }
    }

    private companion object {
        val NAMESPACE: ExtensionContext.Namespace =
            ExtensionContext.Namespace.create(ApiTestExtension::class.java)
        const val HOLDER_KEY = "apiTestHolder"
    }
}
