/*
 * @component: offline-sync
 * @module: components:client-data
 * @targets: jvm
 * @requires: kotlinx-coroutines-core
 * @dependsOn: offline-sync
 * @docs: components/docs/offline-sync.md
 */
package com.denchic45.template.components.sync

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.InetSocketAddress
import java.net.Socket

class DesktopNetworkObserver(
    scope: CoroutineScope,
    private val probeHost: String = "1.1.1.1",
    private val probePort: Int = 53,
    private val pollIntervalMs: Long = 4_000L
) : NetworkObserver {

    private val _status = MutableStateFlow(NetworkStatus.CONNECTED)
    override val status: StateFlow<NetworkStatus> = _status.asStateFlow()

    init {
        scope.launch {
            while (isActive) {
                _status.value = if (isHostReachable()) {
                    NetworkStatus.CONNECTED
                } else {
                    NetworkStatus.DISCONNECTED
                }
                delay(pollIntervalMs)
            }
        }
    }

    private fun isHostReachable(): Boolean = try {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(probeHost, probePort), 1_500)
            true
        }
    } catch (_: Exception) {
        false
    }
}
