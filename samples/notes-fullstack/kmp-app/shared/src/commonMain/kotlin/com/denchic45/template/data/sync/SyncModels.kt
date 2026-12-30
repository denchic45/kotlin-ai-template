package com.denchic45.template.data.sync

import com.denchic45.template.core.presentation.error.Failure
import kotlinx.serialization.Serializable

@Serializable
enum class ActionType {
    CREATE, UPDATE, DELETE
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
    data class Queued(val failure: Failure) : SyncResult
    data class Failed(val failure: Failure) : SyncResult
}
