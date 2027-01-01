package com.github.inbalboa.baza.presentation.event

sealed interface UiEvent {
    data object NavigateBack : UiEvent
}