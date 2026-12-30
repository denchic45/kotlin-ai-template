package com.denchic45.template.components.backend.storage

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayInputStream
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LocalFileStorageTest {

    @TempDir
    lateinit var tempDir: Path

    @Test
    fun saveOpenExistsAndDeleteWork() = runBlocking {
        val storage = LocalFileStorage(
            baseDir = tempDir,
            allowedContentTypes = setOf("text/plain", "image/png"),
        )
        val payload = "hello storage".toByteArray()
        val key = generateStorageKey("notes", "sample.TXT")

        assertTrue(key.startsWith("notes/"))
        assertTrue(key.endsWith(".txt"))
        assertFalse(storage.exists(key))
        assertNull(storage.open(key))

        val stored = storage.save(
            key = key,
            content = ByteArrayInputStream(payload),
            contentType = "text/plain; charset=utf-8",
            originalFileName = "sample.TXT",
        )
        assertEquals(key, stored.key)
        assertEquals("text/plain", stored.contentType)
        assertEquals(payload.size.toLong(), stored.sizeBytes)
        assertTrue(storage.exists(key))

        val readBytes = storage.open(key)!!.use { it.readBytes() }
        assertContentEquals(payload, readBytes)

        assertTrue(storage.delete(key))
        assertFalse(storage.delete(key))
        assertFalse(storage.exists(key))
    }

    @Test
    fun rejectsPathTraversalKeys() = runBlocking {
        val storage = LocalFileStorage(baseDir = tempDir)
        val data = ByteArrayInputStream(byteArrayOf(1, 2, 3))

        assertThrows<IllegalArgumentException> {
            storage.save("../escape.txt", data, "text/plain")
        }
        assertThrows<IllegalArgumentException> {
            storage.save("a/../../escape.txt", data, "text/plain")
        }
        assertThrows<IllegalArgumentException> {
            storage.save("/etc/passwd", data, "text/plain")
        }
        assertThrows<IllegalArgumentException> {
            storage.exists("../escape.txt")
        }
        assertThrows<IllegalArgumentException> {
            storage.delete("../escape.txt")
        }
    }

    @Test
    fun rejectsOversizedFileAndCleansUpTempFile() = runBlocking {
        val storage = LocalFileStorage(baseDir = tempDir, maxSizeBytes = 5)
        val oversized = ByteArrayInputStream("123456789".toByteArray())

        assertThrows<FileValidationException> {
            storage.save("files/big.bin", oversized, "application/octet-stream")
        }
        assertFalse(storage.exists("files/big.bin"))
        val dir = tempDir.resolve("files")
        if (Files.exists(dir)) {
            assertTrue(Files.list(dir).use { it.toList() }.isEmpty())
        }
    }

    @Test
    fun rejectsDisallowedContentType() = runBlocking {
        val storage = LocalFileStorage(
            baseDir = tempDir,
            allowedContentTypes = setOf("image/jpeg"),
        )

        assertThrows<FileValidationException> {
            storage.save("avatars/a.sh", ByteArrayInputStream("echo hi".toByteArray()), "text/x-shellscript")
        }
        assertFalse(storage.exists("avatars/a.sh"))
    }
}
