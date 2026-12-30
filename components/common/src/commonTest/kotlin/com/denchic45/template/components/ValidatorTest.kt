package com.denchic45.template.components

import com.denchic45.template.components.validator.Operator
import com.denchic45.template.components.validator.compositeValidator
import com.denchic45.template.components.validator.isEmail
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ValidatorTest {

    @Test
    fun emailPredicateMatchesValidAndRejectsInvalid() {
        assertTrue("user@example.com".isEmail())
        assertTrue("first.last@sub.domain.org".isEmail())
        assertFalse("not-an-email".isEmail())
        assertFalse("missing@domain".isEmail())
        assertFalse("".isEmail())
    }

    @Test
    fun allEachEvaluatesEveryFieldAndCondition() {
        var email = "bad"
        var password = "123"
        val events = mutableListOf<String>()

        val validator = compositeValidator(operator = Operator.allEach()) {
            value({ email }) {
                onResult { if (!it) events.add("email") }
                check({ it.isEmail() })
            }
            value({ password }) {
                onResult { if (!it) events.add("password") }
                check({ it.length >= 8 }) { if (!it) events.add("len") }
                check({ it.any(Char::isDigit) }) { if (!it) events.add("digit") }
            }
        }

        assertFalse(validator.validate())
        assertEquals(listOf("email", "len", "password"), events)

        events.clear()
        email = "ok@example.com"
        password = "password1"
        var onValidCalled = false
        validator.onValid { onValidCalled = true }
        assertTrue(onValidCalled)
        assertTrue(events.isEmpty())
    }

    @Test
    fun allShortCircuitsOnFirstFailure() {
        var secondCalled = false
        val validator = compositeValidator(operator = Operator.all()) {
            value({ "" }) { check({ it.isNotBlank() }) }
            value({ "x" }) {
                check({
                    secondCalled = true
                    true
                })
            }
        }

        assertFalse(validator.validate())
        assertFalse(secondCalled)
    }
}
