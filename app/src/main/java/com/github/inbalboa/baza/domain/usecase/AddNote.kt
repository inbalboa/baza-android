package com.github.inbalboa.baza.domain.usecase

import com.github.inbalboa.baza.data.local.entity.NoteEntity
import com.github.inbalboa.baza.domain.repository.NoteRepository

class AddNote(
    private val repository: NoteRepository
) {

    suspend operator fun invoke(note: NoteEntity): String {
        return repository.insertNote(note)
    }
}