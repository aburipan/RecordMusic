package com.recordmusic.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.recordmusic.app.data.Song
import com.recordmusic.app.data.VinylStyle
import com.recordmusic.app.ui.theme.CreamText
import com.recordmusic.app.ui.theme.DeepVinylBlack
import com.recordmusic.app.ui.theme.MetalDark
import com.recordmusic.app.ui.theme.MetalSilver
import com.recordmusic.app.ui.theme.VinylBorder
import com.recordmusic.app.ui.theme.VinylGrooveDark
import com.recordmusic.app.ui.theme.VinylGrooveLight
import com.recordmusic.app.ui.theme.VinylPlinth
import com.recordmusic.app.ui.theme.VinylPlinthLight
import com.recordmusic.app.ui.theme.WarmGold
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private data class DiscKey(
    val songId: Long,
    val transitionVersion: Int
)

private data class RetroPalette(
    val bgTop: Color,
    val bgBottom: Color,
    val accent: Color,
    val secondary: Color
)

private val retroPalettes = listOf(
    RetroPalette(Color(0xFF283C4F), Color(0xFF151E28), Color(0xFFE0A95C), Color(0xFF5C9EAD)),
    RetroPalette(Color(0xFF4F3025), Color(0xFF231510), Color(0xFFF0C382), Color(0xFFC45C4D)),
    RetroPalette(Color(0xFF2A2648), Color(0xFF151226), Color(0xFFE89E68), Color(0xFF7B9E9F)),
    RetroPalette(Color(0xFF233B2E), Color(0xFF101C16), Color(0xFFD9AE64), Color(0xFF8AA87B)),
    RetroPalette(Color(0xFF4A2535), Color(0xFF1E0F16), Color(0xFFE7B874), Color(0xFFC77D8A)),
    RetroPalette(Color(0xFF3E3524), Color(0xFF1C170F), Color(0xFFE0A95C), Color(0xFFA8B5A0))
)

private fun paletteForSong(song: Song?): RetroPalette {
    if (song == null) return retroPalettes[0]
    val idx = if (song.isDemo) {
        song.demoPaletteIndex.coerceIn(0, retroPalettes.lastIndex)
    } else {
        abs(song.albumId.hashCode()) % retroPalettes.size
    }
    return retroPalettes[idx]
}

