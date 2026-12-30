package com.denchic45.template.data.service

import com.denchic45.template.api.profile.AuthApi
import com.denchic45.template.api.profile.model.LoginRequest
import com.denchic45.template.api.profile.model.RegisterRequest
import com.denchic45.template.core.di.ApplicationScope
import com.denchic45.template.core.network.safeFetch
import com.denchic45.template.core.notifications.ReminderScheduler
import com.denchic45.template.core.storage.AttachmentFileStorage
import com.denchic45.template.data.database.AppDatabase
import com.denchic45.template.data.storage.AppSettingsStorage
import com.denchic45.template.data.storage.AuthSettingsStorage
import io.ktor.client.HttpClient
import io.ktor.client.plugins.auth.authProviders
import io.ktor.client.plugins.auth.providers.BearerAuthProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class AuthService(
    coroutineScope: ApplicationScope,
    private val authApi: AuthApi,
    private val httpClient: HttpClient,
    private val authStorage: AuthSettingsStorage,
    private val appSettingsStorage: AppSettingsStorage,
    private val database: AppDatabase,
    private val reminderScheduler: ReminderScheduler,
    private val attachmentFileStorage: AttachmentFileStorage
) {

    private val clearMutex = Mutex()

    val isAuthorized: Flow<Boolean> = authStorage.token.map { it != null }

    init {
        isAuthorized
            .distinctUntilChanged()
            .filter { !it }
            .onEach { clearLocalData() }
            .launchIn(coroutineScope)
    }

    suspend fun login(request: LoginRequest) = safeFetch {
        authApi.login(request)
    }.onRight { response ->
        authStorage.updateSettings {
            it.copy(
                token = response.accessToken,
                refreshToken = response.refreshToken
            )
        }
        clearHttpAuthCache()
    }

    suspend fun register(request: RegisterRequest) = safeFetch {
        authApi.register(request)
    }.onRight { response ->
        authStorage.updateSettings {
            it.copy(
                token = response.accessToken,
                refreshToken = response.refreshToken
            )
        }
        clearHttpAuthCache()
    }

    private fun clearHttpAuthCache() {
        httpClient.authProviders
            .filterIsInstance<BearerAuthProvider>()
            .forEach { it.clearToken() }
    }

    private suspend fun clearLocalData() {
        clearMutex.withLock {
            reminderScheduler.cancelAll()
            clearHttpAuthCache()
            withContext(Dispatchers.IO) {
                database.clearAllTables()
            }
            attachmentFileStorage.clearAll()
            appSettingsStorage.clear()
        }
    }

    suspend fun logout() {
        // Сначала полностью очищаем БД и настройки, чтобы новый аккаунт не увидел старые данные
        clearLocalData()
        // Затем удаляем токены — это триггерит переход на экран Auth
        authStorage.clear()
    }
}
