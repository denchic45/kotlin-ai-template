package com.denchic45.template.core.presentation.handlers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.denchic45.template.core.presentation.error.Failure
import com.denchic45.template.core.presentation.error.RequestResult
import com.denchic45.template.core.presentation.error.UiError
import com.denchic45.template.core.presentation.error.toUiError
import com.denchic45.template.core.util.ErrorLogger
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

interface ErrorHandler {
    context(viewModel: ViewModel)
    fun launchSafe(
        loadingMode: LoadingMode = LoadingMode.Delayed(),
        failureMapper: ((Failure) -> UiError?)? = null,
        handler: (suspend (UiError) -> Boolean)? = null,
        block: suspend () -> RequestResult<*>
    ): Job
}

class ErrorHandlerImpl(
    private val eventHandler: EventHandler,
    private val loadingHandler: LoadingHandler
) : ErrorHandler {

    context(viewModel: ViewModel)
    override fun launchSafe(
        loadingMode: LoadingMode,
        failureMapper: ((Failure) -> UiError?)?,
        handler: (suspend (UiError) -> Boolean)?,
        block: suspend () -> RequestResult<*>
    ): Job = viewModel.viewModelScope.launch {
        when (loadingMode) {
            is LoadingMode.Instant -> loadingHandler.showLoading(loadingMode.state)
            is LoadingMode.Delayed -> loadingHandler.showDelayedLoading(this, loadingMode.state)
            LoadingMode.None -> Unit
        }

        block().onLeft { failure ->
            ErrorLogger.e { "Unhandled failure in ${viewModel::class.simpleName}: $failure" }
            val uiError = failure.toUiError(localHandler = failureMapper)
            val handled = handler?.invoke(uiError) == true
            if (!handled) {
                eventHandler.handleUiError(
                    uiError = uiError,
                    onRetry = { launchSafe(loadingMode, failureMapper, handler, block) }
                )
            }
        }

        if (loadingMode !is LoadingMode.None) {
            loadingHandler.hideLoading()
        }
    }
}

sealed interface LoadingMode {
    data object None : LoadingMode
    data class Instant(val state: LoadingState = LoadingState.Overlay) : LoadingMode
    data class Delayed(val state: LoadingState = LoadingState.Dialog()) : LoadingMode
}
