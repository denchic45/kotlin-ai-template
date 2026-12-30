package com.denchic45.template.components.files

import kotlinx.coroutines.runBlocking
import okio.FileSystem
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LocalFileStorageTest {

    private lateinit var tempRoot: File
    private lateinit var filesDir: File
    private lateinit var cacheDir: File
    private lateinit var storage: LocalFileStorage

    @BeforeTest
    fun setUp() {
        tempRoot = Files.createTempDirectory("local-file-storage-test").toFile()
        filesDir = File(tempRoot, "files").apply { mkdirs() }
        cacheDir = File(tempRoot, "cache").apply { mkdirs() }
        storage = OkioLocalFileStorage(
            directories = object : AppDirectories {
                override val filesDir: String = this@LocalFileStorageTest.filesDir.absolutePath
                override val cacheDir: String = this@LocalFileStorageTest.cacheDir.absolutePath
                override val databasesDir: String = File(tempRoot, "databases").absolutePath
                override val preferencesDir: String = File(tempRoot, "preferences").absolutePath
            },
            fileSystem = FileSystem.SYSTEM,
        )
    }

    @AfterTest
    fun tearDown() {
        tempRoot.deleteRecursively()
    }

    @Test
    fun saveReadExistsAndFileSizeWorkForNestedPaths() = runBlocking {
        val payload = "hello attachments".encodeToByteArray()
        val path = "attachments/note-1/photo.jpg"

        assertFalse(storage.exists(path))
        assertNull(storage.readBytes(path))
        assertEquals(0L, storage.fileSize(path))

        val savedPath = storage.saveBytes(path, payload)
        assertTrue(File(savedPath).exists())
        assertTrue(storage.exists(path))
        assertEquals(payload.size.toLong(), storage.fileSize(path))
        assertContentEquals(payload, storage.readBytes(path))
    }

    @Test
    fun filesAndCacheRootsAreIsolated() = runBlocking {
        val fileBytes = "permanent".encodeToByteArray()
        val cacheBytes = "temporary".encodeToByteArray()

        storage.saveBytes("item.bin", fileBytes, StorageRoot.FILES)
        storage.saveBytes("item.bin", cacheBytes, StorageRoot.CACHE)

        assertContentEquals(fileBytes, storage.readBytes("item.bin", StorageRoot.FILES))
        assertContentEquals(cacheBytes, storage.readBytes("item.bin", StorageRoot.CACHE))

        assertTrue(storage.deleteFile("item.bin", StorageRoot.CACHE))
        assertFalse(storage.exists("item.bin", StorageRoot.CACHE))
        assertTrue(storage.exists("item.bin", StorageRoot.FILES))
    }

    @Test
    fun deleteFileReturnsFalseWhenMissing() = runBlocking {
        assertFalse(storage.deleteFile("missing.bin"))
    }

    @Test
    fun clearDirRemovesChildrenRecursivelyAndKeepsSiblingDirs() = runBlocking {
        storage.saveBytes("attachments/a/one.jpg", byteArrayOf(1, 2, 3))
        storage.saveBytes("attachments/b/two.jpg", byteArrayOf(4, 5, 6))
        storage.saveBytes("other/keep.txt", byteArrayOf(7, 8))

        storage.clearDir("attachments")

        assertFalse(storage.exists("attachments/a/one.jpg"))
        assertFalse(storage.exists("attachments/b/two.jpg"))
        assertTrue(storage.exists("other/keep.txt"))
        assertTrue(filesDir.exists())
    }

    @Test
    fun rejectsPathTraversalAndAbsolutePaths() = runBlocking {
        assertFailsWith<IllegalArgumentException> {
            storage.saveBytes("../secret.txt", byteArrayOf(1))
        }
        assertFailsWith<IllegalArgumentException> {
            storage.readBytes("a/../../secret.txt")
        }
        assertFailsWith<IllegalArgumentException> {
            storage.exists("/etc/passwd")
        }
        assertFailsWith<IllegalArgumentException> {
            storage.saveBytes("", byteArrayOf(1))
        }
        assertFailsWith<IllegalArgumentException> {
            storage.clearDir("../outside")
        }
        Unit
    }
}
