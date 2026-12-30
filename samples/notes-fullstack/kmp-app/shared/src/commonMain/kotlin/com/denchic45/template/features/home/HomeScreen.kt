package com.denchic45.template.features.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.denchic45.template.api.note.model.NoteContext
import com.denchic45.template.api.note.model.NoteFilter
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.api.note.model.NoteResponse
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.api.tag.model.TagResponse
import com.denchic45.template.core.paginator.PageState
import com.denchic45.template.core.paginator.Paginator
import com.denchic45.template.core.paginator.PaginatorEffect
import com.denchic45.template.core.paginator.shouldShowAppend
import com.denchic45.template.core.paginator.shouldShowPrepend
import com.denchic45.template.core.ui.components.AppPullToRefreshBox
import com.denchic45.template.core.ui.components.EmptyContent
import com.denchic45.template.data.model.NoteAttachment
import com.denchic45.template.features.projects.ContextPickerSheet
import com.denchic45.template.features.tags.TagPickerSheet
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_action_back
import com.denchic45.template.resources.common_nav_projects
import com.denchic45.template.resources.common_nav_tags
import com.denchic45.template.resources.context_picker_all_notes
import com.denchic45.template.resources.context_picker_archive
import com.denchic45.template.resources.context_picker_inbox
import com.denchic45.template.resources.context_picker_trash
import com.denchic45.template.resources.home_action_clear_context
import com.denchic45.template.resources.home_action_clear_reminder
import com.denchic45.template.resources.home_action_create_note
import com.denchic45.template.resources.home_action_remove_tag
import com.denchic45.template.resources.home_action_select_context
import com.denchic45.template.resources.home_action_select_tags
import com.denchic45.template.resources.home_action_sort
import com.denchic45.template.resources.home_empty_description
import com.denchic45.template.resources.home_empty_not_found_description
import com.denchic45.template.resources.home_empty_not_found_title
import com.denchic45.template.resources.home_empty_title
import com.denchic45.template.resources.home_filter_has_reminder
import com.denchic45.template.resources.home_filter_reminders
import com.denchic45.template.resources.home_search_placeholder
import com.denchic45.template.resources.home_search_results_placeholder
import com.denchic45.template.resources.ic_archive
import com.denchic45.template.resources.ic_arrow_back
import com.denchic45.template.resources.ic_close
import com.denchic45.template.resources.ic_delete
import com.denchic45.template.resources.ic_edit
import com.denchic45.template.resources.ic_folder
import com.denchic45.template.resources.ic_inbox
import com.denchic45.template.resources.ic_label
import com.denchic45.template.resources.ic_list_alt
import com.denchic45.template.resources.ic_menu
import com.denchic45.template.resources.ic_notes
import com.denchic45.template.resources.ic_reminder
import com.denchic45.template.resources.ic_search
import com.denchic45.template.resources.ic_sort
import com.denchic45.template.resources.notes_section_others
import com.denchic45.template.resources.notes_section_pinned
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val paginator by viewModel.paginator.collectAsState()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            HomeDrawerContent(
                user = uiState.user,
                onSettingsClick = {
                    scope.launch { drawerState.close() }
                    viewModel.onSettingsClick()
                }
            )
        }
    ) {
        Scaffold(
            topBar = {
                HomeTopBar(
                    isSearchExpanded = uiState.isSearchExpanded,
                    filter = uiState.filter,
                    notes = uiState.searchNotes,
                    tagsById = uiState.tagsById,
                    attachmentsByNoteId = uiState.attachmentsByNoteId,
                    isLoading = uiState.isSearching,
                    onSearchQueryChange = viewModel::onSearchQueryChange,
                    onSearchSubmit = viewModel::onSearchSubmit,
                    onSearchExpandToggle = viewModel::onSearchExpandToggle,
                    onContextClick = viewModel::onSelectContextClick,
                    onTagsClick = viewModel::onSelectTagsClick,
                    onReminderToggle = viewModel::onToggleReminderOnly,
                    onNoteClick = viewModel::onNoteClick,
                    onMenuClick = { scope.launch { drawerState.open() } }
                )
            },
            bottomBar = {
                HomeBottomToolbar(
                    onContextClick = viewModel::onSelectContextClick,
                    onReminderToggle = viewModel::onToggleReminderOnly,
                    onTagsClick = viewModel::onSelectTagsClick,
                    onCreateClick = viewModel::onCreateNoteClick,
                    isReminderFilterActive = uiState.filter.hasReminderOnly
                )
            }
        ) { paddingValues ->
            AppPullToRefreshBox(
                refreshHandler = viewModel,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                NotesGrid(
                    filter = uiState.filter,
                    selectedTags = uiState.selectedTags,
                    tagsById = uiState.tagsById,
                    attachmentsByNoteId = uiState.attachmentsByNoteId,
                    isLoading = uiState.isLoading,
                    pinnedNotes = uiState.pinnedNotes,
                    otherNotes = uiState.otherNotes,
                    onContextClick = viewModel::onSelectContextClick,
                    onClearContext = viewModel::onClearContext,
                    onClearReminder = viewModel::onToggleReminderOnly,
                    onTagsClick = viewModel::onSelectTagsClick,
                    onRemoveTag = viewModel::onRemoveTag,
                    onNoteClick = viewModel::onNoteClick,
                    paginator = paginator,
                    appendState = uiState.appendState,
                    prependState = uiState.prependState
                )
            }

            // Internal Pickers
            uiState.activePicker?.let { picker ->
                when (picker) {
                    is HomePicker.Context -> Unit

                    is HomePicker.Tags -> Unit
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTopBar(
    isSearchExpanded: Boolean,
    filter: NoteFilter,
    notes: List<NoteResponse>,
    tagsById: Map<TagId, TagResponse>,
    attachmentsByNoteId: Map<NoteId, List<NoteAttachment>>,
    isLoading: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onSearchExpandToggle: (Boolean) -> Unit,
    onContextClick: () -> Unit,
    onTagsClick: () -> Unit,
    onReminderToggle: () -> Unit,
    onNoteClick: (NoteId) -> Unit,
    onMenuClick: () -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val horizontalPadding by animateDpAsState(if (isSearchExpanded) 0.dp else 16.dp)
    val verticalPadding by animateDpAsState(if (isSearchExpanded) 0.dp else 8.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = horizontalPadding,
                vertical = verticalPadding
            ),
        contentAlignment = Alignment.Center
    ) {
        SearchBar(
            inputField = {
                SearchBarDefaults.InputField(
                    query = filter.searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onSearch = {
                        onSearchSubmit()
                        keyboardController?.hide()
                    },
                    expanded = isSearchExpanded,
                    onExpandedChange = onSearchExpandToggle,
                    placeholder = { Text(stringResource(Res.string.home_search_placeholder)) },
                    leadingIcon = {
                        IconButton(
                            onClick = if (isSearchExpanded) {
                                { onSearchExpandToggle(false) }
                            } else onMenuClick
                        ) {
                            Icon(
                                painterResource(if (isSearchExpanded) Res.drawable.ic_arrow_back else Res.drawable.ic_menu),
                                contentDescription = if (isSearchExpanded) {
                                    stringResource(Res.string.common_action_back)
                                } else null
                            )
                        }
                    },
                    trailingIcon = {
                        if (isSearchExpanded) {
                            if (filter.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(
                                        painterResource(Res.drawable.ic_close),
                                        contentDescription = null
                                    )
                                }
                            }
                        } else {
                            IconButton(onClick = { onSearchExpandToggle(true) }) {
                                Icon(
                                    painterResource(Res.drawable.ic_search),
                                    contentDescription = stringResource(Res.string.home_search_placeholder)
                                )
                            }
                        }
                    }
                )
            },
            expanded = isSearchExpanded,
            onExpandedChange = onSearchExpandToggle,
            modifier = Modifier.fillMaxWidth(),
            content = {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = filter.context is NoteContext.Project,
                                onClick = onContextClick,
                                label = { Text(stringResource(Res.string.common_nav_projects)) }
                            )
                            FilterChip(
                                selected = filter.selectedTagIds.isNotEmpty(),
                                onClick = onTagsClick,
                                label = { Text(stringResource(Res.string.common_nav_tags)) }
                            )
                            FilterChip(
                                selected = filter.hasReminderOnly,
                                onClick = onReminderToggle,
                                label = { Text(stringResource(Res.string.home_filter_reminders)) }
                            )
                        }

                        Box(
                            modifier = Modifier.size(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = isLoading && filter.searchQuery.isNotBlank(),
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(notes, key = { it.id.value }) { note ->
                                NoteCard(
                                    note = note,
                                    tags = note.tagIds.mapNotNull { tagsById[it] },
                        attachments = attachmentsByNoteId[note.id].orEmpty(),
                                    onClick = { onNoteClick(note.id) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }

                        when {
                            filter.searchQuery.isBlank() -> {
                                EmptyContent(
                                    modifier = Modifier.fillMaxSize(),
                                    iconPainter = painterResource(Res.drawable.ic_search),
                                    iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    title = { Text(stringResource(Res.string.home_search_placeholder)) },
                                    description = { Text(stringResource(Res.string.home_search_results_placeholder)) }
                                )
                            }

                            notes.isEmpty() && !isLoading -> {
                                EmptyContent(
                                    modifier = Modifier.fillMaxSize(),
                                    iconPainter = painterResource(Res.drawable.ic_search),
                                    iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    title = { Text(stringResource(Res.string.home_empty_not_found_title)) },
                                    description = { Text(stringResource(Res.string.home_empty_not_found_description)) }
                                )
                            }
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun ActiveFiltersRow(
    filter: NoteFilter,
    selectedTags: List<TagResponse>,
    onContextClick: () -> Unit,
    onClearContext: () -> Unit,
    onClearReminder: () -> Unit,
    onTagsClick: () -> Unit,
    onRemoveTag: (TagId) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (filter.context != NoteContext.All) {
            item(key = "context") {
                val contextLabel = when (val context = filter.context) {
                    NoteContext.Inbox -> stringResource(Res.string.context_picker_inbox)
                    NoteContext.All -> stringResource(Res.string.context_picker_all_notes)
                    NoteContext.Archive -> stringResource(Res.string.context_picker_archive)
                    NoteContext.Trash -> stringResource(Res.string.context_picker_trash)
                    is NoteContext.Project -> context.name
                }
                val contextIcon = when (filter.context) {
                    NoteContext.Inbox -> Res.drawable.ic_inbox
                    NoteContext.All -> Res.drawable.ic_notes
                    is NoteContext.Project -> Res.drawable.ic_folder
                    NoteContext.Archive -> Res.drawable.ic_archive
                    NoteContext.Trash -> Res.drawable.ic_delete
                }
                InputChip(
                    selected = true,
                    onClick = onContextClick,
                    label = { Text(contextLabel) },
                    leadingIcon = {
                        Icon(painterResource(contextIcon), null, Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_close),
                            contentDescription = stringResource(Res.string.home_action_clear_context),
                            modifier = Modifier
                                .size(18.dp)
                                .clickable(onClick = onClearContext)
                        )
                    },
                    modifier = Modifier.animateItem()
                )
            }
        }

        if (filter.hasReminderOnly) {
            item(key = "reminder") {
                InputChip(
                    selected = true,
                    onClick = {},
                    label = { Text(stringResource(Res.string.home_filter_has_reminder)) },
                    leadingIcon = {
                        Icon(painterResource(Res.drawable.ic_reminder), null, Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_close),
                            contentDescription = stringResource(Res.string.home_action_clear_reminder),
                            modifier = Modifier
                                .size(18.dp)
                                .clickable(onClick = onClearReminder)
                        )
                    },
                    modifier = Modifier.animateItem()
                )
            }
        }

        items(selectedTags, key = { "tag_${it.id.value}" }) { tag ->
            InputChip(
                selected = true,
                onClick = onTagsClick,
                label = { Text(tag.name) },
                leadingIcon = {
                    Icon(painterResource(Res.drawable.ic_label), null, Modifier.size(18.dp))
                },
                trailingIcon = {
                    Icon(
                        painter = painterResource(Res.drawable.ic_close),
                        contentDescription = stringResource(Res.string.home_action_remove_tag),
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onRemoveTag(tag.id) }
                    )
                },
                modifier = Modifier.animateItem()
            )
        }
    }
}

@Composable
private fun NotesGrid(
    filter: NoteFilter,
    selectedTags: List<TagResponse>,
    tagsById: Map<TagId, TagResponse>,
    attachmentsByNoteId: Map<NoteId, List<NoteAttachment>>,
    isLoading: Boolean,
    pinnedNotes: List<NoteResponse>,
    otherNotes: List<NoteResponse>,
    onContextClick: () -> Unit,
    onClearContext: () -> Unit,
    onClearReminder: () -> Unit,
    onTagsClick: () -> Unit,
    onRemoveTag: (TagId) -> Unit,
    onNoteClick: (NoteId) -> Unit,
    paginator: Paginator<NoteResponse>,
    appendState: PageState,
    prependState: PageState
) {
    val gridState = rememberLazyGridState()

    PaginatorEffect(
        state = gridState,
        paginator = paginator
    )

    val showPrepend = gridState.shouldShowPrepend(prependState)
    val showAppend = gridState.shouldShowAppend(appendState)

    val isEmpty = !isLoading && pinnedNotes.isEmpty() && otherNotes.isEmpty()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (filter.hasActiveFilters) {
                item(key = "active_filters", span = { GridItemSpan(maxLineSpan) }) {
                    ActiveFiltersRow(
                        filter = filter,
                        selectedTags = selectedTags,
                        onContextClick = onContextClick,
                        onClearContext = onClearContext,
                        onClearReminder = onClearReminder,
                        onTagsClick = onTagsClick,
                        onRemoveTag = onRemoveTag,
                        modifier = Modifier.animateItem()
                    )
                }
            }

            if (showPrepend) {
                item(key = "prepend_loader", span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(24.dp))
                    }
                }
            }

            if (pinnedNotes.isNotEmpty()) {
                item(key = "pinned_header", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = stringResource(Res.string.notes_section_pinned).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .animateItem()
                            .padding(bottom = 8.dp)
                    )
                }
                items(pinnedNotes, key = { it.id.value }) { note ->
                    NoteCard(
                        note = note,
                        tags = note.tagIds.mapNotNull { tagsById[it] },
                        attachments = attachmentsByNoteId[note.id].orEmpty(),
                        onClick = { onNoteClick(note.id) },
                        modifier = Modifier.animateItem()
                    )
                }

                if (otherNotes.isNotEmpty()) {
                    item(key = "others_header", span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(Res.string.notes_section_others).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier
                                .animateItem()
                                .padding(top = 16.dp, bottom = 8.dp)
                        )
                    }
                }
            }

            items(otherNotes, key = { it.id.value }) { note ->
                NoteCard(
                    note = note,
                    tags = note.tagIds.mapNotNull { tagsById[it] },
                        attachments = attachmentsByNoteId[note.id].orEmpty(),
                    onClick = { onNoteClick(note.id) },
                    modifier = Modifier.animateItem()
                )
            }

            if (showAppend) {
                item(key = "append_loader", span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(24.dp))
                    }
                }
            }
        }

        if (isEmpty) {
            EmptyContent(
                modifier = Modifier.fillMaxSize(),
                iconPainter = painterResource(
                    if (filter.hasActiveFilters || filter.searchQuery.isNotBlank()) {
                        Res.drawable.ic_search
                    } else {
                        Res.drawable.ic_notes
                    }
                ),
                title = {
                    Text(
                        if (filter.hasActiveFilters || filter.searchQuery.isNotBlank()) {
                            stringResource(Res.string.home_empty_not_found_title)
                        } else {
                            stringResource(Res.string.home_empty_title)
                        }
                    )
                },
                description = {
                    Text(
                        if (filter.hasActiveFilters || filter.searchQuery.isNotBlank()) {
                            stringResource(Res.string.home_empty_not_found_description)
                        } else {
                            stringResource(Res.string.home_empty_description)
                        }
                    )
                }
            )
        }
    }
}

@Composable
private fun HomeBottomToolbar(
    onContextClick: () -> Unit,
    onReminderToggle: () -> Unit,
    onTagsClick: () -> Unit,
    onCreateClick: () -> Unit,
    isReminderFilterActive: Boolean
) {
    BottomAppBar(
        actions = {
            IconButton(onClick = onContextClick) {
                Icon(painterResource(Res.drawable.ic_list_alt), contentDescription = stringResource(Res.string.home_action_select_context))
            }
            IconButton(onClick = onReminderToggle) {
                Icon(
                    painterResource(Res.drawable.ic_reminder),
                    contentDescription = stringResource(Res.string.home_filter_reminders),
                    tint = if (isReminderFilterActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onTagsClick) {
                Icon(painterResource(Res.drawable.ic_label), contentDescription = stringResource(Res.string.home_action_select_tags))
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateClick,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(painterResource(Res.drawable.ic_edit), contentDescription = stringResource(Res.string.home_action_create_note))
            }
        }
    )
}
