package com.denchic45.template.backend.user

import arrow.core.raise.Raise
import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.profile.model.UserResponse

class UserService(private val userRepository: UserRepository) {

    context(raise: Raise<ApiError>)
    fun find(userId: Long): UserResponse {
        return userRepository.findById(userId)
    }
}
