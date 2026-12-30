package com.denchic45.template.backend.project

import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.api.project.model.ProjectRequest
import com.denchic45.template.api.project.model.ProjectResponse
import com.denchic45.template.backend.core.util.getInt
import com.denchic45.template.backend.core.util.getUuidOrFail
import com.denchic45.template.backend.core.util.routeEither
import com.denchic45.template.backend.plugins.userId
import io.ktor.http.*
import io.ktor.openapi.jsonSchema
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.describe
import io.ktor.utils.io.*
import org.koin.ktor.ext.inject

@OptIn(ExperimentalKtorApi::class)
fun Route.projectRoutes() {
    val projectRepository by inject<ProjectRepository>()

    authenticate {
        route("/projects") {
            get {
                routeEither {
                    val offset = call.request.queryParameters.getInt("offset") ?: 0
                    val limit = call.request.queryParameters.getInt("limit") ?: 50
                    projectRepository.findByUserId(userId, offset, limit)
                }
            }.describe {
                summary = "Получить список проектов пользователя"
                description = "Возвращает список проектов текущего пользователя с поддержкой пагинации."
                tag("Projects")
                security {
                    requirement("bearerAuth")
                }
                parameters {
                    query("offset") {
                        description = "Смещение для пагинации (по умолчанию 0)"
                        required = false
                        schema = jsonSchema<Int>()
                    }
                    query("limit") {
                        description = "Количество возвращаемых записей (по умолчанию 50)"
                        required = false
                        schema = jsonSchema<Int>()
                    }
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Список проектов"
                        schema = jsonSchema<List<ProjectResponse>>()
                    }
                    HttpStatusCode.Unauthorized {
                        description = "Не авторизован"
                        schema = jsonSchema<ApiError>()
                    }
                }
            }

            get("/{id}") {
                val id = ProjectId(call.parameters.getUuidOrFail("id"))
                routeEither {
                    projectRepository.findById(userId, id)
                }
            }.describe {
                summary = "Получить проект по ID"
                description = "Возвращает детальную информацию о конкретном проекте пользователя."
                tag("Projects")
                security {
                    requirement("bearerAuth")
                }
                parameters {
                    path("id") {
                        description = "UUID проекта"
                        required = true
                        schema = jsonSchema<String>()
                    }
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Информация о проекте"
                        schema = jsonSchema<ProjectResponse>()
                    }
                    HttpStatusCode.Unauthorized {
                        description = "Не авторизован"
                        schema = jsonSchema<ApiError>()
                    }
                    HttpStatusCode.NotFound {
                        description = "Проект не найден"
                        schema = jsonSchema<ApiError>()
                    }
                }
            }

            post {
                val request = call.receive<ProjectRequest>()
                routeEither {
                    projectRepository.add(userId, request)
                }
            }.describe {
                summary = "Создать новый проект"
                description = "Создает новый проект для текущего пользователя."
                tag("Projects")
                security {
                    requirement("bearerAuth")
                }
                requestBody {
                    description = "Данные для создания проекта"
                    required = true
                    schema = jsonSchema<ProjectRequest>()
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Проект успешно создан"
                        schema = jsonSchema<ProjectResponse>()
                    }
                    HttpStatusCode.BadRequest {
                        description = "Неверные параметры запроса"
                        schema = jsonSchema<ApiError>()
                    }
                    HttpStatusCode.Unauthorized {
                        description = "Не авторизован"
                        schema = jsonSchema<ApiError>()
                    }
                }
            }

            put("/{id}") {
                val id = ProjectId(call.parameters.getUuidOrFail("id"))
                val request = call.receive<ProjectRequest>()
                routeEither {
                    projectRepository.update(userId, id, request)
                }
            }.describe {
                summary = "Обновить проект"
                description = "Обновляет существующий проект текущего пользователя."
                tag("Projects")
                security {
                    requirement("bearerAuth")
                }
                parameters {
                    path("id") {
                        description = "UUID проекта"
                        required = true
                        schema = jsonSchema<String>()
                    }
                }
                requestBody {
                    description = "Новые данные проекта"
                    required = true
                    schema = jsonSchema<ProjectRequest>()
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Проект успешно обновлен"
                        schema = jsonSchema<ProjectResponse>()
                    }
                    HttpStatusCode.BadRequest {
                        description = "Неверные параметры запроса"
                        schema = jsonSchema<ApiError>()
                    }
                    HttpStatusCode.Unauthorized {
                        description = "Не авторизован"
                        schema = jsonSchema<ApiError>()
                    }
                    HttpStatusCode.NotFound {
                        description = "Проект не найден"
                        schema = jsonSchema<ApiError>()
                    }
                }
            }

            delete("/{id}") {
                val id = ProjectId(call.parameters.getUuidOrFail("id"))
                routeEither {
                    projectRepository.remove(userId, id)
                }
            }.describe {
                summary = "Удалить проект"
                description = "Удаляет проект текущего пользователя по его идентификатору."
                tag("Projects")
                security {
                    requirement("bearerAuth")
                }
                parameters {
                    path("id") {
                        description = "UUID проекта"
                        required = true
                        schema = jsonSchema<String>()
                    }
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Проект успешно удален"
                        schema = jsonSchema<Boolean>()
                    }
                    HttpStatusCode.Unauthorized {
                        description = "Не авторизован"
                        schema = jsonSchema<ApiError>()
                    }
                    HttpStatusCode.NotFound {
                        description = "Проект не найден"
                        schema = jsonSchema<ApiError>()
                    }
                }
            }
        }
    }
}
