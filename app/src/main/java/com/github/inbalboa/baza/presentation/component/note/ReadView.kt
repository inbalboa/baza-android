package com.github.inbalboa.baza.presentation.component.note

import android.content.Context
import android.graphics.ImageDecoder
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.github.inbalboa.baza.data.local.resolveAttachment
import com.github.inbalboa.baza.presentation.component.image.FullscreenImageDialog
import com.github.inbalboa.baza.presentation.theme.scaled
import com.github.inbalboa.baza.presentation.util.LINK_STYLE
import com.github.inbalboa.baza.presentation.util.rememberCustomTabsIntent
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownCodeFence
import com.mikepenz.markdown.compose.elements.MarkdownHighlightedCode
import com.mikepenz.markdown.compose.elements.MarkdownHighlightedCodeBlock
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.elements.MarkdownCheckBox
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.ImageData
import com.mikepenz.markdown.model.ImageTransformer
import com.mikepenz.markdown.model.rememberMarkdownState
import dev.maradona.render.MaradonaDiagram
import dev.maradona.theme.material3.rememberMaterial3MaradonaTheme
import dev.snipme.highlights.Highlights
import dev.snipme.highlights.model.SyntaxThemes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.filterNotNull
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.ast.getTextInNode
import java.net.URL
import java.nio.ByteBuffer
import kotlin.math.roundToInt
import kotlin.math.sqrt

// Mermaid in HTML, as notes written for the earlier WebView preview have it: an element of the mermaid class
private val MERMAID_HTML = Regex("""<(pre|div)\b[^>]*\bclass="mermaid"[^>]*>(.*)</\1>""", RegexOption.DOT_MATCHES_ALL)

// A web image bigger than this is not shown
private const val MAX_DOWNLOAD = 32 shl 20

/** The note rendered natively, following the editor's scroll while shown. */
@Composable
fun ReadView(
    modifier: Modifier = Modifier,
    text: String,
    scrollState: ScrollState,
    isShown: Boolean,
    isAppInDarkMode: Boolean,
    fontScale: Float
) {
    val context = LocalContext.current

    // Hidden, the preview keeps the text it had instead of parsing it again after every pause in typing
    val frozenText = remember(isShown) { text }
    // retainState keeps the last text on screen while the new one is parsed, instead of a blank page
    val markdownState = rememberMarkdownState(if (isShown) text else frozenText, retainState = true)

    val previewScrollState = rememberScrollState()
    // Also when the preview's own height changes, as when an image loads
    LaunchedEffect(isShown) {
        if (!isShown) return@LaunchedEffect
        snapshotFlow {
            val editorMax = scrollState.measuredMax ?: return@snapshotFlow null
            val previewMax = previewScrollState.measuredMax ?: return@snapshotFlow null
            if (editorMax == 0) 0 else (scrollState.value.toLong() * previewMax / editorMax).toInt()
        }.filterNotNull().collect { previewScrollState.dispatchRawDelta((it - previewScrollState.value).toFloat()) }
    }

    val customTabsIntent = rememberCustomTabsIntent()
    val uriHandler = remember(context, customTabsIntent) {
        object : UriHandler {
            override fun openUri(uri: String) {
                if (uri.isWebLink()) customTabsIntent.launchUrl(context, uri.toUri())
            }
        }
    }

    var openedImage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val images = remember(context, scope) { NoteImages(context, scope) { openedImage = it } }

    val components = remember(isAppInDarkMode) {
        val highlights = Highlights.Builder().theme(SyntaxThemes.default(darkMode = isAppInDarkMode))
        markdownComponents(
            codeFence = { model ->
                MarkdownCodeFence(model.content, model.node, model.typography.code) { code, language, style ->
                    if (language == "mermaid") Mermaid(code) else MarkdownHighlightedCode(code, language, style, highlights)
                }
            },
            codeBlock = { MarkdownHighlightedCodeBlock(it.content, it.node, it.typography.code, highlights) },
            checkbox = { MarkdownCheckBox(it.content, it.node, it.typography.text) },
            // Called for every element the library does not render, so HTML blocks show nothing but Mermaid
            custom = { type, model ->
                if (type == MarkdownElementTypes.HTML_BLOCK) {
                    MERMAID_HTML.find(model.node.getTextInNode(model.content))?.let { Mermaid(it.groupValues[2].trimIndent()) }
                }
            }
        )
    }

    val body = MaterialTheme.typography.bodyLarge.scaled(fontScale)
    // GitHub's heading sizes, relative to the text
    fun heading(em: Float) = body.scaled(em).copy(fontWeight = FontWeight.Bold)
    val typography = markdownTypography(
        h1 = heading(2f),
        h2 = heading(1.5f),
        h3 = heading(1.25f),
        h4 = heading(1f),
        h5 = heading(0.875f),
        h6 = heading(0.85f),
        text = body,
        code = MaterialTheme.typography.bodyMedium.scaled(fontScale).copy(fontFamily = FontFamily.Monospace),
        quote = body,
        paragraph = body,
        ordered = body,
        bullet = body,
        textLink = TextLinkStyles(LINK_STYLE),
        alertTitle = body.copy(fontWeight = FontWeight.Bold)
    )

    CompositionLocalProvider(LocalUriHandler provides uriHandler) {
        SelectionContainer(modifier) {
            // shortcut: its Column composes every block and loads every image at once; use LazyMarkdownSuccess if long notes lag
            Markdown(
                markdownState = markdownState,
                typography = typography,
                modifier = Modifier.fillMaxSize().verticalScroll(previewScrollState).padding(horizontal = 16.dp),
                imageTransformer = images,
                components = components
            )
        }
    }

    openedImage?.let { FullscreenImageDialog(link = it, onDismiss = { openedImage = null }) }
}

