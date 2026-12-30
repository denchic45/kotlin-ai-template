package com.denchic45.template.data.sync

import com.denchic45.template.api.error.UnknownError
import com.denchic45.template.core.di.ApplicationScope
import com.denchic45.template.core.lifecycle.AppLifecycleObserver
import com.denchic45.template.core.lifecycle.AppLifecycleState
import com.denchic45.template.core.network.NetworkObserver
import com.denchic45.template.core.network.NetworkStatus
import com.denchic45.template.core.network.safeFetch
import com.denchic45.template.core.presentation.error.ApiFailure
import com.denchic45.template.core.presentation.error.Failure
import com.denchic45.template.core.presentation.error.NoConnection
import com.denchic45.template.core.presentation.error.Timeout
import com.denchic45.template.core.util.SyncLogger
import com.denchic45.template.data.database.AppDatabase
import com.denchic45.template.data.database.dao.SyncQueueDao
import com.denchic45.template.data.database.entity.SyncQueueEntity
import com.denchic45.template.data.database.withTransaction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlin.coroutines.coroutineContext
import kotlin.time.Duration.Companion.milliseconds

class SyncManager(
    private val handlers: Map<String, OfflineEntityHandler<*, *>>,
    private val queueDao: SyncQueueDao,
    private val database: AppDatabase,
    private val networkObserver: NetworkObserver,
    private val lifecycleObserver: AppLifecycleObserver,
    private val scope: ApplicationScope,
    private val maxParallelism: Int = 3
) {
    private val syncMutex = Mutex()
    private val jobsMutex = Mutex()
    private val activeJobs = mutableMapOf<Long, Job>()
    private val cancelledItemIds = mutableSetOf<Long>()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing = _isSyncing.asStateFlow()

    init {
        handlers.values.forEach { handler ->
            handler.onTriggerSync = { item -> triggerImmediate(item) }
            handler.onCancelDependents = { parentType, parentId ->
                cancelDependentsOf(parentType, parentId)
            }
            handler.onCancelPendingEntity = { entityType, entityId ->
                cancelPendingEntityIfUnsyncedCreate(entityType, entityId)
            }
        }

        combine(
            networkObserver.status,
            lifecycleObserver.state
        ) { net, life -> net == NetworkStatus.CONNECTED && life == AppLifecycleState.FOREGROUND }
            .onEach { isReady ->
                if (isReady) {
                    SyncLogger.d { "Conditions met (online & foreground), triggering sync" }
                    sync()
                }
            }
            .launchIn(scope)
    }

    fun sync(force: Boolean = false) {
        scope.launch {
            syncSuspend(force)
        }
    }

    suspend fun syncSuspend(force: Boolean = false) {
        syncMutex.withLock {
            if (_isSyncing.value) return
            _isSyncing.value = true
            try {
                val deferredIds = mutableSetOf<Long>()
                val semaphore = Semaphore(maxParallelism.coerceAtLeast(1))

                while (true) {
                    val allItems = queueDao.getAll()
                    if (allItems.isEmpty()) break

                    val pendingKeys = allItems.mapTo(mutableSetOf()) { it.entityType to it.entityId }
                    val headIdByEntity = allItems
                        .groupBy { it.entityType to it.entityId }
                        .mapValues { (_, list) -> list.first().id }

                    val ready = allItems.filter { item ->
                        item.id !in deferredIds &&
                            headIdByEntity[item.entityType to item.entityId] == item.id &&
                            isDependencySatisfied(item, pendingKeys)
                    }

                    if (ready.isEmpty()) break

                    SyncLogger.d { "Dispatching sync wave of ${ready.size} ready item(s) (maxParallelism=$maxParallelism)" }

                    val waveResultsMutex = Mutex()
                    var networkUnavailable = false

                    coroutineScope {
                        ready.forEach { item ->
                            val job = launch {
                                semaphore.withPermit {
                                    val result = processItem(item)
                                    if (result is SyncResult.Queued) {
                                        waveResultsMutex.withLock {
                                            deferredIds += item.id
                                            if (result.failure is NoConnection || result.failure is Timeout) {
                                                networkUnavailable = true
                                            }
                                        }
                                    }
                                }
                            }
                            registerActiveJob(item.id, job)
                            job.invokeOnCompletion {
                                scope.launch { unregisterActiveJob(item.id, job) }
                            }
                        }
                    }

                    if (networkUnavailable && !force) {
                        SyncLogger.w { "Network unavailable during sync wave, pausing queue processing" }
                        break
                    }
                }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    suspend fun cancelEntityAndChildren(entityType: String, entityId: String) {
        val allItems = queueDao.getAll()
        val selfItems = allItems.filter { it.entityType == entityType && it.entityId == entityId }
        val descendants = collectDescendants(allItems, entityType, entityId)
        val toCancel = selfItems + descendants
        if (toCancel.isEmpty()) return

        cancelAndMarkJobs(toCancel.map { it.id })

        database.withTransaction {
            queueDao.deleteByIds(toCancel.map { it.id })
            descendants.asReversed().forEach { child ->
                cascadeDeleteLocal(child)
            }
        }

        // Delete files strictly after DB transaction commits
        descendants.asReversed().forEach { child ->
            cascadeCleanup(child)
        }
    }

    private suspend fun cancelDependentsOf(parentType: String, parentId: String) {
        val allItems = queueDao.getAll()
        val descendants = collectDescendants(allItems, parentType, parentId)
        if (descendants.isEmpty()) return

        cancelAndMarkJobs(descendants.map { it.id })

        database.withTransaction {
            queueDao.deleteByIds(descendants.map { it.id })
            descendants.asReversed().forEach { child ->
                cascadeDeleteLocal(child)
            }
        }

        descendants.asReversed().forEach { child ->
            cascadeCleanup(child)
        }
    }

    private suspend fun cancelPendingEntityIfUnsyncedCreate(entityType: String, entityId: String): Boolean {
        val entityItems = queueDao.getAllForEntity(entityType, entityId)
        if (entityItems.none { it.actionType == ActionType.CREATE }) {
            return false
        }
        cancelAndMarkJobs(entityItems.map { it.id })
        queueDao.deleteByIds(entityItems.map { it.id })
        return true
    }

    private suspend fun triggerImmediate(item: SyncQueueEntity): SyncResult {
        val allItems = queueDao.getAll()
        val pendingKeys = allItems.mapTo(mutableSetOf()) { it.entityType to it.entityId }
        val hasEarlierForEntity = allItems.any {
            it.entityType == item.entityType &&
                it.entityId == item.entityId &&
                it.id != item.id &&
                (it.createdAt < item.createdAt || (it.createdAt == item.createdAt && it.id < item.id))
        }

        if (hasEarlierForEntity || !isDependencySatisfied(item, pendingKeys)) {
            SyncLogger.d { "Deferring immediate sync for ${item.entityType} (id=${item.entityId}) — waiting for dependency" }
            sync()
            return SyncResult.Queued(ApiFailure(UnknownError(503, "Waiting for dependency")))
        }

        val currentJob = coroutineContext[Job]
        if (currentJob != null) {
            registerActiveJob(item.id, currentJob)
        }
        return try {
            processItem(item)
        } finally {
            if (currentJob != null) {
                unregisterActiveJob(item.id, currentJob)
            }
        }
    }

    private suspend fun processItem(item: SyncQueueEntity): SyncResult {
        val handler = handlers[item.entityType]
        if (handler == null) {
            SyncLogger.e { "Handler not found for entityType=${item.entityType} (itemId=${item.id})" }
            return SyncResult.Failed(ApiFailure(UnknownError(0, "Handler not found")))
        }

        @Suppress("UNCHECKED_CAST")
        return executeTyped(handler as OfflineEntityHandler<Any, Any>, item)
    }

    private suspend fun <ID : Any, T : Any> executeTyped(
        handler: OfflineEntityHandler<ID, T>,
        item: SyncQueueEntity
    ): SyncResult {
        if (isCancelled(item.id) || queueDao.getById(item.id) == null) {
            return SyncResult.Queued(ApiFailure(UnknownError(499, "Cancelled")))
        }

        val typedId = handler.deserializeId(item.entityId)

        val networkResult = try {
            safeFetch {
                when (item.actionType) {
                    ActionType.CREATE -> {
                        val data = handler.deserialize(item.content)
                        handler.remoteCreate(typedId, data)
                    }
                    ActionType.UPDATE -> {
                        val data = handler.deserialize(item.content)
                        handler.remoteUpdate(typedId, data)
                    }
                    ActionType.DELETE -> {
                        handler.remoteDelete(typedId).map { Unit }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        }

        if (isCancelled(item.id) || queueDao.getById(item.id) == null) {
            SyncLogger.d { "Ignoring result for cancelled ${item.entityType} (id=${item.entityId})" }
            return SyncResult.Queued(ApiFailure(UnknownError(499, "Cancelled")))
        }

        return networkResult.fold(
            ifLeft = { failure ->
                if (isTransientError(failure)) {
                    SyncLogger.w {
                        "Transient sync failure for ${item.entityType} (${item.actionType}, id=${item.entityId}), retryCount=${item.retryCount + 1}: $failure"
                    }
                    queueDao.incrementRetry(item.id)
                    SyncResult.Queued(failure)
                } else {
                    SyncLogger.e {
                        "Permanent sync failure for ${item.entityType} (${item.actionType}, id=${item.entityId}): $failure"
                    }
                    val allItems = queueDao.getAll()
                    val descendants = if (item.actionType == ActionType.CREATE) {
                        collectDescendants(allItems, item.entityType, item.entityId)
                    } else {
                        emptyList()
                    }
                    if (descendants.isNotEmpty()) {
                        cancelAndMarkJobs(descendants.map { it.id })
                    }

                    database.withTransaction {
                        queueDao.deleteByIds(listOf(item.id) + descendants.map { it.id })
                        if (item.actionType != ActionType.DELETE) {
                            val data = handler.deserialize(item.content)
                            handler.localSave(typedId, data, SyncStatus.SYNC_FAILED)
                        }
                        descendants.forEach { child ->
                            markFailedLocal(child)
                        }
                    }
                    SyncResult.Failed(failure)
                }
            },
            ifRight = { response ->
                SyncLogger.i { "Synced ${item.entityType} (${item.actionType}, id=${item.entityId})" }
                database.withTransaction {
                    queueDao.deleteById(item.id)
                    if (item.actionType != ActionType.DELETE) {
                        @Suppress("UNCHECKED_CAST")
                        handler.localSave(typedId, response as T, SyncStatus.SYNCED)
                    }
                }
                SyncResult.Synced
            }
        ).also {
            if (handler.asyncDelayMs > 0L) {
                delay(handler.asyncDelayMs.milliseconds)
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun cascadeDeleteLocal(item: SyncQueueEntity) {
        val handler = handlers[item.entityType] as? OfflineEntityHandler<Any, Any> ?: return
        val typedId = handler.deserializeId(item.entityId)
        handler.onCascadeDeleteLocal(typedId)
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun cascadeCleanup(item: SyncQueueEntity) {
        val handler = handlers[item.entityType] as? OfflineEntityHandler<Any, Any> ?: return
        val typedId = handler.deserializeId(item.entityId)
        handler.onCascadeCleanup(typedId, item.content)
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun markFailedLocal(item: SyncQueueEntity) {
        if (item.actionType == ActionType.DELETE) return
        val handler = handlers[item.entityType] as? OfflineEntityHandler<Any, Any> ?: return
        val typedId = handler.deserializeId(item.entityId)
        val data = handler.deserialize(item.content)
        handler.localSave(typedId, data, SyncStatus.SYNC_FAILED)
    }

    private fun isDependencySatisfied(
        item: SyncQueueEntity,
        pendingKeys: Set<Pair<String, String>>
    ): Boolean {
        val depType = item.dependsOnEntityType
        val depId = item.dependsOnEntityId
        if (depType == null || depId == null) return true
        return (depType to depId) !in pendingKeys
    }

    private fun collectDescendants(
        allItems: List<SyncQueueEntity>,
        rootType: String,
        rootId: String
    ): List<SyncQueueEntity> {
        val result = mutableListOf<SyncQueueEntity>()
        val visitedIds = mutableSetOf<Long>()
        val queue = ArrayDeque<Pair<String, String>>()
        queue.add(rootType to rootId)

        while (queue.isNotEmpty()) {
            val (parentType, parentId) = queue.removeFirst()
            for (item in allItems) {
                if (item.id !in visitedIds &&
                    item.dependsOnEntityType == parentType &&
                    item.dependsOnEntityId == parentId
                ) {
                    visitedIds += item.id
                    result += item
                    queue.add(item.entityType to item.entityId)
                }
            }
        }
        return result
    }

    private suspend fun registerActiveJob(itemId: Long, job: Job) {
        jobsMutex.withLock {
            activeJobs[itemId] = job
        }
    }

    private suspend fun unregisterActiveJob(itemId: Long, job: Job) {
        jobsMutex.withLock {
            if (activeJobs[itemId] === job) {
                activeJobs.remove(itemId)
            }
        }
    }

    private suspend fun cancelAndMarkJobs(itemIds: List<Long>) {
        val jobsToCancel = jobsMutex.withLock {
            cancelledItemIds += itemIds
            itemIds.mapNotNull { activeJobs.remove(it) }
        }
        jobsToCancel.forEach { it.cancel() }
    }

    private suspend fun isCancelled(itemId: Long): Boolean = jobsMutex.withLock {
        itemId in cancelledItemIds
    }

    private fun isTransientError(failure: Failure): Boolean {
        return failure is NoConnection ||
            failure is Timeout ||
            (failure is ApiFailure && failure.httpStatusCode.value >= 500)
    }
}
