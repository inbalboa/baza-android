package com.github.inbalboa.baza.presentation.component.main

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.inbalboa.baza.MainActivity
import com.github.inbalboa.baza.R
import com.github.inbalboa.baza.presentation.event.ListEvent
import com.github.inbalboa.baza.presentation.theme.DeleteForever
import com.github.inbalboa.baza.presentation.theme.History
import com.github.inbalboa.baza.presentation.util.Constants
import com.github.inbalboa.baza.presentation.util.Constants.DEFAULT_MAX_LINES
import com.github.inbalboa.baza.presentation.viewmodel.SharedViewModel
import kotlinx.coroutines.launch


/** A search icon for a top bar, opening a full-screen search with the recent searches. */
@Composable
fun SearchButton(
    searchBarState: SearchBarState,
    query: String,
    enabled: Boolean,
    viewModel: SharedViewModel = hiltViewModel(LocalActivity.current as MainActivity)
) {

    val historySet by viewModel.historyStateFlow.collectAsStateWithLifecycle()

    val textFieldState = rememberTextFieldState()
    val scope = rememberCoroutineScope()

    fun search(text: String) {
        if (text.isNotEmpty()) {
            // The 30 latest searches and this one
            viewModel.putPreferenceValue(Constants.Preferences.SEARCH_HISTORY, historySet.toList().takeLast(30).toSet() + text)
        }
        viewModel.onListEvent(ListEvent.Search(text))
        scope.launch { searchBarState.animateToCollapsed() }
    }

    IconButton(
        enabled = enabled,
        onClick = {
            // Opens with the query the list shows, empty over the full list
            textFieldState.setTextAndPlaceCursorAtEnd(query)
            scope.launch { searchBarState.animateToExpanded() }
        }
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = stringResource(R.string.search)
        )
    }

    ExpandedFullScreenSearchBar(
        state = searchBarState,
        inputField = {
            SearchBarDefaults.InputField(
                textFieldState = textFieldState,
                searchBarState = searchBarState,
                onSearch = { search(it) },
                placeholder = { Text(text = stringResource(R.string.search)) },
                leadingIcon = {
                    IconButton(onClick = { search(textFieldState.text.toString()) }) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search"
                        )
                    }
                },
                trailingIcon = {
                    IconButton(onClick = {
                        if (textFieldState.text.isNotEmpty()) {
                            textFieldState.clearText()
                        } else {
                            search("")
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Outlined.Clear,
                            contentDescription = "Clear"
                        )
                    }
                },
            )
        },
        shadowElevation = 8.dp
    ) {

        if (historySet.isEmpty()) return@ExpandedFullScreenSearchBar

        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            leadingContent = {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = "History"
                )
            },
            content = { Text(text = stringResource(R.string.search_history)) },
            trailingContent = {
                Icon(
                    modifier = Modifier.clickable {
                        viewModel.putPreferenceValue(
                            Constants.Preferences.SEARCH_HISTORY,
                            setOf<String>()
                        )
                    },
                    imageVector = Icons.Outlined.DeleteForever,
                    contentDescription = "Clear History"
                )
            }
        )

        FlowRow(
            modifier = Modifier.padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            maxLines = DEFAULT_MAX_LINES
        ) {
            historySet.reversed().forEach {
                SuggestionChip(
                    modifier = Modifier.defaultMinSize(48.dp),
                    onClick = { textFieldState.setTextAndPlaceCursorAtEnd(it) },
                    label = {
                        Text(
                            text = it,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    })
            }
        }
    }
}
