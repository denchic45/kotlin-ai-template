package com.denchic45.template.backend.test

import com.denchic45.template.api.note.NoteApi
import com.denchic45.template.api.profile.AuthApi
import com.denchic45.template.api.profile.UserApi
import com.denchic45.template.api.project.ProjectApi
import com.denchic45.template.api.tag.TagApi
import io.ktor.client.*
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

fun testClientModule(client: HttpClient) = module {
    single { client }
    singleOf(::AuthApi)
    singleOf(::UserApi)
    singleOf(::NoteApi)
    singleOf(::ProjectApi)
    singleOf(::TagApi)
}
