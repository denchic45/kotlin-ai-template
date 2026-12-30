package com.denchic45.template.api.pagination

import kotlinx.serialization.Serializable

const val DEFAULT_PAGE_SIZE = 20
const val MAX_PAGE_SIZE = 100

@Serializable
enum class PageSortOrder {
    ASC,
    DESC,
}

@Serializable
data class PageRequest(
    val page: Int = 1,
    val pageSize: Int = DEFAULT_PAGE_SIZE,
) {
    val safePage: Int
        get() = page.coerceAtLeast(1)

    val safePageSize: Int
        get() = pageSize.coerceIn(1, MAX_PAGE_SIZE)

    val offset: Long
        get() = (safePage - 1L) * safePageSize

    fun normalized(): PageRequest = PageRequest(
        page = safePage,
        pageSize = safePageSize,
    )
}

@Serializable
data class PageResponse<T>(
    val items: List<T>,
    val page: Int,
    val pageSize: Int,
    val totalCount: Long,
) {
    val totalPages: Int
        get() = if (pageSize <= 0 || totalCount <= 0L) {
            0
        } else {
            ((totalCount + pageSize - 1L) / pageSize).toInt()
        }

    val hasNext: Boolean
        get() = page.toLong() * pageSize < totalCount

    val hasPrevious: Boolean
        get() = page > 1
}

@Serializable
data class CursorPageResponse<T>(
    val items: List<T>,
    val nextCursor: String? = null,
    val hasMore: Boolean = nextCursor != null,
)
