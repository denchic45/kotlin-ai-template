/*
 * @component: jwt-auth-core
 * @module: components:backend-core
 * @targets: jvm
 * @requires: none
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.auth

fun interface JwtService {
    fun generateToken(userId: Long): String
}
