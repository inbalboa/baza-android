package com.github.inbalboa.baza.presentation.component.note

import android.content.ClipData
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.content.MediaType
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.consume
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.content.hasMediaType
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.delete
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.github.inbalboa.baza.R
import com.github.inbalboa.baza.presentation.theme.scaled
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalFoundationApi::class, FlowPreview::class)
@Composable
fun MarkdownTextField(
    modifier: Modifier,
    state: TextFieldState,
    scrollState: ScrollState,
    readMode: Boolean,
    showLineNumbers: Boolean,
    fontScale: Float,
    isLintActive: Boolean,
    headerRange: IntRange?,
    findAndReplaceState: FindAndReplaceState,
    searchMatches: List<Pair<Int, Int>>,
    onFindAndReplaceUpdate: (FindAndReplaceState) -> Unit,
    onListButtonClick: () -> Unit,
    onTableButtonClick: () -> Unit,
    onTaskButtonClick: () -> Unit,
    onLinkButtonClick: () -> Unit,
    onImageButtonClick: () -> Unit,
    onAudioButtonClick: () -> Unit,
    onVideoButtonClick: () -> Unit,
    onImageReceived: (List<Uri>) -> Unit
) {

    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    val receiveContentListener = remember {
        ReceiveContentListener { transferableContent ->
            when {
                transferableContent.hasMediaType(MediaType.Text) -> {
                    transferableContent.consume { item: ClipData.Item ->
                        val hasText = item.text.isNotEmpty()
                        if (hasText) {
                            state.edit { addInNewLine(item.text.toString()) }
                        }
                        hasText
                    }
                }

                transferableContent.hasMediaType(MediaType.Image) -> {
                    val receivedImages = mutableListOf<Uri>()
                    transferableContent.consume { item: ClipData.Item ->
                        item.uri.let {
                            receivedImages.add(it)
                        }
                        true
                    }.also {
                        onImageReceived(receivedImages)
                    }
                }

                else -> transferableContent
            }
        }
    }

    var lintErrors by remember { mutableStateOf(emptyList<Pair<Int, Int>>()) }
    // Animates only while there is a squiggle to draw; read in draw, so it never recomposes
    val phase = if (isLintActive && lintErrors.isNotEmpty()) {
        rememberInfiniteTransition(label = "wavy-line").animateFloat(
            initialValue = 0f,
            targetValue = 2f * PI.toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(1000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave-phase"
        )
    } else null

    // Lints after a pause in typing, one pass at a time, off the main thread
    LaunchedEffect(isLintActive) {
        if (!isLintActive) {
            lintErrors = emptyList()
            return@LaunchedEffect
        }
        snapshotFlow { state.text }.debounce(300.milliseconds).collectLatest { text ->
            lintErrors = withContext(Dispatchers.Default) { MarkdownLint().validate(text.toString()) }
        }
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    var actualLinePositions by remember { mutableStateOf(emptyList<Pair<Int, Float>>()) }
    val currentLine by remember {
        derivedStateOf {
            actualLinePositions.indexOfLast { [startIndex, _] ->
                startIndex <= state.selection.start
            }.coerceAtLeast(0)
        }
    }

    LaunchedEffect(findAndReplaceState.searchWord, searchMatches, findAndReplaceState.scrollDirection) {
        val layout = textLayoutResult
        if (searchMatches.isNotEmpty() && layout != null && findAndReplaceState.scrollDirection != null) {
            currentIndex = when (findAndReplaceState.scrollDirection) {
                ScrollDirection.NEXT -> (currentIndex + 1) % searchMatches.size
                ScrollDirection.PREVIOUS -> if (currentIndex <= 0) searchMatches.size - 1 else currentIndex - 1
            }

            val targetMatch = searchMatches[currentIndex]
            val bounds = layout.getBoundingBox(targetMatch.first)
            val scrollPosition = (bounds.top - 50f).toInt().coerceAtLeast(0)
            scrollState.animateScrollTo(scrollPosition)
            onFindAndReplaceUpdate(findAndReplaceState.copy(scrollDirection = null))
        }
    }

    LaunchedEffect(headerRange) {
        headerRange?.let {
            textLayoutResult?.let { layout ->
                val bounds = layout.getBoundingBox(headerRange.first)
                val scrollPosition = (bounds.top - 50f).toInt().coerceAtLeast(0)
                scrollState.animateScrollTo(scrollPosition)
            }
        }
    }

    LaunchedEffect(findAndReplaceState.replaceType) {
        if (findAndReplaceState.replaceType != null && findAndReplaceState.searchWord.isNotBlank()) {
            if (findAndReplaceState.replaceType == ReplaceType.ALL) {
                val currentText = state.text.toString()
                val newText = currentText.replace(
                    findAndReplaceState.searchWord,
                    findAndReplaceState.replaceWord
                )
                state.setTextAndPlaceCursorAtEnd(newText)
            } else if (findAndReplaceState.replaceType == ReplaceType.CURRENT) {
                if (searchMatches.isEmpty() || currentIndex >= searchMatches.size) return@LaunchedEffect
                val [startIndex, endIndex] = searchMatches[currentIndex]
                state.edit {
                    replace(startIndex, endIndex, findAndReplaceState.replaceWord)
                }
            }
            onFindAndReplaceUpdate(findAndReplaceState.copy(replaceType = null))
        }
    }

    // Follows each new layout off the main thread, without recomposing on every keystroke
    LaunchedEffect(showLineNumbers) {
        if (!showLineNumbers) {
            actualLinePositions = emptyList()
            return@LaunchedEffect
        }
        snapshotFlow { textLayoutResult }.filterNotNull().collectLatest { layout ->
            actualLinePositions = withContext(Dispatchers.Default) {
                val text = layout.layoutInput.text.text
                val newLines = ArrayList<Pair<Int, Float>>(text.count { it == '\n' } + 1)

                newLines.add(0 to layout.getLineTop(0))

                var lineStartIndex: Int
                text.forEachIndexed { index, char ->
                    if (char == '\n') {
                        lineStartIndex = index + 1
                        val lineNumber = layout.getLineForOffset(lineStartIndex)
                        newLines.add(lineStartIndex to layout.getLineTop(lineNumber))
                    }
                }
                newLines
            }
        }
    }

    val textStyle = MaterialTheme.typography.bodyLarge.scaled(fontScale)

    Row(modifier) {
        if (showLineNumbers) {
            LineNumbersColumn(
                currentLine = currentLine,
                actualLinePositions = actualLinePositions,
                bodyStyle = textStyle,
                scrollProvider = { scrollState.value }
            )
            VerticalDivider()
        }

        BasicTextField(
            modifier = Modifier
                .padding(start = if (showLineNumbers) 4.dp else 16.dp, end = 16.dp)
                .fillMaxSize()
                .contentReceiver(receiveContentListener)
                // An arrow the cursor cannot move by would carry focus out of the editor, on phones into the hidden preview
                .focusProperties {
                    up = FocusRequester.Cancel
                    down = FocusRequester.Cancel
                    left = FocusRequester.Cancel
                    right = FocusRequester.Cancel
                }
                .onPreviewKeyEvent { keyEvent ->
                    keyEvent.type == KeyEventType.KeyDown && if (keyEvent.isCtrlPressed) {
                        if (keyEvent.isShiftPressed) {
                            when (keyEvent.key) {
                                Key.K -> {
                                    state.edit { inlineCode() }
                                    true
                                }

                                Key.M -> {
                                    state.edit { inlineMath() }
                                    true
                                }

                                Key.Q -> {
                                    state.edit { quote() }
                                    true
                                }

                                Key.R -> {
                                    state.edit { addRule() }
                                    true
                                }

                                Key.L -> {
                                    onListButtonClick()
                                    true
                                }

                                Key.T -> {
                                    onTaskButtonClick()
                                    true
                                }

                                Key.D -> {
                                    state.edit { addMermaid() }
                                    true
                                }

                                Key.I -> {
                                    onImageButtonClick()
                                    true
                                }

                                Key.A -> {
                                    onAudioButtonClick()
                                    true
                                }

                                Key.V -> {
                                    onVideoButtonClick()
                                    true
                                }

                                else -> false
                            }
                        } else {
                            when (keyEvent.key) {
                                Key.B -> {
                                    state.edit { bold() }
                                    true
                                }

                                Key.I -> {
                                    state.edit { italic() }
                                    true
                                }

                                Key.U -> {
                                    state.edit { underline() }
                                    true
                                }

                                Key.D -> {
                                    state.edit { strikeThrough() }
                                    true
                                }

                                Key.M -> {
                                    state.edit { highlight() }
                                    true
                                }

                                Key.T -> {
                                    onTableButtonClick()
                                    true
                                }

                                Key.K -> {
                                    onLinkButtonClick()
                                    true
                                }

                                Key.NumPad1, Key.One -> {
                                    state.edit { addHeader(1) }
                                    true
                                }

                                Key.NumPad2, Key.Two -> {
                                    state.edit { addHeader(2) }
                                    true
                                }

                                Key.NumPad3, Key.Three -> {
                                    state.edit { addHeader(3) }
                                    true
                                }

                                Key.NumPad4, Key.Four -> {
                                    state.edit { addHeader(4) }
                                    true
                                }

                                Key.NumPad5, Key.Five -> {
                                    state.edit { addHeader(5) }
                                    true
                                }

                                Key.NumPad6, Key.Six -> {
                                    state.edit { addHeader(6) }
                                    true
                                }

                                else -> false
                            }
                        }

                    } else {
                        when (keyEvent.key) {
                            Key.Enter, Key.NumPadEnter -> {
                                when (val enter = listEnter(state.text, state.selection.start)) {
                                    is ListEnter.ClearItem -> state.edit { delete(enter.start, enter.end) }
                                    is ListEnter.NewLine -> state.edit { add("\n" + enter.prefix) }
                                }
                                true
                            }

                            else -> false
                        }
                    }
                },
            scrollState = scrollState,
            readOnly = readMode,
            state = state,
            textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            onTextLayout = { result -> textLayoutResult = result.invoke() },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.None
            ),
            decorator = { innerTextField ->
                Box(
                    modifier = Modifier
                        .clipToBounds()
                        .drawBehind {
                            textLayoutResult?.let { layoutResult ->
                                val scrollOffset = Offset(0f, -scrollState.value.toFloat())
                                val textLength = state.text.length

                                if (!readMode && findAndReplaceState.searchWord.isNotBlank()) {
                                    withTransform({
                                        translate(
                                            scrollOffset.x,
                                            scrollOffset.y
                                        )
                                    }) {
                                        searchMatches.forEachIndexed { index, [start, end] ->
                                            if (end in (start + 1)..textLength) {
                                                val path =
                                                    layoutResult.getPathForRange(start, end)
                                                drawPath(
                                                    path = path,
                                                    color = if (index == currentIndex) Color.Green else Color.Cyan,
                                                    alpha = 0.5f,
                                                )
                                            }
                                        }
                                    }
                                }

                                if (isLintActive) {
                                    withTransform({
                                        translate(
                                            scrollOffset.x,
                                            scrollOffset.y
                                        )
                                    }) {
                                        lintErrors.forEach { [start, end] ->
                                            if (end in (start + 1)..textLength) {
                                                val path =
                                                    layoutResult.getPathForRange(start, end)
                                                drawWavyUnderline(this, path, phase?.value ?: 0f)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                ) {
                    if (state.text.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.content),
                            style = textStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}

private fun drawWavyUnderline(
    drawScope: DrawScope,
    path: Path,
    phase: Float,
    amplitude: Float = 3f,
    wavelength: Float = 25f
) {
    val bounds = path.getBounds()

    val pointCount = ((bounds.right - bounds.left) * 2).toInt()
    if (pointCount <= 0) return

    val startX = bounds.left
    val y = bounds.bottom + 2f
    val points = List(pointCount) { i ->
        val x = startX + i * 0.5f
        Offset(x, y + amplitude * sin((x * (2f * PI / wavelength)) + phase).toFloat())
    }

    drawScope.drawPoints(
        points = points,
        pointMode = PointMode.Polygon,
        color = Color.Red,
        strokeWidth = 1.5f,
        cap = StrokeCap.Round
    )
}
