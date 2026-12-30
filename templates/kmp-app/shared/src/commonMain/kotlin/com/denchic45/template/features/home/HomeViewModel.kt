package com.denchic45.template.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import arrow.core.left
import com.denchic45.template.core.presentation.error.Failure
import com.denchic45.template.core.presentation.handlers.ErrorHandler
import com.denchic45.template.core.presentation.handlers.EventHandler
import com.denchic45.template.core.presentation.handlers.LoadingMode
import com.denchic45.template.core.presentation.handlers.RefreshHandler
import com.denchic45.template.core.presentation.handlers.UIEvent
import com.denchic45.template.core.presentation.model.UiText
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.home_toast_hello
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val counter: Int = 0,
    val isRefreshing: Boolean = false
)

class HomeViewModel(
    private val eventHandler: EventHandler,
    private val errorHandler: ErrorHandler,
    private val refreshHandler: RefreshHandler
) : ViewModel(), ErrorHandler by errorHandler, RefreshHandler by refreshHandler {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    fun onShowSnackbarClick() {
        viewModelScope.launch {
            eventHandler.sendEvent(UIEvent.Snackbar(UiText.Resource(Res.string.home_toast_hello)))
        }
    }

    fun onRefreshClick() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            delay(300)
            _uiState.update { it.copy(counter = it.counter + 1, isRefreshing = false) }
        }
    }

    fun onSimulateErrorClick() {
        launchSafe(loadingMode = LoadingMode.None) {
            Failure.Unknown("Simulated error").left()
        }
    }
}
