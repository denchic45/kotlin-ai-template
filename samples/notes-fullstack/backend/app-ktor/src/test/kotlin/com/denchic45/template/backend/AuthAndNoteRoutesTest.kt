package com.denchic45.template.backend

import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.error.BadRequestError
import com.denchic45.template.api.error.InvalidCredentials
import com.denchic45.template.api.error.InvalidToken
import com.denchic45.template.api.note.model.NoteRequest
import com.denchic45.template.api.note.model.NoteResponse
import com.denchic45.template.api.profile.model.LoginRequest
import com.denchic45.template.api.profile.model.RefreshTokenRequest
import com.denchic45.template.api.profile.model.RegisterRequest
import com.denchic45.template.api.profile.model.TokensResponse
import com.denchic45.template.api.profile.model.UserResponse
import com.denchic45.template.api.project.model.ProjectRequest
import com.denchic45.template.api.project.model.ProjectResponse
import com.denchic45.template.api.tag.model.TagRequest
import com.denchic45.template.api.tag.model.TagResponse
import com.denchic45.template.backend.core.database.resetDatabase
import com.denchic45.template.backend.core.util.json
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.testing.*
import kotlin.test.*

class AuthAndNoteRoutesTest {

    @Test
    fun `test full API lifecycle across all routes`() = testApplication {
        application {
            configureApp(isTest = true)
            resetDatabase()
        }

        val client = createClient {
            install(ContentNegotiation) {
                json(json)
            }
        }

        // 1. Register
        val registerResponse = client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest(email = "test@example.com", password = "password123", nickname = "Test User"))
        }
        assertEquals(HttpStatusCode.OK, registerResponse.status)
        val tokens = registerResponse.body<TokensResponse>()
        assertNotNull(tokens.accessToken)
        assertNotNull(tokens.refreshToken)

        // 2. Login
        val loginResponse = client.post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest(email = "test@example.com", password = "password123"))
        }
        assertEquals(HttpStatusCode.OK, loginResponse.status)
        val loginTokens = loginResponse.body<TokensResponse>()
        assertNotNull(loginTokens.accessToken)

        // 3. Refresh
        val refreshResponse = client.post("/auth/refresh") {
            contentType(ContentType.Application.Json)
            setBody(RefreshTokenRequest(refreshToken = tokens.refreshToken))
        }
        assertEquals(HttpStatusCode.OK, refreshResponse.status)
        val refreshedTokens = refreshResponse.body<TokensResponse>()
        assertNotNull(refreshedTokens.accessToken)

        val token = refreshedTokens.accessToken

        // 4. Get User Profile (/user)
        val userResponse = client.get("/user") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, userResponse.status)
        val userProfile = userResponse.body<UserResponse>()
        assertEquals("Test User", userProfile.personality.nickname)

        // 5. Create Tag (/tags)
        val createTagResponse = client.post("/tags") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(TagRequest(name = "Kotlin"))
        }
        assertEquals(HttpStatusCode.OK, createTagResponse.status)
        val createdTag = createTagResponse.body<TagResponse>()
        assertEquals("Kotlin", createdTag.name)

        // 6. Get Tags List (/tags)
        val listTagsResponse = client.get("/tags") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, listTagsResponse.status)
        val tagsList = listTagsResponse.body<List<TagResponse>>()
        assertTrue(tagsList.any { it.id == createdTag.id })

        // 7. Get Tag by ID (/tags/{id})
        val getTagResponse = client.get("/tags/${createdTag.id.value}") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, getTagResponse.status)
        val fetchedTag = getTagResponse.body<TagResponse>()
        assertEquals(createdTag.id, fetchedTag.id)

        // 8. Update Tag (/tags/{id})
        val updateTagResponse = client.put("/tags/${createdTag.id.value}") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(TagRequest(name = "Kotlin Multiplatform"))
        }
        assertEquals(HttpStatusCode.OK, updateTagResponse.status)
        val updatedTag = updateTagResponse.body<TagResponse>()
        assertEquals("Kotlin Multiplatform", updatedTag.name)

        // 9. Create Project (/projects)
        val createProjectResponse = client.post("/projects") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(ProjectRequest(name = "My Project", description = "Sample description"))
        }
        assertEquals(HttpStatusCode.OK, createProjectResponse.status)
        val createdProject = createProjectResponse.body<ProjectResponse>()
        assertEquals("My Project", createdProject.name)

        // 10. Get Projects List (/projects)
        val listProjectsResponse = client.get("/projects") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, listProjectsResponse.status)
        val projectsList = listProjectsResponse.body<List<ProjectResponse>>()
        assertTrue(projectsList.any { it.id == createdProject.id })

        // 11. Get Project by ID (/projects/{id})
        val getProjectResponse = client.get("/projects/${createdProject.id.value}") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, getProjectResponse.status)
        val fetchedProject = getProjectResponse.body<ProjectResponse>()
        assertEquals(createdProject.id, fetchedProject.id)

        // 12. Update Project (/projects/{id})
        val updateProjectResponse = client.put("/projects/${createdProject.id.value}") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(ProjectRequest(name = "Updated Project", description = "New description"))
        }
        assertEquals(HttpStatusCode.OK, updateProjectResponse.status)
        val updatedProject = updateProjectResponse.body<ProjectResponse>()
        assertEquals("Updated Project", updatedProject.name)

        // 13. Create Note with Project (/notes)
        val createNoteResponse = client.post("/notes") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(NoteRequest(title = "My First Note", content = "Hello Ktor!", projectId = createdProject.id))
        }
        assertEquals(HttpStatusCode.OK, createNoteResponse.status)
        val createdNote = createNoteResponse.body<NoteResponse>()
        assertEquals("My First Note", createdNote.title)
        assertEquals("Hello Ktor!", createdNote.content)
        assertEquals(createdProject.id, createdNote.projectId)
        assertFalse(createdNote.isPinned)

        // 14. Get Note by ID (/notes/{id})
        val getNoteResponse = client.get("/notes/${createdNote.id.value}") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, getNoteResponse.status)
        val fetchedNote = getNoteResponse.body<NoteResponse>()
        assertEquals(createdNote.id, fetchedNote.id)

        // 15. Get Notes List (/notes)
        val listNotesResponse = client.get("/notes") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, listNotesResponse.status)
        val notesList = listNotesResponse.body<List<NoteResponse>>()
        assertTrue(notesList.any { it.id == createdNote.id })

        // 16. Update Note (/notes/{id})
        val updateNoteResponse = client.put("/notes/${createdNote.id.value}") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(NoteRequest(title = "Updated Note Title", content = "Updated content"))
        }
        assertEquals(HttpStatusCode.OK, updateNoteResponse.status)
        val updatedNote = updateNoteResponse.body<NoteResponse>()
        assertEquals("Updated Note Title", updatedNote.title)
        assertEquals("Updated content", updatedNote.content)

        // 17. Pin Note (/notes/{id}/pin)
        val pinNoteResponse = client.put("/notes/${createdNote.id.value}/pin?is_pinned=true") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, pinNoteResponse.status)
        val pinnedNote = pinNoteResponse.body<NoteResponse>()
        assertTrue(pinnedNote.isPinned)

        // 18. Delete Note (/notes/{id})
        val deleteNoteResponse = client.delete("/notes/${createdNote.id.value}") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.NoContent, deleteNoteResponse.status)

        // 19. Delete Tag (/tags/{id})
        val deleteTagResponse = client.delete("/tags/${createdTag.id.value}") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.NoContent, deleteTagResponse.status)

        // 20. Delete Project (/projects/{id})
        val deleteProjectResponse = client.delete("/projects/${createdProject.id.value}") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.NoContent, deleteProjectResponse.status)

        // 21. Access without Token -> 401 Unauthorized (InvalidToken)
        val unauthResponse = client.get("/notes/${createdNote.id.value}")
        assertEquals(HttpStatusCode.Unauthorized, unauthResponse.status)
        assertEquals(InvalidToken, unauthResponse.body<ApiError>())

        // 22. Login with wrong password -> 401 Unauthorized (InvalidCredentials)
        val wrongLoginResponse = client.post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest(email = "test@example.com", password = "wrong-password"))
        }
        assertEquals(HttpStatusCode.Unauthorized, wrongLoginResponse.status)
        assertEquals(InvalidCredentials, wrongLoginResponse.body<ApiError>())

        // 23. Invalid UUID format in path -> 400 Bad Request
        val badUuidResponse = client.get("/notes/not-a-valid-uuid") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.BadRequest, badUuidResponse.status)
        assertTrue(badUuidResponse.body<ApiError>() is BadRequestError)
    }
}
