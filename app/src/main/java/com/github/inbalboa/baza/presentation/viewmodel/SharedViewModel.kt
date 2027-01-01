package com.github.inbalboa.baza.presentation.viewmodel

import android.content.Intent
import androidx.compose.ui.util.fastJoinToString
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.inbalboa.baza.data.git.GitConfig
import com.github.inbalboa.baza.data.local.copyToAttachments
import com.github.inbalboa.baza.data.local.noteFromFile
import com.github.inbalboa.baza.data.local.entity.NoteEntity
import com.github.inbalboa.baza.data.local.entity.retagged
import com.github.inbalboa.baza.domain.repository.AppDataStoreRepository
import com.github.inbalboa.baza.domain.repository.NoteRepository
import com.github.inbalboa.baza.domain.usecase.NoteFilter
import com.github.inbalboa.baza.domain.usecase.NoteOrder
import com.github.inbalboa.baza.domain.usecase.OrderType
import com.github.inbalboa.baza.domain.usecase.getNotes
import com.github.inbalboa.baza.presentation.component.note.add
import com.github.inbalboa.baza.presentation.event.DatabaseEvent
import com.github.inbalboa.baza.presentation.event.ListEvent
import com.github.inbalboa.baza.presentation.event.TagEvent
import com.github.inbalboa.baza.presentation.state.AppColor
import com.github.inbalboa.baza.presentation.state.AppTheme
import com.github.inbalboa.baza.presentation.state.DataActionState
import com.github.inbalboa.baza.presentation.state.DataState
import com.github.inbalboa.baza.presentation.state.ListNoteContentDisplayMode
import com.github.inbalboa.baza.presentation.state.ListNoteContentOverflowStyle
import com.github.inbalboa.baza.presentation.state.ListNoteContentSize
import com.github.inbalboa.baza.presentation.state.SettingsState
import com.github.inbalboa.baza.presentation.util.Constants
import com.github.inbalboa.baza.presentation.util.getFileName
import com.github.inbalboa.baza.presentation.util.readText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

