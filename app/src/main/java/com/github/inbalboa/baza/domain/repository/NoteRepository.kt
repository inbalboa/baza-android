package com.github.inbalboa.baza.domain.repository

import com.github.inbalboa.baza.data.git.GitConfig
import com.github.inbalboa.baza.data.local.entity.NoteEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

data class SyncStatus(
    val running: Boolean = false,
    val error: String? = null,
    val lastSync: Long? = null
)

interface NoteRepository {

    /** True once the notes have been read from disk for the first time. */
    val isLoaded: StateFlow<Boolean>

    fun getAllNotes(): Flow<List<NoteEntity>>
    fun getNotesByTag(tag: String): Flow<List<NoteEntity>>
    fun getFavoriteNotes(): Flow<List<NoteEntity>>
    fun getNotesByKeyWord(keyWord: String): Flow<List<NoteEntity>>

    suspend fun getNoteById(id: String): NoteEntity?

    /** Writes new note files as one commit and returns their ids. */
    suspend fun insertNotes(notes: List<NoteEntity>): List<String>

    suspend fun insertNote(note: NoteEntity): String = insertNotes(listOf(note)).single()

    /**
     * Saves an edit of [base], the note as the editor loaded it. What a sync changed in the file since then is
     * merged in, the edit winning where both changed; a file removed meanwhile is written again, keeping the edit.
     */
    suspend fun updateNote(note: NoteEntity, base: NoteEntity)

    /** Adds [tags] to the notes with [ids] as they are now, as one commit. */
    suspend fun addTags(ids: Set<String>, tags: List<String>)

    /** Deletes the files for good, as one commit. */
    suspend fun deleteNotes(notes: List<NoteEntity>)

    /** Maps every tag of every note as one commit; null drops the tag. */
    suspend fun retag(transform: (String) -> String?)

    /** Deletes attachments no note mentions; returns the names that could not be deleted. */
    suspend fun removeUnusedAttachments(): List<String>

    fun getGitConfig(): GitConfig
    suspend fun saveGitConfig(config: GitConfig)

    val syncStatus: StateFlow<SyncStatus>

    /** Commits, pulls and pushes; rereads the notes if the remote changed them. */
    suspend fun sync()

    /** Syncs a few seconds from now, folding together requests that come in between. */
    fun requestSync()
}
