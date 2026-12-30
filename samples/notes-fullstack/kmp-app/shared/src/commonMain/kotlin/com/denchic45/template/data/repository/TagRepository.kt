package com.denchic45.template.data.repository

import com.denchic45.template.api.tag.TagApi
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.api.tag.model.TagRequest
import com.denchic45.template.api.tag.model.TagResponse
import com.denchic45.template.core.network.observeData
import com.denchic45.template.core.network.safeFetch
import com.denchic45.template.core.presentation.error.Failure
import com.denchic45.template.data.database.AppDatabase
import com.denchic45.template.data.database.dao.TagDao
import com.denchic45.template.data.database.withTransaction
import com.denchic45.template.data.mapper.toEntity
import com.denchic45.template.data.mapper.toTagResponses
import arrow.core.Ior
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map

class TagRepository(
    private val tagApi: TagApi,
    private val tagDao: TagDao,
    private val database: AppDatabase
) {

    suspend fun add(request: TagRequest) = safeFetch { tagApi.create(request) }
        .onRight { tagDao.upsert(it.toEntity()) }

    suspend fun update(tagId: TagId, request: TagRequest) = safeFetch {
        tagApi.update(tagId, request)
    }.onRight { tagDao.update(it.toEntity()) }

    suspend fun remove(tagId: TagId) = safeFetch {
        tagApi.delete(tagId)
    }.onRight { tagDao.delete(tagId) }

    fun observeById(
        tagId: TagId
    ) = observeData(
        query = tagDao.observeById(tagId).filterNotNull(),
        fetch = {
            tagApi.getById(tagId)
                .onRight { tagDao.upsert(it.toEntity()) }
        }
    )

    fun findAll(): Flow<Ior<Failure, List<TagResponse>>> = observeData(
        query = tagDao.getAll().map { it.toTagResponses() },
        fetch = {
            tagApi.getList()
                .onRight { tags ->
                    val entities = tags.map { it.toEntity() }
                    database.withTransaction {
                        tagDao.deleteAll()
                        tagDao.upsert(entities)
                    }
                }
        }
    )
}
