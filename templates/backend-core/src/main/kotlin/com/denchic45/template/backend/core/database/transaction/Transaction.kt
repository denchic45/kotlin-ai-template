package com.denchic45.template.backend.core.database.transaction

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.Transaction
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.coroutines.CoroutineContext

inline fun <T> dbTransaction(
    db: Database? = null,
    crossinline statement: Transaction.() -> T
): T = transaction(db = db) { statement() }

inline fun <T> dbQuery(
    db: Database? = null,
    crossinline statement: Transaction.() -> T
): T = transaction(db = db, readOnly = true) { statement() }

suspend fun <T> suspendDbTransaction(
    context: CoroutineContext = Dispatchers.IO,
    db: Database? = null,
    statement: suspend Transaction.() -> T
): T = withContext(context) {
    suspendTransaction(db = db) { statement() }
}

suspend fun <T> suspendDbQuery(
    context: CoroutineContext = Dispatchers.IO,
    db: Database? = null,
    statement: suspend Transaction.() -> T
): T = withContext(context) {
    suspendTransaction(db = db, readOnly = true) { statement() }
}
