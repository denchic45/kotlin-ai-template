/*
 * @component: offline-sync
 * @module: components:client-data
 * @targets: common, android, jvm, ios
 * @requires: kotlinx-coroutines-core, kotlinx-serialization-json, arrow-core, room3, kermit
 * @dependsOn: network-bound-resource
 * @docs: components/docs/offline-sync.md
 */
package com.denchic45.template.components.sync

import com.denchic45.template.components.network.DataFailure
import kotlinx.serialization.Serializable

@Serializable
enum class ActionType {
    CREATE,
    UPDATE,
    DELETE
}

@Serializable
enum class SyncStatus {
    SYNCED,
    PENDING_CREATE,
    PENDING_UPDATE,
    PENDING_DELETE,
    SYNC_FAILED
}

@Serializable
data class SyncDependency(
    val entityType: String,
    val entityId: String
)

sealed interface SyncResult {
    data object Synced : SyncResult
    data class Queued(val failure: DataFailure) : SyncResult
    data class Failed(val failure: DataFailure) : SyncResult
}

/**
 * Minimal database transaction boundary so sync components do not depend on a concrete Room database class.
 */
interface TransactionRunner {
    suspend fun <R> run(block: suspend () -> R): R
}
