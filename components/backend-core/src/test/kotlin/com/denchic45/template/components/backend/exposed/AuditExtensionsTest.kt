package com.denchic45.template.components.backend.exposed

import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.dao.LongEntity
import org.jetbrains.exposed.v1.dao.LongEntityClass
import org.jetbrains.exposed.v1.datetime.timestamp
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant

class AuditExtensionsTest {

    object AuditedItemsTable : LongIdTable("audited_items"), Auditable, SoftDeletable {
        val name = text("name")
        override val createdAt = timestamp("created_at")
        override val updatedAt = timestamp("updated_at")
        override val deletedAt = timestamp("deleted_at").nullable()
    }

    class AuditedItemEntity(id: EntityID<Long>) :
        LongEntity(id),
        AuditableEntity,
        SoftDeletableEntity {
        companion object : LongEntityClass<AuditedItemEntity>(AuditedItemsTable)

        var name by AuditedItemsTable.name
        override var createdAt by AuditedItemsTable.createdAt
        override var updatedAt by AuditedItemsTable.updatedAt
        override var deletedAt by AuditedItemsTable.deletedAt
    }

    @Test
    fun dslAuditAndSoftDeleteHelpersWorkOnH2() {
        val db = Database.connect(
            url = "jdbc:h2:mem:audit_dsl_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
            driver = "org.h2.Driver",
        )
        val t0 = Instant.parse("2026-01-01T10:00:00Z")
        val t1 = Instant.parse("2026-01-01T11:00:00Z")
        val t2 = Instant.parse("2026-01-01T12:00:00Z")
        val t3 = Instant.parse("2026-01-01T13:00:00Z")

        transaction(db) {
            SchemaUtils.create(AuditedItemsTable)

            AuditedItemsTable.insert {
                it[name] = "first"
                it.setCreatedAndUpdated(AuditedItemsTable, now = t0)
            }
            val inserted = AuditedItemsTable.selectAll().single()
            assertEquals(t0, inserted[AuditedItemsTable.createdAt])
            assertEquals(t0, inserted[AuditedItemsTable.updatedAt])
            assertNull(inserted[AuditedItemsTable.deletedAt])

            AuditedItemsTable.update({ AuditedItemsTable.name eq "first" }) {
                it[name] = "first-updated"
                it.touchUpdatedAt(AuditedItemsTable, now = t1)
            }
            val updated = AuditedItemsTable.selectAll().single()
            assertEquals(t0, updated[AuditedItemsTable.createdAt])
            assertEquals(t1, updated[AuditedItemsTable.updatedAt])

            AuditedItemsTable.update({ AuditedItemsTable.name eq "first-updated" }) {
                it.markDeleted(AuditedItemsTable, now = t2)
            }
            assertEquals(0L, AuditedItemsTable.selectAll().where { AuditedItemsTable.notDeleted() }.count())
            assertEquals(1L, AuditedItemsTable.selectAll().where { AuditedItemsTable.isDeleted() }.count())
            val deleted = AuditedItemsTable.selectAll().single()
            assertEquals(t2, deleted[AuditedItemsTable.deletedAt])
            assertEquals(t2, deleted[AuditedItemsTable.updatedAt])

            AuditedItemsTable.update({
                (AuditedItemsTable.name eq "first-updated") and AuditedItemsTable.isDeleted()
            }) {
                it.restore(AuditedItemsTable, now = t3)
            }
            assertEquals(1L, AuditedItemsTable.selectAll().where { AuditedItemsTable.notDeleted() }.count())
            val restored = AuditedItemsTable.selectAll().single()
            assertNull(restored[AuditedItemsTable.deletedAt])
            assertEquals(t3, restored[AuditedItemsTable.updatedAt])
        }
    }

    @Test
    fun daoEntityAuditAndSoftDeleteHelpersWorkOnH2() {
        val db = Database.connect(
            url = "jdbc:h2:mem:audit_dao_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
            driver = "org.h2.Driver",
        )
        val t0 = Instant.parse("2026-02-01T10:00:00Z")
        val t1 = Instant.parse("2026-02-01T11:00:00Z")
        val t2 = Instant.parse("2026-02-01T12:00:00Z")
        val t3 = Instant.parse("2026-02-01T13:00:00Z")

        transaction(db) {
            SchemaUtils.create(AuditedItemsTable)

            val entity = AuditedItemEntity.new {
                name = "dao-item"
                createdAt = t0
                updatedAt = t0
            }

            entity.touchUpdatedAt(now = t1)
            assertEquals(t1, entity.updatedAt)

            entity.softDelete(now = t2)
            assertNotNull(entity.deletedAt)
            assertEquals(t2, entity.deletedAt)
            assertEquals(t2, entity.updatedAt)

            entity.restore(now = t3)
            assertNull(entity.deletedAt)
            assertEquals(t3, entity.updatedAt)
        }
    }
}
