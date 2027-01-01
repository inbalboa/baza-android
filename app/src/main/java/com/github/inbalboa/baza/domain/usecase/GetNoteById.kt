package com.github.inbalboa.baza.domain.usecase

import com.github.inbalboa.baza.data.local.entity.NoteEntity
import com.github.inbalboa.baza.domain.repository.NoteRepository

class GetNoteById(
    private val repository: NoteRepository
) {

    suspend operator fun invoke(id: String): NoteEntity? {
        return repository.getNoteById(id)
    }
}