package com.github.inbalboa.baza.domain.usecase

import com.github.inbalboa.baza.data.local.entity.NoteEntity
import com.github.inbalboa.baza.domain.repository.NoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class GetNotes(
    private val repository: NoteRepository
) {
    private val titleAscendingComparator = compareBy<NoteEntity> { it.title.lowercase() }
    private val titleDescendingComparator = compareByDescending<NoteEntity> { it.title.lowercase() }

    operator fun invoke(
        noteOrder: NoteOrder = NoteOrder.Date(OrderType.Descending),
        filter: NoteFilter = NoteFilter.All,
    ): Flow<List<NoteEntity>> = when (filter) {
        NoteFilter.All -> repository.getAllNotes()
        NoteFilter.Favorites -> repository.getFavoriteNotes()
        is NoteFilter.Tag -> repository.getNotesByTag(filter.name)
    }.map { sortNotes(it, noteOrder) }.flowOn(Dispatchers.Default)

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
}
