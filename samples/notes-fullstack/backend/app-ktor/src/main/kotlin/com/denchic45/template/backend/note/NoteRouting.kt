package com.denchic45.template.backend.note

import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.note.model.*
import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.backend.core.util.*
import com.denchic45.template.backend.plugins.userId
import io.ktor.http.*
import io.ktor.openapi.jsonSchema
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.describe
import io.ktor.utils.io.*
import org.koin.ktor.ext.inject
import kotlin.uuid.Uuid

@OptIn(ExperimentalKtorApi::class)
fun Route.noteRoutes() {
    val noteService by inject<NoteService>()

    authenticate {
        route("/notes") {
            get {
                routeEither {
                    val offset = call.request.queryParameters.getInt("offset") ?: 0
                    val limit = call.request.queryParameters.getInt("limit") ?: 20
                    val searchQuery = call.request.queryParameters["q"].orEmpty()
                    val hasReminderOnly = call.request.queryParameters.getBoolean("has_reminder") ?: false
                    val sortOrder = call.request.queryParameters.getEnum<SortOrder>("sort") ?: SortOrder.CREATED_DESC

                    val projectId = call.request.queryParameters.getUuid("project_id")
                    val contextStr = call.request.queryParameters["context"]
                    val noteContext = when {
                        projectId != null -> NoteContext.Project(ProjectId(projectId), "")
                        contextStr == "archive" -> NoteContext.Archive
                        contextStr == "trash" -> NoteContext.Trash
                        contextStr == "inbox" -> NoteContext.Inbox
                        else -> NoteContext.All
                    }

                    val selectedTagIds = call.request.queryParameters["tags"]
                        ?.split(",")
                        ?.filter { it.isNotBlank() }
                        ?.map { TagId(Uuid.parse(it.trim())) }
                        ?.toSet()
                        .orEmpty()

                    val filter = NoteFilter(
                        searchQuery = searchQuery,
                        context = noteContext,
                        selectedTagIds = selectedTagIds,
                        hasReminderOnly = hasReminderOnly,
                        sortOrder = sortOrder
                    )

                    noteService.findByUserId(userId, offset, limit, filter)
                }
            }.describe {
                summary = "Получить список заметок с фильтрацией"
                description = "Возвращает список заметок текущего пользователя с поддержкой пагинации, поиска и фильтрации по контексту, проекту, тегам и напоминаниям."
                tag("Notes")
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
                        description = "Количество возвращаемых заметок (по умолчанию 20)"
                        required = false
                        schema = jsonSchema<Int>()
                    }
                    query("q") {
                        description = "Поисковый запрос по заголовку или тексту"
                        required = false
                        schema = jsonSchema<String>()
                    }
                    query("has_reminder") {
                        description = "Фильтр только с установленным напоминанием"
                        required = false
                        schema = jsonSchema<Boolean>()
                    }
                    query("sort") {
                        description = "Порядок сортировки"
                        required = false
                        schema = jsonSchema<SortOrder>()
                    }
                    query("project_id") {
                        description = "UUID проекта для фильтрации"
                        required = false
                        schema = jsonSchema<String>()
                    }
                    query("context") {
                        description = "Контекст заметок (inbox, archive, trash)"
                        required = false
                        schema = jsonSchema<String>()
                    }
                    query("tags") {
                        description = "Список UUID тегов через запятую"
                        required = false
                        schema = jsonSchema<String>()
                    }
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Список заметок"
                        schema = jsonSchema<List<NoteResponse>>()
                    }
                    HttpStatusCode.Unauthorized {
                        description = "Не авторизован"
                        schema = jsonSchema<ApiError>()
                    }
                }
            }

            get("/{id}") {
                val id = NoteId(call.parameters.getUuidOrFail("id"))
                routeEither {
                    noteService.findById(userId, id)
                }
            }.describe {
                summary = "Получить заметку по ID"
                description = "Возвращает полную информацию о конкретной заметке пользователя."
                tag("Notes")
                security {
                    requirement("bearerAuth")
                }
                parameters {
                    path("id") {
                        description = "UUID заметки"
                        required = true
                        schema = jsonSchema<String>()
                    }
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Информация о заметке"
                        schema = jsonSchema<NoteResponse>()
                    }
                    HttpStatusCode.Unauthorized {
                        description = "Не авторизован"
                        schema = jsonSchema<ApiError>()
                    }
                    HttpStatusCode.NotFound {
                        description = "Заметка не найдена"
                        schema = jsonSchema<ApiError>()
                    }
                }
            }

            post {
                val request = call.receive<NoteRequest>()
                routeEither {
                    noteService.add(userId, request)
                }
            }.describe {
                summary = "Создать новую заметку"
                description = "Создает новую заметку для текущего пользователя."
                tag("Notes")
                security {
                    requirement("bearerAuth")
                }
                requestBody {
                    description = "Данные создаваемой заметки"
                    required = true
                    schema = jsonSchema<NoteRequest>()
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Заметка успешно создана"
                        schema = jsonSchema<NoteResponse>()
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
                val id = NoteId(call.parameters.getUuidOrFail("id"))
                val request = call.receive<NoteRequest>()
                routeEither {
                    noteService.update(userId, id, request)
                }
            }.describe {
                summary = "Обновить заметку"
                description = "Обновляет содержимое, проект и теги заметки."
                tag("Notes")
                security {
                    requirement("bearerAuth")
                }
                parameters {
                    path("id") {
                        description = "UUID заметки"
                        required = true
                        schema = jsonSchema<String>()
                    }
                }
                requestBody {
                    description = "Новые данные заметки"
                    required = true
                    schema = jsonSchema<NoteRequest>()
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Заметка успешно обновлена"
                        schema = jsonSchema<NoteResponse>()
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
                        description = "Заметка не найдена"
                        schema = jsonSchema<ApiError>()
                    }
                }
            }

            put("/{id}/pin") {
                val id = NoteId(call.parameters.getUuidOrFail("id"))
                val isPinned = call.request.queryParameters.getBoolean("is_pinned") ?: true
                routeEither {
                    noteService.updatePinned(userId, id, isPinned)
                }
            }.describe {
                summary = "Закрепить или открепить заметку"
                description = "Обновляет статус закрепления заметки."
                tag("Notes")
                security {
                    requirement("bearerAuth")
                }
                parameters {
                    path("id") {
                        description = "UUID заметки"
                        required = true
                        schema = jsonSchema<String>()
                    }
                    query("is_pinned") {
                        description = "Флаг закрепления (по умолчанию true)"
                        required = false
                        schema = jsonSchema<Boolean>()
                    }
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Статус закрепления обновлен"
                        schema = jsonSchema<Boolean>()
                    }
                    HttpStatusCode.Unauthorized {
                        description = "Не авторизован"
                        schema = jsonSchema<ApiError>()
                    }
                    HttpStatusCode.NotFound {
                        description = "Заметка не найдена"
                        schema = jsonSchema<ApiError>()
                    }
                }
            }

            put("/{id}/archive") {
                val id = NoteId(call.parameters.getUuidOrFail("id"))
                val isArchived = call.request.queryParameters.getBoolean("is_archived") ?: true
                routeEither {
                    noteService.updateArchived(userId, id, isArchived)
                }
            }.describe {
                summary = "Архивировать или разархивировать заметку"
                description = "Обновляет статус архивации заметки."
                tag("Notes")
                security {
                    requirement("bearerAuth")
                }
                parameters {
                    path("id") {
                        description = "UUID заметки"
                        required = true
                        schema = jsonSchema<String>()
                    }
                    query("is_archived") {
                        description = "Флаг архивации (по умолчанию true)"
                        required = false
                        schema = jsonSchema<Boolean>()
                    }
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Статус архивации обновлен"
                        schema = jsonSchema<Boolean>()
                    }
                    HttpStatusCode.Unauthorized {
                        description = "Не авторизован"
                        schema = jsonSchema<ApiError>()
                    }
                    HttpStatusCode.NotFound {
                        description = "Заметка не найдена"
                        schema = jsonSchema<ApiError>()
                    }
                }
            }

            put("/{id}/trash") {
                val id = NoteId(call.parameters.getUuidOrFail("id"))
                val isDeleted = call.request.queryParameters.getBoolean("is_deleted") ?: true
                routeEither {
                    noteService.updateDeleted(userId, id, isDeleted)
                }
            }.describe {
                summary = "Поместить в корзину или восстановить заметку"
                description = "Обновляет статус нахождения заметки в корзине."
                tag("Notes")
                security {
                    requirement("bearerAuth")
                }
                parameters {
                    path("id") {
                        description = "UUID заметки"
                        required = true
                        schema = jsonSchema<String>()
                    }
                    query("is_deleted") {
                        description = "Флаг удаления в корзину (по умолчанию true)"
                        required = false
                        schema = jsonSchema<Boolean>()
                    }
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Статус нахождения в корзине обновлен"
                        schema = jsonSchema<Boolean>()
                    }
                    HttpStatusCode.Unauthorized {
                        description = "Не авторизован"
                        schema = jsonSchema<ApiError>()
                    }
                    HttpStatusCode.NotFound {
                        description = "Заметка не найдена"
                        schema = jsonSchema<ApiError>()
                    }
                }
            }

            put("/{id}/reminder") {
                val id = NoteId(call.parameters.getUuidOrFail("id"))
                val reminder = call.request.queryParameters.getLocalDateTime("reminder")
                routeEither {
                    noteService.updateReminder(userId, id, reminder)
                }
            }.describe {
                summary = "Установить или сбросить напоминание"
                description = "Устанавливает или сбрасывает дату и время напоминания для заметки."
                tag("Notes")
                security {
                    requirement("bearerAuth")
                }
                parameters {
                    path("id") {
                        description = "UUID заметки"
                        required = true
                        schema = jsonSchema<String>()
                    }
                    query("reminder") {
                        description = "Дата и время напоминания (ISO-8601)"
                        required = false
                        schema = jsonSchema<String>()
                    }
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Напоминание обновлено"
                        schema = jsonSchema<Boolean>()
                    }
                    HttpStatusCode.Unauthorized {
                        description = "Не авторизован"
                        schema = jsonSchema<ApiError>()
                    }
                    HttpStatusCode.NotFound {
                        description = "Заметка не найдена"
                        schema = jsonSchema<ApiError>()
                    }
                }
            }

            delete("/{id}") {
                val id = NoteId(call.parameters.getUuidOrFail("id"))
                routeEither {
                    noteService.remove(userId, id)
                }
            }.describe {
                summary = "Удалить заметку окончательно"
                description = "Полностью удаляет заметку из базы данных."
                tag("Notes")
                security {
                    requirement("bearerAuth")
                }
                parameters {
                    path("id") {
                        description = "UUID заметки"
                        required = true
                        schema = jsonSchema<String>()
                    }
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Заметка успешно удалена"
                        schema = jsonSchema<Boolean>()
                    }
                    HttpStatusCode.Unauthorized {
                        description = "Не авторизован"
                        schema = jsonSchema<ApiError>()
                    }
                    HttpStatusCode.NotFound {
                        description = "Заметка не найдена"
                        schema = jsonSchema<ApiError>()
                    }
                }
            }
        }
    }
}
