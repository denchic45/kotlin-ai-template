package com.denchic45.template.backend.core.database.table

import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.UuidTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.dao.UuidEntity
import org.jetbrains.exposed.v1.dao.UuidEntityClass
import org.jetbrains.exposed.v1.datetime.timestamp
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.uuid.Uuid

object TagsTable : UuidTable("tags", "tag_id") {
    val userId = reference("user_id", UsersTable.id, onDelete = ReferenceOption.CASCADE)
    val name = text("tag_name")
    val createdAt = timestamp("created_at")
    val updatedAt = timestamp("updated_at")

    init {
        index("idx_tags_user_id", false, userId)
    }
}

class TagEntity(id: EntityID<Uuid>) : UuidEntity(id) {
    companion object : UuidEntityClass<TagEntity>(TagsTable) {
        fun findByUser(tagId: Uuid, userId: Long): TagEntity? = transaction {
            find { (TagsTable.id eq tagId) and (TagsTable.userId eq userId) }.singleOrNull()
        }

        fun findByUser(userId: Long): List<TagEntity> = transaction {
            find { TagsTable.userId eq userId }
                .orderBy(TagsTable.createdAt to SortOrder.ASC)
                .toList()
        }

        fun findByUserAndIds(userId: Long, tagIds: List<Uuid>) =
            find { (TagsTable.userId eq userId) and (TagsTable.id inList tagIds) }
    }

    var user by UserEntity.Companion referencedOn TagsTable.userId
    var name by TagsTable.name
    var createdAt by TagsTable.createdAt
    var updatedAt by TagsTable.updatedAt
}
