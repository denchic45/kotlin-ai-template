/*
 * @component: local-file-storage
 * @module: components:client-data
 * @targets: common, android, jvm, ios
 * @requires: okio, kotlinx-coroutines-core
 * @dependsOn: none
 * @docs: components/docs/local-file-storage.md
 */
package com.denchic45.template.components.files

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath

enum class StorageRoot {
    FILES,
    CACHE,
}

interface LocalFileStorage {
    fun resolvePath(relativePath: String, root: StorageRoot = StorageRoot.FILES): String
    suspend fun saveBytes(relativePath: String, bytes: ByteArray, root: StorageRoot = StorageRoot.FILES): String
    suspend fun readBytes(relativePath: String, root: StorageRoot = StorageRoot.FILES): ByteArray?
    suspend fun exists(relativePath: String, root: StorageRoot = StorageRoot.FILES): Boolean
    suspend fun fileSize(relativePath: String, root: StorageRoot = StorageRoot.FILES): Long
    suspend fun deleteFile(relativePath: String, root: StorageRoot = StorageRoot.FILES): Boolean
    suspend fun clearDir(relativeDir: String = "", root: StorageRoot = StorageRoot.FILES)
}

class OkioLocalFileStorage(
    private val directories: AppDirectories,
    private val fileSystem: FileSystem,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : LocalFileStorage {

    override fun resolvePath(relativePath: String, root: StorageRoot): String {
        return resolveSafePath(relativePath, root, allowEmpty = false).toString()
    }

    override suspend fun saveBytes(
        relativePath: String,
        bytes: ByteArray,
        root: StorageRoot,
    ): String = withContext(dispatcher) {
        val target = resolveSafePath(relativePath, root, allowEmpty = false)
        target.parent?.let { parent -> fileSystem.createDirectories(parent) }

        val tempTarget = target.parent?.div(".${target.name}.tmp") ?: "${target}.tmp".toPath()
        try {
            fileSystem.write(tempTarget) {
                write(bytes)
            }
            fileSystem.atomicMove(tempTarget, target)
        } catch (t: Throwable) {
            runCatching {
                if (fileSystem.exists(tempTarget)) {
                    fileSystem.delete(tempTarget)
                }
            }
            throw t
        }

        target.toString()
    }

    override suspend fun readBytes(
        relativePath: String,
        root: StorageRoot,
    ): ByteArray? = withContext(dispatcher) {
        val target = resolveSafePath(relativePath, root, allowEmpty = false)
        if (!fileSystem.exists(target)) return@withContext null
        fileSystem.read(target) { readByteArray() }
    }

    override suspend fun exists(
        relativePath: String,
        root: StorageRoot,
    ): Boolean = withContext(dispatcher) {
        val target = resolveSafePath(relativePath, root, allowEmpty = false)
        fileSystem.exists(target)
    }

    override suspend fun fileSize(
        relativePath: String,
        root: StorageRoot,
    ): Long = withContext(dispatcher) {
        val target = resolveSafePath(relativePath, root, allowEmpty = false)
        fileSystem.metadataOrNull(target)?.size ?: 0L
    }

    override suspend fun deleteFile(
        relativePath: String,
        root: StorageRoot,
    ): Boolean = withContext(dispatcher) {
        val target = resolveSafePath(relativePath, root, allowEmpty = false)
        if (!fileSystem.exists(target)) return@withContext false
        fileSystem.delete(target)
        true
    }

    override suspend fun clearDir(
        relativeDir: String,
        root: StorageRoot,
    ) = withContext(dispatcher) {
        val dir = resolveSafePath(relativeDir, root, allowEmpty = true)
        if (!fileSystem.exists(dir)) return@withContext
        fileSystem.list(dir).forEach { child ->
            fileSystem.deleteRecursively(child)
        }
    }

    private fun resolveSafePath(
        relativePath: String,
        root: StorageRoot,
        allowEmpty: Boolean,
    ): Path {
        val trimmed = relativePath.trim()
        if (trimmed.isEmpty()) {
            if (allowEmpty) return rootPath(root)
            throw IllegalArgumentException("Relative path must not be blank")
        }

        if (isAbsoluteOrDrivePath(trimmed)) {
            throw IllegalArgumentException("Absolute paths are not allowed: '$relativePath'")
        }

        val rootDir = rootPath(root)
        val normalizedSegments = mutableListOf<String>()
        val rawSegments = trimmed.replace('\\', '/').split('/')
        for (segment in rawSegments) {
            when (segment) {
                "", "." -> continue
                ".." -> {
                    if (normalizedSegments.isEmpty()) {
                        throw IllegalArgumentException("Path traversal detected: '$relativePath'")
                    }
                    normalizedSegments.removeAt(normalizedSegments.lastIndex)
                }
                else -> normalizedSegments.add(segment)
            }
        }

        if (normalizedSegments.isEmpty()) {
            if (allowEmpty) return rootDir
            throw IllegalArgumentException("Relative path must point to a file: '$relativePath'")
        }

        val resolved = normalizedSegments.fold(rootDir) { acc, segment -> acc / segment }.normalized()
        if (!isWithinRoot(resolved, rootDir)) {
            throw IllegalArgumentException("Resolved path escapes storage root: '$relativePath'")
        }
        return resolved
    }

    private fun rootPath(root: StorageRoot): Path {
        val raw = when (root) {
            StorageRoot.FILES -> directories.filesDir
            StorageRoot.CACHE -> directories.cacheDir
        }
        return raw.toPath(normalize = true)
    }

    private fun isAbsoluteOrDrivePath(path: String): Boolean {
        if (path.startsWith('/') || path.startsWith('\\')) return true
        return path.length >= 2 && path[0].isLetter() && path[1] == ':'
    }

    private fun isWithinRoot(candidate: Path, root: Path): Boolean {
        if (candidate == root) return true
        val rootSegments = root.segments
        val candidateSegments = candidate.segments
        if (candidateSegments.size <= rootSegments.size) return false
        return rootSegments.indices.all { index -> candidateSegments[index] == rootSegments[index] }
    }
}
