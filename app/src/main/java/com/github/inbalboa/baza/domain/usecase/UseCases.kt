package com.github.inbalboa.baza.domain.usecase

data class UseCases(
    val getNotes: GetNotes,
    val getNoteById: GetNoteById,
    val deleteNote: DeleteNote,
    val addNote: AddNote,
    val searchNotes: SearchNotes,
    val updateNote: UpdateNote
)