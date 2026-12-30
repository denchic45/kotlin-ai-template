/*
 * @component: local-file-storage
 * @module: components:client-data
 * @targets: android
 * @requires: okio, kotlinx-coroutines-core
 * @dependsOn: none
 * @docs: components/docs/local-file-storage.md
 */
package com.denchic45.template.components.files

import android.content.Context
import okio.FileSystem

class AndroidAppDirectories(context: Context) : AppDirectories {
    private val appContext: Context = context.applicationContext

    override val filesDir: String
        get() = appContext.filesDir.absolutePath

    override val cacheDir: String
        get() = appContext.cacheDir.absolutePath

    override val databasesDir: String
        get() = appContext.getDatabasePath("placeholder").parentFile?.absolutePath
            ?: appContext.filesDir.resolve("databases").absolutePath

    override val preferencesDir: String
        get() = appContext.filesDir.resolve("datastore").absolutePath

    override fun databasePath(name: String): String =
        appContext.getDatabasePath(name).absolutePath

    override fun preferencesPath(name: String): String =
        appContext.filesDir.resolve("datastore/$name").absolutePath
}

fun createLocalFileStorage(context: Context): LocalFileStorage {
    return OkioLocalFileStorage(
        directories = AndroidAppDirectories(context),
        fileSystem = FileSystem.SYSTEM,
    )
}
