package com.denchic45.template.components.backend.exposed

import arrow.core.Either
import arrow.core.raise.either
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.exceptions.ExposedSQLException
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.postgresql.util.PSQLException
import org.postgresql.util.PSQLState
import org.postgresql.util.ServerErrorMessage
import java.sql.SQLException
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class SqlErrorMappingTest {

    private object UniqueItemsTable : Table("sql_error_unique_items") {
        val code = varchar("code", 64).uniqueIndex("uq_items_code")
        override val primaryKey = PrimaryKey(code)
    }

    @Test
    fun mapsUniqueViolationFromMessageAndNestedCause() {
        val inner = SQLException(
            """duplicate key value violates unique constraint "users_email_key"""",
            SQL_STATE_UNIQUE_VIOLATION,
        )
        val wrapped = RuntimeException("wrapper", inner)

        val error = wrapped.toSqlError()
        val unique = assertIs<SqlError.UniqueViolation>(error)
        assertEquals(SQL_STATE_UNIQUE_VIOLATION, unique.sqlState)
        assertEquals("users_email_key", unique.constraintName)
    }

    @Test
    fun mapsPostgresServerErrorConstraintAndColumn() {
        val uniqueMsg = ServerErrorMessage(
            "SERROR\u0000VERROR\u0000C23505\u0000Mduplicate key\u0000nusers_email_key\u0000\u0000"
        )
        val uniqueEx = PSQLException(uniqueMsg)
        val unique = assertIs<SqlError.UniqueViolation>(uniqueEx.toSqlError())
        assertEquals("users_email_key", unique.constraintName)

        val notNullMsg = ServerErrorMessage(
            "SERROR\u0000VERROR\u0000C23502\u0000Mnull value\u0000cemail\u0000\u0000"
        )
        val notNullEx = PSQLException(notNullMsg)
        val notNull = assertIs<SqlError.NotNullViolation>(notNullEx.toSqlError())
        assertEquals("email", notNull.columnName)

        val fkEx = PSQLException("violates foreign key constraint \"fk_notes_project\"", PSQLState.FOREIGN_KEY_VIOLATION)
        val fk = assertIs<SqlError.ForeignKeyViolation>(fkEx.toSqlError())
        assertEquals("fk_notes_project", fk.constraintName)

        val invalidTextEx = SQLException("invalid input syntax for type uuid", SQL_STATE_INVALID_TEXT_REPRESENTATION)
        assertIs<SqlError.InvalidTextRepresentation>(invalidTextEx.toSqlError())

        val serializationEx = SQLException("could not serialize access", SQL_STATE_SERIALIZATION_FAILURE)
        assertIs<SqlError.SerializationFailure>(serializationEx.toSqlError())
    }

    @Test
    fun unknownSqlStateAndNonSqlErrorsReturnNullAndAreRethrown() {
        val unknownSql = SQLException("connection failure", "08006")
        assertNull(unknownSql.toSqlError())

        assertThrows<SQLException> {
            either<String, Unit> {
                mapSqlException(onSqlError = { it.sqlState }) {
                    throw unknownSql
                }
            }
        }

        assertThrows<IllegalStateException> {
            either<String, Unit> {
                mapSqlException(onSqlError = { it.sqlState }) {
                    throw IllegalStateException("boom")
                }
            }
        }
    }

    @Test
    fun dbTransactionCatchingMapsExposedUniqueViolationOnH2() {
        val db = Database.connect(
            url = "jdbc:h2:mem:sql_error_mapping_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
            driver = "org.h2.Driver",
        )
        transaction(db) {
            SchemaUtils.create(UniqueItemsTable)
            UniqueItemsTable.insert {
                it[code] = "ABC"
            }
        }

        val result = either<SqlError, Unit> {
            dbTransactionCatching(
                db = db,
                onSqlError = { sqlError -> sqlError },
            ) {
                UniqueItemsTable.insert {
                    it[code] = "ABC"
                }
            }
        }

        val left = assertIs<Either.Left<SqlError>>(result)
        assertIs<SqlError.UniqueViolation>(left.value)
        assertEquals(SQL_STATE_UNIQUE_VIOLATION, left.value.sqlState)
    }

    @Test
    fun unwrapsExposedSqlException() {
        val db = Database.connect(
            url = "jdbc:h2:mem:sql_error_unwrap_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
            driver = "org.h2.Driver",
        )
        val exposedEx = transaction(db) {
            ExposedSQLException(
                cause = SQLException("invalid syntax", SQL_STATE_INVALID_TEXT_REPRESENTATION),
                contexts = emptyList(),
                transaction = TransactionManager.current(),
            )
        }
        assertIs<SqlError.InvalidTextRepresentation>(exposedEx.toSqlError())
    }
}
