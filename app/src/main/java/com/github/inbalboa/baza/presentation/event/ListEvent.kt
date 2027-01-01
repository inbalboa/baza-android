package com.github.inbalboa.baza.presentation.event

import com.github.inbalboa.baza.data.local.entity.NoteEntity
import com.github.inbalboa.baza.domain.usecase.NoteFilter
import com.github.inbalboa.baza.domain.usecase.NoteOrder

sealed interface ListEvent {

    data class Search(val key: String) : ListEvent

    data class Sort(val noteOrder: NoteOrder) : ListEvent

    data class Filter(val filter: NoteFilter) : ListEvent

    data class DeleteNotes(val noteEntities: Collection<NoteEntity>) : ListEvent

    data class AddTags(val ids: Set<String>, val tags: List<String>) : ListEvent

    data object ToggleOrderSection : ListEvent
    data object ChangeViewMode : ListEvent
}