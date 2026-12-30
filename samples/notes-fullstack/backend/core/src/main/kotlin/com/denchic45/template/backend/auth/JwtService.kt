package com.denchic45.template.backend.auth

fun interface JwtService {
    fun generateToken(userId: Long): String
}
