/*
 * @component: sql-error-mapping
 * @module: components:backend-core
 * @targets: jvm
 * @requires: exposed-core, exposed-jdbc, arrow-core, postgresql
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.exposed

import arrow.core.raise.Raise
import org.jetbrains.exposed.v1.core.Transaction
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.postgresql.util.PSQLException
import java.sql.SQLException

const val SQL_STATE_UNIQUE_VIOLATION = "23505"
const val SQL_STATE_FOREIGN_KEY_VIOLATION = "23503"
const val SQL_STATE_NOT_NULL_VIOLATION = "23502"
const val SQL_STATE_INVALID_TEXT_REPRESENTATION = "22P02"
const val SQL_STATE_SERIALIZATION_FAILURE = "40001"

private val CONSTRAINT_NAME_REGEX = Regex("""constraint\s+"([^"]+)"""", RegexOption.IGNORE_CASE)
private val COLUMN_NAME_REGEX = Regex("""column\s+"([^"]+)"""", RegexOption.IGNORE_CASE)

sealed interface SqlError {
    val sqlState: String
    val message: String?

    data class UniqueViolation(
        val constraintName: String?,
        override val message: String? = null,
    ) : SqlError {
        override val sqlState: String = SQL_STATE_UNIQUE_VIOLATION
    }

    data class ForeignKeyViolation(
        val constraintName: String?,
        override val message: String? = null,
    ) : SqlError {
        override val sqlState: String = SQL_STATE_FOREIGN_KEY_VIOLATION
    }

    data class NotNullViolation(
        val columnName: String?,
        override val message: String? = null,
    ) : SqlError {
        override val sqlState: String = SQL_STATE_NOT_NULL_VIOLATION
    }

    data class InvalidTextRepresentation(
        override val message: String? = null,
    ) : SqlError {
        override val sqlState: String = SQL_STATE_INVALID_TEXT_REPRESENTATION
    }

    data class SerializationFailure(
        override val message: String? = null,
    ) : SqlError {
        override val sqlState: String = SQL_STATE_SERIALIZATION_FAILURE
    }
}

/**
 * Traverses the exception cause chain (including ExposedSQLException wrappers)
 * to locate the underlying [SQLException], preferring [PSQLException] or the first
 * [SQLException] with a non-blank [SQLException.getSQLState].
 */
fun Throwable.findSqlException(): SQLException? {
    var current: Throwable? = this
    var firstWithState: SQLException? = null
    val visited = HashSet<Throwable>()

    while (current != null && visited.add(current)) {
        if (current is PSQLException) return current
        if (current is SQLException && firstWithState == null && !current.sqlState.isNullOrBlank()) {
            firstWithState = current
        }
        current = current.cause
    }
    return firstWithState
}

/**
 * Maps known PostgreSQL / SQL standard states to a structured [SqlError],
 * or returns `null` if the exception is not a recognized SQL error.
 */
fun Throwable.toSqlError(): SqlError? {
    val sqlEx = findSqlException() ?: return null
    val state = sqlEx.sqlState ?: return null
    val serverError = (sqlEx as? PSQLException)?.serverErrorMessage
    val msg = sqlEx.message

    return when (state) {
        SQL_STATE_UNIQUE_VIOLATION -> SqlError.UniqueViolation(
            constraintName = serverError?.constraint ?: extractMatch(CONSTRAINT_NAME_REGEX, msg),
            message = msg,
        )
        SQL_STATE_FOREIGN_KEY_VIOLATION -> SqlError.ForeignKeyViolation(
            constraintName = serverError?.constraint ?: extractMatch(CONSTRAINT_NAME_REGEX, msg),
            message = msg,
        )
        SQL_STATE_NOT_NULL_VIOLATION -> SqlError.NotNullViolation(
            columnName = serverError?.column ?: extractMatch(COLUMN_NAME_REGEX, msg),
            message = msg,
        )
        SQL_STATE_INVALID_TEXT_REPRESENTATION -> SqlError.InvalidTextRepresentation(message = msg)
        SQL_STATE_SERIALIZATION_FAILURE -> SqlError.SerializationFailure(message = msg)
        else -> null
    }
}

private fun extractMatch(regex: Regex, text: String?): String? =
    text?.let { regex.find(it)?.groupValues?.getOrNull(1) }

/**
 * Runs [block] and converts recognized SQL exceptions via [onSqlError] into a typed [Raise] error.
 * Unrecognized exceptions (or when [onSqlError] returns `null`) are rethrown unchanged.
 */
context(raise: Raise<E>)
inline fun <E, T> mapSqlException(
    onSqlError: (SqlError) -> E?,
    block: () -> T,
): T = try {
    block()
} catch (t: Throwable) {
    val mapped = t.toSqlError()?.let(onSqlError)
    if (mapped != null) {
        raise.raise(mapped)
    } else {
        throw t
    }
}

/**
 * Executes an Exposed [transaction] and maps recognized SQL exceptions via [onSqlError] into [Raise].
 */
context(raise: Raise<E>)
inline fun <E, T> dbTransactionCatching(
    db: Database? = null,
    crossinline onSqlError: (SqlError) -> E?,
    crossinline statement: Transaction.() -> T,
): T = mapSqlException(onSqlError = onSqlError) {
    transaction(db = db) { statement() }
}
