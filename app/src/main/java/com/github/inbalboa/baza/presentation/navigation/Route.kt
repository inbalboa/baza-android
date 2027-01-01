package com.github.inbalboa.baza.presentation.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed class Screen {
    @Serializable
    data object Home : Screen()

    // A new note (NEW_NOTE_ID) gets the tag of the list it is created from, or is a favorite there
    @Serializable
    data class Note(val id: String, val sharedContent: String = "", val tag: String? = null, val favorited: Boolean = false) : Screen()

    @Serializable
    data object Settings : Screen()
}
