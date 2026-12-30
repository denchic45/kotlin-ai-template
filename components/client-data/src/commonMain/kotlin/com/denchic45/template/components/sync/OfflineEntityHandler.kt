/*
 * @component: offline-sync
 * @module: components:client-data
 * @targets: common, android, jvm, ios
 * @requires: arrow-core, kotlinx-coroutines-core, kotlinx-serialization-json, room3, kermit
 * @dependsOn: network-bound-resource
 * @docs: components/docs/offline-sync.md
 */
package com.denchic45.template.components.sync

import arrow.core.left
import arrow.core.right
import co.touchlab.kermit.Logger
import com.denchic45.template.components.network.EmptyRequestResult
import com.denchic45.template.components.network.RequestResult
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlin.time.Clock

abstract class OfflineEntityHandler<ID : Any, T : Any>(
    private val transactionRunner: TransactionRunner,
    private val queueDao: SyncQueueDao,
    val json: Json = Json { ignoreUnknownKeys = true },
    private val logger: Logger = Logger.withTag("sync")
) {
    internal var onTriggerSync: (suspend (SyncQueueEntity) -> SyncResult)? = null
    internal var onCancelDependents: (suspend (parentType: String, parentId: String) -> Unit)? = null
    internal var onCancelPendingEntity: (suspend (entityType: String, entityId: String) -> Boolean)? = null

    val key: String get() = this::class.simpleName ?: error("Handler must have a name")

    abstract val serializer: KSerializer<T>
    abstract val idSerializer: KSerializer<ID>

    fun serialize(data: T): String = json.encodeToString(serializer, data)
    fun deserialize(content: String): T = json.decodeFromString(serializer, content)

    fun serializeId(id: ID): String = json.encodeToString(idSerializer, id)
    fun deserializeId(content: String): ID = json.decodeFromString(idSerializer, content)

    fun dependency(id: ID): SyncDependency = SyncDependency(key, serializeId(id))

    open val asyncDelayMs: Long get() = 0L

    /**
     * When true, deleting an entity automatically cancels and cleans up queued dependent children.
     * Set to false for soft-delete entities (e.g., moving a note to Trash).
     */
    open val cascadeCancelChildrenOnDelete: Boolean = true

    /**
     * Called INSIDE the database transaction when this entity is cancelled due to parent hard-deletion
     * or collapsing an unsynced CREATE.
     */
    open suspend fun onCascadeDeleteLocal(id: ID) {}

    /**
     * Called AFTER the database transaction commits (e.g., to remove local files from disk).
     */
    open suspend fun onCascadeCleanup(id: ID, content: String) {}

    protected suspend fun execute(
        id: ID,
        action: ActionType,
        data: T,
        dependsOn: SyncDependency? = null,
        extraLocalWork: suspend () -> Unit = {}
    ): RequestResult<T> {
        val trigger = onTriggerSync ?: error("Handler $key is not registered in SyncManager!")

        val idString = serializeId(id)
        val now = Clock.System.now().toEpochMilliseconds()
        val content = if (action != ActionType.DELETE) serialize(data) else ""

        if (action == ActionType.DELETE) {
            if (cascadeCancelChildrenOnDelete) {
                onCancelDependents?.invoke(key, idString)
            }
            val collapsedUnsyncedCreate = onCancelPendingEntity?.invoke(key, idString) == true
            if (collapsedUnsyncedCreate) {
                val serializedForCleanup = serialize(data)
                transactionRunner.run {
                    extraLocalWork()
                    onCascadeDeleteLocal(id)
                }
                onCascadeCleanup(id, serializedForCleanup)
                logger.d { "Collapsed unsynced CREATE on DELETE for $key (id=$idString)" }
                return data.right()
            }
        }

        val syncStatus = when (action) {
            ActionType.CREATE -> SyncStatus.PENDING_CREATE
            ActionType.UPDATE -> SyncStatus.PENDING_UPDATE
            ActionType.DELETE -> SyncStatus.PENDING_DELETE
        }

        val queueItem = transactionRunner.run {
            extraLocalWork()
            if (action == ActionType.DELETE) localDelete(id, syncStatus)
            else localSave(id, data, syncStatus)

            val queueEntity = SyncQueueEntity(
                entityType = key,
                entityId = idString,
                actionType = action,
                content = content,
                dependsOnEntityType = dependsOn?.entityType,
                dependsOnEntityId = dependsOn?.entityId,
                createdAt = now
            )
            val queueId = queueDao.insert(queueEntity)
            queueEntity.copy(id = queueId)
        }

        logger.d { "Enqueued $key ($action, id=$idString, queueId=${queueItem.id}, dependsOn=$dependsOn)" }

        return when (val result = trigger(queueItem)) {
            is SyncResult.Synced -> data.right()
            is SyncResult.Queued -> {
                logger.d { "Immediate sync queued for $key ($action, id=$idString): ${result.failure}" }
                data.right()
            }
            is SyncResult.Failed -> {
                logger.w { "Immediate sync failed for $key ($action, id=$idString): ${result.failure}" }
                result.failure.left()
            }
        }
    }

    abstract suspend fun localSave(id: ID, data: T, status: SyncStatus)
    abstract suspend fun localDelete(id: ID, status: SyncStatus)

    abstract suspend fun remoteCreate(id: ID, data: T): RequestResult<T>
    abstract suspend fun remoteUpdate(id: ID, data: T): RequestResult<T>
    abstract suspend fun remoteDelete(id: ID): EmptyRequestResult

    suspend fun create(
        id: ID,
        entity: T,
        dependsOn: SyncDependency? = null,
        extraLocalWork: suspend () -> Unit = {}
    ): RequestResult<T> = execute(id, ActionType.CREATE, entity, dependsOn = dependsOn, extraLocalWork = extraLocalWork)

    suspend fun update(
        id: ID,
        entity: T,
        dependsOn: SyncDependency? = null
    ): RequestResult<T> = execute(id, ActionType.UPDATE, entity, dependsOn = dependsOn)

    suspend fun delete(id: ID, entity: T): RequestResult<T> =
        execute(id, ActionType.DELETE, entity)

    suspend fun retry(
        id: ID,
        entity: T,
        action: ActionType = ActionType.CREATE,
        dependsOn: SyncDependency? = null
    ): RequestResult<T> = execute(id, action, entity, dependsOn = dependsOn)
}
