package com.denchic45.template.data.repository

import arrow.core.Ior
import com.denchic45.template.api.project.ProjectApi
import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.api.project.model.ProjectRequest
import com.denchic45.template.api.project.model.ProjectResponse
import com.denchic45.template.core.network.observeData
import com.denchic45.template.core.network.safeFetch
import com.denchic45.template.core.paginator.Paginator
import com.denchic45.template.core.presentation.error.Failure
import com.denchic45.template.data.database.AppDatabase
import com.denchic45.template.data.database.dao.NoteDao
import com.denchic45.template.data.database.dao.ProjectDao
import com.denchic45.template.data.database.withTransaction
import com.denchic45.template.data.getOrThrow
import com.denchic45.template.data.mapper.toEntity
import com.denchic45.template.data.mapper.toProjectResponse
import com.denchic45.template.data.mapper.toProjectResponses
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map

class ProjectRepository(
    private val projectApi: ProjectApi,
    private val projectDao: ProjectDao,
    private val noteDao: NoteDao,
    private val database: AppDatabase
) {

    companion object {
        private const val NOTE_PAGE_SIZE = 20
    }

    suspend fun add(request: ProjectRequest) = safeFetch { projectApi.create(request) }
        .onRight {
            database.withTransaction {
                projectDao.incrementGlobalIndexes()
                projectDao.upsert(it.toEntity(0))
            }
        }

    suspend fun update(projectId: ProjectId, request: ProjectRequest) = safeFetch {
        projectApi.update(projectId, request)
    }.onRight {
        database.withTransaction {
            projectDao.update(it.toEntity(getGlobalIndex(projectId)))
        }
    }

    private suspend fun getGlobalIndex(
        projectId: ProjectId
    ): Int = projectDao.getGlobalIndexOrNull(projectId) ?: -1

    suspend fun remove(projectId: ProjectId) = safeFetch {
        projectApi.delete(projectId)
    }.onRight { projectDao.delete(projectId) }

    fun observeLocalById(projectId: ProjectId): Flow<ProjectResponse?> =
        projectDao.observeById(projectId).map { it?.toProjectResponse() }

    fun observeById(
        projectId: ProjectId
    ): Flow<Ior<Failure, ProjectResponse>> = observeData(
        query = projectDao.observeById(projectId).filterNotNull().map { it.toProjectResponse() },
        fetch = {
            projectApi.getById(projectId)
                .onRight {
                    database.withTransaction {
                        projectDao.upsert(it.toEntity(getGlobalIndex(projectId)))
                    }
                }
        }
    )

    fun observeAll(): Flow<Ior<Failure, List<ProjectResponse>>> = observeData(
        query = projectDao.getAllProjects().map { it.toProjectResponses() },
        fetch = {
            projectApi.getList(0, 1000).onRight { projects ->
                val entities = projects.mapIndexed { index, project ->
                    project.toEntity(index)
                }
                database.withTransaction {
                    projectDao.upsert(entities)
                }
            }
        }
    )

    fun countInbox(): Flow<Int> = noteDao.countInbox()
    fun countAll(): Flow<Int> = noteDao.countAll()
    fun countTrash(): Flow<Int> = noteDao.countTrash()
    fun countByProjects(): Flow<Map<ProjectId, Int>> = noteDao.countByProjects()

    fun findPaged() = Paginator(
        pageSize = NOTE_PAGE_SIZE,
        observeLocalPages = { activePages ->
            projectDao.observeByPages(activePages, NOTE_PAGE_SIZE)
        },
        fetchPage = { page ->
            val offset = (page - 1) * NOTE_PAGE_SIZE
            safeFetch { projectApi.getList(offset, NOTE_PAGE_SIZE) }
                .getOrThrow().let { projects ->
                    val entities = projects.mapIndexed { index, project ->
                        project.toEntity(offset + index)
                    }

                    projectDao.replacePage(
                        fromIndex = offset,
                        toIndex = offset + NOTE_PAGE_SIZE - 1,
                        entities = entities
                    )

                    projects.size
                }
        }
    )
}
