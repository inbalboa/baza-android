package com.github.inbalboa.baza.presentation.component

import android.animation.ValueAnimator
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.core.animation.addListener
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class MaskAnimModel {
    EXPEND, SHRINK,
}

typealias MaskAnimActive = (MaskAnimModel) -> Unit

/**
 * Circular reveal from the top-left corner over a screenshot of the window, used for theme switches.
 * [onMaskAnimationComplete] runs once the screenshot is taken, [onAnimationFinished] once the animation ends.
 */
@Composable
fun MaskBox(
    animationDurationMillis: Long = 650L,
    onMaskAnimationComplete: () -> Unit,
    onAnimationFinished: () -> Unit,
    content: @Composable (MaskAnimActive) -> Unit,
) {
    var maskAnimationState by remember { mutableStateOf(MaskAnimModel.EXPEND) }
    var viewRect by remember { mutableStateOf<Rect?>(null) }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }

    var maskRadius by remember { mutableFloatStateOf(0f) }
    var screenshotBitmap by remember { mutableStateOf<Bitmap?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            screenshotBitmap?.recycle()
        }
    }

    val windowRootView = LocalView.current.rootView
    val maskAnimActive: MaskAnimActive = clickEvent@{ animModel ->
        val viewRect = viewRect ?: return@clickEvent
        maskRadius = if (animModel == MaskAnimModel.EXPEND) 0f else hypot(
            windowRootView.width.toFloat(),
            windowRootView.height.toFloat()
        )
        maskAnimationState = animModel
        screenshotBitmap?.recycle()
        screenshotBitmap = createBitmap(
            viewRect.width.roundToInt(),
            viewRect.height.roundToInt()
        ).applyCanvas {
            translate(-viewRect.left, -viewRect.top)
            windowRootView.draw(this)
            onMaskAnimationComplete()
        }
        ValueAnimator.ofFloat(
            maskRadius,
            if (animModel == MaskAnimModel.EXPEND) hypot(
                windowRootView.width.toFloat(),
                windowRootView.height.toFloat()
            )
            else 0f
        ).apply {
            duration = animationDurationMillis
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener {
                maskRadius = it.animatedValue as Float
            }
            addListener(onEnd = {
                screenshotBitmap?.recycle()
                screenshotBitmap = null
                onAnimationFinished()
            })
        }.start()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned {
                viewRect = it.boundsInWindow()
            }
            .drawWithCache {
                onDrawWithContent {
                    clipRect {
                        this@onDrawWithContent.drawContent()
                    }
                    screenshotBitmap?.let { bitmap ->
                        with(drawContext.canvas.nativeCanvas) {
                            val layer = saveLayer(null, null)
                            when (maskAnimationState) {
                                MaskAnimModel.EXPEND -> {
                                    drawBitmap(bitmap, 0f, 0f, null)
                                    paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                                    drawCircle(0f, 0f, maskRadius, paint)
                                }

                                MaskAnimModel.SHRINK -> {
                                    drawCircle(0f, 0f, maskRadius, paint)
                                    paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
                                    drawBitmap(bitmap, 0f, 0f, paint)
                                }
                            }
                            paint.xfermode = null
                            restoreToCount(layer)

                        }
                    }
                }
            }) {
        content(maskAnimActive)
    }
}
