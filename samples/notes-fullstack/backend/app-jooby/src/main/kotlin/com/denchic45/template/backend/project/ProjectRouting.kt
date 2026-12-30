package com.denchic45.template.backend.project

import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.api.project.model.ProjectRequest
import com.denchic45.template.backend.auth.jwt.authenticated
import com.denchic45.template.backend.auth.jwt.userId
import com.denchic45.template.backend.core.di.inject
import com.denchic45.template.backend.core.util.body
import com.denchic45.template.backend.core.util.get
import com.denchic45.template.backend.core.util.post
import com.denchic45.template.backend.core.util.routeEither
import com.denchic45.template.backend.core.util.uuidValue
import io.jooby.kt.Kooby

fun Kooby.projectRoutes() {
    path("/projects") {
        val projectRepository by inject<ProjectRepository>()

        authenticated {
            get {
                routeEither {
                    val offset = ctx.query("offset").intValue(0)
                    val limit = ctx.query("limit").intValue(50)
                    projectRepository.findByUserId(ctx.userId, offset, limit)
                }
            }

            get("/{id}") {
                routeEither {
                    val id = ProjectId(ctx.path("id").uuidValue())
                    projectRepository.findById(ctx.userId, id)
                }
            }

            post {
                routeEither {
                    val request = ctx.body<ProjectRequest>()
                    projectRepository.add(ctx.userId, request)
                }
            }

            put("/{id}") {
                routeEither {
                    val id = ProjectId(ctx.path("id").uuidValue())
                    val request = ctx.body<ProjectRequest>()
                    projectRepository.update(ctx.userId, id, request)
                }
            }

            delete("/{id}") {
                routeEither {
                    val id = ProjectId(ctx.path("id").uuidValue())
                    projectRepository.remove(ctx.userId, id)
                }
            }
        }
    }
}
