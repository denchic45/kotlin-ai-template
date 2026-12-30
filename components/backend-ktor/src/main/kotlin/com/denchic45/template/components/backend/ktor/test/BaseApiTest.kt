/*
 * @component: ktor-test-harness
 * @module: components:backend-ktor
 * @targets: jvm
 * @requires: ktor-server-test-host, koin-core
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.ktor.test

import io.ktor.client.HttpClient
import org.koin.core.Koin
import org.koin.core.component.KoinComponent

abstract class BaseApiTest : KoinComponent {
    private lateinit var _koin: Koin
    private lateinit var tokenHolder: ApiTestExtension.TokenHolder
    lateinit var client: HttpClient
        private set

    internal fun initContext(client: HttpClient, koin: Koin, tokenHolder: ApiTestExtension.TokenHolder) {
        this.client = client
        this._koin = koin
        this.tokenHolder = tokenHolder
    }

    override fun getKoin(): Koin = _koin

    protected fun setAuthToken(token: String?) {
        tokenHolder.accessToken = token
    }
}