@HiltViewModel
class SharedViewModel @Inject constructor(
    private val noteRepository: NoteRepository,
    private val appDataStoreRepository: AppDataStoreRepository,
    private val writeFailure: CoroutineExceptionHandler
) : ViewModel() {

    val authenticated = MutableStateFlow(false)
    val isCreatingPassword = MutableStateFlow(false)
    val intent = MutableStateFlow<Intent?>(null)

    // The splash screen stays until the notes are first read
    val isLoaded = noteRepository.isLoaded

    val mainScreenDataStateFlow: StateFlow<DataState>
        field = MutableStateFlow(DataState())

    // Every tag in use, with the number of notes carrying it (children like `a/b` count for `a`)
    val tagsFlow = noteRepository.getNotes().map { notes ->
        val counts = HashMap<String, Int>()
        notes.forEach { note ->
            // Once per note, even with both `a` and `a/b` on it
            note.tags.flatMapTo(HashSet()) { tag ->
                tag.indices.filter { tag[it] == '/' }.map { tag.substring(0, it) } + tag
            }.forEach { counts.merge(it, 1, Int::plus) }
        }
        notes.flatMapTo(HashSet()) { it.tags }.sortedBy { it.lowercase() }.map { it to counts.getValue(it) }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val favoriteCountFlow = noteRepository.getAllNotes().map { it.count(NoteEntity::favorited) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), 0)

    val syncStatus = noteRepository.syncStatus

    fun sync() {
        viewModelScope.launch { noteRepository.sync() }
    }

    fun requestSync() = noteRepository.requestSync()

    fun getGitConfig() = noteRepository.getGitConfig()

    fun saveGitConfigAndSync(config: GitConfig) {
        viewModelScope.launch(writeFailure) {
            noteRepository.saveGitConfig(config)
            noteRepository.sync()
        }
    }

    private var queryNotesJob: Job? = null
    // The main screen sends its filter each time it is composed again; a repeat query would reset the order and drop search results
    private var listFilter: NoteFilter = NoteFilter.All

    init {
        getNotes()
    }

    // One snapshot read by key, so a setting is added or removed in one place
    val settingsStateFlow: StateFlow<SettingsState> = appDataStoreRepository.valuesFlow {
        SettingsState(
            theme = AppTheme.fromInt(int(Constants.Preferences.APP_THEME)),
            color = AppColor.fromInt(int(Constants.Preferences.APP_COLOR)),
            biometricAuthEnabled = boolean(Constants.Preferences.BIOMETRIC_AUTH_ENABLED),
            isAppInDarkMode = boolean(Constants.Preferences.IS_APP_IN_DARK_MODE),
            shouldFollowSystem = boolean(Constants.Preferences.SHOULD_FOLLOW_SYSTEM),
            isSwitchActive = boolean(Constants.Preferences.IS_SWITCH_ACTIVE),
            isListView = boolean(Constants.Preferences.IS_LIST_VIEW),
            isAppInAmoledMode = boolean(Constants.Preferences.IS_APP_IN_AMOLED_MODE),
            isDefaultViewForReading = boolean(Constants.Preferences.IS_DEFAULT_VIEW_FOR_READING),
            isLintActive = boolean(Constants.Preferences.IS_LINT_ACTIVE),
            dateFormatter = string(Constants.Preferences.DATE_FORMATTER),
            timeFormatter = string(Constants.Preferences.TIME_FORMATTER),
            isScreenProtected = boolean(Constants.Preferences.IS_SCREEN_PROTECTED),
            fontScale = float(Constants.Preferences.FONT_SCALE),
            password = string(Constants.Preferences.PASSWORD),
            enumOverflowStyle = ListNoteContentOverflowStyle.fromInt(int(Constants.Preferences.ENUM_OVERFLOW_STYLE)),
            enumContentSize = ListNoteContentSize.fromInt(int(Constants.Preferences.ENUM_CONTENT_SIZE)),
            enumDisplayMode = ListNoteContentDisplayMode.fromInt(int(Constants.Preferences.ENUM_DISPLAY_MODE)),
            isAutoSaveEnabled = boolean(Constants.Preferences.IS_AUTO_SAVE_ENABLED),
            titleAlignment = int(Constants.Preferences.TITLE_ALIGN),
            showLineNumbers = boolean(Constants.Preferences.SHOW_LINE_NUMBERS)
        )
    }.stateIn(
        scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = SettingsState()
    )

    fun <T> putPreferenceValue(key: String, value: T) {
        viewModelScope.launch(writeFailure) {
            when (value) {
                is Int -> appDataStoreRepository.putInt(key, value)
                is Float -> appDataStoreRepository.putFloat(key, value)
                is Boolean -> appDataStoreRepository.putBoolean(key, value)
                is String -> appDataStoreRepository.putString(key, value)
                is Set<*> -> appDataStoreRepository.putStringSet(
                    key, value.filterIsInstance<String>().toSet()
                )

                else -> throw IllegalArgumentException("Unsupported value type")
            }
        }
    }

    val historyStateFlow: StateFlow<Set<String>> =
        appDataStoreRepository.stringSetFlow(Constants.Preferences.SEARCH_HISTORY).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = setOf()
        )

    fun onListEvent(event: ListEvent) {
        when (event) {

            is ListEvent.Sort -> getNotes(event.noteOrder, listFilter)

            is ListEvent.Filter -> if (event.filter != listFilter) {
                getNotes(mainScreenDataStateFlow.value.noteOrder, event.filter)
            }

            is ListEvent.DeleteNotes -> {
                viewModelScope.launch(writeFailure) { noteRepository.deleteNotes(event.noteEntities.toList()) }
            }

            is ListEvent.ChangeViewMode -> {
                viewModelScope.launch(writeFailure) {
                    appDataStoreRepository.putBoolean(
                        Constants.Preferences.IS_LIST_VIEW, settingsStateFlow.value.isListView.not()
                    )
                }
            }

            is ListEvent.Search -> if (event.key.isEmpty()) {
                getNotes(mainScreenDataStateFlow.value.noteOrder, listFilter)
            } else {
                searchNotes(event.key)
            }

            is ListEvent.AddTags -> {
                viewModelScope.launch(writeFailure) { noteRepository.addTags(event.ids, event.tags) }
            }

            ListEvent.ToggleOrderSection -> {
                mainScreenDataStateFlow.update {
                    it.copy(
                        isOrderSectionVisible = it.isOrderSectionVisible.not()
                    )
                }
            }
        }
    }

    /** Renames or removes a tag, together with its children, in every note. */
    fun onTagEvent(event: TagEvent) = viewModelScope.launch(writeFailure) {
        noteRepository.retag { it.retagged(event.tag, (event as? TagEvent.Rename)?.newName) }
    }

    private fun getNotes(
        noteOrder: NoteOrder = NoteOrder.Date(OrderType.Descending),
        filter: NoteFilter = NoteFilter.All,
    ) {
        listFilter = filter
        queryNotesJob?.cancel()
        queryNotesJob = viewModelScope.launch {
            noteRepository.getNotes(noteOrder, filter)
                .distinctUntilChanged()
                .collect { notes ->
                    mainScreenDataStateFlow.update {
                        it.copy(
                            notes = notes,
                            noteOrder = noteOrder,
                            query = ""
                        )
                    }
                }
        }
    }

    private fun searchNotes(keyWord: String) {
        queryNotesJob?.cancel()
        queryNotesJob = noteRepository.getNotesByKeyWord(keyWord).flowOn(Dispatchers.Default).onEach { notes ->
            mainScreenDataStateFlow.update {
                it.copy(
                    notes = notes,
                    query = keyWord
                )
            }
        }.launchIn(viewModelScope)
    }

    val dataActionStateFlow: StateFlow<DataActionState>
        field = MutableStateFlow(DataActionState())
    private var dataActionJob: Job? = null

    fun cancelDataAction() {
        dataActionJob?.cancel()
        dataActionStateFlow.value = DataActionState()
    }

    /** Runs an import or export behind the progress dialog, which [progress] and [fail] update. */
    private fun runDataAction(block: suspend () -> Unit) {
        cancelDataAction()
        dataActionStateFlow.update { it.copy(loading = true) }
        dataActionJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                block()
            } catch (e: IOException) {
                fail(e.localizedMessage ?: e.toString())
            }
            progress(1f)
        }
    }

    private fun progress(value: Float) = dataActionStateFlow.update { it.copy(progress = value) }

    private fun fail(message: String) = dataActionStateFlow.update { it.copy(message = message) }

    fun onDatabaseEvent(event: DatabaseEvent) {
        when (event) {

            is DatabaseEvent.ImportMedia -> runDataAction {
                val context = event.context
                val element = event.element
                progress(0.5f)
                runCatching { copyToAttachments(context, event.uri, getFileName(context, event.uri) ?: element) }
                    .onSuccess { link ->
                        if (link != null) withContext(Dispatchers.Main) {
                            event.into.edit { add("<$element src=\"$link\" controls></$element>") }
                        }
                    }
                    .onFailure { e -> fail("Failed to import $element: ${e.localizedMessage}") }
            }

            is DatabaseEvent.ImportImages -> runDataAction {
                val context = event.context
                val links = event.uriList.mapIndexedNotNull { index, uri ->
                    progress(index.toFloat() / event.uriList.size)
                    try {
                        copyToAttachments(context, uri, getFileName(context, uri) ?: "image")?.let { "![]($it)" }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        null
                    }
                }
                withContext(Dispatchers.Main) {
                    event.into.edit { add(links.fastJoinToString(separator = "\n")) }
                }
            }

            is DatabaseEvent.ImportFiles -> runDataAction {
                val context = event.context
                val failed = mutableListOf<String>()
                val notes = event.uriList.mapIndexedNotNull { index, uri ->
                    progress(index.toFloat() / event.uriList.size)
                    val fileName = getFileName(context, uri)
                    // One unreadable file is skipped instead of failing the whole import
                    runCatching { noteFromFile(context.readText(uri), fileName) }
                        .onFailure { failed += fileName ?: uri.toString() }
                        .getOrNull()?.let { it.copy(tags = it.tags + event.tags) }
                }
                noteRepository.insertNotes(notes)
                if (failed.isNotEmpty()) fail("Failed to import: ${failed.joinToString()}")
            }

            is DatabaseEvent.ExportFiles -> runDataAction {
                val context = event.context
                val notes = event.notes
                DocumentFile.fromTreeUri(context, event.folder)?.let { dir ->
                    notes.forEachIndexed { index, noteEntity ->
                        progress(index.toFloat() / notes.size)
                        try {
                            dir.createFile("text/markdown", noteEntity.title + ".md")?.let { docFile ->
                                context.contentResolver.openOutputStream(docFile.uri)
                                    ?.writer()?.use { it.write(noteEntity.content) }
                            }
                        } catch (e: Exception) {
                            fail("Failed to export note: ${e.localizedMessage}")
                        }
                    }
                }
            }

            DatabaseEvent.RemoveUselessFiles -> runDataAction {
                progress(0.3f)
                val failed = noteRepository.removeUnusedAttachments()
                if (failed.isNotEmpty()) fail("Failed to delete file: ${failed.joinToString()}")
            }
        }
    }
}
