package com.denchic45.template.components.backend.validation

import arrow.core.Either
import arrow.core.raise.either
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RequestValidationTest {

    private data class RegisterPayload(
        val email: String,
        val password: String,
        val nickname: String,
        val age: Int,
        val inviteId: String,
        val city: String,
    )

    @Test
    fun validRequestReturnsOriginalDtoAndDoesNotRaise() {
        val payload = RegisterPayload(
            email = "user@example.com",
            password = "strong-password",
            nickname = "Denis",
            age = 25,
            inviteId = "123e4567-e89b-12d3-a456-426614174000",
            city = "Kursk",
        )

        val result = either<List<ValidationViolation>, RegisterPayload> {
            payload.validateOrRaise(onInvalid = { it }) {
                email("email", it.email)
                lengthIn("password", it.password, 8..128)
                notBlank("nickname", it.nickname)
                inRange("age", it.age, 18..120)
                uuid("inviteId", it.inviteId)
                nested("address") {
                    notBlank("city", it.city)
                }
            }
        }

        val right = assertIs<Either.Right<RegisterPayload>>(result)
        assertEquals(payload, right.value)
    }

    @Test
    fun accumulatesMultipleViolationsInSinglePass() {
        val violations = validateRequest {
            email("email", "not-an-email")
            lengthIn("password", "123", 8..128)
            notBlank("nickname", "   ")
            min("count", 0, 1)
            max("limit", 500, 100)
            min("timestamp", -1L, 0L)
            max("size", 999L, 100L)
            inRange("score", 150, 0..100)
            inRange("offset", -5L, 0L..100L)
        }

        assertEquals(
            listOf(
                "email" to "invalid_email",
                "password" to "length_out_of_range",
                "nickname" to "blank",
                "count" to "min_value",
                "limit" to "max_value",
                "timestamp" to "min_value",
                "size" to "max_value",
                "score" to "out_of_range",
                "offset" to "out_of_range",
            ),
            violations.map { it.field to it.code },
        )
    }

    @Test
    fun nestedScopesPrefixFieldNamesWithDots() {
        val violations = validateRequest {
            nested("profile") {
                nested("address") {
                    notBlank("city", "")
                }
            }
            nested("items[0]") {
                minLength("title", "a", 3)
            }
        }

        assertEquals(
            listOf("profile.address.city", "items[0].title"),
            violations.map { it.field },
        )
    }

    @Test
    fun uuidAndRegexChecksValidateProperly() {
        val invalid = validateRequest {
            uuid("id", "not-a-uuid")
            matches("slug", "Invalid Slug!", Regex("^[a-z0-9-]+$"))
            check("flag", false, code = "must_accept", message = "Must accept terms")
        }
        assertEquals(
            listOf(
                "id" to "invalid_uuid",
                "slug" to "invalid_format",
                "flag" to "must_accept",
            ),
            invalid.map { it.field to it.code },
        )

        val valid = validateRequest {
            uuid("id", "123e4567-e89b-12d3-a456-426614174000")
            matches("slug", "valid-slug-1", Regex("^[a-z0-9-]+$"))
            check("flag", true, code = "must_accept", message = "Must accept terms")
        }
        assertTrue(valid.isEmpty())
    }

    @Test
    fun validateOrRaiseShortCircuitsEitherWithMappedError() {
        val badPayload = RegisterPayload(
            email = "bad",
            password = "123",
            nickname = "",
            age = 12,
            inviteId = "bad",
            city = "",
        )
        var reachedNextStep = false

        val result = either<String, RegisterPayload> {
            val validated = badPayload.validateOrRaise(
                onInvalid = { list -> list.joinToString(",") { it.field } },
            ) {
                email("email", it.email)
                minLength("password", it.password, 8)
                notBlank("nickname", it.nickname)
                min("age", it.age, 18)
                uuid("inviteId", it.inviteId)
                nested("address") {
                    notBlank("city", it.city)
                }
            }
            reachedNextStep = true
            validated
        }

        val left = assertIs<Either.Left<String>>(result)
        assertEquals("email,password,nickname,age,inviteId,address.city", left.value)
        assertTrue(!reachedNextStep)
    }
}
