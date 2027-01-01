package com.github.inbalboa.baza.presentation.state

import androidx.compose.runtime.Stable

@Stable
data class NoteState(
    val id: String? = null,
    val tags: List<String> = emptyList(),
    val favorited: Boolean = false,
    val timestamp: Long? = null
)