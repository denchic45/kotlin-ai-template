package com.denchic45.template.api.search.model

import kotlinx.serialization.Serializable

@Serializable
enum class Gender(val displayName: String) {
    MALE("Мужской"),
    FEMALE("Женский");
}