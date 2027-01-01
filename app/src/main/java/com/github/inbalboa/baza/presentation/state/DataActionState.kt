package com.github.inbalboa.baza.presentation.state

import androidx.compose.runtime.Stable

@Stable
data class DataActionState(
    val loading: Boolean = false,
    val progress: Float = 0f,
    val message: String = ""
)