package com.github.inbalboa.baza.data.repository

import com.github.inbalboa.baza.data.git.GitConfig
import com.github.inbalboa.baza.data.git.GitSync
import com.github.inbalboa.baza.data.git.SyncException
import com.github.inbalboa.baza.data.git.gitMessage
import com.github.inbalboa.baza.data.git.mergeText
import com.github.inbalboa.baza.data.local.ATTACHMENTS_DIR
import com.github.inbalboa.baza.data.local.NotableFormat
import com.github.inbalboa.baza.data.local.decodeLink
import com.github.inbalboa.baza.data.local.fileNameFor
import com.github.inbalboa.baza.data.local.NoteFile
import com.github.inbalboa.baza.data.local.TEMPLATES_DIR
import com.github.inbalboa.baza.data.local.entity.NoteEntity
import com.github.inbalboa.baza.data.local.entity.hasTag
import com.github.inbalboa.baza.data.local.entity.normalizeTag
import com.github.inbalboa.baza.domain.repository.AppDataStoreRepository
import com.github.inbalboa.baza.domain.repository.NoteRepository
import com.github.inbalboa.baza.domain.repository.SyncStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds

/**
 * Notes are markdown files in `notes/` of a git working tree (Notable layout); this keeps
 * them in memory for the UI. Every change is committed, then pushed by a debounced sync.
 */
