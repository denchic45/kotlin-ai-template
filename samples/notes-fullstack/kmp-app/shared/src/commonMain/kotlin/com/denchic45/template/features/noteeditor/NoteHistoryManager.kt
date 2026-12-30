package com.denchic45.template.features.noteeditor

import androidx.compose.ui.text.input.TextFieldValue
import com.denchic45.template.core.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TextSnapshot(
    val title: TextFieldValue,
    val content: TextFieldValue
)

class NoteHistoryManager(
    private val scope: ApplicationScope,
    private val maxHistorySize: Int = 50,
    private val debounceMs: Long = 1000L
) {
    private val undoStack = mutableListOf<TextSnapshot>()
    private val redoStack = mutableListOf<TextSnapshot>()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private var lastSavedSnapshot: TextSnapshot? = null
    private var debounceJob: Job? = null

    // Пунктуация, после которой сохраняем состояние немедленно
    private val forcePushChars = setOf(' ', '\n', '.', ',', '!', '?', ';', ':')

    fun recordChange(title: TextFieldValue, content: TextFieldValue, force: Boolean = false) {
        val newSnapshot = TextSnapshot(title, content)

        // Если текст не изменился (только курсор), не сохраняем в историю
        if (newSnapshot.title.text == lastSavedSnapshot?.title?.text &&
            newSnapshot.content.text == lastSavedSnapshot?.content?.text
        ) {
            return
        }

        debounceJob?.cancel()

        if (force || shouldPushImmediately(lastSavedSnapshot, newSnapshot)) {
            pushToUndo(newSnapshot)
        } else {
            debounceJob = scope.launch {
                delay(debounceMs)
                pushToUndo(newSnapshot)
            }
        }
    }

    private fun shouldPushImmediately(old: TextSnapshot?, new: TextSnapshot): Boolean {
        if (old == null) return true

        // Если удалили много текста сразу
        if (old.content.text.length - new.content.text.length > 5) return true

        // Если ввели спецсимвол (конец слова или предложения)
        val lastChar = new.content.text.lastOrNull()
        if (lastChar in forcePushChars) return true

        val lastTitleChar = new.title.text.lastOrNull()
        if (lastTitleChar in forcePushChars) return true

        return false
    }

    private fun pushToUndo(snapshot: TextSnapshot) {
        val previous = lastSavedSnapshot
        if (previous != null) {
            if (undoStack.lastOrNull() == previous) return
            undoStack.add(previous)
            if (undoStack.size > maxHistorySize) undoStack.removeAt(0)
        }

        lastSavedSnapshot = snapshot
        redoStack.clear() // При новом изменении ветка Redo инвалидируется
        updateAvailability()
    }

    fun undo(currentTitle: TextFieldValue, currentContent: TextFieldValue): TextSnapshot? {
        if (undoStack.isEmpty()) return null

        // Перед отменой сохраняем текущее состояние в Redo
        redoStack.add(TextSnapshot(currentTitle, currentContent))

        val snapshot = undoStack.removeAt(undoStack.lastIndex)
        lastSavedSnapshot = snapshot
        updateAvailability()
        return snapshot
    }

    fun redo(currentTitle: TextFieldValue, currentContent: TextFieldValue): TextSnapshot? {
        if (redoStack.isEmpty()) return null

        undoStack.add(TextSnapshot(currentTitle, currentContent))

        val snapshot = redoStack.removeAt(redoStack.lastIndex)
        lastSavedSnapshot = snapshot
        updateAvailability()
        return snapshot
    }

    fun reset(title: TextFieldValue, content: TextFieldValue) {
        debounceJob?.cancel()
        undoStack.clear()
        redoStack.clear()
        lastSavedSnapshot = TextSnapshot(title, content)
        updateAvailability()
    }

    private fun updateAvailability() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }
}
