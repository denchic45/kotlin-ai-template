package com.denchic45.template.backend.note

import com.denchic45.template.api.note.model.*
import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.backend.auth.jwt.authenticated
import com.denchic45.template.backend.auth.jwt.userId
import com.denchic45.template.backend.core.util.get
import com.denchic45.template.backend.core.util.post
import com.denchic45.template.backend.core.di.inject
import com.denchic45.template.backend.core.util.body
import com.denchic45.template.backend.core.util.routeEither
import com.denchic45.template.backend.core.util.uuidValue
import com.denchic45.template.backend.core.util.uuidValueOrNull
import io.jooby.kt.Kooby
import kotlinx.datetime.LocalDateTime
import kotlin.uuid.Uuid

fun Kooby.noteRoutes() {
    path("/notes") {
        val noteService by inject<NoteService>()

        authenticated {
            get {
                routeEither {
                    val offset = ctx.query("offset").intValue(0)
                    val limit = ctx.query("limit").intValue(20)
                    val searchQuery = ctx.query("q").valueOrNull().orEmpty()
                    val hasReminderOnly = ctx.query("has_reminder").valueOrNull()?.toBooleanStrictOrNull() ?: false
                    val sortOrder = ctx.query("sort").valueOrNull()?.let {
                        runCatching { SortOrder.valueOf(it) }.getOrNull()
                    } ?: SortOrder.CREATED_DESC

                    val projectId = ctx.query("project_id").uuidValueOrNull()
                    val contextStr = ctx.query("context").valueOrNull()
                    val noteContext = when {
                        projectId != null -> NoteContext.Project(ProjectId(projectId), "")
                        contextStr == "archive" -> NoteContext.Archive
                        contextStr == "trash" -> NoteContext.Trash
                        contextStr == "inbox" -> NoteContext.Inbox
                        else -> NoteContext.All
                    }

                    val tagsStr = ctx.query("tags").valueOrNull()
                    val selectedTagIds = tagsStr?.split(",")
                        ?.filter { it.isNotBlank() }
                        ?.mapNotNull { runCatching { Uuid.parse(it) }.getOrNull() }
                        ?.map { TagId(it) }
                        ?.toSet()
                        .orEmpty()

                    val filter = NoteFilter(
                        searchQuery = searchQuery,
                        context = noteContext,
                        selectedTagIds = selectedTagIds,
                        hasReminderOnly = hasReminderOnly,
                        sortOrder = sortOrder
                    )

                    noteService.findByUserId(ctx.userId, offset, limit, filter)
                }
            }

            get("/{id}") {
                routeEither {
                    val id = NoteId(ctx.path("id").uuidValue())
                    noteService.findById(ctx.userId, id)
                }
            }

            post {
                routeEither {
                    val request = ctx.body<NoteRequest>()
                    noteService.add(ctx.userId, request)
                }
            }

            put("/{id}") {
                routeEither {
                    val id = NoteId(ctx.path("id").uuidValue())
                    val request = ctx.body<NoteRequest>()
                    noteService.update(ctx.userId, id, request)
                }
            }

            put("/{id}/pin") {
                routeEither {
                    val id = NoteId(ctx.path("id").uuidValue())
                    val isPinned = ctx.query("is_pinned").valueOrNull()?.toBooleanStrictOrNull() ?: true
                    noteService.updatePinned(ctx.userId, id, isPinned)
                }
            }

            put("/{id}/archive") {
                routeEither {
                    val id = NoteId(ctx.path("id").uuidValue())
                    val isArchived = ctx.query("is_archived").valueOrNull()?.toBooleanStrictOrNull() ?: true
                    noteService.updateArchived(ctx.userId, id, isArchived)
                }
            }

            put("/{id}/trash") {
                routeEither {
                    val id = NoteId(ctx.path("id").uuidValue())
                    val isDeleted = ctx.query("is_deleted").valueOrNull()?.toBooleanStrictOrNull() ?: true
                    noteService.updateDeleted(ctx.userId, id, isDeleted)
                }
            }

            put("/{id}/reminder") {
                routeEither {
                    val id = NoteId(ctx.path("id").uuidValue())
                    val reminder = ctx.query("reminder").valueOrNull()?.let { LocalDateTime.parse(it) }
                    noteService.updateReminder(ctx.userId, id, reminder)
                }
            }

            delete("/{id}") {
                routeEither {
                    val id = NoteId(ctx.path("id").uuidValue())
                    noteService.remove(ctx.userId, id)
                }
            }
        }
    }
}
