/*
 * @component: validator
 * @module: components:common
 * @targets: common
 * @requires: none
 * @dependsOn: none
 * @docs: components/docs/validator.md
 */
package com.denchic45.template.components.validator

fun interface ValidationResult {
    operator fun invoke(isValid: Boolean)
}
