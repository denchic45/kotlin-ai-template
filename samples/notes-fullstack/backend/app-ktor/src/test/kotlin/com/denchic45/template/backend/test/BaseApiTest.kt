package com.denchic45.template.backend.test

import arrow.core.getOrElse
import com.denchic45.template.api.note.NoteApi
import com.denchic45.template.api.profile.AuthApi
import com.denchic45.template.api.profile.UserApi
import com.denchic45.template.api.profile.model.RegisterRequest
import com.denchic45.template.api.profile.model.TokensResponse
import com.denchic45.template.api.project.ProjectApi
import com.denchic45.template.api.tag.TagApi
import io.ktor.client.*
import org.junit.jupiter.api.extension.ExtendWith
import org.koin.core.Koin
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

@ExtendWith(ApiTestExtension::class)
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

    protected val authApi: AuthApi by inject()
    protected val userApi: UserApi by inject()
    protected val noteApi: NoteApi by inject()
    protected val projectApi: ProjectApi by inject()
    protected val tagApi: TagApi by inject()

    protected suspend fun registerAndGetTokens(
        email: String = "test@example.com",
        password: String = "password123",
        nickname: String = "Test User"
    ): TokensResponse {
        return authApi.register(
            RegisterRequest(
                email = email,
                password = password,
                nickname = nickname
            )
        ).getOrElse { error("Failed to register test user: $it") }
    }

    protected suspend fun authenticate(
        email: String = "test@example.com",
        password: String = "password123",
        nickname: String = "Test User"
    ): TokensResponse {
        val tokens = registerAndGetTokens(email, password, nickname)
        tokenHolder.accessToken = tokens.accessToken
        return tokens
    }

    protected fun setAuthToken(token: String?) {
        tokenHolder.accessToken = token
    }
}
