/*
 * @component: local-file-storage
 * @module: components:client-data
 * @targets: common, android, jvm, ios
 * @requires: okio, kotlinx-coroutines-core
 * @dependsOn: none
 * @docs: components/docs/local-file-storage.md
 */
package com.denchic45.template.components.files

interface AppDirectories {
    /** Persistent app-private directory (e.g., attachments, offline-first files). */
    val filesDir: String

    /** Temporary cache directory (may be cleared by the OS under storage pressure). */
    val cacheDir: String

    /** Directory for local database files (Room / SQLite). */
    val databasesDir: String

    /** Directory for DataStore / preferences files. */
    val preferencesDir: String

    /** Full path to a database file inside [databasesDir]. */
    fun databasePath(name: String): String = "${databasesDir.trimEnd('/', '\\')}/$name"

    /** Full path to a preferences/DataStore file inside [preferencesDir]. */
    fun preferencesPath(name: String): String = "${preferencesDir.trimEnd('/', '\\')}/$name"
}
