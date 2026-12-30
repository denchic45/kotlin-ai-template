package com.denchic45.template.backend.tag

import arrow.core.raise.Raise
import arrow.core.raise.ensureNotNull
import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.error.TagNotFound
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.backend.core.database.table.TagEntity

context(raise: Raise<ApiError>)
fun TagEntity.Companion.get(userId: Long, id: TagId): TagEntity {
    return raise.ensureNotNull(findByUser(id.value, userId)) { TagNotFound(id) }
}

context(raise: Raise<ApiError>)
fun TagEntity.Companion.get(userId: Long, tagIds: List<TagId>): List<TagEntity> {
    if (tagIds.isEmpty()) return emptyList()
    val entities = findByUserAndIds(userId, tagIds.map { it.value }).toList()
    val foundIds = entities.map { it.id.value }.toSet()
    val missing = tagIds.firstOrNull { it.value !in foundIds }
    if (missing != null) {
        raise.raise(TagNotFound(missing))
    }
    return entities
}

context(raise: Raise<ApiError>)
fun TagEntity.Companion.requireExists(userId: Long, id: TagId) {
    get(userId, id)
}

context(raise: Raise<ApiError>)
fun TagEntity.Companion.requireExists(userId: Long, ids: List<TagId>) {
    get(userId, ids)
}