@Composable
fun TurntableView(
    song: Song?,
    artwork: ImageBitmap?,
    isPlaying: Boolean,
    progress: Float,
    playbackSpeed: Float,
    vinylStyle: VinylStyle,
    transitionDirection: Int,
    transitionVersion: Int,
    onSwipeNext: () -> Unit,
    onSwipePrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestNext by rememberUpdatedState(onSwipeNext)
    val latestPrev by rememberUpdatedState(onSwipePrevious)

    // Continuous vinyl angle with smooth inertia on play/pause
    var rotationDeg by remember { mutableFloatStateOf(0f) }
    var currentAngularSpeed by remember { mutableFloatStateOf(0f) }
    val targetAngularSpeed by rememberUpdatedState(
        if (isPlaying) 64f * playbackSpeed.coerceIn(0.5f, 2.0f) else 0f
    )

    // Lift tonearm briefly during record swap animation
    var isSwapping by remember { mutableStateOf(false) }
    LaunchedEffect(transitionVersion) {
        if (transitionVersion > 0) {
            isSwapping = true
            delay(460L)
            isSwapping = false
        }
    }

    LaunchedEffect(Unit) {
        var lastFrame = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastFrame != 0L) {
                    val dt = ((now - lastFrame) / 1_000_000_000f).coerceAtMost(0.05f)
                    val target = if (isSwapping) 0f else targetAngularSpeed
                    val accel = if (target > currentAngularSpeed) 5.5f else 4.2f
                    currentAngularSpeed += (target - currentAngularSpeed) * (dt * accel).coerceAtMost(1f)
                    if (currentAngularSpeed > 0.1f) {
                        rotationDeg = (rotationDeg + currentAngularSpeed * dt) % 360f
                    }
                }
                lastFrame = now
            }
        }
    }

    // Horizontal swipe drag feedback
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    val animatedDragOffset by animateFloatAsState(
        targetValue = dragOffsetPx,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "dragOffset"
    )
    val swipeThresholdPx = with(LocalDensity.current) { 84.dp.toPx() }

    // Tonearm angle: rests off disc at 0 deg; tracks outer(25 deg) to inner(41 deg) while playing
    val desiredArmAngle = if (isPlaying && !isSwapping && song != null) {
        25f + progress.coerceIn(0f, 1f) * 16f
    } else {
        0f
    }
    val armAngle by animateFloatAsState(
        targetValue = desiredArmAngle,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "tonearmAngle"
    )

    BoxWithConstraints(
        modifier = modifier
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, dragAmount ->
                        dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(-swipeThresholdPx * 1.6f, swipeThresholdPx * 1.6f)
                    },
                    onDragEnd = {
                        when {
                            dragOffsetPx < -swipeThresholdPx -> latestNext()
                            dragOffsetPx > swipeThresholdPx -> latestPrev()
                        }
                        dragOffsetPx = 0f
                    },
                    onDragCancel = {
                        dragOffsetPx = 0f
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        val boardSize: Dp = minOf(maxWidth, maxHeight, 360.dp)
        val discSize: Dp = boardSize * 0.78f
        val sleeveSize: Dp = boardSize * 0.56f

        // Turntable wooden / charcoal plinth base
        Box(
            modifier = Modifier
                .size(boardSize)
                .shadow(20.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black, spotColor = Color.Black)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(VinylPlinthLight, VinylPlinth, Color(0xFF191410))
                    )
                )
                .border(1.5.dp, VinylBorder, RoundedCornerShape(28.dp))
        ) {
            // Subtle horizontal grain lines & platter ring
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Brushed plinth grain lines
                for (i in 0 until 18) {
                    val y = h * (i / 18f)
                    drawLine(
                        color = Color.White.copy(alpha = if (i % 3 == 0) 0.025f else 0.012f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.5f
                    )
                }

                // Platter recessed well centered slightly left to give tonearm room
                val platterCenter = Offset(w * 0.455f, h * 0.52f)
                val platterRadius = w * 0.415f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF0A0908), Color(0xFF1E1A16), Color(0xFF3E362D)),
                        center = platterCenter,
                        radius = platterRadius * 1.03f
                    ),
                    radius = platterRadius * 1.03f,
                    center = platterCenter
                )
                // Metallic strobe dots ring around platter
                val dotCount = 48
                val dotRadius = platterRadius * 0.995f
                for (i in 0 until dotCount) {
                    val rad = (i.toDouble() / dotCount) * Math.PI * 2.0
                    val dx = platterCenter.x + (cos(rad) * dotRadius).toFloat()
                    val dy = platterCenter.y + (sin(rad) * dotRadius).toFloat()
                    drawCircle(
                        color = MetalSilver.copy(alpha = if (isPlaying) 0.55f else 0.25f),
                        radius = if (i % 2 == 0) 2.1f else 1.3f,
                        center = Offset(dx, dy)
                    )
                }

                // Subtle corner mounting screws
                val inset = w * 0.055f
                listOf(
                    Offset(inset, inset),
                    Offset(w - inset, inset),
                    Offset(inset, h - inset),
                    Offset(w - inset, h - inset)
                ).forEach { corner ->
                    drawCircle(color = Color(0xFF15120F), radius = 7f, center = corner)
                    drawCircle(color = MetalDark, radius = 5f, center = corner)
                    drawLine(
                        color = Color(0xFF1A1613),
                        start = Offset(corner.x - 3f, corner.y - 2f),
                        end = Offset(corner.x + 3f, corner.y + 2f),
                        strokeWidth = 1.4f
                    )
                }

                // Power indicator LED bottom-left
                val ledCenter = Offset(w * 0.095f, h * 0.905f)
                if (isPlaying) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(WarmGold.copy(alpha = 0.7f), Color.Transparent),
                            center = ledCenter,
                            radius = 18f
                        ),
                        radius = 18f,
                        center = ledCenter
                    )
                }
                drawCircle(
                    color = if (isPlaying) WarmGold else Color(0xFF4A4035),
                    radius = 5.5f,
                    center = ledCenter
                )
            }

            // Record sleeve peek on bottom-left (visually reinforces album identity during swap)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = boardSize * 0.05f, bottom = boardSize * 0.09f)
                    .size(sleeveSize * 0.36f)
                    .rotate(-7f)
                    .shadow(10.dp, RoundedCornerShape(6.dp))
                    .clip(RoundedCornerShape(6.dp))
                    .border(1.dp, CreamText.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
            ) {
                AnimatedContent(
                    targetState = DiscKey(song?.id ?: 0L, transitionVersion),
                    transitionSpec = {
                        val dir = if (transitionDirection >= 0) 1 else -1
                        (fadeIn(tween(320)) + slideInHorizontally(tween(360)) { it * dir / 2 }) togetherWith
                            (fadeOut(tween(240)) + slideOutHorizontally(tween(300)) { -it * dir / 2 })
                    },
                    label = "sleevePeek"
                ) { _ ->
                    SleeveThumbnail(song = song, artwork = artwork, modifier = Modifier.fillMaxSize())
                }
            }

            // Main vinyl disc with sleeve slide-out / slide-in swap animation
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = -boardSize * 0.045f, y = boardSize * 0.02f)
                    .size(discSize)
                    .graphicsLayer {
                        translationX = animatedDragOffset
                        rotationZ = animatedDragOffset * 0.04f
                    },
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = DiscKey(song?.id ?: 0L, transitionVersion),
                    transitionSpec = {
                        val dir = if (transitionDirection >= 0) 1 else -1
                        val enter = slideInHorizontally(
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = 260f),
                            initialOffsetX = { fullWidth -> (fullWidth * 1.15f * dir).roundToInt() }
                        ) + scaleIn(
                            animationSpec = tween(420),
                            initialScale = 0.86f
                        ) + fadeIn(tween(260))

                        val exit = slideOutHorizontally(
                            animationSpec = tween(360),
                            targetOffsetX = { fullWidth -> (-fullWidth * 1.15f * dir).roundToInt() }
                        ) + scaleOut(
                            animationSpec = tween(340),
                            targetScale = 0.84f
                        ) + fadeOut(tween(240))

                        enter togetherWith exit
                    },
                    label = "vinylSwap"
                ) { _ ->
                    VinylDisc(
                        song = song,
                        artwork = artwork,
                        vinylStyle = vinylStyle,
                        rotationDeg = rotationDeg,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Animated Tonearm on right side
            TonearmOverlay(
                angleDeg = armAngle,
                isPlaying = isPlaying && !isSwapping,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun VinylDisc(
    song: Song?,
    artwork: ImageBitmap?,
    vinylStyle: VinylStyle,
    rotationDeg: Float,
    modifier: Modifier = Modifier
) {
    val palette = remember(song?.id, song?.albumId, song?.demoPaletteIndex) {
        paletteForSong(song)
    }

    Canvas(modifier = modifier) {
        val diameter = min(size.width, size.height)
        val radius = diameter / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Disc outer drop shadow
        drawCircle(
            color = Color.Black.copy(alpha = 0.55f),
            radius = radius,
            center = Offset(center.x + 2f, center.y + 8f)
        )

        // Rotating vinyl body (grooves + artwork label)
        rotate(degrees = rotationDeg, pivot = center) {
            // Base vinyl material
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1D1B1A), DeepVinylBlack, Color(0xFF0A0A0B)),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            if (vinylStyle == VinylStyle.PICTURE) {
                // Picture disc: jacket fills most of the vinyl with grooves overlaid
                val picRadius = radius * 0.88f
                drawArtworkOrRetroCircle(
                    center = center,
                    radius = picRadius,
                    artwork = artwork,
                    palette = palette,
                    alpha = 0.92f
                )
                // Dark outer rim ring
                drawCircle(
                    color = DeepVinylBlack,
                    radius = radius * 0.94f,
                    center = center,
                    style = Stroke(width = radius * 0.12f)
                )
                // Subtle grooves on top of artwork
                drawVinylGrooves(
                    center = center,
                    innerRadius = radius * 0.25f,
                    outerRadius = radius * 0.92f,
                    alphaMultiplier = 0.35f
                )
            } else {
                // Classic vinyl with generously sized visible center jacket art
                drawVinylGrooves(
                    center = center,
                    innerRadius = radius * 0.51f,
                    outerRadius = radius * 0.96f,
                    alphaMultiplier = 1f
                )

                // Run-out groove inner sheen ring
                drawCircle(
                    color = Color(0xFF282420),
                    radius = radius * 0.525f,
                    center = center,
                    style = Stroke(width = radius * 0.03f)
                )

                // Jacket artwork inside vinyl center label
                val labelRadius = radius * 0.50f
                drawArtworkOrRetroCircle(
                    center = center,
                    radius = labelRadius,
                    artwork = artwork,
                    palette = palette,
                    alpha = 1f
                )

                // Thin gold & cream pressing ring around center jacket
                drawCircle(
                    color = WarmGold.copy(alpha = 0.72f),
                    radius = labelRadius,
                    center = center,
                    style = Stroke(width = (radius * 0.014f).coerceAtLeast(1.5f))
                )
                drawCircle(
                    color = CreamText.copy(alpha = 0.20f),
                    radius = labelRadius * 0.93f,
                    center = center,
                    style = Stroke(width = 1f)
                )
            }
        }

        // FIXED light-source anisotropic reflection (stays aligned to room light while disc spins!)
        val shimmerAngle = (sin(Math.toRadians(rotationDeg.toDouble())).toFloat() * 0.03f)
        drawCircle(
            brush = Brush.sweepGradient(
                0.0f to Color.Transparent,
                0.08f + shimmerAngle to Color.White.copy(alpha = 0.14f),
                0.15f to Color.Transparent,
                0.50f to Color.Transparent,
                0.58f - shimmerAngle to Color.White.copy(alpha = 0.12f),
                0.66f to Color.Transparent,
                1.0f to Color.Transparent,
                center = center
            ),
            radius = radius * 0.97f,
            center = center
        )

        // Outer vinyl edge rim highlight
        drawCircle(
            color = Color.White.copy(alpha = 0.14f),
            radius = radius - 1f,
            center = center,
            style = Stroke(width = 1.6f)
        )

        // Center metal spindle collar & hole
        val spindleOuter = radius * 0.095f
        val spindleInner = radius * 0.048f
        drawCircle(
            color = Color.Black.copy(alpha = 0.45f),
            radius = spindleOuter * 1.15f,
            center = center
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(MetalSilver, MetalDark, MetalSilver),
                start = Offset(center.x - spindleOuter, center.y - spindleOuter),
                end = Offset(center.x + spindleOuter, center.y + spindleOuter)
            ),
            radius = spindleOuter,
            center = center
        )
        drawCircle(
            color = VinylPlinth,
            radius = spindleInner,
            center = center
        )
    }
}

