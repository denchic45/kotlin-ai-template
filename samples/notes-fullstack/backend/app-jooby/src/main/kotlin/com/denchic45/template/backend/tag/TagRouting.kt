package com.denchic45.template.backend.tag

import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.api.tag.model.TagRequest
import com.denchic45.template.backend.auth.jwt.authenticated
import com.denchic45.template.backend.auth.jwt.userId
import com.denchic45.template.backend.core.di.inject
import com.denchic45.template.backend.core.util.body
import com.denchic45.template.backend.core.util.get
import com.denchic45.template.backend.core.util.post
import com.denchic45.template.backend.core.util.routeEither
import com.denchic45.template.backend.core.util.uuidValue
import io.jooby.kt.Kooby

fun Kooby.tagRoutes() {
    path("/tags") {
        val tagRepository by inject<TagRepository>()

        authenticated {
            get {
                routeEither {
                    tagRepository.findByUserId(ctx.userId)
                }
            }

            get("/{id}") {
                routeEither {
                    val id = TagId(ctx.path("id").uuidValue())
                    tagRepository.findById(ctx.userId, id)
                }
            }

            post {
                routeEither {
                    val request = ctx.body<TagRequest>()
                    tagRepository.add(ctx.userId, request)
                }
            }

            put("/{id}") {
                routeEither {
                    val id = TagId(ctx.path("id").uuidValue())
                    val request = ctx.body<TagRequest>()
                    tagRepository.update(ctx.userId, id, request)
                }
            }

            delete("/{id}") {
                routeEither {
                    val id = TagId(ctx.path("id").uuidValue())
                    tagRepository.remove(ctx.userId, id)
                }
            }
        }
    }
}
