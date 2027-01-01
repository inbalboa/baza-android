package com.github.inbalboa.baza.presentation.component.setting

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.inbalboa.baza.R
import com.github.inbalboa.baza.data.local.entity.NoteEntity
import com.github.inbalboa.baza.presentation.component.main.AdaptiveNoteCard
import com.github.inbalboa.baza.presentation.component.main.Timeline
import com.github.inbalboa.baza.presentation.state.ListNoteContentDisplayMode
import com.github.inbalboa.baza.presentation.state.ListNoteContentDisplayMode.Companion.toInt
import com.github.inbalboa.baza.presentation.state.maxLines
import com.github.inbalboa.baza.presentation.state.textOverflow
import com.github.inbalboa.baza.presentation.state.ListNoteContentOverflowStyle.Companion.toInt
import com.github.inbalboa.baza.presentation.state.ListNoteContentSize.Companion.toInt
import com.github.inbalboa.baza.presentation.util.Constants
import com.github.inbalboa.baza.presentation.util.rememberDateTimeFormatter
import com.github.inbalboa.baza.presentation.viewmodel.SharedViewModel

@Composable
fun ListPane(sharedViewModel: SharedViewModel) {

    val settingsState by sharedViewModel.settingsStateFlow.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize()) {

        AnimatedVisibility(
            visible = settingsState.isListView,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Timeline(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .padding(start = 8.dp),
                thickness = 2.dp
            )
        }

        val density = LocalDensity.current
        var panelHeight by remember { mutableStateOf(0.dp) }
        // Room to scroll the last samples above the panel, which covers them otherwise
        val contentPadding = remember(settingsState.isListView, panelHeight) {
            PaddingValues(
                start = if (settingsState.isListView) 5.dp else 16.dp,
                end = 16.dp,
                bottom = panelHeight + 8.dp
            )
        }

        val state = rememberLazyStaggeredGridState()
        val dateTimeFormatter = rememberDateTimeFormatter()
        LazyVerticalStaggeredGrid(
            modifier = Modifier.fillMaxSize(),
            state = state,
            columns = if (!settingsState.isListView) StaggeredGridCells.Adaptive(160.dp)
            else StaggeredGridCells.Fixed(1),
            verticalItemSpacing = 8.dp,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = contentPadding,
            content = {
                items(
                    items = noteSamples,
                    contentType = { item: NoteEntity -> item }
                ) { note ->
                    AdaptiveNoteCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                        isListView = settingsState.isListView,
                        displayedNote = note,
                        dateFormatter = dateTimeFormatter,
                        contentMaxLines = settingsState.enumContentSize.maxLines,
                        contentTextOverflow = settingsState.enumOverflowStyle.textOverflow,
                        isRaw = settingsState.enumDisplayMode == ListNoteContentDisplayMode.RAW,
                        isEditMode = false,
                        isNoteSelected = false,
                        onLongClick = { },
                        onSelectNote = { }
                    )
                }
            }
        )

        val displayStyles = listOf(
            stringResource(R.string.raw),
            stringResource(R.string.preview)
        )
        val overflowStyles = listOf(
            stringResource(R.string.ellipsis),
            stringResource(R.string.clip)
        )
        val sizeStyles = listOf(
            stringResource(R.string.default_size),
            stringResource(R.string.compact),
            stringResource(R.string.flat)
        )

        AnimatedVisibility(
            !state.isScrollInProgress,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Card(
                // Measured on the card, not on AnimatedVisibility, which shrinks to nothing while hidden
                modifier = Modifier
                    .onSizeChanged { panelHeight = with(density) { it.height.toDp() } }
                    .padding(horizontal = 16.dp)
                    .navigationBarsPadding(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(8.dp)
                )
            ) {
                SettingsHeader(stringResource(R.string.display_style))
                SegmentedSetting(
                    options = displayStyles,
                    selected = settingsState.enumDisplayMode.toInt(),
                    onSelect = { sharedViewModel.putPreferenceValue(Constants.Preferences.ENUM_DISPLAY_MODE, it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                ) { _, label -> Text(label) }
                SettingsHeader(stringResource(R.string.text_overflow))
                SegmentedSetting(
                    options = overflowStyles,
                    selected = settingsState.enumOverflowStyle.toInt(),
                    onSelect = { sharedViewModel.putPreferenceValue(Constants.Preferences.ENUM_OVERFLOW_STYLE, it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                ) { _, label -> Text(label) }
                SettingsHeader(stringResource(R.string.card_size))
                SegmentedSetting(
                    options = sizeStyles,
                    selected = settingsState.enumContentSize.toInt(),
                    onSelect = { sharedViewModel.putPreferenceValue(Constants.Preferences.ENUM_CONTENT_SIZE, it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .padding(horizontal = 8.dp)
                ) { _, label -> Text(label) }
            }
        }
    }
}

// A long, an untitled and an empty note, in several languages, to preview the list settings
private val noteSamples = listOf(
    NoteEntity(
        title = "Sample Note 1",
        content = """This is a **very long** note content for sample note 1. 
            |It's designed to _test_ the display of long text when it _overflows_. 
            |> Note: ++**"The quick brown fox jumps over the lazy dog"**++ is a pangram, a sentence that uses every letter of the English alphabet at least once. 
            |This makes it ideal for testing text rendering, as it ensures that all characters are displayed ==correctly==.
            |It's also useful for evaluating how the UI handles different letter shapes and sizes.
            |Repeated content for testing text overflow: 
            |- The quick brown fox jumps over the lazy dog. 
            |- The quick brown fox jumps over the lazy dog. 
            |- The quick brown fox jumps over the lazy dog. 
            |- The quick brown fox jumps over the lazy dog. 
            |- The quick brown fox jumps over the lazy dog. 
            |- The quick brown fox jumps over the lazy dog. 
            |- The quick brown fox jumps over the lazy dog. 
            |- The quick brown fox jumps over the lazy dog. 
            |- The quick brown fox jumps over the lazy dog. 
            |- The quick brown fox jumps over the lazy dog. 
            |- The quick brown fox jumps over the lazy dog. 
            |- The quick brown fox jumps over the lazy dog. 
            |- The quick brown fox jumps over the lazy dog.
            |The End.""".trimMargin(),
        timestamp = System.currentTimeMillis()
    ),
    NoteEntity(
        title = "",
        content = "这是第二个笔记的示例内容，用来展示当~~笔记标题为空~~时的情况。",
        timestamp = System.currentTimeMillis() - 1000
    ),
    NoteEntity(
        title = "Beispielnotiz 3",
        content = "Dies ist der Inhalt der Beispielnotiz 3.",
        timestamp = System.currentTimeMillis() - 2000
    ),
    NoteEntity(
        title = "Örnek Not 4",
        content = "",
        timestamp = System.currentTimeMillis() - 3000,
    )
)