private fun DrawScope.drawVinylGrooves(
    center: Offset,
    innerRadius: Float,
    outerRadius: Float,
    alphaMultiplier: Float
) {
    val span = outerRadius - innerRadius
    val grooveCount = 26
    for (i in 0..grooveCount) {
        val t = i.toFloat() / grooveCount.toFloat()
        val r = innerRadius + span * t
        // Subtle wider gap to imitate album track separations
        val isTrackGap = (i == 8 || i == 17)
        val color = if (isTrackGap) {
            Color(0xFF0A0909).copy(alpha = 0.85f * alphaMultiplier)
        } else if (i % 2 == 0) {
            VinylGrooveLight.copy(alpha = 0.72f * alphaMultiplier)
        } else {
            VinylGrooveDark.copy(alpha = 0.88f * alphaMultiplier)
        }
        drawCircle(
            color = color,
            radius = r,
            center = center,
            style = Stroke(width = if (isTrackGap) 2.6f else 1.05f)
        )
    }
}

private fun DrawScope.drawArtworkOrRetroCircle(
    center: Offset,
    radius: Float,
    artwork: ImageBitmap?,
    palette: RetroPalette,
    alpha: Float
) {
    val rect = Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius)
    val path = Path().apply { addOval(rect) }
    clipPath(path) {
        if (artwork != null) {
            // Center-crop square slice to avoid stretching non-square covers
            val srcSize = min(artwork.width, artwork.height)
            val srcX = (artwork.width - srcSize) / 2
            val srcY = (artwork.height - srcSize) / 2
            drawImage(
                image = artwork,
                srcOffset = IntOffset(srcX, srcY),
                srcSize = IntSize(srcSize, srcSize),
                dstOffset = IntOffset((center.x - radius).roundToInt(), (center.y - radius).roundToInt()),
                dstSize = IntSize((radius * 2f).roundToInt(), (radius * 2f).roundToInt()),
                alpha = alpha
            )
        } else {
            drawRetroJacketContent(
                topLeft = Offset(center.x - radius, center.y - radius),
                boxSize = Size(radius * 2f, radius * 2f),
                palette = palette,
                alpha = alpha
            )
        }
    }
}

