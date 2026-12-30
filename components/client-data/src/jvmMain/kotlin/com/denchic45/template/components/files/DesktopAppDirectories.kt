/*
 * @component: local-file-storage
 * @module: components:client-data
 * @targets: jvm
 * @requires: okio, kotlinx-coroutines-core
 * @dependsOn: none
 * @docs: components/docs/local-file-storage.md
 */
package com.denchic45.template.components.files

import okio.FileSystem
import java.io.File

class DesktopAppDirectories(
    appName: String = "app",
    baseDir: File = File(System.getProperty("user.home"), ".$appName"),
) : AppDirectories {
    override val filesDir: String = File(baseDir, "files").absolutePath
    override val cacheDir: String = File(baseDir, "cache").absolutePath
    override val databasesDir: String = File(baseDir, "databases").absolutePath
    override val preferencesDir: String = File(baseDir, "preferences").absolutePath
}

fun createLocalFileStorage(
    directories: AppDirectories = DesktopAppDirectories(),
): LocalFileStorage {
    return OkioLocalFileStorage(
        directories = directories,
        fileSystem = FileSystem.SYSTEM,
    )
}
