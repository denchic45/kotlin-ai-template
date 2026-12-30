package com.denchic45.template.core.presentation.validator

fun interface ValidationResult {
    operator fun invoke(isValid: Boolean)
}