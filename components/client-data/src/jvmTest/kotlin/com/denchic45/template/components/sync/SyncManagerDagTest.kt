package com.denchic45.template.components.sync

import arrow.core.left
import arrow.core.right
import com.denchic45.template.components.network.DataFailure
import com.denchic45.template.components.network.EmptyRequestResult
import com.denchic45.template.components.network.RequestResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SyncManagerDagTest {

    @Serializable
    private data class TestItem(val id: String, val name: String, val filePath: String? = null)

    private class InMemoryQueueDao : SyncQueueDao {
        private val lock = Mutex()
        private var nextId = 1L
        private val items = mutableListOf<SyncQueueEntity>()
        private val flow = MutableStateFlow<List<SyncQueueEntity>>(emptyList())

        private fun emit() {
            flow.value = items.sortedWith(compareBy({ it.createdAt }, { it.id }))
        }

        override suspend fun insert(entity: SyncQueueEntity): Long = lock.withLock {
            val id = nextId++
            items += entity.copy(id = id)
            emit()
            id
        }

        override suspend fun update(entity: SyncQueueEntity) = lock.withLock {
            val index = items.indexOfFirst { it.id == entity.id }
            if (index >= 0) {
                items[index] = entity
                emit()
            }
        }

        override suspend fun getById(id: Long): SyncQueueEntity? = lock.withLock {
            items.firstOrNull { it.id == id }
        }

        override suspend fun deleteById(id: Long) = lock.withLock {
            items.removeAll { it.id == id }
            emit()
        }

        override suspend fun deleteByIds(ids: List<Long>) = lock.withLock {
            val idSet = ids.toSet()
            items.removeAll { it.id in idSet }
            emit()
        }

        override suspend fun deleteByEntity(type: String, id: String) = lock.withLock {
            items.removeAll { it.entityType == type && it.entityId == id }
            emit()
        }

        override suspend fun getPendingAction(type: String, id: String): SyncQueueEntity? = lock.withLock {
            items.firstOrNull { it.entityType == type && it.entityId == id }
        }

        override suspend fun getAllForEntity(type: String, id: String): List<SyncQueueEntity> = lock.withLock {
            items.filter { it.entityType == type && it.entityId == id }
                .sortedWith(compareBy({ it.createdAt }, { it.id }))
        }

        override suspend fun getDependents(parentType: String, parentId: String): List<SyncQueueEntity> =
            lock.withLock {
                items.filter { it.dependsOnEntityType == parentType && it.dependsOnEntityId == parentId }
                    .sortedWith(compareBy({ it.createdAt }, { it.id }))
            }

        override fun observeAll(): Flow<List<SyncQueueEntity>> = flow

        override suspend fun getAll(): List<SyncQueueEntity> = lock.withLock {
            items.sortedWith(compareBy({ it.createdAt }, { it.id }))
        }

        override suspend fun incrementRetry(id: Long) = lock.withLock {
            val index = items.indexOfFirst { it.id == id }
            if (index >= 0) {
                items[index] = items[index].copy(retryCount = items[index].retryCount + 1)
                emit()
            }
        }
    }

    private class FakeTransactionRunner : TransactionRunner {
        var inTransaction: Boolean = false
        var commitCount: Int = 0

        override suspend fun <R> run(block: suspend () -> R): R {
            inTransaction = true
            return try {
                block()
            } finally {
                inTransaction = false
                commitCount++
            }
        }
    }

    private class FakeNetworkObserver(initial: NetworkStatus = NetworkStatus.DISCONNECTED) : NetworkObserver {
        val state = MutableStateFlow(initial)
        override val status: StateFlow<NetworkStatus> = state
    }

    private class FakeLifecycleObserver(initial: AppLifecycleState = AppLifecycleState.BACKGROUND) :
        AppLifecycleObserver {
        val stateFlow = MutableStateFlow(initial)
        override val state: StateFlow<AppLifecycleState> = stateFlow
    }

    private class FakeHandler(
        private val name: String,
        transactionRunner: TransactionRunner,
        queueDao: SyncQueueDao,
        override val cascadeCancelChildrenOnDelete: Boolean = true,
        private val onCreate: suspend (String, TestItem) -> RequestResult<TestItem> = { _, item -> item.right() },
        private val onUpdate: suspend (String, TestItem) -> RequestResult<TestItem> = { _, item -> item.right() },
        private val onDelete: suspend (String) -> EmptyRequestResult = { Unit.right() },
        private val onCascadeLocal: suspend (String) -> Unit = {},
        private val onCascadeCleanupBlock: suspend (String, String) -> Unit = { _, _ -> },
    ) : OfflineEntityHandler<String, TestItem>(transactionRunner, queueDao) {
        val store = mutableMapOf<String, Pair<TestItem, SyncStatus>>()
        val deletedLocally = mutableListOf<String>()
        val cleanedUp = mutableListOf<Pair<String, String>>()
        val remoteCalls = mutableListOf<String>()

        override val serializer: KSerializer<TestItem> = TestItem.serializer()
        override val idSerializer: KSerializer<String> = String.serializer()

        override suspend fun localSave(id: String, data: TestItem, status: SyncStatus) {
            store[id] = data to status
        }

        override suspend fun localDelete(id: String, status: SyncStatus) {
            val existing = store[id]?.first ?: TestItem(id, "")
            store[id] = existing to status
        }

        override suspend fun remoteCreate(id: String, data: TestItem): RequestResult<TestItem> {
            remoteCalls += "CREATE:$name:$id"
            return onCreate(id, data)
        }

        override suspend fun remoteUpdate(id: String, data: TestItem): RequestResult<TestItem> {
            remoteCalls += "UPDATE:$name:$id"
            return onUpdate(id, data)
        }

        override suspend fun remoteDelete(id: String): EmptyRequestResult {
            remoteCalls += "DELETE:$name:$id"
            return onDelete(id)
        }

        override suspend fun onCascadeDeleteLocal(id: String) {
            deletedLocally += id
            store.remove(id)
            onCascadeLocal(id)
        }

        override suspend fun onCascadeCleanup(id: String, content: String) {
            cleanedUp += id to content
            onCascadeCleanupBlock(id, content)
        }
    }

    private lateinit var scope: CoroutineScope
    private lateinit var queueDao: InMemoryQueueDao
    private lateinit var txRunner: FakeTransactionRunner
    private lateinit var network: FakeNetworkObserver
    private lateinit var lifecycle: FakeLifecycleObserver

    @BeforeTest
    fun setUp() {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        queueDao = InMemoryQueueDao()
        txRunner = FakeTransactionRunner()
        network = FakeNetworkObserver(NetworkStatus.DISCONNECTED)
        lifecycle = FakeLifecycleObserver(AppLifecycleState.BACKGROUND)
    }

    @AfterTest
    fun tearDown() {
        scope.cancel()
    }

    private fun createManager(
        handlers: List<FakeHandler>,
        maxParallelism: Int = 2,
    ): SyncManager = SyncManager(
        handlers = handlers.associateBy { it.key },
        queueDao = queueDao,
        transactionRunner = txRunner,
        networkObserver = network,
        lifecycleObserver = lifecycle,
        scope = scope,
        maxParallelism = maxParallelism,
    )

    @Test
    fun independentItemsRunInParallelBoundedBySemaphore() = runBlocking {
        val current = AtomicInteger(0)
        val maxSeen = AtomicInteger(0)

        val handler = FakeHandler(
            name = "child",
            transactionRunner = txRunner,
            queueDao = queueDao,
            onCreate = { _, item ->
                val c = current.incrementAndGet()
                maxSeen.updateAndGet { prev -> maxOf(prev, c) }
                delay(80)
                current.decrementAndGet()
                item.right()
            },
        )
        val manager = createManager(listOf(handler), maxParallelism = 2)

        repeat(4) { i ->
            queueDao.insert(
                SyncQueueEntity(
                    entityType = handler.key,
                    entityId = handler.serializeId("c$i"),
                    actionType = ActionType.CREATE,
                    content = handler.serialize(TestItem("c$i", "item$i")),
                    createdAt = i.toLong(),
                )
            )
        }

        manager.syncSuspend()

        assertTrue(queueDao.getAll().isEmpty())
        assertEquals(2, maxSeen.get(), "Expected concurrency to reach maxParallelism=2 and never exceed it")
    }

    @Test
    fun strictFifoWithinSameEntity() = runBlocking {
        val order = mutableListOf<String>()
        val handler = FakeHandler(
            name = "note",
            transactionRunner = txRunner,
            queueDao = queueDao,
            onCreate = { _, item ->
                delay(40)
                order += "CREATE"
                item.right()
            },
            onUpdate = { _, item ->
                order += "UPDATE"
                item.right()
            },
        )
        val manager = createManager(listOf(handler), maxParallelism = 3)

        queueDao.insert(
            SyncQueueEntity(
                entityType = handler.key,
                entityId = handler.serializeId("n1"),
                actionType = ActionType.CREATE,
                content = handler.serialize(TestItem("n1", "v1")),
                createdAt = 1L,
            )
        )
        queueDao.insert(
            SyncQueueEntity(
                entityType = handler.key,
                entityId = handler.serializeId("n1"),
                actionType = ActionType.UPDATE,
                content = handler.serialize(TestItem("n1", "v2")),
                createdAt = 2L,
            )
        )

        manager.syncSuspend()

        assertEquals(listOf("CREATE", "UPDATE"), order)
        assertEquals("v2", handler.store["n1"]?.first?.name)
    }

    @Test
    fun childWaitsForParentWhileIndependentBranchProceeds() = runBlocking {
        val events = mutableListOf<String>()
        val handler = FakeHandler(
            name = "node",
            transactionRunner = txRunner,
            queueDao = queueDao,
            onCreate = { id, item ->
                events += id
                if (id == "parent-fail") {
                    DataFailure.HttpFailure(503, "Temporary").left()
                } else {
                    item.right()
                }
            },
        )
        val manager = createManager(listOf(handler), maxParallelism = 3)

        queueDao.insert(
            SyncQueueEntity(
                entityType = handler.key,
                entityId = handler.serializeId("parent-fail"),
                actionType = ActionType.CREATE,
                content = handler.serialize(TestItem("parent-fail", "pf")),
                createdAt = 1L,
            )
        )
        queueDao.insert(
            SyncQueueEntity(
                entityType = handler.key,
                entityId = handler.serializeId("child-blocked"),
                actionType = ActionType.CREATE,
                content = handler.serialize(TestItem("child-blocked", "cb")),
                dependsOnEntityType = handler.key,
                dependsOnEntityId = handler.serializeId("parent-fail"),
                createdAt = 2L,
            )
        )
        queueDao.insert(
            SyncQueueEntity(
                entityType = handler.key,
                entityId = handler.serializeId("independent"),
                actionType = ActionType.CREATE,
                content = handler.serialize(TestItem("independent", "ind")),
                createdAt = 3L,
            )
        )

        manager.syncSuspend()

        assertTrue("independent" in events, "Independent item should not be blocked by failing parent")
        assertFalse("child-blocked" in events, "Child must wait until parent CREATE completes")
        assertEquals(2, queueDao.getAll().size)
    }

    @Test
    fun cascadeCancelOnUnsyncedParentCollapsesCreateAndCleansUpAfterCommit() = runBlocking {
        val events = mutableListOf<String>()
        val parentHandler = FakeHandler(
            name = "parent",
            transactionRunner = txRunner,
            queueDao = queueDao,
            cascadeCancelChildrenOnDelete = true,
        )
        val childHandler = FakeHandler(
            name = "child",
            transactionRunner = txRunner,
            queueDao = queueDao,
            onCascadeLocal = {
                assertTrue(txRunner.inTransaction, "onCascadeDeleteLocal must run inside transaction")
                events += "localDelete"
            },
            onCascadeCleanupBlock = { _, _ ->
                assertFalse(txRunner.inTransaction, "onCascadeCleanup must run AFTER transaction commit")
                events += "fileCleanup"
            },
        )
        // Use distinct handler keys by anonymous subclasses
        class NamedNoteHandler : OfflineEntityHandler<String, TestItem>(txRunner, queueDao) {
            override val serializer = TestItem.serializer()
            override val idSerializer = String.serializer()
            val deleted = mutableListOf<String>()
            val remoteDeletes = mutableListOf<String>()
            override suspend fun localSave(id: String, data: TestItem, status: SyncStatus) {}
            override suspend fun localDelete(id: String, status: SyncStatus) {}
            override suspend fun remoteCreate(id: String, data: TestItem) = data.right()
            override suspend fun remoteUpdate(id: String, data: TestItem) = data.right()
            override suspend fun remoteDelete(id: String): EmptyRequestResult {
                remoteDeletes += id
                return Unit.right()
            }
            override suspend fun onCascadeDeleteLocal(id: String) {
                deleted += id
            }
        }
        val noteH = NamedNoteHandler()
        SyncManager(
            handlers = mapOf(noteH.key to noteH, childHandler.key to childHandler),
            queueDao = queueDao,
            transactionRunner = txRunner,
            networkObserver = network,
            lifecycleObserver = lifecycle,
            scope = scope,
        )

        // Enqueue unsynced parent and child directly to simulate offline state
        val parentItem = TestItem("p1", "Note")
        val childItem = TestItem("c1", "Photo", filePath = "/files/c1.jpg")
        queueDao.insert(
            SyncQueueEntity(
                entityType = noteH.key,
                entityId = noteH.serializeId("p1"),
                actionType = ActionType.CREATE,
                content = noteH.serialize(parentItem),
                createdAt = 1L,
            )
        )
        queueDao.insert(
            SyncQueueEntity(
                entityType = childHandler.key,
                entityId = childHandler.serializeId("c1"),
                actionType = ActionType.CREATE,
                content = childHandler.serialize(childItem),
                dependsOnEntityType = noteH.key,
                dependsOnEntityId = noteH.serializeId("p1"),
                createdAt = 2L,
            )
        )
        childHandler.store["c1"] = childItem to SyncStatus.PENDING_CREATE

        // Hard-delete unsynced parent
        noteH.delete("p1", parentItem)

        assertTrue(queueDao.getAll().isEmpty(), "Both parent CREATE and child CREATE must be removed")
        assertTrue(noteH.remoteDeletes.isEmpty(), "No remote DELETE should be sent for unsynced parent")
        assertEquals(listOf("p1"), noteH.deleted)
        assertEquals(listOf("c1"), childHandler.deletedLocally)
        assertEquals(listOf("localDelete", "fileCleanup"), events)
        assertFalse("c1" in childHandler.store)
    }

    @Test
    fun cascadeCancelOnSyncedParentCancelsInFlightChildUploadAndSendsParentDelete() = runBlocking {
        val uploadStarted = CompletableDeferred<Unit>()
        val uploadGate = CompletableDeferred<Unit>()
        val parentRemoteDeletes = mutableListOf<String>()

        class SyncedParentHandler : OfflineEntityHandler<String, TestItem>(txRunner, queueDao) {
            override val serializer = TestItem.serializer()
            override val idSerializer = String.serializer()
            override suspend fun localSave(id: String, data: TestItem, status: SyncStatus) {}
            override suspend fun localDelete(id: String, status: SyncStatus) {}
            override suspend fun remoteCreate(id: String, data: TestItem) = data.right()
            override suspend fun remoteUpdate(id: String, data: TestItem) = data.right()
            override suspend fun remoteDelete(id: String): EmptyRequestResult {
                parentRemoteDeletes += id
                return Unit.right()
            }
        }
        val parentHandler = SyncedParentHandler()
        val childHandler = FakeHandler(
            name = "attachment",
            transactionRunner = txRunner,
            queueDao = queueDao,
            onCreate = { _, item ->
                uploadStarted.complete(Unit)
                uploadGate.await()
                item.right()
            },
        )
        val manager = SyncManager(
            handlers = mapOf(parentHandler.key to parentHandler, childHandler.key to childHandler),
            queueDao = queueDao,
            transactionRunner = txRunner,
            networkObserver = network,
            lifecycleObserver = lifecycle,
            scope = scope,
        )

        val childItem = TestItem("att1", "photo.jpg", filePath = "/files/att1.jpg")
        queueDao.insert(
            SyncQueueEntity(
                entityType = childHandler.key,
                entityId = childHandler.serializeId("att1"),
                actionType = ActionType.CREATE,
                content = childHandler.serialize(childItem),
                dependsOnEntityType = parentHandler.key,
                dependsOnEntityId = parentHandler.serializeId("synced-p1"),
                createdAt = 1L,
            )
        )
        childHandler.store["att1"] = childItem to SyncStatus.PENDING_CREATE

        val syncJob = launch { manager.syncSuspend() }
        uploadStarted.await()

        // Parent is already SYNCED on server; user hard-deletes it while child is uploading
        parentHandler.delete("synced-p1", TestItem("synced-p1", "Note"))
        uploadGate.complete(Unit)
        syncJob.join()

        assertEquals(listOf("att1"), childHandler.deletedLocally)
        assertEquals(1, childHandler.cleanedUp.size)
        assertEquals(listOf("synced-p1"), parentRemoteDeletes)
        assertTrue(queueDao.getAll().isEmpty())
    }

    @Test
    fun permanent4xxOnParentCreateMarksParentAndChildrenSyncFailedWithoutDeletingFiles() = runBlocking {
        class FailingParentHandler : OfflineEntityHandler<String, TestItem>(txRunner, queueDao) {
            override val serializer = TestItem.serializer()
            override val idSerializer = String.serializer()
            val store = mutableMapOf<String, SyncStatus>()
            override suspend fun localSave(id: String, data: TestItem, status: SyncStatus) {
                store[id] = status
            }
            override suspend fun localDelete(id: String, status: SyncStatus) {}
            override suspend fun remoteCreate(id: String, data: TestItem): RequestResult<TestItem> =
                DataFailure.HttpFailure(400, "Validation failed").left()
            override suspend fun remoteUpdate(id: String, data: TestItem) = data.right()
            override suspend fun remoteDelete(id: String) = Unit.right()
        }
        val parentHandler = FailingParentHandler()
        val childHandler = FakeHandler(
            name = "attachment",
            transactionRunner = txRunner,
            queueDao = queueDao,
        )
        val manager = SyncManager(
            handlers = mapOf(parentHandler.key to parentHandler, childHandler.key to childHandler),
            queueDao = queueDao,
            transactionRunner = txRunner,
            networkObserver = network,
            lifecycleObserver = lifecycle,
            scope = scope,
        )

        val childItem = TestItem("att1", "photo.jpg", filePath = "/files/att1.jpg")
        queueDao.insert(
            SyncQueueEntity(
                entityType = parentHandler.key,
                entityId = parentHandler.serializeId("p-bad"),
                actionType = ActionType.CREATE,
                content = parentHandler.serialize(TestItem("p-bad", "Bad")),
                createdAt = 1L,
            )
        )
        queueDao.insert(
            SyncQueueEntity(
                entityType = childHandler.key,
                entityId = childHandler.serializeId("att1"),
                actionType = ActionType.CREATE,
                content = childHandler.serialize(childItem),
                dependsOnEntityType = parentHandler.key,
                dependsOnEntityId = parentHandler.serializeId("p-bad"),
                createdAt = 2L,
            )
        )
        childHandler.store["att1"] = childItem to SyncStatus.PENDING_CREATE

        manager.syncSuspend()

        assertTrue(queueDao.getAll().isEmpty())
        assertEquals(SyncStatus.SYNC_FAILED, parentHandler.store["p-bad"])
        assertEquals(SyncStatus.SYNC_FAILED, childHandler.store["att1"]?.second)
        assertTrue(childHandler.deletedLocally.isEmpty(), "Local rows must NOT be deleted on 4xx")
        assertTrue(childHandler.cleanedUp.isEmpty(), "Local files must NOT be deleted on 4xx")
    }

    @Test
    fun retryReEnqueuesFailedItemAndMarksSynced() = runBlocking {
        var shouldFail = true
        val handler = FakeHandler(
            name = "item",
            transactionRunner = txRunner,
            queueDao = queueDao,
            onCreate = { _, item ->
                if (shouldFail) DataFailure.HttpFailure(400, "Bad").left()
                else item.right()
            },
        )
        createManager(listOf(handler))

        val item = TestItem("i1", "Test")
        val first = handler.create("i1", item)
        assertTrue(first.isLeft())
        assertEquals(SyncStatus.SYNC_FAILED, handler.store["i1"]?.second)

        shouldFail = false
        val second = handler.retry("i1", item)
        assertTrue(second.isRight())
        assertEquals(SyncStatus.SYNCED, handler.store["i1"]?.second)
        assertTrue(queueDao.getAll().isEmpty())
    }
}
