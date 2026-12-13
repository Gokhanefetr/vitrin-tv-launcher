package app.vitrin.tv.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.vitrin.tv.data.WallpaperImage
import app.vitrin.tv.data.WallpaperState
import app.vitrin.tv.ui.theme.ProColors
import app.vitrin.tv.ui.theme.blendOpaque
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

/**
 * Fully isolated background layer.
 * - Never receives focus/scroll/UI state parameters, so D-pad navigation never recomposes it.
 * - In Photo/Slideshow mode at rest: draws a single pre-baked 1920x1080 RGB_565 bitmap 1:1
 *   inside an Offscreen hardware-cached graphicsLayer (zero scaling, zero scrim/gradient overdraw).
 * - Crossfade runs strictly during photo/slideshow transitions (600 ms alpha-only).
 * - In Gradient mode: only GradientAmbientBackground subscribes to [focusedAccentFlow].
 */
@Composable
fun WallpaperBackgroundLayer(
    wallpaperStateFlow: StateFlow<WallpaperState>,
    focusedAccentFlow: StateFlow<Int>,
    modifier: Modifier = Modifier
) {
    val wallpaper by wallpaperStateFlow.collectAsStateWithLifecycle()
    val activeImage = if (wallpaper.hasActivePhoto) wallpaper.currentImage else null

    var displayedImage by remember { mutableStateOf(activeImage) }
    var outgoingImage by remember { mutableStateOf<WallpaperImage?>(null) }
    var isTransitioning by remember { mutableStateOf(false) }
    val transitionAlpha = remember { Animatable(if (activeImage != null) 1f else 0f) }

    val targetKey = activeImage?.let { "${it.path}|${it.lastModified}" }

    LaunchedEffect(targetKey) {
        val currentKey = displayedImage?.let { "${it.path}|${it.lastModified}" }
        if (targetKey == currentKey) return@LaunchedEffect

        val previous = displayedImage
        if (activeImage != null) {
            outgoingImage = previous
            displayedImage = activeImage
            isTransitioning = true
            transitionAlpha.snapTo(0f)
            transitionAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = CROSSFADE_DURATION_MS)
            )
            outgoingImage = null
            isTransitioning = false
        } else if (previous != null) {
            outgoingImage = previous
            displayedImage = null
            isTransitioning = true
            transitionAlpha.snapTo(1f)
            transitionAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = EXIT_FADE_DURATION_MS)
            )
            outgoingImage = null
            isTransitioning = false
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        val curr = displayedImage
        val prev = outgoingImage

        when {
            // 1. Resting Photo/Slideshow mode: single pre-baked 1920x1080 RGB_565 layer,
            //    cached in GPU Offscreen layer, ZERO overdraw behind or on top.
            !isTransitioning && curr != null -> {
                StaticBakedPhotoLayer(bitmap = curr.bitmap)
            }

            // 2. Active 600 ms crossfade between two baked photos (no gradient needed underneath)
            isTransitioning && curr != null && prev != null -> {
                StaticBakedPhotoLayer(bitmap = prev.bitmap)
                FadingBakedPhotoLayer(
                    bitmap = curr.bitmap,
                    alphaProvider = { transitionAlpha.value }
                )
            }

            // 3. Transition between Gradient <-> Photo (fade in 600 ms / fade out 300 ms)
            isTransitioning && (curr != null || prev != null) -> {
                GradientAmbientBackground(focusedAccentFlow = focusedAccentFlow)
                val photo = curr ?: prev!!
                FadingBakedPhotoLayer(
                    bitmap = photo.bitmap,
                    alphaProvider = { transitionAlpha.value }
                )
            }

            // 4. Resting Gradient mode: Palette ambient tint active
            else -> {
                GradientAmbientBackground(focusedAccentFlow = focusedAccentFlow)
            }
        }
    }
}

@Composable
private fun StaticBakedPhotoLayer(bitmap: ImageBitmap) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
            }
    ) {
        val w = size.width.roundToInt()
        val h = size.height.roundToInt()
        if (bitmap.width == w && bitmap.height == h) {
            drawImage(
                image = bitmap,
                topLeft = Offset.Zero
            )
        } else {
            drawImage(
                image = bitmap,
                dstSize = IntSize(w, h),
                filterQuality = FilterQuality.Low
            )
        }
    }
}

@Composable
private fun FadingBakedPhotoLayer(
    bitmap: ImageBitmap,
    alphaProvider: () -> Float
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = alphaProvider()
            }
    ) {
        val w = size.width.roundToInt()
        val h = size.height.roundToInt()
        if (bitmap.width == w && bitmap.height == h) {
            drawImage(
                image = bitmap,
                topLeft = Offset.Zero
            )
        } else {
            drawImage(
                image = bitmap,
                dstSize = IntSize(w, h),
                filterQuality = FilterQuality.Low
            )
        }
    }
}

@Composable
private fun GradientAmbientBackground(
    focusedAccentFlow: StateFlow<Int>
) {
    val accentArgb by focusedAccentFlow.collectAsStateWithLifecycle()
    val ambientColorState = animateColorAsState(
        targetValue = Color(accentArgb),
        animationSpec = tween(durationMillis = 300),
        label = "ambient_tint"
    )

    Spacer(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val topColor = blendOpaque(ambientColorState.value, ProColors.BackgroundBase, 0.24f)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            topColor,
                            ProColors.BackgroundBase,
                            ProColors.BackgroundBottom
                        )
                    )
                )
            }
    )
}

private const val CROSSFADE_DURATION_MS = 600
private const val EXIT_FADE_DURATION_MS = 300