@Composable
private fun Mermaid(source: String) = MaradonaDiagram(
    source = source,
    modifier = Modifier.fillMaxWidth(),
    theme = rememberMaterial3MaradonaTheme(),
    // Its pinch and drag would take over the page's scroll
    zoomEnabled = false
)

/** `@attachment/` images from the repository, web ones from the network; a tap passes the link to [onClick]. */
private class NoteImages(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onClick: (String) -> Unit
) : ImageTransformer {
    // One load per link: the library asks for an image in a paragraph twice at once, and again whenever its block moves
    private val loads = HashMap<String, Deferred<ImageBitmap?>>()

    @OptIn(ExperimentalCoroutinesApi::class)
    @Composable
    override fun transform(link: String): ImageData? {
        // A finished load shows at once, without a blank frame
        val image by produceState(loads[link]?.takeIf { it.isCompleted }?.getCompleted(), link) {
            value = loads.getOrPut(link) {
                scope.async(Dispatchers.IO) { decodeImage(context, link, context.resources.displayMetrics.widthPixels) }
            }.await()
        }
        return image?.let {
            ImageData(
                painter = remember(it) { BitmapPainter(it) },
                // As a browser sizes it: a dp per pixel, but no wider than the page
                modifier = Modifier
                    .widthIn(max = it.width.dp)
                    .fillMaxWidth()
                    .aspectRatio(it.width.toFloat() / it.height)
                    .clickable { onClick(link) },
                contentDescription = null
            )
        }
    }
}

// Android crashes drawing a bitmap over 100 MB; this many pixels stay under it even at 8 bytes a pixel (16-bit HDR)
private const val MAX_PIXELS = 8 shl 20

/** How much to shrink a [width] × [height] image to at most [maxWidth] pixels wide and [MAX_PIXELS] in all; 1 if it fits. */
internal fun downscale(width: Int, height: Int, maxWidth: Int) =
    minOf(1.0, maxWidth.toDouble() / width, sqrt(MAX_PIXELS.toDouble() / width / height))

/** The attachment or web image [link] names, shrunk as [downscale] says: a photo at full size would take tens of megabytes. */
internal fun decodeImage(context: Context, link: String, maxWidth: Int): ImageBitmap? = runCatching {
    val source = if (link.isWebLink()) {
        URL(link).openConnection().run {
            connectTimeout = 10_000
            readTimeout = 10_000
            getInputStream().use { ImageDecoder.createSource(ByteBuffer.wrap(it.readNBytes(MAX_DOWNLOAD))) }
        }
    } else {
        ImageDecoder.createSource(resolveAttachment(context, link) ?: return null)
    }
    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        val width = info.size.width
        val height = info.size.height
        val scale = downscale(width, height, maxWidth)
        if (scale < 1) decoder.setTargetSize((width * scale).roundToInt().coerceAtLeast(1), (height * scale).roundToInt().coerceAtLeast(1))
    }.asImageBitmap()
}.getOrNull()

internal fun String.isWebLink() = startsWith("https://") || startsWith("http://")

// Int.MAX_VALUE until measured
private val ScrollState.measuredMax get() = maxValue.takeIf { it != Int.MAX_VALUE }
