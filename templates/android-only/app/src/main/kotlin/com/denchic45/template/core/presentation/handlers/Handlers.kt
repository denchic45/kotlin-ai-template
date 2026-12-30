package com.denchic45.template.core.presentation.handlers

import com.denchic45.template.R
import com.denchic45.template.core.presentation.error.ActionErrorDisplayType
import com.denchic45.template.core.presentation.error.UiError
import com.denchic45.template.core.presentation.model.UiImage
import com.denchic45.template.core.presentation.model.UiText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

sealed interface LoadingState {
    data object Overlay : LoadingState
    data class Dialog(val title: UiText = UiText.Resource(R.string.common_loading_long_msg)) : LoadingState
}

interface LoadingHandler {
    val loading: StateFlow<LoadingState?>
    fun showLoading(state: LoadingState = LoadingState.Overlay)
    fun showDelayedLoading(coroutineScope: CoroutineScope, state: LoadingState = LoadingState.Dialog())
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

private enum class RefreshTrigger { Initial, PullToRefresh, Retry }

interface RefreshHandler {
    val isRefreshing: StateFlow<Boolean>
    val isRetrying: StateFlow<Boolean>
    fun onRefresh()
    fun onRetry()
    fun <T> Flow<T>.bindToRefresh(): Flow<T>
}

class RefreshHandlerImpl : RefreshHandler {
    private val _updateTrigger = Channel<RefreshTrigger>(Channel.CONFLATED)
    private val _isRefreshing = MutableStateFlow(false)
    override val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()
    private val _isRetrying = MutableStateFlow(false)
    override val isRetrying: StateFlow<Boolean> = _isRetrying.asStateFlow()

    override fun onRefresh() {
        _isRefreshing.value = true
        _updateTrigger.trySend(RefreshTrigger.PullToRefresh)
    }

    override fun onRetry() {
        _isRetrying.value = true
        _updateTrigger.trySend(RefreshTrigger.Retry)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun <T> Flow<T>.bindToRefresh(): Flow<T> = _updateTrigger.receiveAsFlow()
        .onStart { emit(RefreshTrigger.Initial) }
        .flatMapLatest { this }
        .onEach {
            _isRefreshing.value = false
            _isRetrying.value = false
        }
        .catch { error ->
            _isRefreshing.value = false
            _isRetrying.value = false
            throw error
        }
}

enum class ToastDuration { SHORT, LONG }

class EventHandler {
    private val _events = Channel<UIEvent>(Channel.BUFFERED)
    val events: Flow<UIEvent> = _events.receiveAsFlow()

    suspend fun handleUiError(uiError: UiError, onRetry: (() -> Unit)? = null) {
        val action = onRetry?.let { UIEvent.Action(UiText.Resource(R.string.common_action_retry), it) }
        val event = when (uiError.actionDisplayType) {
            is ActionErrorDisplayType.Dialog -> UIEvent.AlertMessage(
                title = uiError.title,
                text = uiError.message,
                icon = uiError.icon,
                confirmAction = action ?: UIEvent.Action.DEFAULT_CONFIRM_ACTION
            )
            is ActionErrorDisplayType.Snackbar -> UIEvent.Snackbar(
                message = uiError.message,
                action = action
            )
        }
        _events.send(event)
    }

    suspend fun sendEvent(event: UIEvent) {
        _events.send(event)
    }
}

sealed interface UIEvent {
    data class AlertMessage(
        val title: UiText,
        val text: UiText? = null,
        val icon: UiImage? = null,
        val confirmAction: Action = Action.DEFAULT_CONFIRM_ACTION,
        val dismissAction: Action? = if (confirmAction != Action.DEFAULT_CONFIRM_ACTION) {
            Action(UiText.Resource(R.string.common_action_cancel)) {}
        } else null
    ) : UIEvent

    data class Action(val label: UiText, val onClick: () -> Unit) {
        companion object {
            val DEFAULT_CONFIRM_ACTION = Action(UiText.Resource(R.string.common_action_ok)) {}
        }
    }

    data class Toast(val message: UiText, val duration: ToastDuration = ToastDuration.SHORT) : UIEvent
    data class Snackbar(val message: UiText, val action: Action? = null) : UIEvent
}
