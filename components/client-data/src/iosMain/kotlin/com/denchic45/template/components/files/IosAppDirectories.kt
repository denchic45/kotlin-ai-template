/*
 * @component: local-file-storage
 * @module: components:client-data
 * @targets: ios
 * @requires: okio, kotlinx-coroutines-core
 * @dependsOn: none
 * @docs: components/docs/local-file-storage.md
 */
package com.denchic45.template.components.files

import kotlinx.cinterop.ExperimentalForeignApi
import okio.FileSystem
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSLibraryDirectory
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
class IosAppDirectories : AppDirectories {
    override val filesDir: String
        get() = resolveDirectory(NSDocumentDirectory)

    override val cacheDir: String
        get() = resolveDirectory(NSCachesDirectory)

    override val databasesDir: String
        get() = resolveDirectory(NSApplicationSupportDirectory)

    override val preferencesDir: String
        get() = "${resolveDirectory(NSLibraryDirectory)}/Preferences"

    private fun resolveDirectory(directory: ULong): String {
        val url = NSFileManager.defaultManager.URLForDirectory(
            directory = directory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        )
        return requireNotNull(url?.path) { "Failed to resolve iOS directory $directory" }
    }
}

fun createLocalFileStorage(): LocalFileStorage {
    return OkioLocalFileStorage(
        directories = IosAppDirectories(),
        fileSystem = FileSystem.SYSTEM,
    )
}
