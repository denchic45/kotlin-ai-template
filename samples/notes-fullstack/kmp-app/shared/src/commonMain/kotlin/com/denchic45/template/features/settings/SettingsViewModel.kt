package com.denchic45.template.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.denchic45.template.core.notifications.NotificationPermissionManager
import com.denchic45.template.core.notifications.ReminderScheduler
import com.denchic45.template.core.presentation.handlers.EventHandler
import com.denchic45.template.core.presentation.handlers.UIEvent
import com.denchic45.template.core.presentation.model.UiText
import com.denchic45.template.core.ui.navigation.Confirmation
import com.denchic45.template.core.ui.navigation.router.Confirmed
import com.denchic45.template.core.ui.navigation.router.Router
import com.denchic45.template.core.ui.navigation.router.pop
import com.denchic45.template.core.ui.navigation.router.push
import com.denchic45.template.data.database.dao.NoteDao
import com.denchic45.template.data.mapper.toNoteResponses
import com.denchic45.template.data.service.AuthService
import com.denchic45.template.data.storage.AppSettingsStorage
import com.denchic45.template.data.storage.ThemeMode
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_action_cancel
import com.denchic45.template.resources.drawer_logout_dialog_confirm
import com.denchic45.template.resources.drawer_logout_dialog_text
import com.denchic45.template.resources.drawer_logout_dialog_title
import com.denchic45.template.resources.settings_notifications_permission_denied
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val isThemeDialogVisible: Boolean = false,
    val isAboutDialogVisible: Boolean = false
)

class SettingsViewModel(
    private val router: Router,
    private val eventHandler: EventHandler,
    private val appSettingsStorage: AppSettingsStorage,
    private val authService: AuthService,
    private val notificationPermissionManager: NotificationPermissionManager,
    private val reminderScheduler: ReminderScheduler,
    private val noteDao: NoteDao
) : ViewModel() {

    private val _isThemeDialogVisible = MutableStateFlow(false)
    private val _isAboutDialogVisible = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        appSettingsStorage.settings,
        _isThemeDialogVisible,
        _isAboutDialogVisible
    ) { settings, isThemeDialogVisible, isAboutDialogVisible ->
        SettingsUiState(
            themeMode = settings.themeMode,
            notificationsEnabled = settings.notificationsEnabled &&
                notificationPermissionManager.hasPermission(),
            isThemeDialogVisible = isThemeDialogVisible,
            isAboutDialogVisible = isAboutDialogVisible
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    fun onBack() {
        router.pop()
    }

    fun onThemeClick() {
        _isThemeDialogVisible.value = true
    }

    fun onDismissThemeDialog() {
        _isThemeDialogVisible.value = false
    }

    fun onThemeSelect(themeMode: ThemeMode) {
        _isThemeDialogVisible.value = false
        viewModelScope.launch {
            appSettingsStorage.updateSettings { it.copy(themeMode = themeMode) }
        }
    }

    fun onNotificationsToggle(enabled: Boolean) {
        viewModelScope.launch {
            if (!enabled) {
                appSettingsStorage.updateSettings { it.copy(notificationsEnabled = false) }
                reminderScheduler.cancelAll()
                return@launch
            }

            val granted = notificationPermissionManager.requestPermission()
            if (granted) {
                appSettingsStorage.updateSettings { it.copy(notificationsEnabled = true) }
                val notes = noteDao.getActiveWithReminders().toNoteResponses()
                reminderScheduler.rescheduleAll(notes)
            } else {
                appSettingsStorage.updateSettings { it.copy(notificationsEnabled = false) }
                eventHandler.sendEvent(
                    UIEvent.Toast(UiText.Resource(Res.string.settings_notifications_permission_denied))
                )
            }
        }
    }

    fun onAboutClick() {
        _isAboutDialogVisible.value = true
    }

    fun onDismissAboutDialog() {
        _isAboutDialogVisible.value = false
    }

    fun onLogoutClick() {
        viewModelScope.launch {
            val confirmation = Confirmation(
                title = getString(Res.string.drawer_logout_dialog_title),
                text = getString(Res.string.drawer_logout_dialog_text),
                confirmText = getString(Res.string.drawer_logout_dialog_confirm),
                dismissText = getString(Res.string.common_action_cancel),
                isDestructive = true
            )
            router.push(confirmation)
            val result = router.receiveResult<Confirmed>(from = confirmation)
            if (result?.confirmed == true) {
                authService.logout()
            }
        }
    }
}
