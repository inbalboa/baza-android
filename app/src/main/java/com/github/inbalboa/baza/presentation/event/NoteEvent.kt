package com.github.inbalboa.baza.presentation.event

sealed interface NoteEvent {
    data class TagsChanged(val tags: List<String>) : NoteEvent
    data object ToggleFavorite : NoteEvent
    data object Delete : NoteEvent
    data object SaveOrUpdate : NoteEvent
}