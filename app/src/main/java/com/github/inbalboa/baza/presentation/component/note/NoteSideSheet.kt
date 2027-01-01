package com.github.inbalboa.baza.presentation.component.note

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DrawerDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.text.isDigitsOnly
import com.github.inbalboa.baza.R
import com.github.inbalboa.baza.presentation.state.TextState
import com.github.inbalboa.baza.presentation.theme.ArrowRight
import com.github.inbalboa.baza.presentation.util.Constants.NAV_ANIMATION_TIME
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.text.NumberFormat
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

@Composable
fun NoteSideSheet(
    isDrawerOpen: Boolean,
    onDismiss: () -> Unit,
    isLargeScreen: Boolean,
    title: String,
    animationDuration: Int = NAV_ANIMATION_TIME,
    maskColor: Color = Color.Black,
    content: @Composable ColumnScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val windowSize = LocalWindowInfo.current.containerDpSize
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val drawerWidth = remember(windowSize, isLargeScreen) {
        if (isLargeScreen) windowSize.width / 3 else windowSize.width * 2 / 3
    }

    val drawerWidthPx = remember(density, drawerWidth) { with(density) { drawerWidth.toPx() } }

    val offsetX = remember { Animatable(drawerWidthPx) }
    val maskAlpha = remember { Animatable(0f) }
    var cancelledBackGestures by remember { mutableIntStateOf(0) }
    val isOnScreen by remember(drawerWidthPx) { derivedStateOf { offsetX.value < drawerWidthPx } }

    LaunchedEffect(isDrawerOpen, cancelledBackGestures) {
        if (isDrawerOpen) {
            keyboardController?.hide()
            focusManager.clearFocus()
        }
        val targetMaskAlpha = if (isDrawerOpen) 0.6f else 0f
        val targetOffsetX = if (isDrawerOpen) 0f else drawerWidthPx

        launch {
            maskAlpha.animateTo(
                targetValue = targetMaskAlpha,
                animationSpec = tween(durationMillis = animationDuration)
            )
        }

        launch {
            offsetX.animateTo(
                targetValue = targetOffsetX,
                animationSpec = tween(durationMillis = animationDuration)
            )
        }
    }

    PredictiveBackHandler(enabled = isDrawerOpen) { progress: Flow<BackEventCompat> ->
        try {
            progress.collect { event ->
                scope.launch {
                    val newOffset = drawerWidthPx + drawerWidthPx * (event.progress - 1f)
                    offsetX.snapTo(newOffset)
                    val newAlpha = 0.6f * (1f - event.progress)
                    maskAlpha.snapTo(newAlpha)
                }
            }
            onDismiss()
        } catch (e: CancellationException) {
            // Cancelled with the gesture, this coroutine cannot animate: the effect above brings the sheet back
            cancelledBackGestures++
            throw e
        }
    }

    Box(Modifier.fillMaxSize()) {

        val showMask by remember { derivedStateOf { maskAlpha.value > 0f } }
        if (showMask) {
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(maskColor.copy(alpha = maskAlpha.value))
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { onDismiss() })
                    }
            )
        }

        // Closed, it leaves the composition instead of laying out its content off-screen
        if (isDrawerOpen || isOnScreen) Surface(
            modifier = Modifier
                .fillMaxHeight()
                .width(drawerWidth)
                .offset { IntOffset(x = offsetX.value.roundToInt(), y = 0) }
                .align(Alignment.CenterEnd)
                .pointerInput(Unit) {},
            color = DrawerDefaults.modalContainerColor.copy(alpha = 0.95f),
            shape = MaterialTheme.shapes.extraLarge.copy(
                topEnd = CornerSize(0),
                bottomEnd = CornerSize(0)
            ),
            tonalElevation = DrawerDefaults.ModalDrawerElevation
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(end = 8.dp)
            ) {
                Text(
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp),
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                content()
            }
        }
    }
}

@Composable
fun NoteOutline(outline: HeaderNode, onHeaderClick: (IntRange) -> Unit) = LazyColumn {
    items(outline.children) { header ->
        HeaderItem(header = header, depth = 0, onHeaderClick = onHeaderClick)
    }
}

@Composable
fun NoteOverview(file: String, edited: String, content: CharSequence) = SelectionContainer {
    val text = remember(content) { TextState.fromText(content) }
    Column(Modifier.padding(start = 16.dp, end = 12.dp)) {
        NoteSideSheetItem(key = stringResource(R.string.file), value = file, shouldFormat = false)
        NoteSideSheetItem(key = stringResource(R.string.edited), value = edited)
        NoteSideSheetItem(key = stringResource(R.string.char_count), value = text.charCount.toString())
        NoteSideSheetItem(key = stringResource(R.string.word_count), value = text.wordCountWithPunctuation.toString())
        NoteSideSheetItem(
            key = stringResource(R.string.word_count_without_punctuation),
            value = text.wordCountWithoutPunctuation.toString()
        )
        NoteSideSheetItem(key = stringResource(R.string.line_count), value = text.lineCount.toString())
        NoteSideSheetItem(key = stringResource(R.string.paragraph_count), value = text.paragraphCount.toString())
    }
}

@Composable
private fun NoteSideSheetItem(
    key: String,
    value: String,
    shouldFormat: Boolean = true
) = Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Start
) {
    val formattedValue = remember(value, shouldFormat) {
        if (value.isBlank()) return@remember ""
        if (!value.isDigitsOnly() || !shouldFormat) return@remember value
        try {
            NumberFormat.getNumberInstance().format(value.toInt())
        } catch (e: IllegalArgumentException) {
            e.printStackTrace()
            value
        } catch (e: NumberFormatException) {
            e.printStackTrace()
            value
        }
    }

    val annotatedString = buildAnnotatedString {
        withStyle(
            SpanStyle(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            append("$key: ")
        }
        withStyle(
            SpanStyle(
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            append(formattedValue)
        }
    }

    Text(
        text = annotatedString,
        style = MaterialTheme.typography.bodyLarge
    )
}

@Stable
data class HeaderNode(
    val title: String,
    val level: Int,
    val range: IntRange,
    val children: MutableList<HeaderNode> = mutableListOf()
)

@Composable
private fun HeaderItem(
    header: HeaderNode,
    depth: Int,
    onHeaderClick: (IntRange) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(true) }
    Row(
        modifier = Modifier
            .padding(start = (depth * 8).dp)
            .fillMaxWidth()
            .heightIn(min = 32.dp)
            .clickable {
                onHeaderClick(header.range)
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (header.children.isNotEmpty()) {
            IconButton(
                modifier = Modifier.size(32.dp),
                onClick = {
                    if (header.children.isNotEmpty()) {
                        expanded = !expanded
                    }
                }
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Default.ArrowDropDown
                    else Icons.AutoMirrored.Filled.ArrowRight,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    contentDescription = null
                )
            }
        } else {
            Spacer(modifier = Modifier.width(32.dp))
        }

        Text(
            text = header.title,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge
        )
    }

    if (expanded) {
        header.children.forEach { child ->
            HeaderItem(
                header = child,
                depth = depth + 1,
                onHeaderClick = onHeaderClick
            )
        }
    }
}
