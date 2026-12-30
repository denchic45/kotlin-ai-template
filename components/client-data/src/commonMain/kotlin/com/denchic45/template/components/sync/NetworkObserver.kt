/*
 * @component: offline-sync
 * @module: components:client-data
 * @targets: common, android, jvm, ios
 * @requires: kotlinx-coroutines-core
 * @dependsOn: none
 * @docs: components/docs/offline-sync.md
 */
package com.denchic45.template.components.sync

import kotlinx.coroutines.flow.StateFlow

enum class NetworkStatus {
    CONNECTED,
    DISCONNECTED
}

interface NetworkObserver {
    val status: StateFlow<NetworkStatus>
    val isConnected: Boolean
        get() = status.value == NetworkStatus.CONNECTED
}
