package com.denchic45.template.backend.core.database.util


import org.jetbrains.exposed.v1.core.*

class ILikeOp<T>(expr1: Expression<*>, expr2: Expression<T>) : ComparisonOp(expr1, expr2, "ILIKE")

infix fun ExpressionWithColumnType<String>.ilike(
    pattern: String
): Op<Boolean> = ILikeOp(this, QueryParameter(pattern, columnType))

@JvmName("ilikeNotNull")
infix fun ExpressionWithColumnType<String?>.ilike(
    pattern: String
): Op<Boolean> = ILikeOp(this, QueryParameter(pattern, columnType))