package com.denchic45.template.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.denchic45.template.api.note.model.NoteContext
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.api.note.model.NoteResponse
import com.denchic45.template.api.profile.UserApi
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.api.tag.model.TagResponse
import com.denchic45.template.core.network.safeFetch
import com.denchic45.template.core.paginator.PageState
import com.denchic45.template.core.paginator.Paginator
import com.denchic45.template.core.paginator.PaginatorUIState
import com.denchic45.template.core.presentation.handlers.ErrorHandler
import com.denchic45.template.core.presentation.handlers.RefreshHandler
import com.denchic45.template.core.resource.getValueOrNull
import com.denchic45.template.core.resource.stateInCacheableResource
import com.denchic45.template.core.ui.navigation.ContextPickerModal
import com.denchic45.template.core.ui.navigation.NoteEditor
import com.denchic45.template.core.ui.navigation.Settings
import com.denchic45.template.core.ui.navigation.TagPickerModal
import com.denchic45.template.core.ui.navigation.router.ContextSelectedResult
import com.denchic45.template.core.ui.navigation.router.Router
import com.denchic45.template.core.ui.navigation.router.TagsSelectedResult
import com.denchic45.template.core.ui.navigation.router.push
import com.denchic45.template.data.repository.NoteAttachmentRepository
import com.denchic45.template.data.repository.NoteRepository
import com.denchic45.template.data.repository.ProjectRepository
import com.denchic45.template.data.repository.TagRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class HomeViewModel(
    private val router: Router,
    private val errorHandler: ErrorHandler,
    private val refreshHandler: RefreshHandler,
    private val noteRepository: NoteRepository,
    private val noteAttachmentRepository: NoteAttachmentRepository,
    private val projectRepository: ProjectRepository,
    private val tagRepository: TagRepository,
    private val userApi: UserApi
) : ViewModel(), ErrorHandler by errorHandler, RefreshHandler by refreshHandler {

    private val _uiState = MutableStateFlow(HomeUiState(isLoading = true))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _tags = tagRepository.findAll()
        .stateInCacheableResource(viewModelScope)

    private val _paginator = MutableStateFlow(noteRepository.findPaged(_uiState.value.filter))
    val paginator: StateFlow<Paginator<NoteResponse>> = _paginator.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    private var isFirstQueryEmission = true

    init {
        _paginator
            .flatMapLatest { it.uiState }
            .onEach { pState ->
                val allNotes = (pState as? PaginatorUIState.Content<NoteResponse>)?.items ?: emptyList()
                val isPaginatorLoading = pState is PaginatorUIState.Loading ||
                        (pState as? PaginatorUIState.Content<*>)?.appendState is PageState.Loading

                val append = (pState as? PaginatorUIState.Content<*>)?.appendState ?: PageState.None
                val prepend = (pState as? PaginatorUIState.Content<*>)?.prependState ?: PageState.None

                _uiState.update { current ->
                    val searchResults = if (current.filter.searchQuery.isBlank()) {
                        emptyList()
                    } else {
                        allNotes
                    }
                    current.copy(
                        notes = allNotes,
                        searchNotes = searchResults,
                        pinnedNotes = allNotes.filter { it.isPinned },
                        otherNotes = allNotes.filter { !it.isPinned },
                        isLoading = isPaginatorLoading,
                        isSearching = if (isPaginatorLoading) current.isSearching else false,
                        appendState = append,
                        prependState = prepend
                    )
                }
            }
            .filter { pState ->
                pState !is PaginatorUIState.Loading &&
                    (pState as? PaginatorUIState.Content<*>)?.appendState !is PageState.Loading
            }
            .bindToRefresh()
            .launchIn(viewModelScope)

        loadNotes(initial = true)
        loadCurrentUser()

        _searchQuery
            .onEach { query ->
                if (isFirstQueryEmission) {
                    isFirstQueryEmission = false
                    return@onEach
                }
                _uiState.update { current ->
                    current.copy(
                        filter = current.filter.copy(searchQuery = query),
                        searchNotes = if (query.isBlank()) emptyList() else current.searchNotes,
                        isSearching = query.isNotBlank()
                    )
                }
            }
            .debounce { query -> if (query.isBlank()) 0L else 300L }
            .distinctUntilChanged()
            .onEach { query ->
                if (query.isBlank() && _uiState.value.notes.isNotEmpty() && !_uiState.value.isSearching) {
                    return@onEach
                }
                loadNotes(initial = true)
            }
            .launchIn(viewModelScope)

        _uiState
            .map { (it.filter.context as? NoteContext.Project)?.id }
            .distinctUntilChanged()
            .flatMapLatest { projectId ->
                if (projectId == null) {
                    emptyFlow()
                } else {
                    projectRepository.observeLocalById(projectId).map { project -> projectId to project }
                }
            }.onEach { (projectId, project) ->
                val currentContext = _uiState.value.filter.context as? NoteContext.Project
                    ?: return@onEach
                if (currentContext.id != projectId) return@onEach

                when {
                    project == null -> {
                        _uiState.update {
                            it.copy(filter = it.filter.copy(context = NoteContext.All))
                        }
                        loadNotes(initial = true)
                    }
                    project.name != currentContext.name -> {
                        _uiState.update {
                            it.copy(
                                filter = it.filter.copy(
                                    context = NoteContext.Project(project.id, project.name)
                                )
                            )
                        }
                    }
                }
            }.launchIn(viewModelScope)

        _tags.onEach { tagsResource ->
                val tagsById = tagsResource.getValueOrNull()?.associateBy { it.id }.orEmpty()
                _uiState.update { current ->
                    current.copy(
                        tagsById = tagsById,
                        selectedTags = current.filter.selectedTagIds.mapNotNull { tagsById[it] }
                    )
                }
            }.launchIn(viewModelScope)

        noteAttachmentRepository.observeAllGroupedByNote()
            .onEach { grouped ->
                _uiState.update { current ->
                    current.copy(attachmentsByNoteId = grouped)
                }
            }
            .launchIn(viewModelScope)
    }

    private fun updateSelectedTags(selectedTagIds: Set<TagId>): List<TagResponse> {
        val tagsById = _tags.value.getValueOrNull()?.associateBy { it.id }.orEmpty()
        return selectedTagIds.mapNotNull { tagsById[it] }
    }

    private fun loadCurrentUser() {
        viewModelScope.launch {
            safeFetch { userApi.getUser() }
                .onRight { response ->
                    _uiState.update { it.copy(user = response.personality) }
                }
        }
    }

    // --- Actions ---

    override fun onRefresh() {
        refreshHandler.onRefresh()
        loadNotes(initial = true)
    }

    override fun onRetry() {
        refreshHandler.onRetry()
        loadNotes(initial = true)
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onSearchSubmit() {
        val query = _searchQuery.value
        _uiState.update { current ->
            current.copy(
                filter = current.filter.copy(searchQuery = query),
                isSearching = query.isNotBlank()
            )
        }
        loadNotes(initial = true)
    }

    fun onSearchExpandToggle(expanded: Boolean) {
        _uiState.update { it.copy(isSearchExpanded = expanded) }
        if (!expanded && _uiState.value.filter.searchQuery.isNotEmpty()) {
            onSearchQueryChange("")
        }
    }

    fun onToggleReminderOnly() {
        _uiState.update { it.copy(filter = it.filter.copy(hasReminderOnly = !it.filter.hasReminderOnly)) }
        loadNotes(initial = true)
    }

    fun onClearContext() {
        _uiState.update { it.copy(filter = it.filter.copy(context = NoteContext.All)) }
        loadNotes(initial = true)
    }

    fun onRemoveTag(tagId: TagId) {
        _uiState.update {
            val newTagIds = it.filter.selectedTagIds - tagId
            it.copy(
                filter = it.filter.copy(selectedTagIds = newTagIds),
                selectedTags = updateSelectedTags(newTagIds)
            )
        }
        loadNotes(initial = true)
    }

    fun onLoadNextPage() {
        loadNotes(initial = false)
    }

    fun onNoteClick(noteId: NoteId) {
        router.push(NoteEditor(noteId))
    }

    fun onCreateNoteClick() {
        router.push(NoteEditor(noteId = null))
    }

    // --- Navigation (Pickers) ---

    fun onSelectContextClick() {
        viewModelScope.launch {
            val destination = ContextPickerModal(initialContext = _uiState.value.filter.context)
            router.push(destination)
            val result = router.receiveResult<ContextSelectedResult>(from = destination)
            if (result != null) {
                _uiState.update { it.copy(filter = it.filter.copy(context = result.context)) }
                loadNotes(initial = true)
            }
        }
    }

    fun onSelectTagsClick() {
        viewModelScope.launch {
            val destination = TagPickerModal(selectedTagIds = _uiState.value.filter.selectedTagIds)
            router.push(destination)
            val result = router.receiveResult<TagsSelectedResult>(from = destination)
            if (result != null) {
                _uiState.update {
                    it.copy(
                        filter = it.filter.copy(selectedTagIds = result.tagIds),
                        selectedTags = updateSelectedTags(result.tagIds)
                    )
                }
                loadNotes(initial = true)
            }
        }
    }

    fun onDismissPicker() {
        _uiState.update { it.copy(activePicker = null) }
    }

    fun onSettingsClick() {
        router.push(Settings)
    }

    private fun loadNotes(initial: Boolean = false) {
        val p = if (initial) {
            noteRepository.findPaged(_uiState.value.filter).also { _paginator.value = it }
        } else {
            _paginator.value
        }

        viewModelScope.launch {
            if (initial) p.restart() else p.loadNext()
        }
    }
}
