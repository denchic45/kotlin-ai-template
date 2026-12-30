package com.denchic45.template.core.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.core.ui.navigation.Auth
import com.denchic45.template.core.ui.navigation.Home
import com.denchic45.template.core.ui.navigation.NoteEditor
import com.denchic45.template.core.ui.navigation.router.Router
import com.denchic45.template.core.ui.navigation.router.pop
import com.denchic45.template.core.ui.navigation.router.push
import com.denchic45.template.data.service.AuthService
import com.denchic45.template.data.storage.AppSettingsStorage
import com.denchic45.template.data.storage.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlin.uuid.Uuid

class MainViewModel(
    authService: AuthService,
    private val router: Router,
    private val appSettingsStorage: AppSettingsStorage
) : ViewModel() {

    val isAuthorized: StateFlow<Boolean?> = authService.isAuthorized
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val navigationState = router.state

    private val pendingNoteId = MutableStateFlow<NoteId?>(null)

    val themeMode = appSettingsStorage.settings
        .map { it.themeMode }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ThemeMode.SYSTEM
        )

    init {
        isAuthorized.filterNotNull()
            .distinctUntilChanged()
            .onEach { authorized ->
                router.setRoot(if (authorized) Home else Auth)
            }.launchIn(viewModelScope)

        combine(
            isAuthorized.filterNotNull(),
            pendingNoteId
        ) { authorized, noteId ->
            authorized to noteId
        }
            .onEach { (authorized, noteId) ->
                if (authorized && noteId != null) {
                    pendingNoteId.value = null
                    router.push(NoteEditor(noteId))
                }
            }
            .launchIn(viewModelScope)
    }

    fun onOpenNoteFromNotification(noteId: NoteId) {
        pendingNoteId.value = noteId
    }

    fun onOpenNoteFromNotification(rawNoteId: String) {
        val uuid = Uuid.parseOrNull(rawNoteId) ?: return
        onOpenNoteFromNotification(NoteId(uuid))
    }

    fun onBack() {
        router.pop()
    }
}