private fun DrawScope.drawRetroJacketContent(
    topLeft: Offset,
    boxSize: Size,
    palette: RetroPalette,
    alpha: Float
) {
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(palette.bgTop.copy(alpha = alpha), palette.bgBottom.copy(alpha = alpha)),
            start = topLeft,
            end = Offset(topLeft.x + boxSize.width, topLeft.y + boxSize.height)
        ),
        topLeft = topLeft,
        size = boxSize
    )
    // Mid-century graphic sun & arcs
    val cx = topLeft.x + boxSize.width * 0.5f
    val cy = topLeft.y + boxSize.height * 0.5f
    val unit = min(boxSize.width, boxSize.height)

    drawCircle(
        color = palette.accent.copy(alpha = 0.85f * alpha),
        radius = unit * 0.28f,
        center = Offset(cx, cy - unit * 0.08f)
    )
    drawCircle(
        color = palette.secondary.copy(alpha = 0.60f * alpha),
        radius = unit * 0.22f,
        center = Offset(cx + unit * 0.16f, cy + unit * 0.16f)
    )
    drawRoundRect(
        color = CreamText.copy(alpha = 0.22f * alpha),
        topLeft = Offset(topLeft.x + unit * 0.12f, topLeft.y + unit * 0.68f),
        size = Size(unit * 0.76f, unit * 0.055f),
        cornerRadius = CornerRadius(unit * 0.03f, unit * 0.03f)
    )
    drawRoundRect(
        color = palette.accent.copy(alpha = 0.45f * alpha),
        topLeft = Offset(topLeft.x + unit * 0.22f, topLeft.y + unit * 0.78f),
        size = Size(unit * 0.56f, unit * 0.04f),
        cornerRadius = CornerRadius(unit * 0.02f, unit * 0.02f)
    )
}

