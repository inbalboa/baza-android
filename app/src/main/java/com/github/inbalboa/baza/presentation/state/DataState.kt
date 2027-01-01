package com.github.inbalboa.baza.presentation.state

import androidx.compose.runtime.Stable
import com.github.inbalboa.baza.data.local.entity.NoteEntity
import com.github.inbalboa.baza.domain.usecase.NoteOrder
import com.github.inbalboa.baza.domain.usecase.OrderType

@Stable
data class DataState(
    val notes: List<NoteEntity> = emptyList(),
    val noteOrder: NoteOrder = NoteOrder.Date(OrderType.Descending),
    val isOrderSectionVisible: Boolean = false,
    // What the notes were searched by, empty for the filtered list
    val query: String = ""
)