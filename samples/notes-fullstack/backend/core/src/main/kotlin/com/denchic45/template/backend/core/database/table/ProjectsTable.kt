package com.denchic45.template.backend.core.database.table

import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.UuidTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.dao.UuidEntity
import org.jetbrains.exposed.v1.dao.UuidEntityClass
import org.jetbrains.exposed.v1.datetime.timestamp
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.uuid.Uuid

object ProjectsTable : UuidTable("projects", "project_id") {
    val userId = reference("user_id", UsersTable.id, onDelete = ReferenceOption.CASCADE)
    val name = text("project_name")
    val description = text("description").default("")
    val createdAt = timestamp("created_at")
    val updatedAt = timestamp("updated_at")

    init {
        index("idx_projects_user_id", false, userId)
    }
}

class ProjectEntity(id: EntityID<Uuid>) : UuidEntity(id) {
    companion object : UuidEntityClass<ProjectEntity>(ProjectsTable) {
        fun findByUser(projectId: Uuid, userId: Long): ProjectEntity? = transaction {
            find { (ProjectsTable.id eq projectId) and (ProjectsTable.userId eq userId) }.singleOrNull()
        }

        fun findByUser(userId: Long, offset: Int = 0, limit: Int = 50): List<ProjectEntity> = transaction {
            find { ProjectsTable.userId eq userId }
                .orderBy(ProjectsTable.createdAt to SortOrder.ASC)
                .offset(offset.toLong())
                .limit(limit)
                .toList()
        }
    }

    var user by UserEntity.Companion referencedOn ProjectsTable.userId
    var name by ProjectsTable.name
    var description by ProjectsTable.description
    var createdAt by ProjectsTable.createdAt
    var updatedAt by ProjectsTable.updatedAt
}
