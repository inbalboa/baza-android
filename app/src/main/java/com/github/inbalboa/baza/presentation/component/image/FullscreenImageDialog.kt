package com.github.inbalboa.baza.presentation.component.image

import android.app.DownloadManager
import android.content.Context
import android.content.pm.ActivityInfo
import android.os.Environment
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import com.github.inbalboa.baza.presentation.theme.Download
import com.github.inbalboa.baza.presentation.theme.HdrOn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.net.toUri
import com.github.inbalboa.baza.presentation.component.note.decodeImage
import com.github.inbalboa.baza.presentation.component.note.isWebLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ZoomableImage(
    painter: Painter, contentDescription: String?
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var rotation by remember { mutableFloatStateOf(0f) }
    var imageSize by remember { mutableStateOf(Size.Zero) }
    var containerSize by remember { mutableStateOf(Size.Zero) }

    val state = rememberTransformableState { _, zoomChange, offsetChange, rotationChange ->
        scale = (scale * zoomChange).coerceIn(1f, 3f)
        val adjustedOffset = offsetChange * scale
        val maxX = (imageSize.width * scale - containerSize.width) / 2
        val maxY = (imageSize.height * scale - containerSize.height) / 2
        offset = Offset(
            x = (offset.x + adjustedOffset.x).coerceIn(-maxX, maxX),
            y = (offset.y + adjustedOffset.y).coerceIn(-maxY, maxY)
        )
        rotation += rotationChange
    }

    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = Size(it.width.toFloat(), it.height.toFloat()) }
            .graphicsLayer(
                scaleX = scale,
                scaleY = scale,
                rotationZ = rotation,
                translationX = offset.x,
                translationY = offset.y
            )
            .transformable(state = state)
            .onSizeChanged { imageSize = Size(it.width.toFloat(), it.height.toFloat()) }
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = {
                    scale = 1f
                    offset = Offset.Zero
                    rotation = 0f
                }, onDoubleTap = { tapOffset ->
                    val targetScale = if (scale > 1f) 1f else 2f
                    val containerCenter = Offset(
                        containerSize.width / 2f, containerSize.height / 2f
                    )
                    val currentPointInImage = (tapOffset - containerCenter - offset) / scale

                    // Keeps the tapped point where it is
                    val newOffset = if (targetScale > 1f) {
                        val targetPointInContainer =
                            containerCenter + currentPointInImage * targetScale
                        val newOffset = tapOffset - targetPointInContainer
                        val maxX = (imageSize.width * targetScale - containerSize.width) / 2
                        val maxY = (imageSize.height * targetScale - containerSize.height) / 2
                        Offset(
                            x = newOffset.x.coerceIn(-maxX, maxX),
                            y = newOffset.y.coerceIn(-maxY, maxY)
                        )
                    } else {
                        Offset.Zero
                    }

                    scale = targetScale
                    offset = newOffset
                })
            })
}

/** The image a note links to, as [decodeImage] reads it: an `@attachment/` link or a web address. */
@Composable
fun FullscreenImageDialog(
    link: String, onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    // Twice the screen's long side, so it stays sharp when zoomed in
    val maxWidth = LocalResources.current.displayMetrics.run { 2 * maxOf(widthPixels, heightPixels) }
    val image by produceState<ImageBitmap?>(null, link) {
        val decoded = withContext(Dispatchers.IO) { decodeImage(context.applicationContext, link, maxWidth) }
        if (decoded == null) onDismiss() else value = decoded
    }

    Dialog(
        onDismissRequest = onDismiss, properties = DialogProperties(
            usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = true
        )
    ) {

        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.apply {
                setDimAmount(0.5f)
                addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                attributes = attributes.apply { blurBehindRadius = 16 }
            }
        }
        DisposableEffect(link) {
            onDispose {
                activity?.window?.colorMode = ActivityInfo.COLOR_MODE_DEFAULT
                dialogWindow?.colorMode = ActivityInfo.COLOR_MODE_DEFAULT
            }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            val bitmap = image
            if (bitmap == null) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                val isHdr = bitmap.asAndroidBitmap().hasGainmap()
                if (isHdr) SideEffect {
                    activity?.window?.colorMode = ActivityInfo.COLOR_MODE_HDR
                    dialogWindow?.colorMode = ActivityInfo.COLOR_MODE_HDR
                }

                ZoomableImage(painter = remember(bitmap) { BitmapPainter(bitmap) }, contentDescription = null)
                if (isHdr) {
                    Icon(
                        modifier = Modifier
                            .size(48.dp)
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp),
                        imageVector = Icons.Outlined.HdrOn,
                        tint = Color.White,
                        contentDescription = "HDR"
                    )
                }
                if (link.isWebLink()) {
                    FilledTonalIconButton(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 16.dp),
                        onClick = {
                            downloadImage(context.applicationContext, link)
                        }) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = "Download Image"
                        )
                    }
                }
            }
            FilledTonalIconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close"
                )
            }
        }
    }
}

private fun downloadImage(context: Context, url: String) {
    try {
        val request = DownloadManager.Request(url.toUri()).setTitle("🖼️")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(
                Environment.DIRECTORY_DOWNLOADS, "Image_${System.currentTimeMillis()}_Baza"
            ).setAllowedOverMetered(true).setAllowedOverRoaming(true)

        val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        downloadManager.enqueue(request)
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
