package com.denchic45.template.backend.tag

import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.api.tag.model.TagRequest
import com.denchic45.template.api.tag.model.TagResponse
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
fun Route.tagRoutes() {
    val tagRepository by inject<TagRepository>()

    authenticate {
        route("/tags") {
            get {
                routeEither {
                    tagRepository.findByUserId(userId)
                }
            }.describe {
                summary = "Получить список тегов пользователя"
                description = "Возвращает список всех тегов текущего пользователя."
                tag("Tags")
                security {
                    requirement("bearerAuth")
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Список тегов"
                        schema = jsonSchema<List<TagResponse>>()
                    }
                    HttpStatusCode.Unauthorized {
                        description = "Не авторизован"
                        schema = jsonSchema<ApiError>()
                    }
                }
            }

            get("/{id}") {
                val id = TagId(call.parameters.getUuidOrFail("id"))
                routeEither {
                    tagRepository.findById(userId, id)
                }
            }.describe {
                summary = "Получить тег по ID"
                description = "Возвращает информацию о теге по его уникальному идентификатору."
                tag("Tags")
                security {
                    requirement("bearerAuth")
                }
                parameters {
                    path("id") {
                        description = "UUID тега"
                        required = true
                        schema = jsonSchema<String>()
                    }
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Информация о теге"
                        schema = jsonSchema<TagResponse>()
                    }
                    HttpStatusCode.Unauthorized {
                        description = "Не авторизован"
                        schema = jsonSchema<ApiError>()
                    }
                    HttpStatusCode.NotFound {
                        description = "Тег не найден"
                        schema = jsonSchema<ApiError>()
                    }
                }
            }

            post {
                val request = call.receive<TagRequest>()
                routeEither {
                    tagRepository.add(userId, request)
                }
            }.describe {
                summary = "Создать новый тег"
                description = "Создает новый тег для текущего пользователя."
                tag("Tags")
                security {
                    requirement("bearerAuth")
                }
                requestBody {
                    description = "Данные создаваемого тега"
                    required = true
                    schema = jsonSchema<TagRequest>()
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Тег успешно создан"
                        schema = jsonSchema<TagResponse>()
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
                val id = TagId(call.parameters.getUuidOrFail("id"))
                val request = call.receive<TagRequest>()
                routeEither {
                    tagRepository.update(userId, id, request)
                }
            }.describe {
                summary = "Обновить тег"
                description = "Обновляет существующий тег текущего пользователя."
                tag("Tags")
                security {
                    requirement("bearerAuth")
                }
                parameters {
                    path("id") {
                        description = "UUID тега"
                        required = true
                        schema = jsonSchema<String>()
                    }
                }
                requestBody {
                    description = "Новые данные тега"
                    required = true
                    schema = jsonSchema<TagRequest>()
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Тег успешно обновлен"
                        schema = jsonSchema<TagResponse>()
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
                        description = "Тег не найден"
                        schema = jsonSchema<ApiError>()
                    }
                }
            }

            delete("/{id}") {
                val id = TagId(call.parameters.getUuidOrFail("id"))
                routeEither {
                    tagRepository.remove(userId, id)
                }
            }.describe {
                summary = "Удалить тег"
                description = "Удаляет тег текущего пользователя по его идентификатору."
                tag("Tags")
                security {
                    requirement("bearerAuth")
                }
                parameters {
                    path("id") {
                        description = "UUID тега"
                        required = true
                        schema = jsonSchema<String>()
                    }
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Тег успешно удален"
                        schema = jsonSchema<Boolean>()
                    }
                    HttpStatusCode.Unauthorized {
                        description = "Не авторизован"
                        schema = jsonSchema<ApiError>()
                    }
                    HttpStatusCode.NotFound {
                        description = "Тег не найден"
                        schema = jsonSchema<ApiError>()
                    }
                }
            }
        }
    }
}
