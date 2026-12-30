/*
 * @component: platform-ui-utils
 * @module: components:compose
 * @targets: common, android, jvm, ios
 * @requires: compose-foundation, androidx-lifecycle-runtime-compose, kotlinx-coroutines-core
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.compose.platform

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.time.Clock

@Composable
expect fun SystemUiSync(interactor: SystemUiInteractor)

class SystemUiInteractor(private val throttleIntervalMs: Long = 100L) {
    private val _state = MutableStateFlow(false)
    val state: StateFlow<Boolean> = _state.asStateFlow()

    private var lastExecutionTime = 0L

    fun update(isDarkIcons: Boolean) {
        val currentTime = Clock.System.now().toEpochMilliseconds()
        if (currentTime - lastExecutionTime >= throttleIntervalMs) {
            lastExecutionTime = currentTime
            _state.value = isDarkIcons
        }
    }

    fun reset() {
        update(true)
    }
}

@Composable
fun BindSystemAppearance(isDarkIcons: Boolean) {
    val interactor = LocalSystemUiInteractor.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDarkTheme = isSystemInDarkTheme()

    DisposableEffect(lifecycleOwner, isDarkIcons) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> interactor.update(isDarkIcons)
                Lifecycle.Event.ON_DESTROY -> interactor.update(!isDarkTheme)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

val LocalSystemUiInteractor = staticCompositionLocalOf<SystemUiInteractor> {
    error("LocalSystemUiInteractor not provided")
}
