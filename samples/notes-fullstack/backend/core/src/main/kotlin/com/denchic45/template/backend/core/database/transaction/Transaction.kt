package com.denchic45.template.backend.core.database.transaction

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.Transaction
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.coroutines.CoroutineContext

/**
 * Выполняет операцию записи/мутации (INSERT, UPDATE, DELETE) внутри транзакции Exposed.
 * Если внутри вызывается `raise(...)`, транзакция автоматически откатывается (Rollback).
 */
inline fun <T> dbTransaction(
    db: Database? = null,
    crossinline statement: Transaction.() -> T
): T = transaction(db = db) {
    statement()
}

/**
 * Выполняет операцию чтения (SELECT) внутри транзакции Exposed в режиме `readOnly = true`.
 * Снижает нагрузку на блокировки в СУБД и оптимизирует выполнение SELECT-запросов.
 */
inline fun <T> dbQuery(
    db: Database? = null,
    crossinline statement: Transaction.() -> T
): T = transaction(db = db, readOnly = true) {
    statement()
}

/**
 * Асинхронная версия [dbTransaction] для вызова внутри suspend-функций.
 * Выполняется на пуле [Dispatchers.IO] без блокировки текущего потока.
 */
suspend fun <T> suspendDbTransaction(
    context: CoroutineContext = Dispatchers.IO,
    db: Database? = null,
    statement: suspend Transaction.() -> T
): T = withContext(context) {
    suspendTransaction(db = db) {
        statement()
    }
}

/**
 * Асинхронная версия [dbQuery] (readOnly = true) для вызова внутри suspend-функций.
 */
suspend fun <T> suspendDbQuery(
    context: CoroutineContext = Dispatchers.IO,
    db: Database? = null,
    statement: suspend Transaction.() -> T
): T = withContext(context) {
    suspendTransaction(db = db, readOnly = true) {
        statement()
    }
}
