package com.github.inbalboa.baza.presentation.event

sealed interface TagEvent {
    val tag: String

    data class Rename(override val tag: String, val newName: String) : TagEvent
    data class Delete(override val tag: String) : TagEvent
}
