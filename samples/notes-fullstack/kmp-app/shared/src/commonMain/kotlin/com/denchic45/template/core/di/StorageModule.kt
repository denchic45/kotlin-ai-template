package com.denchic45.template.core.di

import androidx.datastore.core.okio.OkioSerializer
import com.denchic45.template.data.storage.AppSettingsStorage
import com.denchic45.template.data.storage.AuthSettings
import com.denchic45.template.data.storage.AuthSettingsSerializer
import com.denchic45.template.data.storage.AuthSettingsStorage
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

val storageModule = module {
    singleOf(::AppSettingsStorage)

    single<OkioSerializer<AuthSettings>> {
        AuthSettingsSerializer(get()) 
    }
    single { AuthSettingsStorage(get(named("auth_datastore"))) }
}