@OptIn(FlowPreview::class)
class NoteRepositoryImpl(
    private val root: File,
    private val dataStore: AppDataStoreRepository,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : NoteRepository {

    private val git = GitSync(root)
    private val notesDir = File(root, "notes")
    private val tempFile = File(root.parentFile, "${root.name}.tmp")

    // Guards the working tree: file writes, commits and merges never overlap.
    private val lock = Mutex()
    private val notes = MutableStateFlow<List<NoteEntity>>(emptyList())
    private val syncRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    private val _syncStatus = MutableStateFlow(SyncStatus())
    override val syncStatus: StateFlow<SyncStatus> = _syncStatus
    private val _isLoaded = MutableStateFlow(false)
    override val isLoaded: StateFlow<Boolean> = _isLoaded

    init {
        scope.launch(io) {
            lock.withLock { reload() }
            _isLoaded.value = true
        }
        scope.launch { syncRequests.debounce(3_000.milliseconds).collect { sync() } }
    }

    override fun getAllNotes(): Flow<List<NoteEntity>> = notes

    override fun getNotesByTag(tag: String): Flow<List<NoteEntity>> =
        notes.map { it.filter { n -> n.hasTag(tag) } }

    override fun getFavoriteNotes(): Flow<List<NoteEntity>> = notes.map { it.filter { n -> n.favorited } }

    override fun getNotesByKeyWord(keyWord: String): Flow<List<NoteEntity>> = notes.map {
        it.filter { n ->
            n.title.contains(keyWord, true) || n.content.contains(keyWord, true) ||
                    n.tags.any { tag -> tag.contains(keyWord, true) }
        }
    }

    // Waits for the first load: a deep link can ask before it finishes.
    override suspend fun getNoteById(id: String): NoteEntity? {
        isLoaded.first { it }
        return notes.value.find { it.id == id }
    }

    override suspend fun insertNotes(notes: List<NoteEntity>): List<String> = withTree {
        // Named one by one, so two notes with the same title get `x.md` and `x (2).md`
        val saved = notes.map { note ->
            val file = newFile(note.title.ifBlank { note.content.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty() })
            write(note.copy(id = relativePath(file)), file)
        }
        record(saved, "Add")
        saved.map { it.id!! }
    }

    override suspend fun updateNote(note: NoteEntity, base: NoteEntity) {
        val id = note.id ?: return
        withTree {
            val current = notes.value.find { it.id == id }
            save(listOf(if (current == null) note else merge(base, note, current)), "Update")
        }
    }

    override suspend fun addTags(ids: Set<String>, tags: List<String>) = withTree {
        val changed = notes.value.filter { it.id in ids }.map { it.copy(tags = it.tags + tags) }
        if (changed.isNotEmpty()) save(changed, "Tag")
    }

    override suspend fun deleteNotes(notes: List<NoteEntity>) {
        val ids = notes.mapNotNull { it.id }.toSet()
        if (ids.isEmpty()) return
        withTree {
            ids.forEach { File(root, it).delete() }
            replace(ids, emptyList())
            commit(message("Delete", ids), ids.toList())
        }
    }

    override suspend fun retag(transform: (String) -> String?) = withTree {
        val changed = notes.value.mapNotNull { note ->
            note.copy(tags = note.tags.mapNotNull(transform)).takeIf { it.tags != note.tags }
        }
        if (changed.isNotEmpty()) save(changed, "Retag")
    }

    override suspend fun removeUnusedAttachments(): List<String> = withTree {
        // Templates own attachments too
        val templates = File(root, TEMPLATES_DIR).listFiles().orEmpty().filter { it.isFile }.map { it.readText() }
        val text = (notes.value.map { it.content } + templates).joinToString("\n").let { it + "\n" + decodeLink(it) }
        val unused = File(root, ATTACHMENTS_DIR).listFiles().orEmpty().filter { it.isFile && !text.contains(it.name) }
        val failed = unused.filterNot { it.delete() }
        commit("Remove unused attachments", unused.map(::relativePath))
        failed.map { it.name }
    }

    override fun getGitConfig() = GitConfig(
        remoteUrl = dataStore.getStringValue(KEY_REMOTE_URL, ""),
        branch = dataStore.getStringValue(KEY_BRANCH, ""),
        username = dataStore.getStringValue(KEY_USERNAME, ""),
        token = dataStore.getStringValue(KEY_TOKEN, ""),
        authorName = dataStore.getStringValue(KEY_AUTHOR_NAME, ""),
        authorEmail = dataStore.getStringValue(KEY_AUTHOR_EMAIL, "")
    )

    override suspend fun saveGitConfig(config: GitConfig) = with(config) {
        listOf(
            KEY_REMOTE_URL to remoteUrl, KEY_BRANCH to branch, KEY_USERNAME to username,
            KEY_TOKEN to token, KEY_AUTHOR_NAME to authorName, KEY_AUTHOR_EMAIL to authorEmail
        ).forEach { [key, value] -> dataStore.putString(key, value.trim()) }
    }

    override suspend fun sync() = withContext(io) {
        countSync(1)
        try {
            val result = lock.withLock {
                runCatching { refresh(git.sync(getGitConfig())) }.onFailure { if (it is SyncException) refresh(it.changed) }
            }
            _syncStatus.update {
                it.copy(
                    error = result.exceptionOrNull()?.gitMessage(),
                    lastSync = if (result.isSuccess) System.currentTimeMillis() else it.lastSync
                )
            }
        } finally {
            countSync(-1)
        }
    }

    // Counted, so one that waited behind another still shows as running when that one ends
    private var syncs = 0

    private fun countSync(change: Int) = synchronized(_syncStatus) {
        syncs += change
        _syncStatus.update { it.copy(running = syncs > 0) }
    }

    override fun requestSync() {
        syncRequests.tryEmit(Unit)
    }

    /** Runs a working tree change under the lock, then schedules a sync; in this scope, so a closing screen cannot cancel it. */
    private suspend fun <T> withTree(block: () -> T): T =
        scope.async(io) { lock.withLock { block() }.also { requestSync() } }.await()

    /** Writes [notes] to their files, updates the in-memory list once and commits them. */
    private fun save(notes: List<NoteEntity>, verb: String) = record(notes.map { write(it, File(root, it.id!!)) }, verb)

    private fun record(saved: List<NoteEntity>, verb: String) {
        val ids = saved.map { it.id!! }
        replace(ids.toSet(), saved)
        commit(message(verb, ids), ids)
    }

    private fun message(verb: String, ids: Collection<String>) =
        ids.singleOrNull()?.let { "$verb $it" } ?: "$verb ${ids.size} notes"

    private fun commit(message: String, paths: List<String>) {
        if (paths.isEmpty()) return
        // The files are saved either way; a failed commit is retried by the next sync.
        runCatching { git.commit(message, getGitConfig(), paths) }
    }

    /** Swaps the notes with [ids] in the in-memory list for [notes]. */
    private fun replace(ids: Set<String>, notes: List<NoteEntity>) =
        this.notes.update { list -> (list.filterNot { it.id in ids } + notes).sortedByDescending { it.timestamp } }

    private fun reload() {
        notes.value = notesDir.walkTopDown()
            .onEnter { !it.name.startsWith(".") }
            .filter { it.isFile && isNotePath(relativePath(it)) }
            .mapNotNull(::read)
            .sortedByDescending { it.timestamp }
            .toList()
    }

    /** Rereads only the notes a sync touched; a note whose file is gone leaves the list. */
    private fun refresh(paths: Set<String>) {
        val ids = paths.filterTo(HashSet(), ::isNotePath)
        if (ids.isEmpty()) return
        replace(ids, ids.mapNotNull { id -> File(root, id).takeIf { it.isFile }?.let(::read) })
    }

    /** Merges an [edit] of [base] into the note as it is now, as a sync merges files: the edit wins where both changed. */
    private fun merge(base: NoteEntity, edit: NoteEntity, current: NoteEntity) = edit.copy(
        title = if (edit.title == base.title) current.title else edit.title,
        // Per tag: the edit decides a tag it added or removed, the current note the rest
        tags = if (current.tags == base.tags) edit.tags else (current.tags + edit.tags).distinct()
            .filter { if ((it in edit.tags) != (it in base.tags)) it in edit.tags else it in current.tags },
        favorited = if (edit.favorited == base.favorited) current.favorited else edit.favorited,
        content = mergeText(base.content, edit.content, current.content)
    )

    private fun isNotePath(path: String) =
        path.startsWith("notes/") && path.substringAfterLast('.').lowercase() in setOf("md", "markdown") &&
                path.split('/').none { it.startsWith(".") }

    private fun read(file: File): NoteEntity? = runCatching {
        NotableFormat.parse(file.readText())
            .toNoteEntity(relativePath(file), file.nameWithoutExtension, file.lastModified())
    }.getOrNull()

    /** Writes [note] over what is on disk, so keys written by other apps are kept; returns it as saved. */
    private fun write(note: NoteEntity, file: File): NoteEntity {
        val existing = if (file.isFile) NotableFormat.parse(file.readText()) else NoteFile()
        val saved = note.copy(
            tags = note.tags.map(::normalizeTag).filter { it.isNotEmpty() }.distinct(),
            created = existing.created ?: note.created
        )
        val text = NotableFormat.serialize(
            existing.copy(
                title = saved.title,
                tags = saved.tags,
                favorited = saved.favorited,
                created = saved.created,
                modified = saved.timestamp,
                body = saved.content
            )
        )
        file.parentFile?.mkdirs()
        // Written aside, then renamed over the note: a full disk or a kill midway leaves the old file, not a cut one the
        // next sync would push. Outside the tree, so a leftover is never committed.
        FileOutputStream(tempFile).use { it.write(text.toByteArray()); it.fd.sync() }
        if (!tempFile.renameTo(file)) throw IOException("Cannot replace $file")
        return saved
    }

    private fun relativePath(file: File) = file.relativeTo(root).invariantSeparatorsPath

    /** Notable names files after the title. */
    private fun newFile(title: String): File {
        val base = fileNameFor(title)
        return generateSequence(1) { it + 1 }
            .map { File(notesDir, if (it == 1) "$base.md" else "$base ($it).md") }
            .first { !it.exists() }
    }

    private companion object {
        const val KEY_REMOTE_URL = "GIT_REMOTE_URL"
        const val KEY_BRANCH = "GIT_BRANCH"
        const val KEY_USERNAME = "GIT_USERNAME"
        const val KEY_TOKEN = "GIT_TOKEN"
        const val KEY_AUTHOR_NAME = "GIT_AUTHOR_NAME"
        const val KEY_AUTHOR_EMAIL = "GIT_AUTHOR_EMAIL"
    }
}
