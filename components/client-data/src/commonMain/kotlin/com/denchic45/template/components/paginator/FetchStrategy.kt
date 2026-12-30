/*
 * @component: paginator
 * @module: components:client-data
 * @targets: common, android, jvm, ios
 * @requires: kotlinx-coroutines-core
 * @dependsOn: none
 * @docs: components/docs/paginator.md
 */
package com.denchic45.template.components.paginator

enum class FetchStrategy {
    /** Fetches remote first; on failure does not update active local pages. */
    NetworkFirstGuarded,

    /** Fetches remote first; on failure falls back to local cache and surfaces the error. */
    NetworkFirstWithFallback,

    /** Shows local cache immediately and refreshes remote in the background. */
    StaleWhileRevalidate,

    /** Switches active local pages without hitting the network. */
    CacheOnly
}
