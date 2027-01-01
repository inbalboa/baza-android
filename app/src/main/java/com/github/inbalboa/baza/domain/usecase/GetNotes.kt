package com.github.inbalboa.baza.domain.usecase

import com.github.inbalboa.baza.data.local.entity.NoteEntity
import com.github.inbalboa.baza.domain.repository.NoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

private val titleAscendingComparator = compareBy<NoteEntity> { it.title.lowercase() }
private val titleDescendingComparator = compareByDescending<NoteEntity> { it.title.lowercase() }

fun NoteRepository.getNotes(
    noteOrder: NoteOrder = NoteOrder.Date(OrderType.Descending),
    filter: NoteFilter = NoteFilter.All,
    query: String = "",
): Flow<List<NoteEntity>> {
    val notes = when {
        query.isNotEmpty() -> getNotesByKeyWord(query)
        filter is NoteFilter.Tag -> getNotesByTag(filter.name)
        filter == NoteFilter.Favorites -> getFavoriteNotes()
        else -> getAllNotes()
    }
    return notes.map { sortNotes(it, noteOrder) }.flowOn(Dispatchers.Default)
}

private fun sortNotes(notes: List<NoteEntity>, noteOrder: NoteOrder): List<NoteEntity> =
    when (noteOrder) {
        is NoteOrder.Title -> notes.sortedWith(
            when (noteOrder.orderType) {
                OrderType.Ascending -> titleAscendingComparator
                OrderType.Descending -> titleDescendingComparator
            }
        )

        is NoteOrder.Date -> when (noteOrder.orderType) {
            OrderType.Ascending -> notes.asReversed() // a view, not a copy
            OrderType.Descending -> notes
        }
    }
