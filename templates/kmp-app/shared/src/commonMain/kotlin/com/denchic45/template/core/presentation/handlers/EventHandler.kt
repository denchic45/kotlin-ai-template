package com.denchic45.template.core.presentation.handlers

import com.denchic45.template.core.presentation.error.ActionErrorDisplayType
import com.denchic45.template.core.presentation.error.UiError
import com.denchic45.template.core.presentation.model.UiImage
import com.denchic45.template.core.presentation.model.UiText
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_action_cancel
import com.denchic45.template.resources.common_action_ok
import com.denchic45.template.resources.common_action_retry
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

class EventHandler {
    private val _events = Channel<UIEvent>(Channel.BUFFERED)
    val events: Flow<UIEvent> = _events.receiveAsFlow()

    suspend fun handleUiError(uiError: UiError, onRetry: (() -> Unit)? = null) {
        val action = onRetry?.let { UIEvent.Action(UiText.Resource(Res.string.common_action_retry), it) }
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
            Action(UiText.Resource(Res.string.common_action_cancel)) {}
        } else null
    ) : UIEvent

    data class Action(val label: UiText, val onClick: () -> Unit) {
        companion object {
            val DEFAULT_CONFIRM_ACTION = Action(UiText.Resource(Res.string.common_action_ok)) {}
        }
    }

    data class Snackbar(val message: UiText, val action: Action? = null) : UIEvent
}
