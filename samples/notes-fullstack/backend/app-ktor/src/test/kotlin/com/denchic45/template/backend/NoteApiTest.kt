package com.denchic45.template.backend

import arrow.core.Either
import com.denchic45.template.api.error.InvalidToken
import com.denchic45.template.api.error.NoteNotFound
import com.denchic45.template.api.error.ProjectNotFound
import com.denchic45.template.api.note.model.NoteColor
import com.denchic45.template.api.note.model.NoteContext
import com.denchic45.template.api.note.model.NoteFilter
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.api.note.model.NoteRequest
import com.denchic45.template.api.note.model.NoteResponse
import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.api.project.model.ProjectRequest
import com.denchic45.template.api.project.model.ProjectResponse
import com.denchic45.template.backend.test.BaseApiTest
import kotlinx.datetime.LocalDateTime
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class NoteApiTest : BaseApiTest() {

    @Nested
    inner class Create {
        @BeforeEach
        suspend fun setup() {
            authenticate()
        }

        @Test
        suspend fun `creates note with title and content`() {
            val result = noteApi.create(
                NoteRequest(
                    title = "First Note",
                    content = "Hello world"
                )
            )

            val note = assertIs<Either.Right<NoteResponse>>(result).value
            assertEquals("First Note", note.title)
            assertEquals("Hello world", note.content)
            assertNull(note.projectId)
            assertNull(note.reminder)
            assertNull(note.color)
            assertFalse(note.isPinned)
            assertFalse(note.isArchived)
            assertFalse(note.isDeleted)
        }

        @Test
        suspend fun `creates note with project and reminder`() {
            val project = assertIs<Either.Right<ProjectResponse>>(
                projectApi.create(ProjectRequest(name = "Work", description = "Work tasks"))
            ).value
            val reminder = LocalDateTime(2026, 12, 31, 10, 30)

            val result = noteApi.create(
                NoteRequest(
                    title = "Project Note",
                    content = "Details",
                    projectId = project.id,
                    reminder = reminder
                )
            )

            val note = assertIs<Either.Right<NoteResponse>>(result).value
            assertEquals(project.id, note.projectId)
            assertEquals(reminder, note.reminder)
        }

        @Test
        suspend fun `creates pinned note`() {
            val result = noteApi.create(
                NoteRequest(
                    title = "Pinned Note",
                    content = "Important",
                    isPinned = true
                )
            )

            val note = assertIs<Either.Right<NoteResponse>>(result).value
            assertTrue(note.isPinned)
        }

        @Test
        suspend fun `creates updates and clears note color`() {
            val created = assertIs<Either.Right<NoteResponse>>(
                noteApi.create(
                    NoteRequest(
                        title = "Colored Note",
                        content = "Body",
                        color = NoteColor.CORAL
                    )
                )
            ).value
            assertEquals(NoteColor.CORAL, created.color)

            val fetched = assertIs<Either.Right<NoteResponse>>(noteApi.getById(created.id)).value
            assertEquals(NoteColor.CORAL, fetched.color)

            val updated = assertIs<Either.Right<NoteResponse>>(
                noteApi.update(
                    created.id,
                    NoteRequest(
                        title = "Colored Note",
                        content = "Body",
                        color = NoteColor.MINT
                    )
                )
            ).value
            assertEquals(NoteColor.MINT, updated.color)

            val cleared = assertIs<Either.Right<NoteResponse>>(
                noteApi.update(
                    created.id,
                    NoteRequest(
                        title = "Colored Note",
                        content = "Body",
                        color = null
                    )
                )
            ).value
            assertNull(cleared.color)
        }

        @Test
        suspend fun `returns ProjectNotFound when projectId does not exist`() {
            val missingProjectId = ProjectId(Uuid.random())

            val result = noteApi.create(
                NoteRequest(
                    title = "Orphan Note",
                    content = "Content",
                    projectId = missingProjectId
                )
            )

            val error = assertIs<Either.Left<*>>(result).value
            assertEquals(ProjectNotFound(missingProjectId), error)
        }
    }

    @Nested
    inner class ReadAndFilter {
        @BeforeEach
        suspend fun setup() {
            authenticate()
        }

        @Test
        suspend fun `gets note by id`() {
            val created = assertIs<Either.Right<NoteResponse>>(
                noteApi.create(NoteRequest(title = "Find me", content = "Body"))
            ).value

            val fetched = assertIs<Either.Right<NoteResponse>>(noteApi.getById(created.id)).value
            assertEquals(created.id, fetched.id)
            assertEquals("Find me", fetched.title)
        }

        @Test
        suspend fun `returns NoteNotFound for missing id`() {
            val missingId = NoteId(Uuid.random())
            val result = noteApi.getById(missingId)

            val error = assertIs<Either.Left<*>>(result).value
            assertEquals(NoteNotFound(missingId), error)
        }

        @Test
        suspend fun `filters notes by query and context`() {
            val inboxNote = assertIs<Either.Right<NoteResponse>>(
                noteApi.create(NoteRequest(title = "Buy milk", content = "Groceries"))
            ).value
            val archivedNote = assertIs<Either.Right<NoteResponse>>(
                noteApi.create(NoteRequest(title = "Old archive", content = "Milk history"))
            ).value
            assertTrue(noteApi.updateArchived(archivedNote.id, true).isRight())

            val inboxList = assertIs<Either.Right<List<NoteResponse>>>(
                noteApi.getList(0, 20, NoteFilter(searchQuery = "milk", context = NoteContext.Inbox))
            ).value
            assertEquals(listOf(inboxNote.id), inboxList.map { it.id })

            val archiveList = assertIs<Either.Right<List<NoteResponse>>>(
                noteApi.getList(0, 20, NoteFilter(context = NoteContext.Archive))
            ).value
            assertEquals(listOf(archivedNote.id), archiveList.map { it.id })
        }
    }

    @Nested
    inner class UpdateAndDelete {
        @BeforeEach
        suspend fun setup() {
            authenticate()
        }

        @Test
        suspend fun `updates note fields and flags`() {
            val created = assertIs<Either.Right<NoteResponse>>(
                noteApi.create(NoteRequest(title = "Draft", content = "v1"))
            ).value

            val updated = assertIs<Either.Right<NoteResponse>>(
                noteApi.update(created.id, NoteRequest(title = "Final", content = "v2"))
            ).value
            assertEquals("Final", updated.title)
            assertEquals("v2", updated.content)

            val pinned = assertIs<Either.Right<NoteResponse>>(noteApi.updatePinned(created.id, true)).value
            assertTrue(pinned.isPinned)

            val trashed = assertIs<Either.Right<NoteResponse>>(noteApi.updateDeleted(created.id, true)).value
            assertTrue(trashed.isDeleted)

            val reminder = LocalDateTime(2027, 1, 15, 9, 0)
            val withReminder = assertIs<Either.Right<NoteResponse>>(
                noteApi.updateReminder(created.id, reminder)
            ).value
            assertEquals(reminder, withReminder.reminder)
        }

        @Test
        suspend fun `deletes note permanently`() {
            val created = assertIs<Either.Right<NoteResponse>>(
                noteApi.create(NoteRequest(title = "To delete", content = "Bye"))
            ).value

            assertTrue(noteApi.delete(created.id).isRight())

            val afterDelete = noteApi.getById(created.id)
            val error = assertIs<Either.Left<*>>(afterDelete).value
            assertEquals(NoteNotFound(created.id), error)
        }
    }

    @Nested
    inner class SecurityAndIsolation {
        @Test
        suspend fun `returns InvalidToken when unauthenticated`() {
            val result = noteApi.getList(0, 20)
            val error = assertIs<Either.Left<*>>(result).value
            assertEquals(InvalidToken, error)
        }

        @Test
        suspend fun `cannot access or modify another users note`() {
            val userATokens = authenticate(email = "usera@example.com")
            val noteA = assertIs<Either.Right<NoteResponse>>(
                noteApi.create(NoteRequest(title = "Secret A", content = "Private"))
            ).value

            authenticate(email = "userb@example.com")
            val getResult = noteApi.getById(noteA.id)
            assertEquals(NoteNotFound(noteA.id), assertIs<Either.Left<*>>(getResult).value)

            val deleteResult = noteApi.delete(noteA.id)
            assertEquals(NoteNotFound(noteA.id), assertIs<Either.Left<*>>(deleteResult).value)

            setAuthToken(userATokens.accessToken)
            assertTrue(noteApi.getById(noteA.id).isRight())
        }
    }
}