@Composable
private fun TonearmOverlay(
    angleDeg: Float,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pivot = Offset(w * 0.845f, h * 0.175f)
        val baseRadius = w * 0.072f

        // Pivot base
        drawCircle(
            color = Color.Black.copy(alpha = 0.55f),
            radius = baseRadius * 1.08f,
            center = Offset(pivot.x + 2f, pivot.y + 5f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF4F4942), Color(0xFF211D1A)),
                center = Offset(pivot.x - baseRadius * 0.25f, pivot.y - baseRadius * 0.25f),
                radius = baseRadius * 1.2f
            ),
            radius = baseRadius,
            center = pivot
        )
        drawCircle(
            color = MetalSilver.copy(alpha = 0.45f),
            radius = baseRadius * 0.78f,
            center = pivot,
            style = Stroke(width = 1.6f)
        )

        // Arm assembly rotates around pivot
        rotate(degrees = angleDeg, pivot = pivot) {
            val counterEnd = Offset(pivot.x + w * 0.02f, pivot.y - h * 0.085f)
            val elbow = Offset(pivot.x - w * 0.03f, pivot.y + h * 0.34f)
            val headEnd = Offset(pivot.x - w * 0.08f, pivot.y + h * 0.46f)

            // Shadow
            drawLine(
                color = Color.Black.copy(alpha = 0.42f),
                start = Offset(counterEnd.x + 6f, counterEnd.y + 8f),
                end = Offset(elbow.x + 6f, elbow.y + 8f),
                strokeWidth = 10f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.Black.copy(alpha = 0.42f),
                start = Offset(elbow.x + 6f, elbow.y + 8f),
                end = Offset(headEnd.x + 6f, headEnd.y + 8f),
                strokeWidth = 10f,
                cap = StrokeCap.Round
            )

            // Metallic tube
            val armBrush = Brush.linearGradient(
                colors = listOf(MetalSilver, Color(0xFF8C857D), MetalSilver),
                start = counterEnd,
                end = headEnd
            )
            drawLine(
                brush = armBrush,
                start = counterEnd,
                end = elbow,
                strokeWidth = w * 0.017f,
                cap = StrokeCap.Round
            )
            drawLine(
                brush = armBrush,
                start = elbow,
                end = headEnd,
                strokeWidth = w * 0.016f,
                cap = StrokeCap.Round
            )

            // Counterweight cylinder
            drawRoundRect(
                color = Color(0xFF2B2724),
                topLeft = Offset(counterEnd.x - w * 0.032f, counterEnd.y - h * 0.016f),
                size = Size(w * 0.068f, h * 0.056f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = MetalSilver.copy(alpha = 0.45f),
                topLeft = Offset(counterEnd.x - w * 0.032f, counterEnd.y - h * 0.016f),
                size = Size(w * 0.068f, h * 0.056f),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 1.4f)
            )

            // Headshell & cartridge
            val shellPath = Path().apply {
                moveTo(headEnd.x - w * 0.01f, headEnd.y - h * 0.025f)
                lineTo(headEnd.x + w * 0.036f, headEnd.y - h * 0.008f)
                lineTo(headEnd.x + w * 0.006f, headEnd.y + h * 0.068f)
                lineTo(headEnd.x - w * 0.042f, headEnd.y + h * 0.052f)
                close()
            }
            drawPath(shellPath, color = Color(0xFF1F1B18))
            drawPath(shellPath, color = if (isPlaying) WarmGold else MetalDark, style = Stroke(width = 1.8f))

            // Needle stylus tip indicator
            drawCircle(
                color = if (isPlaying) WarmGold else CreamText.copy(alpha = 0.45f),
                radius = w * 0.008f,
                center = Offset(headEnd.x - w * 0.018f, headEnd.y + h * 0.055f)
            )
        }

        // Top pivot cap
        drawCircle(
            color = MetalSilver,
            radius = baseRadius * 0.36f,
            center = pivot
        )
        drawCircle(
            color = Color(0xFF2B2622),
            radius = baseRadius * 0.16f,
            center = pivot
        )
    }
}

@Composable
fun SleeveThumbnail(
    song: Song?,
    artwork: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    val palette = remember(song?.id, song?.albumId, song?.demoPaletteIndex) {
        paletteForSong(song)
    }

    Canvas(modifier = modifier) {
        if (artwork != null) {
            val srcSize = min(artwork.width, artwork.height)
            val srcX = (artwork.width - srcSize) / 2
            val srcY = (artwork.height - srcSize) / 2
            drawImage(
                image = artwork,
                srcOffset = IntOffset(srcX, srcY),
                srcSize = IntSize(srcSize, srcSize),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
            )
        } else {
            drawRetroJacketContent(
                topLeft = Offset.Zero,
                boxSize = size,
                palette = palette,
                alpha = 1f
            )
        }
    }
}
