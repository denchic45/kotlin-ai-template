package com.denchic45.template.core.presentation.handlers

import com.denchic45.template.core.presentation.model.UiText
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_loading_long_msg
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

sealed interface LoadingState {
    data object Overlay : LoadingState
    data class Dialog(val title: UiText = UiText.Resource(Res.string.common_loading_long_msg)) : LoadingState
    data class Snackbar(val message: UiText) : LoadingState
}

interface LoadingHandler {
    val loading: StateFlow<LoadingState?>
    fun showLoading(state: LoadingState = LoadingState.Overlay)
    fun showDelayedLoading(
        coroutineScope: CoroutineScope,
        state: LoadingState = LoadingState.Dialog()
    )
    fun hideLoading()
}

class LoadingHandlerImpl : LoadingHandler {
    private val _loading = MutableStateFlow<LoadingState?>(null)
    override val loading: StateFlow<LoadingState?> = _loading.asStateFlow()
    private var delayJob: Job? = null

    override fun showLoading(state: LoadingState) {
        delayJob?.cancel()
        _loading.value = state
    }

    override fun showDelayedLoading(coroutineScope: CoroutineScope, state: LoadingState) {
        delayJob?.cancel()
        delayJob = coroutineScope.launch {
            delay(5.seconds)
            _loading.value = state
        }
    }

    override fun hideLoading() {
        delayJob?.cancel()
        delayJob = null
        _loading.value = null
    }
}
