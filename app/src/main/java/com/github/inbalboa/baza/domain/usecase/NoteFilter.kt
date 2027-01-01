package com.github.inbalboa.baza.domain.usecase

import java.io.Serializable

/** What the main list shows; Serializable, so the main screen keeps it with rememberSaveable. */
sealed interface NoteFilter : Serializable {
    data object All : NoteFilter
    data object Favorites : NoteFilter
    data class Tag(val name: String) : NoteFilter
}
