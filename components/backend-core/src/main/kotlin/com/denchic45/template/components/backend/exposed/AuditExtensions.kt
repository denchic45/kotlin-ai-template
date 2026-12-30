/*
 * @component: audit-soft-delete
 * @module: components:backend-core
 * @targets: jvm
 * @requires: exposed-core, exposed-dao, exposed-jdbc, exposed-kotlin-datetime
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.exposed

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.isNotNull
import org.jetbrains.exposed.v1.core.isNull
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Opt-in contract for Exposed tables storing UTC audit timestamps.
 *
 * Example:
 * ```kotlin
 * object NotesTable : UuidTable("notes", "note_id"), Auditable {
 *     override val createdAt = timestamp("created_at")
 *     override val updatedAt = timestamp("updated_at")
 * }
 * ```
 */
interface Auditable {
    val createdAt: Column<Instant>
    val updatedAt: Column<Instant>
}

/**
 * Opt-in contract for Exposed tables supporting soft deletion via a nullable UTC timestamp.
 *
 * Example:
 * ```kotlin
 * object NotesTable : UuidTable("notes", "note_id"), SoftDeletable {
 *     override val deletedAt = timestamp("deleted_at").nullable()
 * }
 * ```
 */
interface SoftDeletable {
    val deletedAt: Column<Instant?>
}

/**
 * Opt-in contract for Exposed DAO entities exposing UTC audit timestamps.
 */
interface AuditableEntity {
    var createdAt: Instant
    var updatedAt: Instant
}

/**
 * Opt-in contract for Exposed DAO entities supporting soft deletion.
 */
interface SoftDeletableEntity {
    var deletedAt: Instant?
}

/** Returns an Exposed predicate matching rows that have not been soft-deleted (`deleted_at IS NULL`). */
fun SoftDeletable.notDeleted(): Op<Boolean> = deletedAt.isNull()

/** Returns an Exposed predicate matching rows that have been soft-deleted (`deleted_at IS NOT NULL`). */
fun SoftDeletable.isDeleted(): Op<Boolean> = deletedAt.isNotNull()

/** Sets both `createdAt` and `updatedAt` to [now] inside an `insert` statement. */
fun UpdateBuilder<*>.setCreatedAndUpdated(
    table: Auditable,
    now: Instant = Clock.System.now(),
) {
    this[table.createdAt] = now
    this[table.updatedAt] = now
}

/** Updates `updatedAt` to [now] inside an `update` statement. */
fun UpdateBuilder<*>.touchUpdatedAt(
    table: Auditable,
    now: Instant = Clock.System.now(),
) {
    this[table.updatedAt] = now
}

/** Marks a row as soft-deleted by setting `deletedAt` to [now] (and `updatedAt` if the table is [Auditable]). */
fun UpdateBuilder<*>.markDeleted(
    table: SoftDeletable,
    now: Instant = Clock.System.now(),
) {
    this[table.deletedAt] = now
    if (table is Auditable) {
        this[table.updatedAt] = now
    }
}

/** Restores a soft-deleted row by clearing `deletedAt` (and updating `updatedAt` if the table is [Auditable]). */
fun UpdateBuilder<*>.restore(
    table: SoftDeletable,
    now: Instant = Clock.System.now(),
) {
    this[table.deletedAt] = null
    if (table is Auditable) {
        this[table.updatedAt] = now
    }
}

/** Updates [AuditableEntity.updatedAt] to [now]. */
fun AuditableEntity.touchUpdatedAt(now: Instant = Clock.System.now()) {
    updatedAt = now
}

/** Soft-deletes this entity (and refreshes [AuditableEntity.updatedAt] when implemented). */
fun SoftDeletableEntity.softDelete(now: Instant = Clock.System.now()) {
    deletedAt = now
    if (this is AuditableEntity) {
        updatedAt = now
    }
}

/** Restores this entity by clearing [SoftDeletableEntity.deletedAt] (and refreshes [AuditableEntity.updatedAt] when implemented). */
fun SoftDeletableEntity.restore(now: Instant = Clock.System.now()) {
    deletedAt = null
    if (this is AuditableEntity) {
        updatedAt = now
    }
}
