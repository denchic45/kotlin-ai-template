package com.denchic45.template.backend.tag.mapper

import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.api.tag.model.TagResponse
import com.denchic45.template.backend.core.database.table.TagEntity

fun TagEntity.toResponse(): TagResponse = TagResponse(
    id = TagId(id.value),
    name = name
)
