package com.github.inbalboa.baza.presentation.screen

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.inbalboa.baza.MainActivity
import com.github.inbalboa.baza.R
import com.github.inbalboa.baza.data.local.entity.NoteEntity
import com.github.inbalboa.baza.domain.usecase.NoteFilter
import com.github.inbalboa.baza.presentation.component.OverflowMenu
import com.github.inbalboa.baza.presentation.component.dialog.ActionType
import com.github.inbalboa.baza.presentation.component.dialog.FullscreenCreateOptionDialog
import com.github.inbalboa.baza.presentation.component.dialog.OrderSectionDialog
import com.github.inbalboa.baza.presentation.component.dialog.ProgressDialog
import com.github.inbalboa.baza.presentation.component.dialog.RenameTagDialog
import com.github.inbalboa.baza.presentation.component.dialog.TagsDialog
import com.github.inbalboa.baza.presentation.component.dialog.WarningDialog
import com.github.inbalboa.baza.presentation.component.main.AdaptiveNavigationScreen
import com.github.inbalboa.baza.presentation.component.main.AdaptiveNoteCard
import com.github.inbalboa.baza.presentation.component.main.DrawerContent
import com.github.inbalboa.baza.presentation.component.main.SearchButton
import com.github.inbalboa.baza.presentation.component.main.Timeline
import com.github.inbalboa.baza.presentation.component.note.IconButtonWithTooltip
import com.github.inbalboa.baza.presentation.event.DatabaseEvent
import com.github.inbalboa.baza.presentation.event.ListEvent
import com.github.inbalboa.baza.presentation.event.TagEvent
import com.github.inbalboa.baza.presentation.navigation.Screen
import com.github.inbalboa.baza.presentation.state.ListNoteContentDisplayMode
import com.github.inbalboa.baza.presentation.state.maxLines
import com.github.inbalboa.baza.presentation.state.textOverflow
import com.github.inbalboa.baza.presentation.theme.DriveFileRenameOutline
import com.github.inbalboa.baza.presentation.theme.GridView
import com.github.inbalboa.baza.presentation.theme.NewLabel
import com.github.inbalboa.baza.presentation.theme.SortByAlpha
import com.github.inbalboa.baza.presentation.theme.Upload
import com.github.inbalboa.baza.presentation.theme.ViewAgenda
import com.github.inbalboa.baza.presentation.util.Constants
import com.github.inbalboa.baza.presentation.util.SampleNote
import com.github.inbalboa.baza.presentation.util.SharedContent
import com.github.inbalboa.baza.presentation.util.rememberDateTimeFormatter
import com.github.inbalboa.baza.presentation.viewmodel.SharedViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

