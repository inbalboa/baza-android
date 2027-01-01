package com.github.inbalboa.baza.domain.usecase

import com.github.inbalboa.baza.data.local.entity.NoteEntity
import com.github.inbalboa.baza.domain.repository.NoteRepository

class DeleteNote(
    private val repository: NoteRepository
) {

    suspend operator fun invoke(notes: List<NoteEntity>) {
        repository.deleteNotes(notes)
    }
}