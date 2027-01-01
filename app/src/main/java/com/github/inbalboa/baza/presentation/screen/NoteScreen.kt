package com.github.inbalboa.baza.presentation.screen

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDragHandle
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastJoinToString
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.inbalboa.baza.MainActivity
import com.github.inbalboa.baza.R
import com.github.inbalboa.baza.data.local.fileNameFor
import com.github.inbalboa.baza.data.local.saveTemplate
import com.github.inbalboa.baza.data.local.templateFile
import com.github.inbalboa.baza.presentation.component.OverflowMenu
import com.github.inbalboa.baza.presentation.component.dialog.AudioSelectionDialog
import com.github.inbalboa.baza.presentation.component.dialog.LinkDialog
import com.github.inbalboa.baza.presentation.component.dialog.ListDialog
import com.github.inbalboa.baza.presentation.component.dialog.ProgressDialog
import com.github.inbalboa.baza.presentation.component.dialog.TableDialog
import com.github.inbalboa.baza.presentation.component.dialog.TagsDialog
import com.github.inbalboa.baza.presentation.component.dialog.TaskDialog
import com.github.inbalboa.baza.presentation.component.dialog.WarningDialog
import com.github.inbalboa.baza.presentation.component.note.FindAndReplaceField
import com.github.inbalboa.baza.presentation.component.note.FindAndReplaceState
import com.github.inbalboa.baza.presentation.component.note.IconButtonWithTooltip
import com.github.inbalboa.baza.presentation.component.note.MarkdownEditorRow
import com.github.inbalboa.baza.presentation.component.note.MarkdownTextField
import com.github.inbalboa.baza.presentation.component.note.NoteOutline
import com.github.inbalboa.baza.presentation.component.note.NoteOverview
import com.github.inbalboa.baza.presentation.component.note.NoteSideSheet
import com.github.inbalboa.baza.presentation.component.note.ReadView
import com.github.inbalboa.baza.presentation.component.note.TemplateFilesList
import com.github.inbalboa.baza.presentation.component.note.add
import com.github.inbalboa.baza.presentation.component.note.addInNewLine
import com.github.inbalboa.baza.presentation.component.note.addTable
import com.github.inbalboa.baza.presentation.component.note.addTask
import com.github.inbalboa.baza.presentation.event.DatabaseEvent
import com.github.inbalboa.baza.presentation.event.NoteEvent
import com.github.inbalboa.baza.presentation.event.UiEvent
import com.github.inbalboa.baza.presentation.theme.EditNote
import com.github.inbalboa.baza.presentation.theme.MenuBook
import com.github.inbalboa.baza.presentation.theme.Save
import com.github.inbalboa.baza.presentation.theme.SearchOff
import com.github.inbalboa.baza.presentation.theme.Toc
import com.github.inbalboa.baza.presentation.theme.Upload
import com.github.inbalboa.baza.presentation.theme.scaled
import com.github.inbalboa.baza.presentation.util.TemplateProcessor
import com.github.inbalboa.baza.presentation.util.findAllIndices
import com.github.inbalboa.baza.presentation.util.rememberDateTimeFormatter
import com.github.inbalboa.baza.presentation.viewmodel.NoteViewModel
import com.github.inbalboa.baza.presentation.viewmodel.SharedViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteScreen(
    sharedViewModel: SharedViewModel = hiltViewModel(LocalActivity.current as MainActivity),
    viewModel: NoteViewModel = hiltViewModel(),
    isLargeScreen: Boolean,
    navigateUp: () -> Unit
) {
    val noteState by viewModel.noteStateFlow.collectAsStateWithLifecycle()
    val tagNoteCounts by sharedViewModel.tagsFlow.collectAsStateWithLifecycle()
    val outline by viewModel.outline.collectAsStateWithLifecycle()
    val dataAction by sharedViewModel.dataActionStateFlow.collectAsStateWithLifecycle()
    val appSettings by sharedViewModel.settingsStateFlow.collectAsStateWithLifecycle()

    fun shouldShowSnackbar() = !appSettings.isAutoSaveEnabled && viewModel.hasUnsavedChanges()
    fun saveUnlessAsking() {
        if (!shouldShowSnackbar()) viewModel.onNoteEvent(NoteEvent.SaveOrUpdate)
    }
    // On the activity's stop even without auto-save: the system may kill the app in the background, and the edits with it
    val activity = LocalActivity.current as MainActivity
    LifecycleEventEffect(Lifecycle.Event.ON_STOP, lifecycleOwner = activity) {
        if (!activity.isChangingConfigurations) viewModel.onNoteEvent(NoteEvent.SaveOrUpdate)
    }

    DisposableEffect(Unit) {
        onDispose { saveUnlessAsking() }
    }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { 2 })
    val isReadViewAtStart = appSettings.isDefaultViewForReading && !viewModel.isNewNote
    var isReadView by rememberSaveable { mutableStateOf(isReadViewAtStart) }
    var isSearching by remember { mutableStateOf(false) }
    var selectedHeader by remember { mutableStateOf<IntRange?>(null) }
    var searchState by remember { mutableStateOf(FindAndReplaceState()) }
    var searchMatches by remember { mutableStateOf(emptyList<Pair<Int, Int>>()) }
    // Found once for the counter and the editor, without recomposing the screen on every keystroke
    LaunchedEffect(searchState.searchWord) {
        val word = searchState.searchWord
        if (word.isBlank()) searchMatches = emptyList()
        else snapshotFlow { viewModel.contentState.text }.collectLatest { text ->
            searchMatches = withContext(Dispatchers.Default) { findAllIndices(text.toString(), word) }
        }
    }

    var isOutlineOpen by rememberSaveable { mutableStateOf(false) }
    var isOverviewOpen by rememberSaveable { mutableStateOf(false) }
    var showTagsDialog by rememberSaveable { mutableStateOf(false) }
    var showListDialog by rememberSaveable { mutableStateOf(false) }
    var showTableDialog by rememberSaveable { mutableStateOf(false) }
    var showLinkDialog by rememberSaveable { mutableStateOf(false) }
    var showTaskDialog by rememberSaveable { mutableStateOf(false) }
    var showAudioDialog by rememberSaveable { mutableStateOf(false) }
    var showTemplateBottomSheet by remember { mutableStateOf(false) }
    var showReplaceTemplateDialog by remember { mutableStateOf(false) }

    val tagsLabel = noteState.tags.joinToString("  ") { "#$it" }.ifEmpty { stringResource(R.string.no_tags) }
    val dateTimeFormatter = rememberDateTimeFormatter()
    val timestamp = remember(noteState.timestamp) {
        dateTimeFormatter.format(noteState.timestamp ?: System.currentTimeMillis())
    }

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    LaunchedEffect(isReadView) {
        keyboardController?.hide()
        focusManager.clearFocus()
        isSearching = false
        if (!isLargeScreen) {
            coroutineScope.launch {
                pagerState.animateScrollToPage(if (isReadView) 1 else 0)
            }
        }
    }

    BackHandler(isReadView && !appSettings.isDefaultViewForReading) {
        focusManager.clearFocus()
        isReadView = false
    }

    LaunchedEffect(true) {
        viewModel.uiEventFlow.collect { event ->
            if (event is UiEvent.NavigateBack) navigateUp()
        }
    }

    val importImages: (List<Uri>) -> Unit = {
        sharedViewModel.onDatabaseEvent(DatabaseEvent.ImportImages(context.applicationContext, it, viewModel.contentState))
    }
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) importImages(uris)
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) sharedViewModel.onDatabaseEvent(
            DatabaseEvent.ImportMedia(
                context.applicationContext, uri, "video", viewModel.contentState
            )
        )
    }

    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { folder ->
        if (folder != null) sharedViewModel.onDatabaseEvent(
            DatabaseEvent.ExportFiles(context.applicationContext, listOf(viewModel.editedNote()), folder)
        )
    }

    val pickImages = {
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    val pickVideo = {
        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
    }

    val messageBar = remember { SnackbarHostState() }
    fun askToSave() {
        coroutineScope.launch { messageBar.showSnackbar("", duration = SnackbarDuration.Short) }
    }

    // Recomposes only when the answer flips, not on every keystroke
    val hasUnsavedChanges by remember(noteState, appSettings.isAutoSaveEnabled) {
        derivedStateOf { shouldShowSnackbar() }
    }
    BackHandler(hasUnsavedChanges) {
        // A save on stop settles the changes without a recomposition, so this handler may still be on
        if (shouldShowSnackbar()) askToSave() else navigateUp()
    }

    val titleAlign = when (appSettings.titleAlignment) {
        1 -> TextAlign.Center
        2 -> TextAlign.Right
        else -> TextAlign.Left
    }
    val titleStyle = MaterialTheme.typography.headlineLarge.scaled(appSettings.fontScale).copy(textAlign = titleAlign)

    Scaffold(
        modifier = Modifier
            .imePadding()
            .onPreviewKeyEvent { keyEvent ->
                keyEvent.type == KeyEventType.KeyDown && keyEvent.isCtrlPressed && if (keyEvent.isShiftPressed) {
                    when (keyEvent.key) {

                        Key.P -> {
                            showTemplateBottomSheet = true
                            true
                        }

                        else -> false
                    }
                } else {
                    when (keyEvent.key) {
                        Key.P -> {
                            isReadView = !isReadView
                            true
                        }

                        Key.F -> {
                            isSearching = !isSearching
                            true
                        }

                        Key.Tab -> {
                            isOutlineOpen = !isOutlineOpen && outline.children.isNotEmpty()
                            true
                        }

                        else -> false
                    }
                }
            },
        topBar = {
            TopAppBar(
                title = {
                    FilledTonalButton(
                        modifier = Modifier.sizeIn(maxWidth = 160.dp),
                        onClick = { showTagsDialog = true }
                    ) {
                        Text(
                            text = tagsLabel, maxLines = 1, modifier = Modifier.basicMarquee()
                        )
                    }
                },
                navigationIcon = {
                    IconButtonWithTooltip(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(id = R.string.navigate_back),
                        shortCutDescription = "Esc"
                    ) {
                        if (shouldShowSnackbar()) askToSave() else navigateUp()
                    }
                },
                actions = {
                    if (!isReadView)
                        IconButtonWithTooltip(
                            imageVector = if (isSearching) Icons.Outlined.SearchOff
                            else Icons.Outlined.Search,
                            contentDescription = "Find and replace",
                            shortCutDescription = "Ctrl + F"
                        ) {
                            isSearching = !isSearching
                        }

                    IconButtonWithTooltip(
                        imageVector = if (isReadView) Icons.Outlined.EditNote
                        else Icons.AutoMirrored.Outlined.MenuBook,
                        contentDescription = "Mode",
                        shortCutDescription = "Ctrl + P"
                    ) {
                        isReadView = !isReadView
                    }

                    IconButtonWithTooltip(
                        enabled = outline.children.isNotEmpty(),
                        imageVector = Icons.AutoMirrored.Outlined.Toc,
                        contentDescription = stringResource(R.string.outline),
                        shortCutDescription = "Ctrl + Tab"
                    ) {
                        isOutlineOpen = true
                    }

                    NoteMenu(
                        favorited = noteState.favorited,
                        onToggleFavorite = { viewModel.onNoteEvent(NoteEvent.ToggleFavorite) },
                        onOverview = { isOverviewOpen = true },
                        onExport = { exportPicker.launch(null) },
                        onShare = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                putExtra(Intent.EXTRA_TITLE, viewModel.titleState.text.toString())
                                putExtra(Intent.EXTRA_TEXT, viewModel.contentState.text.toString())
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, null))
                        },
                        onDelete = { viewModel.onNoteEvent(NoteEvent.Delete) }
                    )
                }
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = !isReadView,
                enter = slideInVertically { fullHeight -> fullHeight },
                exit = slideOutVertically { fullHeight -> fullHeight }) {
                MarkdownEditorRow(
                    state = viewModel.contentState,
                    onTableButtonClick = { showTableDialog = true },
                    onListButtonClick = { showListDialog = true },
                    onTaskButtonClick = { showTaskDialog = true },
                    onLinkButtonClick = { showLinkDialog = true },
                    onImageButtonClick = pickImages,
                    onAudioButtonClick = { showAudioDialog = true },
                    onVideoButtonClick = pickVideo,
                    onTemplateClick = {
                        showTemplateBottomSheet = true
                    })
            }
        },
        snackbarHost = {
            SnackbarHost(hostState = messageBar) {
                Snackbar(
                    content = { Text(stringResource(R.string.ask_save_note)) },
                    action = {
                        IconButton(onClick = {
                            viewModel.onNoteEvent(NoteEvent.SaveOrUpdate)
                            navigateUp()
                        }) {
                            Icon(
                                Icons.Outlined.Save,
                                contentDescription = "Save"
                            )
                        }
                    },
                    dismissAction = {
                        IconButton(onClick = navigateUp) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ExitToApp,
                                contentDescription = "Exit"
                            )
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {

            AnimatedContent(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                targetState = isSearching,
                contentAlignment = Alignment.TopCenter
            ) {
                if (it) FindAndReplaceField(
                    state = searchState,
                    matchCount = searchMatches.size,
                    onStateUpdate = { state -> searchState = state })
                else BasicTextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    state = viewModel.titleState,
                    readOnly = isReadView || !viewModel.isLoaded,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = titleStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    decorator = TextFieldDefaults.decorator(
                        state = viewModel.titleState,
                        enabled = true,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        outputTransformation = null,
                        interactionSource = remember { MutableInteractionSource() },
                        placeholder = {
                            Text(
                                modifier = Modifier.fillMaxWidth(),
                                text = stringResource(id = R.string.title),
                                style = titleStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        },
                        contentPadding = PaddingValues(0.dp),
                        container = {}
                    )
                )
            }

            val scrollState = rememberScrollState()

            val previewText by viewModel.previewText.collectAsStateWithLifecycle()
            val editor: @Composable (Modifier) -> Unit = { modifier ->
                MarkdownTextField(
                    modifier = modifier,
                    readMode = isReadView || !viewModel.isLoaded,
                    showLineNumbers = appSettings.showLineNumbers,
                    fontScale = appSettings.fontScale,
                    state = viewModel.contentState,
                    scrollState = scrollState,
                    isLintActive = appSettings.isLintActive,
                    headerRange = selectedHeader,
                    findAndReplaceState = searchState,
                    searchMatches = searchMatches,
                    onFindAndReplaceUpdate = { searchState = it },
                    onTableButtonClick = { showTableDialog = true },
                    onListButtonClick = { showListDialog = true },
                    onTaskButtonClick = { showTaskDialog = true },
                    onLinkButtonClick = { showLinkDialog = true },
                    onImageButtonClick = pickImages,
                    onAudioButtonClick = { showAudioDialog = true },
                    onVideoButtonClick = pickVideo,
                    onImageReceived = importImages
                )
            }
            val preview: @Composable (Modifier) -> Unit = { modifier ->
                ReadView(
                    modifier = modifier,
                    text = previewText,
                    scrollState = scrollState,
                    isShown = isLargeScreen || isReadView,
                    isAppInDarkMode = appSettings.isAppInDarkMode,
                    fontScale = appSettings.fontScale
                )
            }

            if (isLargeScreen) {

                val interactionSource = remember { MutableInteractionSource() }
                var editorWeight by remember { mutableFloatStateOf(0.5f) }
                val windowWidth = LocalWindowInfo.current.containerSize.width.toFloat()

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    editor(Modifier.fillMaxHeight().weight(editorWeight))

                    // 4 dp wide, 12 dp pressed: sizeIn() keeps the default padding from widening it
                    VerticalDragHandle(
                        modifier = Modifier
                            .sizeIn(maxWidth = 12.dp, minWidth = 4.dp)
                            .draggable(
                                interactionSource = interactionSource,
                                state = rememberDraggableState { delta ->
                                    editorWeight =
                                        (editorWeight + delta / windowWidth).coerceIn(
                                            0.3f, 0.7f
                                        )
                                },
                                orientation = Orientation.Horizontal,
                                onDragStopped = {
                                    val positions = listOf(1f / 3f, 0.5f, 2f / 3f)
                                    val closest =
                                        positions.minByOrNull { abs(it - editorWeight) }
                                    if (closest != null) {
                                        editorWeight = closest
                                    }
                                }
                            ),
                        interactionSource = interactionSource
                    )

                    preview(Modifier.fillMaxHeight().weight(1f - editorWeight))
                }
            } else HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                userScrollEnabled = false
            ) { currentPage: Int ->
                if (currentPage == 0) editor(Modifier.fillMaxSize()) else preview(Modifier.fillMaxSize())
            }
        }
    }

    NoteSideSheet(
        isDrawerOpen = isOutlineOpen,
        onDismiss = { isOutlineOpen = false },
        isLargeScreen = isLargeScreen,
        title = stringResource(R.string.outline)
    ) {
        NoteOutline(outline = outline, onHeaderClick = { selectedHeader = it })
    }

    NoteSideSheet(
        isDrawerOpen = isOverviewOpen,
        onDismiss = { isOverviewOpen = false },
        isLargeScreen = isLargeScreen,
        title = stringResource(R.string.overview)
    ) {
        NoteOverview(file = noteState.id.orEmpty(), edited = timestamp, content = viewModel.contentState.text)
    }

    if (showAudioDialog) {
        AudioSelectionDialog(
            onDismiss = { showAudioDialog = false },
            onAudioSelected = { uri ->
                sharedViewModel.onDatabaseEvent(
                    DatabaseEvent.ImportMedia(context.applicationContext, uri, "audio", viewModel.contentState)
                )
                showAudioDialog = false
            })
    }

    val templateSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    fun hideTemplateSheet(then: () -> Unit = {}) {
        coroutineScope.launch { templateSheetState.hide() }.invokeOnCompletion {
            if (!templateSheetState.isVisible) {
                showTemplateBottomSheet = false
                then()
            }
        }
    }
    fun saveAsTemplate() {
        runCatching {
            saveTemplate(context, viewModel.titleState.text.toString(), viewModel.contentState.text.toString())
        }
        sharedViewModel.requestSync() // templates sync with the notes
        hideTemplateSheet()
    }
    if (showTemplateBottomSheet) {
        ModalBottomSheet(
            modifier = Modifier.statusBarsPadding(),
            sheetGesturesEnabled = false,
            onDismissRequest = { showTemplateBottomSheet = false },
            dragHandle = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        modifier = Modifier.padding(end = 8.dp, top = 8.dp), onClick = { hideTemplateSheet() }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close sheet")
                    }
                }
            },
            sheetState = templateSheetState
        ) {
            TemplateFilesList(
                saveCurrentNoteAsTemplate = {
                    if (templateFile(context, viewModel.titleState.text.toString()).exists()) showReplaceTemplateDialog = true
                    else saveAsTemplate()
                },
                onFileSelected = { content ->
                    val temple = TemplateProcessor(
                        appSettings.dateFormatter, appSettings.timeFormatter
                    ).process(content)
                    hideTemplateSheet { viewModel.contentState.edit { add(temple) } }
                })
        }
    }

    if (showReplaceTemplateDialog) {
        WarningDialog(
            message = stringResource(R.string.replace_template_warning, fileNameFor(viewModel.titleState.text.toString())),
            onDismissRequest = { showReplaceTemplateDialog = false },
            onConfirm = { saveAsTemplate() }
        )
    }

    if (showTableDialog) {
        TableDialog(onDismissRequest = { showTableDialog = false }) { row, column ->
            viewModel.contentState.edit { addTable(row, column) }
        }
    }

    if (showListDialog) {
        ListDialog(onDismissRequest = { showListDialog = false }) { items ->
            viewModel.contentState.edit { addInNewLine(items.fastJoinToString(separator = "\n")) }
        }
    }

    if (showTaskDialog) {
        TaskDialog(onDismissRequest = { showTaskDialog = false }) { tasks ->
            // One edit per task, so each one undoes on its own
            tasks.forEach { viewModel.contentState.edit { addTask(it.task, it.checked) } }
        }
    }

    if (showLinkDialog) {
        LinkDialog(onDismissRequest = { showLinkDialog = false }) { linkName, linkUri ->
            viewModel.contentState.edit { add("[${linkName}](${linkUri})") }
        }
    }

    if (showTagsDialog) {
        TagsDialog(
            hint = stringResource(R.string.tags),
            selected = noteState.tags,
            allTags = tagNoteCounts.map { it.first },
            onDismissRequest = { showTagsDialog = false }) {
            viewModel.onNoteEvent(NoteEvent.TagsChanged(it))
        }
    }

    ProgressDialog(state = dataAction, onDismissRequest = sharedViewModel::cancelDataAction)
}

@Composable
private fun NoteMenu(
    favorited: Boolean,
    onToggleFavorite: () -> Unit,
    onOverview: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    var isDeleteDialogVisible by rememberSaveable { mutableStateOf(false) }

    OverflowMenu(
        Triple(if (favorited) R.string.remove_from_favorites else R.string.add_to_favorites, Icons.Outlined.Star, onToggleFavorite),
        Triple(R.string.overview, Icons.Outlined.Info, onOverview),
        Triple(R.string.export, Icons.Outlined.Upload, onExport),
        Triple(R.string.share, Icons.Outlined.Share, onShare),
        Triple(R.string.delete, Icons.Outlined.Delete) { isDeleteDialogVisible = true }
    )

    if (isDeleteDialogVisible) {
        WarningDialog(
            message = stringResource(R.string.delete_note_warning),
            onDismissRequest = { isDeleteDialogVisible = false },
            onConfirm = onDelete
        )
    }
}
