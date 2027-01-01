package com.github.inbalboa.baza.presentation.viewmodel

import android.content.Context
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.github.inbalboa.baza.data.local.entity.NoteEntity
import com.github.inbalboa.baza.data.local.noteFromFile
import com.github.inbalboa.baza.domain.repository.AppDataStoreRepository
import com.github.inbalboa.baza.domain.repository.NoteRepository
import com.github.inbalboa.baza.presentation.component.note.HeaderNode
import com.github.inbalboa.baza.presentation.event.NoteEvent
import com.github.inbalboa.baza.presentation.event.UiEvent
import com.github.inbalboa.baza.presentation.navigation.Screen
import com.github.inbalboa.baza.presentation.state.NoteState
import com.github.inbalboa.baza.presentation.util.Constants
import com.github.inbalboa.baza.presentation.util.PARSER
import com.github.inbalboa.baza.presentation.util.SharedContent
import com.github.inbalboa.baza.presentation.util.getFileName
import com.github.inbalboa.baza.presentation.util.range
import com.github.inbalboa.baza.presentation.util.readText
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.commonmark.node.AbstractVisitor
import org.commonmark.node.Heading
import java.util.UUID
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

private const val KEY = "key"

/** The note one note screen edits: scoped to its back stack entry, whose route it reads, so each screen has its own editor. */
@HiltViewModel
class NoteViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
    private val appDataStoreRepository: AppDataStoreRepository,
    private val noteRepository: NoteRepository,
    // Saves and deletes run here: leaving the screen clears this ViewModel, and viewModelScope with it
    private val appScope: CoroutineScope
) : ViewModel() {

    private val route = savedStateHandle.toRoute<Screen.Note>()
    val isNewNote = route.id == Constants.NEW_NOTE_ID

    // In the saved state from the start, unlike the id a new note gets after the save on stop, so after the system
    // killed the app the note this screen added is found by the key
    private val isRestored = savedStateHandle.contains(KEY)
    private val key: String = savedStateHandle[KEY] ?: UUID.randomUUID().toString().also { savedStateHandle[KEY] = it }

    // The note's metadata; its text is in titleState and contentState
    val noteStateFlow: StateFlow<NoteState>
        field = MutableStateFlow(NoteState())

    val uiEventFlow: SharedFlow<UiEvent>
        field = MutableSharedFlow<UiEvent>()

    // The note's text, the single source of truth for the editor, the preview and the outline
    val titleState = TextFieldState()
    val contentState = TextFieldState()

    // The editor is read-only until then, or what was typed meanwhile would be replaced
    var isLoaded by mutableStateOf(false)
        private set
    private val contentSnapshotFlow = snapshotFlow { contentState.text }

    // The preview parses its text anew on every change, so it gets the text as of the last pause in typing
    @OptIn(FlowPreview::class)
    val previewText = contentSnapshotFlow.debounce(100.milliseconds)
        .map { it.toString() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ""
        )

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val outline = contentSnapshotFlow.debounce(1000.milliseconds)
        .mapLatest {
            val document = PARSER.parse(it.toString())
            val root = HeaderNode("", 0, IntRange.EMPTY)
            val headerStack = mutableListOf(root)
            document.accept(object : AbstractVisitor() {
                override fun visit(heading: Heading) {
                    val range = heading.sourceSpans.first().range

                    val title = it.substring(range).replace("#", "").trim()
                    val node = HeaderNode(title, heading.level, range)

                    while (headerStack.last().level >= heading.level) {
                        headerStack.removeAt(headerStack.lastIndex)
                    }
                    headerStack.last().children.add(node)
                    headerStack.add(node)

                    visitChildren(heading)
                }
            })
            root
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HeaderNode("", 0, IntRange.EMPTY)
        )

    // The note as loaded or last saved: tells whether it was edited, and is the base a save merges against
    private var _oNote: NoteEntity = NoteEntity(timestamp = System.currentTimeMillis())
    private val saveLock = Mutex()
    private var isDeleted = false

    init {
        viewModelScope.launch {
            _oNote = when {
                !isNewNote -> noteRepository.getNoteById(route.id)
                isRestored -> addedNote()
                else -> null
            } ?: newNote()
            noteStateFlow.value = NoteState(id = _oNote.id, tags = _oNote.tags, favorited = _oNote.favorited, timestamp = _oNote.timestamp)
            titleState.setTextAndPlaceCursorAtEnd(_oNote.title)
            contentState.setTextAndPlaceCursorAtEnd(_oNote.content)
            titleState.undoState.clearHistory()
            contentState.undoState.clearHistory()
            isLoaded = true
        }
    }

    fun onNoteEvent(event: NoteEvent) {
        when (event) {

            is NoteEvent.TagsChanged -> {
                noteStateFlow.update { it.copy(tags = event.tags) }
            }

            NoteEvent.ToggleFavorite -> {
                noteStateFlow.update { it.copy(favorited = !it.favorited) }
            }

            NoteEvent.Delete -> {
                // Or the save on leaving the editor would write the file back, or add a note never saved
                isDeleted = true
                appScope.launch(Dispatchers.Main.immediate) {
                    val note = editedNote()
                    uiEventFlow.emit(UiEvent.NavigateBack)
                    noteRepository.deleteNotes(listOf(note))
                }
            }

            NoteEvent.SaveOrUpdate -> {
                appScope.launch(Dispatchers.Main.immediate) {
                    // One at a time: the saves on stop and on leaving must not both add the same new note
                    saveLock.withLock {
                        if (isDeleted) return@withLock
                        val note = editedNote()
                        if (note.id != null) {
                            if (isEdited()) {
                                noteRepository.updateNote(note, _oNote)
                                _oNote = note
                            }
                        } else if (note.title.isNotBlank() || note.content.isNotBlank()) {
                            val newId = noteRepository.insertNote(note)
                            _oNote = note.copy(id = newId)
                            noteStateFlow.update { it.copy(id = newId) }
                            appDataStoreRepository.putString(Constants.Preferences.ADDED_NOTE, "$key $newId")
                        }
                    }
                }
            }
        }
    }

    /** What a new note starts as: text another app sent, a file it opened, or a blank note with its list's tag or favorite. */
    private suspend fun newNote(): NoteEntity {
        route.file?.toUri()?.let { uri ->
            return withContext(Dispatchers.IO) {
                noteFromFile(runCatching { context.readText(uri) }.getOrDefault(""), getFileName(context, uri))
            }
        }
        // Any app can send this route, so text that is not shared content is ignored rather than crashing
        val shared = runCatching { Json.decodeFromString<SharedContent>(route.sharedContent) }.getOrNull()
        val now = System.currentTimeMillis()
        return if (shared == null) NoteEntity(tags = listOfNotNull(route.tag), favorited = route.favorited, timestamp = now)
        else NoteEntity(title = shared.fileName, content = shared.content, timestamp = now)
    }

    /** The note this screen added before the system killed the app, as SaveOrUpdate recorded it in DataStore. */
    private suspend fun addedNote() =
        appDataStoreRepository.valuesFlow { string(Constants.Preferences.ADDED_NOTE) }.first()
            .takeIf { it.startsWith("$key ") }?.let { noteRepository.getNoteById(it.substringAfter(' ')) }

    /** The note as the editor holds it now. */
    fun editedNote() = NoteEntity(
        id = noteStateFlow.value.id,
        title = titleState.text.toString(),
        content = contentState.text.toString(),
        tags = noteStateFlow.value.tags,
        favorited = noteStateFlow.value.favorited,
        timestamp = System.currentTimeMillis(),
        created = _oNote.created
    )

    private fun isEdited() = !contentState.text.contentEquals(_oNote.content) ||
            !titleState.text.contentEquals(_oNote.title) || noteStateFlow.value.tags != _oNote.tags ||
            noteStateFlow.value.favorited != _oNote.favorited

    /** Whether leaving now would lose edits, unless they are saved. */
    fun hasUnsavedChanges() = !isDeleted && if (noteStateFlow.value.id == null) contentState.text.isNotBlank() || titleState.text.isNotBlank()
    else isEdited()
}
