package com.denchic45.template.components.backend.jobs

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class PeriodicJobRunnerTest {

    @Test
    fun runsPeriodicallyAndStopsCleanly() = runBlocking {
        val runs = AtomicInteger(0)
        val runner = PeriodicJobRunner(
            name = "counter",
            interval = 25.milliseconds,
            initialDelay = Duration.ZERO,
        ) {
            runs.incrementAndGet()
        }

        assertFalse(runner.isRunning)
        runner.start()
        assertTrue(runner.isRunning)
        delay(90.milliseconds)
        runner.stopAndJoin()
        assertFalse(runner.isRunning)

        val afterStop = runs.get()
        assertTrue(afterStop >= 2, "Expected at least 2 runs, got $afterStop")
        delay(60.milliseconds)
        assertEquals(afterStop, runs.get())
    }

    @Test
    fun survivesExceptionsWithoutStoppingLoop() = runBlocking {
        val attempts = AtomicInteger(0)
        val errors = AtomicInteger(0)

        val runner = PeriodicJobRunner(
            name = "flaky",
            interval = 20.milliseconds,
            initialDelay = Duration.ZERO,
            onError = { errors.incrementAndGet() },
        ) {
            if (attempts.incrementAndGet() == 1) {
                error("transient failure")
            }
        }

        runner.start()
        delay(80.milliseconds)
        runner.stopAndJoin()

        assertEquals(1, errors.get())
        assertTrue(attempts.get() >= 2, "Expected loop to continue after failure, got ${attempts.get()}")
    }

    @Test
    fun startIsIdempotent() = runBlocking {
        val runs = AtomicInteger(0)
        val runner = PeriodicJobRunner(
            name = "idempotent",
            interval = 40.milliseconds,
            initialDelay = Duration.ZERO,
        ) {
            runs.incrementAndGet()
        }

        runner.start()
        runner.start()
        delay(20.milliseconds)
        runner.stopAndJoin()

        assertEquals(1, runs.get())
    }
}
