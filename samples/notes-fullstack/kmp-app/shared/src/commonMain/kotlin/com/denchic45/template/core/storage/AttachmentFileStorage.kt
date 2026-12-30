package com.denchic45.template.core.storage

import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.ImageFormat
import io.github.vinceglb.filekit.compressImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath

class AttachmentFileStorage(
    private val attachmentsDirPath: String,
    private val fileSystem: FileSystem,
) {
    suspend fun saveCompressedPhoto(
        attachmentId: String,
        sourcePath: String,
        maxWidth: Int = 1600,
        maxHeight: Int = 1600,
        quality: Int = 80,
    ): String = withContext(Dispatchers.IO) {
        val rawBytes = fileSystem.read(sourcePath.toPath()) { readByteArray() }
        saveCompressedPhotoBytes(
            attachmentId = attachmentId,
            rawBytes = rawBytes,
            tempSourcePathToDelete = sourcePath,
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            quality = quality,
        )
    }

    suspend fun saveCompressedPhotoBytes(
        attachmentId: String,
        rawBytes: ByteArray,
        tempSourcePathToDelete: String? = null,
        maxWidth: Int = 1600,
        maxHeight: Int = 1600,
        quality: Int = 80,
    ): String = withContext(Dispatchers.IO) {
        val compressedBytes = FileKit.compressImage(
            bytes = rawBytes,
            imageFormat = ImageFormat.JPEG,
            quality = quality,
            maxWidth = maxWidth,
            maxHeight = maxHeight,
        )

        val dir = attachmentsDirPath.toPath()
        fileSystem.createDirectories(dir)

        val destination = dir / "$attachmentId.jpg"
        fileSystem.write(destination) {
            write(compressedBytes)
        }

        // Remove temp camera file after persisting compressed copy
        tempSourcePathToDelete?.let { path ->
            runCatching { fileSystem.delete(path.toPath()) }
        }

        destination.toString()
    }

    suspend fun readBytes(path: String): ByteArray = withContext(Dispatchers.IO) {
        fileSystem.read(path.toPath()) { readByteArray() }
    }

    suspend fun fileSize(path: String): Long = withContext(Dispatchers.IO) {
        runCatching { fileSystem.metadataOrNull(path.toPath())?.size ?: 0L }.getOrDefault(0L)
    }

    suspend fun exists(path: String): Boolean = withContext(Dispatchers.IO) {
        runCatching { fileSystem.exists(path.toPath()) }.getOrDefault(false)
    }

    suspend fun saveAudioFile(
        attachmentId: String,
        sourcePath: String,
        extension: String = "m4a",
        deleteSource: Boolean = true,
    ): String = withContext(Dispatchers.IO) {
        val source = sourcePath.toPath()
        val bytes = fileSystem.read(source) { readByteArray() }
        val saved = saveAudioBytes(attachmentId, bytes, extension)
        if (deleteSource) {
            runCatching { fileSystem.delete(source) }
        }
        saved
    }

    suspend fun saveAudioBytes(
        attachmentId: String,
        bytes: ByteArray,
        extension: String = "m4a",
    ): String = withContext(Dispatchers.IO) {
        val dir = attachmentsDirPath.toPath()
        fileSystem.createDirectories(dir)
        val destination = dir / "$attachmentId.$extension"
        fileSystem.write(destination) { write(bytes) }
        destination.toString()
    }

    suspend fun downloadToLocal(
        attachmentId: String,
        extension: String,
        bytes: ByteArray,
    ): String = withContext(Dispatchers.IO) {
        val dir = attachmentsDirPath.toPath()
        fileSystem.createDirectories(dir)
        val destination = dir / "$attachmentId.$extension"
        fileSystem.write(destination) { write(bytes) }
        destination.toString()
    }

    suspend fun deleteFile(path: String) = withContext(Dispatchers.IO) {
        runCatching {
            val filePath = path.toPath()
            if (fileSystem.exists(filePath)) {
                fileSystem.delete(filePath)
            }
        }
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        runCatching {
            val dir = attachmentsDirPath.toPath()
            if (fileSystem.exists(dir)) {
                fileSystem.list(dir).forEach { child ->
                    runCatching { fileSystem.delete(child) }
                }
            }
        }
    }
}
