package com.denchic45.template.data.mapper

import com.denchic45.template.api.tag.model.TagResponse
import com.denchic45.template.data.database.entity.TagEntity

fun TagResponse.toEntity(): TagEntity = TagEntity(
    tagId = id,
    name = name
)

fun TagEntity.toTagResponse(): TagResponse = TagResponse(
    id = tagId,
    name = name
)

fun List<TagEntity>.toTagResponses(): List<TagResponse> = map { it.toTagResponse() }
