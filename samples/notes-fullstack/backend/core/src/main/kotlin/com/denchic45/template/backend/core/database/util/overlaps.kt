package com.denchic45.template.backend.core.database.util

import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.QueryBuilder
import org.jetbrains.exposed.v1.core.append

infix fun <T> Expression<List<T>>.overlaps(other: Expression<List<T>>): Op<Boolean> =
    object : Op<Boolean>() {
        override fun toQueryBuilder(queryBuilder: QueryBuilder) {
            queryBuilder.append(this@overlaps, " && ", other)
        }
    }

infix fun <T> Expression<List<T>>.overlaps(other: List<T>): Op<Boolean> =
    object : Op<Boolean>() {
        override fun toQueryBuilder(queryBuilder: QueryBuilder) {
            queryBuilder.append(this@overlaps, " && ", other)
        }
    }