@Composable
fun MainScreen(
    viewModel: SharedViewModel = hiltViewModel(LocalActivity.current as MainActivity),
    isLargeScreen: Boolean,
    navigateToScreen: (Screen) -> Unit,
    handleIntent: (Intent) -> Unit
) {

    val mainScreenData by viewModel.mainScreenDataStateFlow.collectAsStateWithLifecycle()
    val settings by viewModel.settingsStateFlow.collectAsStateWithLifecycle()
    val tagNoteCountsList by viewModel.tagsFlow.collectAsStateWithLifecycle()
    val favoriteCount by viewModel.favoriteCountFlow.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val dataAction by viewModel.dataActionStateFlow.collectAsStateWithLifecycle()

    val staggeredGridState = rememberLazyStaggeredGridState()
    val navigationDrawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val searchBarState = rememberSearchBarState()
    var filter by rememberSaveable { mutableStateOf<NoteFilter>(NoteFilter.All) }
    val currentTag = (filter as? NoteFilter.Tag)?.name

    var isMultiSelectEnabled by remember { mutableStateOf(false) }
    // Ids, not notes: a note a sync rereads stays selected, and is exported or deleted as it is now
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    fun selectedNotes() = mainScreenData.notes.filter { it.id in selectedIds }

    val isAddNoteFabVisible by remember {
        derivedStateOf {
            // Not currentValue: it stays Expanded until the collapse animation ends
            searchBarState.targetValue != SearchBarValue.Expanded && !isMultiSelectEnabled && !staggeredGridState.isScrollInProgress
        }
    }

    fun initializeNoteSelection() {
        isMultiSelectEnabled = false
        selectedIds = emptySet()
    }

    fun toggleDrawer() {
        scope.launch { navigationDrawerState.apply { if (isClosed) open() else close() } }
    }

    fun createNote() {
        navigateToScreen(Screen.Note(Constants.NEW_NOTE_ID, tag = currentTag, favorited = filter == NoteFilter.Favorites))
    }

    LaunchedEffect(filter) {
        initializeNoteSelection()
        viewModel.onListEvent(ListEvent.Filter(filter))
    }

    fun exitSearch() = viewModel.onListEvent(ListEvent.Search(""))

    // Before the selection's handler, so Back leaves the selection first
    BackHandler(mainScreenData.query.isNotEmpty()) {
        exitSearch()
    }

    BackHandler(isMultiSelectEnabled) {
        initializeNoteSelection()
    }

    var isAddTagsDialogVisible by remember { mutableStateOf(false) }
    var isDeleteDialogVisible by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val resources = LocalResources.current
    // Saved with the screen, so coming back from a note does not show the same error again
    var shownSyncError by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(syncStatus.error) {
        syncStatus.error?.takeIf { it != shownSyncError }?.let {
            Toast.makeText(context, resources.getString(R.string.sync_failed, it), Toast.LENGTH_LONG).show()
        }
        shownSyncError = syncStatus.error
    }
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { folder ->
        if (folder != null) viewModel.onDatabaseEvent(
            DatabaseEvent.ExportFiles(context.applicationContext, selectedNotes(), folder)
        )
    }
    var importUris by rememberSaveable { mutableStateOf(emptyList<Uri>()) }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) {
        importUris = it
    }
    var isCreateOptionDialogVisible by remember { mutableStateOf(false) }

    AdaptiveNavigationScreen(
        isLargeScreen = isLargeScreen,
        drawerState = navigationDrawerState,
        gesturesEnabled = !isMultiSelectEnabled,
        drawerContent = {
            DrawerContent(
                tagNoteCounts = tagNoteCountsList,
                favoriteCount = favoriteCount,
                selected = filter,
                showLock = settings.password.isNotEmpty(),
                onLockClick = {
                    scope.launch { navigationDrawerState.close() }
                    viewModel.authenticated.value = false
                },
                // Closed so the list's pull-to-refresh indicator shows the progress
                onSyncClick = {
                    scope.launch { navigationDrawerState.close() }
                    viewModel.sync()
                },
                navigateTo = { navigateToScreen(it) }
            ) {
                scope.launch { navigationDrawerState.close() }
                filter = it
            }
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = when {
                                mainScreenData.query.isNotEmpty() -> mainScreenData.query
                                currentTag != null -> currentTag
                                filter == NoteFilter.Favorites -> stringResource(R.string.favorites)
                                else -> stringResource(R.string.all_notes)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        if (mainScreenData.query.isNotEmpty()) {
                            IconButton(
                                enabled = !isMultiSelectEnabled,
                                onClick = { exitSearch() }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = stringResource(R.string.navigate_back)
                                )
                            }
                        } else if (!isLargeScreen) {
                            IconButton(
                                enabled = !isMultiSelectEnabled,
                                onClick = { toggleDrawer() }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Menu,
                                    contentDescription = "Open Menu"
                                )
                            }
                        }
                    },
                    actions = {
                        if (filter == NoteFilter.All) SearchButton(
                            searchBarState = searchBarState,
                            query = mainScreenData.query,
                            enabled = !isMultiSelectEnabled
                        )
                        IconButton(onClick = { viewModel.onListEvent(ListEvent.ChangeViewMode) }) {
                            Icon(
                                imageVector = if (!settings.isListView) Icons.Outlined.ViewAgenda else Icons.Outlined.GridView,
                                contentDescription = "View Mode"
                            )
                        }
                        IconButton(onClick = { viewModel.onListEvent(ListEvent.ToggleOrderSection) }) {
                            Icon(
                                imageVector = Icons.Outlined.SortByAlpha,
                                contentDescription = "Sort"
                            )
                        }
                        if (currentTag != null) TagMenu(
                            tag = currentTag,
                            onRename = { name ->
                                scope.launch {
                                    // Filtering by the new name before the notes carry it would show an empty list
                                    viewModel.onTagEvent(TagEvent.Rename(currentTag, name)).join()
                                    if (filter == NoteFilter.Tag(currentTag)) filter = NoteFilter.Tag(name)
                                }
                            },
                            onDelete = {
                                viewModel.onTagEvent(TagEvent.Delete(currentTag))
                                filter = NoteFilter.All
                            }
                        )
                    }
                )
            },
            bottomBar = {
                AnimatedVisibility(
                    visible = isMultiSelectEnabled,
                    enter = slideInVertically { fullHeight -> fullHeight },
                    exit = slideOutVertically { fullHeight -> fullHeight }
                ) {
                    BottomAppBar {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = mainScreenData.notes.isNotEmpty() && mainScreenData.notes.all { it.id in selectedIds },
                                onCheckedChange = { selectedIds = if (it) mainScreenData.notes.mapTo(HashSet()) { note -> note.id!! } else emptySet() }
                            )

                            Text(text = stringResource(R.string.checked))
                            Text(text = selectedNotes().size.toString())
                        }

                        Spacer(Modifier.weight(1f))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButtonWithTooltip(
                                imageVector = Icons.Outlined.Upload,
                                tint = MaterialTheme.colorScheme.primary,
                                contentDescription = stringResource(id = R.string.export),
                                shortCutDescription = stringResource(id = R.string.export)
                            ) {
                                exportPicker.launch(null)
                            }

                            IconButtonWithTooltip(
                                imageVector = Icons.Outlined.NewLabel,
                                tint = MaterialTheme.colorScheme.primary,
                                contentDescription = stringResource(id = R.string.add_tags),
                                shortCutDescription = stringResource(id = R.string.add_tags)
                            ) {
                                isAddTagsDialogVisible = true
                            }

                            IconButtonWithTooltip(
                                imageVector = Icons.Outlined.Delete,
                                tint = MaterialTheme.colorScheme.primary,
                                contentDescription = stringResource(id = R.string.delete),
                                shortCutDescription = stringResource(id = R.string.delete)
                            ) {
                                if (selectedNotes().isNotEmpty()) isDeleteDialogVisible = true
                            }
                        }
                    }
                }
            },
            floatingActionButton = {

                val hapticFeedback = LocalHapticFeedback.current
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (isPressed) 0.9f else 1f,
                    label = "scale"
                )
                val positionX by animateDpAsState(
                    targetValue = if (isAddNoteFabVisible) 0.dp else 72.dp,
                    label = "translationX"
                )

                Surface(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = positionX.toPx()
                        }
                        .combinedClickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = "Create Note",
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                                createNote()
                            },
                            onLongClickLabel = "Action Menu",
                            onLongClick = {
                                isCreateOptionDialogVisible = true
                            }
                        ),
                    shape = FloatingActionButtonDefaults.shape,
                    color = FloatingActionButtonDefaults.containerColor,
                    shadowElevation = 6.dp
                ) {
                    Box(
                        modifier = Modifier.defaultMinSize(56.dp, 56.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Outlined.Add, contentDescription = "Add")
                    }
                }
            }
        ) { innerPadding ->
            val direction = LocalLayoutDirection.current
            val cutOutInsets = WindowInsets.displayCutout.asPaddingValues()

            PullToRefreshBox(
                isRefreshing = syncStatus.running,
                onRefresh = viewModel::sync,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = cutOutInsets.calculateStartPadding(direction),
                        // Below the top bar, which would hide the pull-to-refresh indicator
                        top = innerPadding.calculateTopPadding(),
                        end = cutOutInsets.calculateEndPadding(direction)
                    )
            ) {

                if (mainScreenData.notes.isEmpty()) {
                    return@PullToRefreshBox
                }

                AnimatedVisibility(
                    visible = settings.isListView,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Timeline(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .padding(start = 8.dp),
                        thickness = 2.dp
                    )
                }

                val contentPadding = PaddingValues(
                    start = if (settings.isListView) 5.dp else 16.dp,
                    top = if (settings.isListView) 10.dp else 14.dp,
                    end = 16.dp,
                    bottom = innerPadding.calculateBottomPadding()
                )
                val dateTimeFormatter = rememberDateTimeFormatter()
                LazyVerticalStaggeredGrid(
                    modifier = Modifier.fillMaxSize(),
                    state = staggeredGridState,
                    columns = if (settings.isListView) StaggeredGridCells.Fixed(1)
                    else StaggeredGridCells.Adaptive(160.dp),
                    verticalItemSpacing = 8.dp,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = contentPadding,
                    content = {
                        items(
                            items = mainScreenData.notes,
                            key = { note: NoteEntity -> note.id!! },
                            contentType = { "NoteItem" }
                        ) { note ->
                            AdaptiveNoteCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem(),
                                isListView = settings.isListView,
                                displayedNote = note,
                                dateFormatter = dateTimeFormatter,
                                contentMaxLines = settings.enumContentSize.maxLines,
                                contentTextOverflow = settings.enumOverflowStyle.textOverflow,
                                isRaw = settings.enumDisplayMode == ListNoteContentDisplayMode.RAW,
                                isEditMode = isMultiSelectEnabled,
                                isNoteSelected = note.id in selectedIds,
                                onLongClick = { isMultiSelectEnabled = true },
                                onSelectNote = {
                                    if (isMultiSelectEnabled) {
                                        val id = it.id!!
                                        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
                                    } else {
                                        navigateToScreen(Screen.Note(it.id!!))
                                    }
                                }
                            )
                        }
                    }
                )
            }
        }
    }

    if (mainScreenData.isOrderSectionVisible) {
        OrderSectionDialog(
            noteOrder = mainScreenData.noteOrder,
            onOrderChange = {
                viewModel.onListEvent(ListEvent.Sort(it))
            },
            onDismiss = { viewModel.onListEvent(ListEvent.ToggleOrderSection) }
        )
    }

    if (isCreateOptionDialogVisible) {
        FullscreenCreateOptionDialog(onDismiss = { isCreateOptionDialogVisible = false }) { type ->
            isCreateOptionDialogVisible = false
            when (type) {
                ActionType.CreateNote -> createNote()

                ActionType.ImportFiles -> importPicker.launch(arrayOf("text/*"))

                ActionType.SampleNote -> {
                    navigateToScreen(
                        Screen.Note(
                            id = Constants.NEW_NOTE_ID,
                            sharedContent = Json.encodeToString<SharedContent>(
                                SharedContent(
                                    fileName = resources.getString(R.string.sample_note),
                                    content = SampleNote
                                )
                            )
                        )
                    )
                }
            }
        }
    }

    if (isAddTagsDialogVisible) {
        TagsDialog(
            hint = stringResource(R.string.add_tags),
            selected = emptyList(),
            allTags = tagNoteCountsList.map { it.first },
            onDismissRequest = { isAddTagsDialogVisible = false }
        ) {
            viewModel.onListEvent(ListEvent.AddTags(selectedIds, it))
            initializeNoteSelection()
        }
    }

    if (isDeleteDialogVisible) {
        val notes = selectedNotes()
        WarningDialog(
            message = pluralStringResource(R.plurals.delete_notes_warning, notes.size, notes.size),
            onDismissRequest = { isDeleteDialogVisible = false }
        ) {
            viewModel.onListEvent(ListEvent.DeleteNotes(notes))
            initializeNoteSelection()
        }
    }

    if (importUris.isNotEmpty()) {
        TagsDialog(
            hint = stringResource(R.string.import_files),
            selected = listOfNotNull(currentTag),
            allTags = tagNoteCountsList.map { it.first },
            onDismissRequest = { importUris = emptyList() }
        ) {
            viewModel.onDatabaseEvent(DatabaseEvent.ImportFiles(context.applicationContext, it, importUris))
        }
    }

    ProgressDialog(state = dataAction, onDismissRequest = viewModel::cancelDataAction)

    var receivedIntent by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!receivedIntent) {
            viewModel.intent.value?.let { handleIntent(it) }
            receivedIntent = true
        }
    }
}

@Composable
private fun TagMenu(tag: String, onRename: (String) -> Unit, onDelete: () -> Unit) {
    var isRenameDialogVisible by remember { mutableStateOf(false) }
    var isDeleteDialogVisible by remember { mutableStateOf(false) }

    OverflowMenu(
        Triple(R.string.rename_tag, Icons.Outlined.DriveFileRenameOutline) { isRenameDialogVisible = true },
        Triple(R.string.delete_tag, Icons.Outlined.Delete) { isDeleteDialogVisible = true }
    )

    if (isRenameDialogVisible) {
        RenameTagDialog(tag = tag, onDismissRequest = { isRenameDialogVisible = false }, onRename = onRename)
    }

    if (isDeleteDialogVisible) {
        WarningDialog(
            message = stringResource(R.string.delete_tag_warning, tag),
            onDismissRequest = { isDeleteDialogVisible = false },
            onConfirm = onDelete
        )
    }
}
