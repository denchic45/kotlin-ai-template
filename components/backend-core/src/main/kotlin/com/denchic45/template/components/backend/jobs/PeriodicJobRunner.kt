/*
 * @component: periodic-job-runner
 * @module: components:backend-core
 * @targets: jvm
 * @requires: kotlinx-coroutines-core
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.jobs

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration

/**
 * Lightweight, framework-agnostic runner for idempotent periodic background jobs
 * (e.g., cleaning up expired refresh tokens or orphaned temp files).
 *
 * Exceptions thrown by [task] are forwarded to [onError] so the loop keeps running;
 * [CancellationException] always propagates so [stop] / [stopAndJoin] shut down cleanly.
 */
class PeriodicJobRunner(
    val name: String,
    private val interval: Duration,
    private val initialDelay: Duration = interval,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val onError: (Throwable) -> Unit = {},
    private val task: suspend () -> Unit,
) {
    init {
        require(interval.isPositive()) { "Job interval must be positive, got $interval" }
        require(!initialDelay.isNegative()) { "Initial delay must not be negative, got $initialDelay" }
    }

    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private var job: Job? = null

    val isRunning: Boolean
        get() = job?.isActive == true

    @Synchronized
    fun start() {
        if (isRunning) return
        job = scope.launch {
            if (initialDelay.isPositive()) {
                delay(initialDelay)
            }
            while (isActive) {
                try {
                    task()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    onError(t)
                }
                delay(interval)
            }
        }
    }

    @Synchronized
    fun stop() {
        job?.cancel()
        job = null
    }

    suspend fun stopAndJoin() {
        val current = synchronized(this) {
            val active = job
            job = null
            active
        }
        current?.cancelAndJoin()
    }
}
