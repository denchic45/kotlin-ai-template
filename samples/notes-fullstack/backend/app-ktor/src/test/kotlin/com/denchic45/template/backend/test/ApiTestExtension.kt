package com.denchic45.template.backend.test

import com.denchic45.template.backend.configureApp
import com.denchic45.template.backend.core.database.resetDatabase
import com.denchic45.template.backend.core.util.json
import io.ktor.client.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.testing.*
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.extension.AfterAllCallback
import org.junit.jupiter.api.extension.BeforeAllCallback
import org.junit.jupiter.api.extension.BeforeEachCallback
import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.api.extension.TestInstancePostProcessor
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication

class ApiTestExtension :
    BeforeAllCallback,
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
            application {
                configureApp(isTest = true)
            }
        }
        runBlocking { testApp.start() }

        val tokenHolder = TokenHolder()
        val client = testApp.createClient {
            install(ContentNegotiation) {
                json(json)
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
            modules(testClientModule(client))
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
        resetDatabase()
    }

    override fun afterAll(context: ExtensionContext) {
        val holder = context.getStore(NAMESPACE).remove(HOLDER_KEY, ApiTestHolder::class.java)
            ?: return
        holder.koinApp.close()
        runBlocking { holder.testApp.stop() }
    }

    private companion object {
        val NAMESPACE: ExtensionContext.Namespace =
            ExtensionContext.Namespace.create(ApiTestExtension::class.java)
        const val HOLDER_KEY = "apiTestHolder"
    }
}
