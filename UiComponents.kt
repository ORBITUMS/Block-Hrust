package com.example.mobilegame

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class FallingShape(
    val startX: Float,
    val startY: Float,
    val fallSpeed: Float,
    val startRot: Float,
    val rotSpeed: Float,
    val color: Color,
    val cells: List<Pair<Int, Int>>,
    val windPhase: Float = Random.nextFloat() * 6.28f
)

@Composable
fun rememberAuroraShift(enabled: Boolean): () -> Float {
    if (!enabled) return remember { { 0f } }
    val infinite = rememberInfiniteTransition(label = "shared_aurora_anim")
    val shiftState = infinite.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(2500, easing = LinearEasing)),
        label = "shared_aurora_shift"
    )
    return remember(shiftState) { { shiftState.value } }
}

@Composable
fun FallingBackground(
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean,
    speedMult: Float = 1f
) {
    val layers = remember {
        val colors = GAME_COLORS
        val shapes = listOf(
            listOf(0 to 0, 1 to 0, 0 to 1),
            listOf(0 to 0, 1 to 0, 2 to 0),
            listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1),
            listOf(0 to 0),
            listOf(0 to 0, 1 to 0, 1 to 1),
            listOf(0 to 0, 1 to 0, 2 to 0, 2 to 1)
        )

        val far = List(18) {
            FallingShape(
                startX = Random.nextFloat(),
                startY = Random.nextFloat(),
                fallSpeed = Random.nextFloat() * 0.05f + 0.02f,
                startRot = Random.nextFloat() * 360f,
                rotSpeed = Random.nextFloat() * 20f - 10f,
                color = colors.random(),
                cells = shapes.random()
            )
        }
        val mid = List(12) {
            FallingShape(
                startX = Random.nextFloat(),
                startY = Random.nextFloat(),
                fallSpeed = Random.nextFloat() * 0.14f + 0.05f,
                startRot = Random.nextFloat() * 360f,
                rotSpeed = Random.nextFloat() * 55f - 27f,
                color = colors.random(),
                cells = shapes.random()
            )
        }
        val near = List(6) {
            FallingShape(
                startX = Random.nextFloat(),
                startY = Random.nextFloat(),
                fallSpeed = Random.nextFloat() * 0.28f + 0.16f,
                startRot = Random.nextFloat() * 360f,
                rotSpeed = Random.nextFloat() * 90f - 45f,
                color = colors.random(),
                cells = shapes.random()
            )
        }
        Triple(far, mid, near)
    }

    val currentSpeedMult by rememberUpdatedState(speedMult)
    var time by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastFrameTime = 0L
        while (isActive) {
            withFrameNanos { now ->
                if (lastFrameTime != 0L) {
                    val deltaSec = (now - lastFrameTime) / 1_000_000_000f
                    time += deltaSec * currentSpeedMult
                    if (time > 10000f) time -= 10000f
                }
                lastFrameTime = now
            }
        }
    }

    Canvas(modifier = modifier) {
        val screenW = size.width
        val screenH = size.height
        val margin = 220f
        val cornerPx = 6.dp.toPx()

        fun drawLayer(
            shapes: List<FallingShape>,
            blockSizePx: Float,
            timeMult: Float,
            windMult: Float,
            alpha: Float
        ) {
            shapes.forEach { shape ->
                val totalY = shape.startY * screenH + time * timeMult * shape.fallSpeed * screenH
                val currentY = (totalY % (screenH + margin * 2)) - margin
                val windOffset = sin(time * 0.5f * timeMult + shape.windPhase) * (100f * windMult)
                val currentX = shape.startX * screenW + windOffset
                val currentRot = shape.startRot + time * timeMult * shape.rotSpeed
                val drawColor = shape.color.copy(alpha = alpha)

                rotate(degrees = currentRot, pivot = Offset(currentX, currentY)) {
                    shape.cells.forEach { (cx, cy) ->
                        drawRoundRect(
                            color = drawColor,
                            topLeft = Offset(currentX + cx * blockSizePx, currentY + cy * blockSizePx),
                            size = Size(blockSizePx - 4f, blockSizePx - 4f),
                            cornerRadius = CornerRadius(cornerPx)
                        )
                    }
                }
            }
        }

        drawLayer(layers.first, 18.dp.toPx(), 1.0f, 0.4f, if (isDarkTheme) 0.10f else 0.15f)
        drawLayer(layers.second, 28.dp.toPx(), 1.8f, 0.7f, if (isDarkTheme) 0.18f else 0.25f)
        drawLayer(layers.third, 42.dp.toPx(), 3.0f, 1.0f, if (isDarkTheme) 0.22f else 0.30f)
    }
}

@Composable
fun SkinBlock(
    color: Color,
    skin: BlockSkin,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 6.dp,
    borderWidth: Dp = 2.dp,
    auroraShift: () -> Float = { 0f }
) {
    val effectiveColor = if (skin == BlockSkin.MONOCHROME) {
        if (isDarkTheme) Color.White else Color.Black
    } else color

    val radius = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    when (skin) {
        BlockSkin.CLASSIC -> {
            Box(
                modifier
                    .background(effectiveColor, radius)
                    .border(borderWidth, Color.White.copy(alpha = 0.3f), radius)
            )
        }

        BlockSkin.GLOSSY -> {
            Box(
                modifier
                    .background(effectiveColor, radius)
                    .border(borderWidth, Color.White.copy(alpha = 0.4f), radius)
                    .drawWithContent {
                        drawContent()
                        val cornerPx = cornerRadius.toPx()
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.White.copy(alpha = 0.6f), Color.Transparent),
                                startY = 0f,
                                endY = size.height * 0.55f
                            ),
                            topLeft = Offset.Zero,
                            size = Size(size.width, size.height * 0.55f),
                            cornerRadius = CornerRadius(cornerPx)
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.75f),
                            topLeft = Offset(size.width * 0.18f, size.height * 0.08f),
                            size = Size(size.width * 0.64f, size.height * 0.06f),
                            cornerRadius = CornerRadius(size.height * 0.03f)
                        )
                    }
            )
        }

        BlockSkin.MONOCHROME -> {
            val monoBorderColor =
                if (isDarkTheme) Color.Black.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.85f)
            Box(
                modifier
                    .background(effectiveColor, radius)
                    .border(borderWidth, monoBorderColor, radius)
            )
        }

        BlockSkin.CUTE -> {
            val cuteRadius = remember { RoundedCornerShape(percent = 35) }
            Box(
                modifier
                    .clip(cuteRadius)
                    .background(effectiveColor)
                    .drawWithContent {
                        drawContent()
                        val glowR = (size.width * 0.55f).coerceAtLeast(1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                                center = Offset(size.width * 0.3f, size.height * 0.25f),
                                radius = glowR
                            ),
                            radius = glowR,
                            center = Offset(size.width * 0.3f, size.height * 0.25f)
                        )
                        val eyeRadius = size.width * 0.09f
                        val eyeY = size.height * 0.55f
                        val eyeColor = Color.Black.copy(alpha = 0.75f)
                        drawCircle(eyeColor, eyeRadius, Offset(size.width * 0.32f, eyeY))
                        drawCircle(eyeColor, eyeRadius, Offset(size.width * 0.68f, eyeY))
                        drawCircle(
                            Color.White.copy(alpha = 0.8f),
                            eyeRadius * 0.4f,
                            Offset(size.width * 0.34f, eyeY - eyeRadius * 0.3f)
                        )
                        drawCircle(
                            Color.White.copy(alpha = 0.8f),
                            eyeRadius * 0.4f,
                            Offset(size.width * 0.70f, eyeY - eyeRadius * 0.3f)
                        )
                    }
            )
        }

        BlockSkin.NEON -> {
            Box(
                modifier
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.75f),
                                effectiveColor.copy(alpha = 0.35f)
                            )
                        ),
                        shape = radius
                    )
                    .border(1.5.dp, effectiveColor, radius)
                    .drawWithContent {
                        drawContent()
                        val inset = borderWidth.toPx() + 2f
                        drawRoundRect(
                            color = effectiveColor.copy(alpha = 0.55f),
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - inset * 2, size.height - inset * 2),
                            cornerRadius = CornerRadius(cornerRadius.toPx() * 0.8f),
                            style = Stroke(width = 2f)
                        )
                    }
            )
        }

        BlockSkin.PIXEL -> {
            val pixelRadius = RoundedCornerShape(0.dp)
            Box(
                modifier
                    .background(Color.Black, pixelRadius)
                    .drawWithContent {
                        val px = size.width / 8f

                        drawRect(
                            color = effectiveColor,
                            topLeft = Offset(px, px),
                            size = Size(size.width - px * 2, size.height - px * 2)
                        )
                        drawRect(
                            color = Color.Black.copy(alpha = 0.35f),
                            topLeft = Offset(px, size.height - px * 3),
                            size = Size(size.width - px * 2, px * 2)
                        )
                        drawRect(
                            color = Color.Black.copy(alpha = 0.35f),
                            topLeft = Offset(size.width - px * 3, px),
                            size = Size(px * 2, size.height - px * 2)
                        )
                        drawRect(
                            color = Color.White.copy(alpha = 0.45f),
                            topLeft = Offset(px, px),
                            size = Size(size.width - px * 2, px)
                        )
                        drawRect(
                            color = Color.White.copy(alpha = 0.45f),
                            topLeft = Offset(px, px),
                            size = Size(px, size.height - px * 2)
                        )
                        drawRect(
                            color = Color.White.copy(alpha = 0.8f),
                            topLeft = Offset(px * 2, px * 2),
                            size = Size(px * 2, px * 2)
                        )
                        drawRect(
                            color = Color.White.copy(alpha = 0.6f),
                            topLeft = Offset(px * 4, px * 2),
                            size = Size(px, px)
                        )
                        drawRect(
                            color = Color.Black.copy(alpha = 0.5f),
                            topLeft = Offset(size.width - px * 4, size.height - px * 4),
                            size = Size(px * 2, px * 2)
                        )
                    }
            )
        }

        BlockSkin.GLASS -> {
            Box(
                modifier
                    .background(effectiveColor.copy(alpha = 0.55f), radius)
                    .border(2.dp, Color.White.copy(alpha = 0.7f), radius)
                    .drawWithContent {
                        drawContent()
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.65f),
                                    Color.Transparent,
                                    Color.Transparent
                                ),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height)
                            ),
                            topLeft = Offset.Zero,
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(cornerRadius.toPx())
                        )
                        drawCircle(
                            Color.White.copy(alpha = 0.85f),
                            radius = size.width * 0.08f,
                            center = Offset(size.width * 0.28f, size.height * 0.28f)
                        )
                    }
            )
        }

        BlockSkin.COMIC -> {
            Box(
                modifier
                    .background(effectiveColor, radius)
                    .border(3.dp, Color.Black, radius)
                    .drawWithContent {
                        drawContent()
                        drawCircle(
                            Color.White.copy(alpha = 0.6f),
                            radius = size.width * 0.18f,
                            center = Offset(size.width * 0.25f, size.height * 0.2f)
                        )
                        val dotR = size.width * 0.055f
                        val spacing = size.width * 0.16f
                        for (i in 0..2) {
                            for (j in 0..2) {
                                drawCircle(
                                    Color.Black.copy(alpha = 0.3f),
                                    radius = dotR * (1f - (i + j) * 0.1f),
                                    center = Offset(
                                        size.width * 0.55f + i * spacing,
                                        size.height * 0.55f + j * spacing
                                    )
                                )
                            }
                        }
                    }
            )
        }

        BlockSkin.AURORA -> {
            Box(
                modifier
                    .background(effectiveColor, radius)
                    .border(1.5.dp, Color.White.copy(alpha = 0.4f), radius)
                    .drawWithContent {
                        drawContent()
                        val gradientWidth = size.width * 1.8f
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.55f),
                                    Color(0xFF00E5FF).copy(alpha = 0.55f),
                                    Color(0xFFE040FB).copy(alpha = 0.45f),
                                    Color.Transparent
                                ),
                                startX = auroraShift() * gradientWidth - gradientWidth,
                                endX = auroraShift() * gradientWidth
                            ),
                            topLeft = Offset.Zero,
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(cornerRadius.toPx())
                        )
                    }
            )
        }

        BlockSkin.DIAMOND -> {
            val diamondHighlight = Color(0xFFE0F7FA)
            val diamondMid = Color(0xFF4DD0E1)
            val diamondDeep = Color(0xFF0097A7)
            Box(
                modifier
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(diamondHighlight, effectiveColor, diamondMid, diamondDeep),
                            start = Offset.Zero,
                            end = Offset(120f, 120f)
                        ),
                        shape = radius
                    )
                    .border(1.8.dp, Color.White.copy(alpha = 0.85f), radius)
                    .drawWithContent {
                        drawContent()
                        val w = size.width
                        val h = size.height
                        val inset = w * 0.22f

                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.32f),
                            topLeft = Offset(inset, inset),
                            size = Size(w - inset * 2, h - inset * 2),
                            cornerRadius = CornerRadius(cornerRadius.toPx() * 0.5f)
                        )
                        val facetColor = Color.White.copy(alpha = 0.5f)
                        drawLine(facetColor, Offset(0f, 0f), Offset(inset, inset), strokeWidth = 1.6f)
                        drawLine(facetColor, Offset(w, 0f), Offset(w - inset, inset), strokeWidth = 1.6f)
                        drawLine(facetColor, Offset(0f, h), Offset(inset, h - inset), strokeWidth = 1.6f)
                        drawLine(facetColor, Offset(w, h), Offset(w - inset, h - inset), strokeWidth = 1.6f)

                        val sweepW = w * 1.4f
                        val startX = auroraShift() * sweepW - sweepW * 0.6f
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.78f),
                                    Color(0xFFB2EBF2).copy(alpha = 0.55f),
                                    Color.Transparent
                                ),
                                start = Offset(startX, 0f),
                                end = Offset(startX + sweepW * 0.55f, h)
                            ),
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = CornerRadius(cornerRadius.toPx())
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.95f),
                            radius = w * 0.085f,
                            center = Offset(w * 0.26f, h * 0.24f)
                        )
                    }
            )
        }
    }
}

@Composable
fun ComboBadge(
    combo: Int,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = combo >= 2,
        enter = scaleIn(
            initialScale = 0.75f,
            animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)
        ) + fadeIn(tween(180)),
        exit = scaleOut(targetScale = 0.8f, animationSpec = tween(180)) + fadeOut(tween(180)),
        modifier = modifier
    ) {
        val accentColor = when {
            combo >= 5 -> Color(0xFFFF453A)
            combo >= 3 -> Color(0xFFFF9F0A)
            else -> Color(0xFF0A84FF)
        }
        val bgColor = if (isDarkTheme) {
            Color(0xFF1C1C1E).copy(alpha = 0.92f)
        } else {
            Color.White.copy(alpha = 0.95f)
        }
        val borderColor = accentColor.copy(alpha = if (isDarkTheme) 0.55f else 0.45f)
        val labelColor = if (isDarkTheme) Color.White.copy(alpha = 0.78f) else Color(0xFF3A3A3C)

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(bgColor)
                .border(1.dp, borderColor, RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Text(
                text = "Комбо",
                color = labelColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.2.sp
            )
            Text(
                text = "x$combo",
                color = accentColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp
            )
        }
    }
}

@Composable
fun ShinyText(text: String, color: Color) {
    val transition = rememberInfiniteTransition(label = "shine_transition")
    val translateAnim by transition.animateFloat(
        initialValue = -1000f,
        targetValue = 2000f,
        animationSpec = infiniteRepeatable(animation = tween(2500, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "shine_translate"
    )
    val brush = Brush.linearGradient(
        colors = listOf(color, Color.White, color),
        start = Offset(translateAnim, translateAnim),
        end = Offset(translateAnim + 300f, translateAnim + 300f)
    )
    Text(
        text = text,
        style = TextStyle(
            fontSize = 64.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 4.sp,
            brush = brush,
            shadow = Shadow(
                color = color.copy(alpha = 0.9f),
                offset = Offset.Zero,
                blurRadius = 40f
            )
        )
    )
}

@Composable
fun ExtrudedShinyText(text: String, color: Color, depth: Int = 6) {
    Box(contentAlignment = Alignment.Center) {
        val darkExtrude = Color(
            red = color.red * 0.20f,
            green = color.green * 0.20f,
            blue = color.blue * 0.20f,
            alpha = 1f
        )
        for (i in depth downTo 1) {
            Text(
                text = text,
                style = TextStyle(
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 4.sp
                ),
                color = darkExtrude,
                modifier = Modifier.offset(y = (i * 1.6).dp)
            )
        }
        ShinyText(text = text, color = color)
    }
}

@Composable
fun ShinyButton(text: String, containerColor: Color, onClick: () -> Unit) {
    val playClick = LocalPlayClick.current
    val infiniteTransition = rememberInfiniteTransition(label = "btn_anim")

    val breatheScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    val translateAnim by infiniteTransition.animateFloat(
        initialValue = -500f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, delayMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "btn_shine_translate"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) 6.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "press"
    )

    val shape = RoundedCornerShape(20.dp)
    val darkEdge = Color(
        red = containerColor.red * 0.50f,
        green = containerColor.green * 0.50f,
        blue = containerColor.blue * 0.50f,
        alpha = 1f
    )

    Box(
        modifier = Modifier
            .fillMaxWidth(0.76f)
            .height(70.dp)
            .graphicsLayer {
                scaleX = breatheScale
                scaleY = breatheScale
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .offset(y = 8.dp)
                .background(darkEdge, shape)
        )

        Button(
            onClick = { playClick(); onClick() },
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .offset(y = pressOffset)
                .clip(shape)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.55f),
                                Color.Transparent
                            ),
                            start = Offset(translateAnim, translateAnim),
                            end = Offset(translateAnim + 220f, translateAnim + 220f)
                        )
                    )
                },
            colors = ButtonDefaults.buttonColors(containerColor = containerColor),
            shape = shape,
            contentPadding = PaddingValues(0.dp)
        ) {
            Text(
                text = text,
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp,
                style = TextStyle(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.55f),
                        offset = Offset(2f, 3f),
                        blurRadius = 6f
                    )
                )
            )
        }
    }
}

@Composable
fun PremiumDialog(isDarkTheme: Boolean, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val cardBg = if (isDarkTheme) Color(0xFF1E1E22).copy(alpha = 0.96f) else Color(0xFFF9F9FB).copy(alpha = 0.98f)
    val borderColor = if (isDarkTheme) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f))
                .systemBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .padding(24.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(cardBg)
                    .border(1.dp, borderColor, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState())
                ) { content() }
            }
        }
    }
}

@Composable
fun MacConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    cancelText: String = "Отмена",
    isDarkTheme: Boolean,
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val playClick = LocalPlayClick.current
    val cardBg = if (isDarkTheme) Color(0xFF252527) else Color(0xFFF7F7F9)
    val borderCol = if (isDarkTheme) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val dividerCol = if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.1f)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF1C1C1E)
    val msgColor = if (isDarkTheme) Color.White.copy(alpha = 0.7f) else Color(0xFF3A3A3C)
    val confirmColor = if (isDestructive) Color(0xFFFF453A) else Color(0xFF007AFF)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(min = 270.dp, max = 310.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .border(0.8.dp, borderCol, RoundedCornerShape(16.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title,
                        color = titleColor,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = message,
                        color = msgColor,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(dividerCol))

                Row(modifier = Modifier.fillMaxWidth().height(46.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { playClick(); onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cancelText,
                            color = Color(0xFF0A84FF),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Box(modifier = Modifier.width(0.8.dp).fillMaxHeight().background(dividerCol))

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { playClick(); onConfirm() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = confirmText,
                            color = confirmColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SkinPicker(
    currentSkin: BlockSkin,
    unlockedSkins: Set<BlockSkin>,
    isDarkTheme: Boolean,
    onSkinChange: (BlockSkin) -> Unit
) {
    val playClick = LocalPlayClick.current
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1A1A1A)
    val bubbleBg = if (isDarkTheme) Color.Black.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.7f)
    val bubbleBorder = if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.1f)

    val allSkins = remember { BlockSkin.values().toList() }
    var previewSkin by remember(currentSkin) { mutableStateOf(currentSkin) }
    var lockedNotice by remember { mutableStateOf(false) }

    val previewIndex = allSkins.indexOf(previewSkin).coerceAtLeast(0)
    val isPreviewLocked = previewSkin !in unlockedSkins
    val auroraShift = rememberAuroraShift(
        enabled = previewSkin == BlockSkin.AURORA || previewSkin == BlockSkin.DIAMOND
    )

    LaunchedEffect(lockedNotice) {
        if (lockedNotice) {
            delay(1800)
            lockedNotice = false
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            "Скин блоков",
            color = textColor.copy(alpha = 0.7f),
            fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bubbleBg, RoundedCornerShape(24.dp))
                .border(1.dp, bubbleBorder, RoundedCornerShape(24.dp))
                .padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                playClick()
                val idx = (previewIndex - 1 + allSkins.size) % allSkins.size
                val next = allSkins[idx]
                previewSkin = next
                if (next in unlockedSkins) {
                    lockedNotice = false
                    onSkinChange(next)
                }
            }) {
                Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Предыдущий скин", tint = textColor)
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        playClick()
                        if (isPreviewLocked) {
                            lockedNotice = true
                        } else {
                            onSkinChange(previewSkin)
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(50))
                ) {
                    AnimatedContent(
                        targetState = previewSkin,
                        transitionSpec = {
                            val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                            (
                                    slideInHorizontally(
                                        animationSpec = tween(350, easing = FastOutSlowInEasing),
                                        initialOffsetX = { it * direction }
                                    ) + fadeIn(tween(250))
                                    ) togetherWith (
                                    slideOutHorizontally(
                                        animationSpec = tween(350, easing = FastOutSlowInEasing),
                                        targetOffsetX = { -it * direction }
                                    ) + fadeOut(tween(250))
                                    )
                        },
                        label = "skin_transition",
                        modifier = Modifier.fillMaxSize()
                    ) { skin ->
                        val skinLocked = skin !in unlockedSkins
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            val previewColor = GAME_COLORS[skin.ordinal % GAME_COLORS.size]
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .graphicsLayer { alpha = if (skinLocked) 0.3f else 1f }
                            ) {
                                SkinBlock(
                                    color = previewColor,
                                    skin = skin,
                                    isDarkTheme = isDarkTheme,
                                    modifier = Modifier.fillMaxSize(),
                                    cornerRadius = 8.dp,
                                    borderWidth = 2.dp,
                                    auroraShift = auroraShift
                                )
                            }
                            if (skinLocked) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.65f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "Заблокировано",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    previewSkin.displayName,
                    color = if (isPreviewLocked) textColor.copy(alpha = 0.55f) else textColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                if (isPreviewLocked) {
                    Text(
                        text = if (lockedNotice) "Скин недоступен" else previewSkin.lockHint,
                        color = if (lockedNotice) Color(0xFFFF453A) else textColor.copy(alpha = 0.5f),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
                    )
                }
            }

            IconButton(onClick = {
                playClick()
                val idx = (previewIndex + 1) % allSkins.size
                val next = allSkins[idx]
                previewSkin = next
                if (next in unlockedSkins) {
                    lockedNotice = false
                    onSkinChange(next)
                }
            }) {
                Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Следующий скин", tint = textColor)
            }
        }
    }
}

@Composable
fun AppleSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    onSelected: (Int) -> Unit
) {
    val playClick = LocalPlayClick.current
    val containerBg = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
    val selectedBg = if (isDarkTheme) Color.White.copy(alpha = 0.18f) else Color.White
    val borderCol = if (isDarkTheme) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.06f)
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1A1A1A)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(containerBg, RoundedCornerShape(10.dp))
            .border(0.5.dp, borderCol, RoundedCornerShape(10.dp))
            .padding(3.dp)
    ) {
        options.forEachIndexed { index, option ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) selectedBg else Color.Transparent)
                    .clickable {
                        if (!selected) playClick()
                        onSelected(index)
                    }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    option,
                    color = if (selected) textColor else textColor.copy(alpha = 0.55f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun AppleSwitchRow(
    label: String,
    checked: Boolean,
    isDarkTheme: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val playSwitch = LocalPlaySwitch.current
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1A1A1A)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = textColor, fontSize = 14.sp)
        Switch(
            checked = checked,
            onCheckedChange = {
                playSwitch(it)
                onCheckedChange(it)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF34C759),
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = if (isDarkTheme) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.12f),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
fun AppleSectionLabel(text: String, isDarkTheme: Boolean) {
    Text(
        text,
        color = if (isDarkTheme) Color.White.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.55f),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
fun AlienVisitor(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val infinite = rememberInfiniteTransition(label = "alien_anim")

    val bounce = infinite.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bounce"
    )
    val glowAlpha = infinite.animateFloat(
        initialValue = 0.3f, targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "glow"
    )
    val antennaWiggle = infinite.animateFloat(
        initialValue = -1f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600, easing = LinearEasing), RepeatMode.Reverse),
        label = "wiggle"
    )
    val blink = infinite.animateFloat(
        initialValue = 1f, targetValue = 0.05f,
        animationSpec = infiniteRepeatable(
            tween(200, delayMillis = 2000, easing = LinearEasing),
            RepeatMode.Reverse
        ),
        label = "blink"
    )
    val sparkle = infinite.animateFloat(
        initialValue = 0f, targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing)),
        label = "sparkle"
    )
    val sway = infinite.animateFloat(
        initialValue = -2f, targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sway"
    )

    val density = LocalDensity.current
    val bounceAmpPx = remember(density) { with(density) { 6.dp.toPx() } }

    Box(
        modifier = modifier
            .size(140.dp)
            .graphicsLayer {
                translationY = bounceAmpPx * sin(bounce.value * 2 * PI.toFloat())
                rotationZ = sway.value
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.62f
            val bodyRadius = size.minDimension * 0.27f
            val glowRadius = (size.minDimension * 0.6f).coerceAtLeast(1f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF69F0AE).copy(alpha = glowAlpha.value * 0.55f),
                        Color(0xFF69F0AE).copy(alpha = 0f)
                    ),
                    center = Offset(cx, cy),
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = Offset(cx, cy)
            )

            for (i in 0 until 6) {
                val angle = sparkle.value + i * (2 * PI.toFloat() / 6f)
                val dist = size.minDimension * 0.42f
                val sx = cx + cos(angle) * dist
                val sy = cy + sin(angle) * dist
                val alpha = (sin(angle * 2) * 0.5f + 0.5f).coerceIn(0f, 1f)
                drawCircle(
                    color = Color(0xFFFFD740).copy(alpha = alpha * 0.85f),
                    radius = 3f,
                    center = Offset(sx, sy)
                )
            }

            val antennaLen = bodyRadius * 0.85f
            val leftTop = Offset(cx - bodyRadius * 0.5f, cy - bodyRadius * 0.9f)
            val leftEnd = Offset(
                cx - bodyRadius * 0.7f + antennaWiggle.value * 8f,
                cy - bodyRadius * 0.9f - antennaLen
            )
            drawLine(
                color = Color(0xFF69F0AE),
                start = leftTop,
                end = leftEnd,
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
            drawCircle(Color(0xFFFFEB3B).copy(alpha = 0.5f), 12f, leftEnd)
            drawCircle(Color(0xFFFFD740), 7f, leftEnd)

            val rightTop = Offset(cx + bodyRadius * 0.5f, cy - bodyRadius * 0.9f)
            val rightEnd = Offset(
                cx + bodyRadius * 0.7f - antennaWiggle.value * 8f,
                cy - bodyRadius * 0.9f - antennaLen
            )
            drawLine(
                color = Color(0xFF69F0AE),
                start = rightTop,
                end = rightEnd,
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
            drawCircle(Color(0xFFFFEB3B).copy(alpha = 0.5f), 12f, rightEnd)
            drawCircle(Color(0xFFFFD740), 7f, rightEnd)

            drawOval(
                color = Color(0xFF69F0AE),
                topLeft = Offset(cx - bodyRadius, cy - bodyRadius * 0.9f),
                size = Size(bodyRadius * 2, bodyRadius * 1.9f)
            )
            drawOval(
                color = Color(0xFFB9F6CA).copy(alpha = 0.55f),
                topLeft = Offset(cx - bodyRadius * 0.65f, cy - bodyRadius * 0.55f),
                size = Size(bodyRadius * 0.75f, bodyRadius * 0.55f)
            )

            val eyeY = cy - bodyRadius * 0.15f
            val eyeW = bodyRadius * 0.5f
            val eyeH = bodyRadius * 0.55f * blink.value
            drawOval(
                color = Color(0xFF1A1A1A),
                topLeft = Offset(cx - bodyRadius * 0.6f, eyeY - eyeH / 2),
                size = Size(eyeW, eyeH)
            )
            drawOval(
                color = Color(0xFF1A1A1A),
                topLeft = Offset(cx + bodyRadius * 0.1f, eyeY - eyeH / 2),
                size = Size(eyeW, eyeH)
            )
            if (blink.value > 0.5f) {
                drawCircle(Color.White, bodyRadius * 0.09f, Offset(cx - bodyRadius * 0.42f, eyeY - bodyRadius * 0.15f))
                drawCircle(Color.White, bodyRadius * 0.09f, Offset(cx + bodyRadius * 0.28f, eyeY - bodyRadius * 0.15f))
            }

            drawArc(
                color = Color(0xFF1A1A1A),
                startAngle = 25f, sweepAngle = 160f, useCenter = false,
                topLeft = Offset(cx - bodyRadius * 0.35f, cy + bodyRadius * 0.15f),
                size = Size(bodyRadius * 0.7f, bodyRadius * 0.4f),
                style = Stroke(width = 4f, cap = StrokeCap.Round)
            )

            drawCircle(
                Color(0xFFFF4081).copy(alpha = 0.5f),
                bodyRadius * 0.15f,
                Offset(cx - bodyRadius * 0.65f, cy + bodyRadius * 0.2f)
            )
            drawCircle(
                Color(0xFFFF4081).copy(alpha = 0.5f),
                bodyRadius * 0.15f,
                Offset(cx + bodyRadius * 0.65f, cy + bodyRadius * 0.2f)
            )
        }
    }
}

enum class PetState { SITTING, WALKING, SLEEPING }

@Composable
fun PetHeart(
    skin: PetSkin,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        if (skin == PetSkin.PIXEL) {
            val pattern = listOf(
                "01100110",
                "11111111",
                "11111111",
                "11111111",
                "01111110",
                "00111100",
                "00011000"
            )
            val cols = 8
            val rows = pattern.size
            val px = minOf(w / cols, h / rows)
            val ox = (w - px * cols) / 2f
            val oy = (h - px * rows) / 2f

            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if (pattern[r][c] == '1') {
                        val color = when {
                            r == 1 && (c == 1 || c == 2) -> Color(0xFFB2EBF2)
                            r >= 4 && c >= 4 -> Color(0xFF00838F)
                            else -> Color(0xFF00E5FF)
                        }
                        drawRect(color, Offset(ox + c * px, oy + r * px), Size(px + 0.5f, px + 0.5f))
                    }
                }
            }
            return@Canvas
        }

        val heartPath = Path().apply {
            moveTo(w * 0.5f, h * 0.9f)
            cubicTo(w * 0.1f, h * 0.62f, 0f, h * 0.3f, w * 0.25f, h * 0.14f)
            cubicTo(w * 0.4f, h * 0.05f, w * 0.5f, h * 0.18f, w * 0.5f, h * 0.28f)
            cubicTo(w * 0.5f, h * 0.18f, w * 0.6f, h * 0.05f, w * 0.75f, h * 0.14f)
            cubicTo(w, h * 0.3f, w * 0.9f, h * 0.62f, w * 0.5f, h * 0.9f)
            close()
        }

        when (skin) {
            PetSkin.GOLDEN -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFD740).copy(alpha = 0.5f), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = w * 0.6f
                    ),
                    radius = w * 0.6f,
                    center = Offset(w * 0.5f, h * 0.5f)
                )
                drawPath(
                    path = heartPath,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFF8E1), Color(0xFFFFD740), Color(0xFFFF8F00)),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
                drawPath(heartPath, Color(0xFFFFE082), style = Stroke(width = 1.4f))
                drawCircle(Color.White.copy(alpha = 0.9f), w * 0.09f, Offset(w * 0.3f, h * 0.32f))
            }

            PetSkin.ASTRONAUT -> {
                clipPath(heartPath) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFF0B1026), Color(0xFF283593), Color(0xFF6A1B9A)),
                            start = Offset(0f, 0f),
                            end = Offset(w, h)
                        )
                    )
                    drawCircle(Color.White, w * 0.065f, Offset(w * 0.30f, h * 0.34f))
                    drawCircle(Color(0xFF80DEEA), w * 0.055f, Offset(w * 0.68f, h * 0.30f))
                    drawCircle(Color(0xFFFFD740), w * 0.05f, Offset(w * 0.52f, h * 0.56f))
                    drawCircle(Color.White.copy(alpha = 0.85f), w * 0.04f, Offset(w * 0.38f, h * 0.62f))
                    drawCircle(Color(0xFFE040FB), w * 0.045f, Offset(w * 0.65f, h * 0.50f))
                }
                drawPath(heartPath, Color(0xFF80DEEA), style = Stroke(width = 1.8f))
            }

            else -> {
                drawPath(heartPath, Color(0xFFFF4081))
                drawCircle(Color.White.copy(alpha = 0.7f), w * 0.09f, Offset(w * 0.3f, h * 0.3f))
            }
        }
    }
}

@Composable
fun AlienPet(
    skin: PetSkin = PetSkin.CLASSIC,
    happyTick: Int = 0,
    onClick: () -> Unit = {},
    sizeDp: Dp = 72.dp,
    isSleeping: Boolean = false,
    isWalking: Boolean = false,
    facingLeft: Boolean = false
) {
    val infinite = rememberInfiniteTransition(label = "pet_anim")
    val hop by infinite.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pet_hop"
    )
    val walkStep by infinite.animateFloat(
        initialValue = -1f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pet_walk"
    )
    val earTwitch by infinite.animateFloat(
        initialValue = -1f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "pet_ear"
    )
    val tailWag by infinite.animateFloat(
        initialValue = -10f, targetValue = 10f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
        label = "pet_tail"
    )
    val zzzFloat by infinite.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "pet_zzz"
    )

    var showHeart by remember { mutableStateOf(false) }
    val jumpAnim = remember { Animatable(0f) }

    LaunchedEffect(happyTick) {
        if (happyTick > 0) {
            showHeart = true
            jumpAnim.animateTo(-18f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
            jumpAnim.animateTo(0f, spring(dampingRatio = 0.6f))
            delay(700)
            showHeart = false
        }
    }

    val verticalBob = when {
        isSleeping -> -hop * 1.5f
        isWalking -> -kotlin.math.abs(walkStep) * 4.5f
        else -> -hop * (if (sizeDp > 50.dp) 7f else 3f)
    }
    val tiltDeg = if (isWalking) walkStep * 6f else 0f

    Box(
        modifier = Modifier
            .size(sizeDp)
            .graphicsLayer {
                translationY = jumpAnim.value + verticalBob
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = if (facingLeft) -1f else 1f
                    rotationZ = tiltDeg
                    if (isSleeping) {
                        scaleY = 0.92f + hop * 0.05f
                    }
                }
        ) {
            val cx = size.width / 2f
            val cy = size.height * 0.62f
            val r = size.minDimension * 0.28f

            if (skin == PetSkin.PIXEL) {
                val p = size.minDimension / 12f
                val ox = cx - p * 4f
                val oy = cy - p * 3.5f
                val bodyCol = Color(0xFF00E5FF)
                val darkCol = Color(0xFF00838F)
                val earCells = listOf(1 to 0, 1 to 1, 6 to 0, 6 to 1)
                earCells.forEach { (gx, gy) -> drawRect(darkCol, Offset(ox + gx * p, oy + gy * p), Size(p, p)) }
                for (gx in 1..6) {
                    for (gy in 2..6) {
                        drawRect(bodyCol, Offset(ox + gx * p, oy + gy * p), Size(p, p))
                    }
                }
                val wagShift = if (isSleeping) 0f else tailWag * 0.15f
                drawRect(darkCol, Offset(ox + 7 * p, oy + 5 * p), Size(p, p))
                drawRect(darkCol, Offset(ox + 8 * p, oy + 4 * p + wagShift), Size(p, p))
                if (isSleeping) {
                    drawRect(Color(0xFF1A1A1A), Offset(ox + 2 * p, oy + 3.5f * p), Size(p * 1.2f, p * 0.45f))
                    drawRect(Color(0xFF1A1A1A), Offset(ox + 4.8f * p, oy + 3.5f * p), Size(p * 1.2f, p * 0.45f))
                } else {
                    drawRect(Color(0xFF1A1A1A), Offset(ox + 2 * p, oy + 3 * p), Size(p, p))
                    drawRect(Color(0xFF1A1A1A), Offset(ox + 5 * p, oy + 3 * p), Size(p, p))
                }
                drawRect(Color(0xFFFFD740), Offset(ox + 3.5f * p, oy + 4.5f * p), Size(p, p * 0.7f))
                return@Canvas
            }

            val bodyColor = when (skin) {
                PetSkin.GOLDEN -> Color(0xFFFFC107)
                PetSkin.ASTRONAUT -> Color(0xFFECEFF1)
                else -> Color(0xFFE040FB)
            }
            val highlightColor = when (skin) {
                PetSkin.GOLDEN -> Color(0xFFFFF8E1).copy(alpha = 0.7f)
                PetSkin.ASTRONAUT -> Color.White.copy(alpha = 0.7f)
                else -> Color(0xFFF3E5F5).copy(alpha = 0.45f)
            }

            if (skin == PetSkin.GOLDEN) {
                val glowR = (size.minDimension * 0.48f).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFD740).copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = glowR
                    ),
                    radius = glowR,
                    center = Offset(cx, cy)
                )
            }

            val tailOffset = if (isSleeping) 4f else tailWag * 0.6f
            drawLine(
                color = bodyColor,
                start = Offset(cx + r * 0.8f, cy + r * 0.2f),
                end = Offset(cx + r * 1.45f, cy - r * 0.25f + tailOffset),
                strokeWidth = (r * 0.3f).coerceAtLeast(3f),
                cap = StrokeCap.Round
            )

            val twitch = if (isSleeping) 0f else earTwitch * 2.5f
            val leftEar = Path().apply {
                moveTo(cx - r * 0.7f, cy - r * 0.45f)
                lineTo(cx - r * 0.95f + twitch, cy - r * 1.25f)
                lineTo(cx - r * 0.15f, cy - r * 0.78f)
                close()
            }
            val rightEar = Path().apply {
                moveTo(cx + r * 0.7f, cy - r * 0.45f)
                lineTo(cx + r * 0.95f - twitch, cy - r * 1.25f)
                lineTo(cx + r * 0.15f, cy - r * 0.78f)
                close()
            }
            drawPath(leftEar, bodyColor)
            drawPath(rightEar, bodyColor)

            drawOval(
                color = bodyColor,
                topLeft = Offset(cx - r, cy - r * 0.85f),
                size = Size(r * 2f, r * 1.65f)
            )
            drawOval(
                color = highlightColor,
                topLeft = Offset(cx - r * 0.55f, cy - r * 0.55f),
                size = Size(r * 0.6f, r * 0.4f)
            )

            if (isSleeping) {
                val eyeStroke = Stroke(width = (r * 0.14f).coerceAtLeast(2f), cap = StrokeCap.Round)
                drawArc(
                    color = Color(0xFF1A1A1A),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 0.56f, cy - r * 0.22f),
                    size = Size(r * 0.42f, r * 0.28f),
                    style = eyeStroke
                )
                drawArc(
                    color = Color(0xFF1A1A1A),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx + r * 0.14f, cy - r * 0.22f),
                    size = Size(r * 0.42f, r * 0.28f),
                    style = eyeStroke
                )
            } else {
                drawCircle(Color(0xFF1A1A1A), r * 0.17f, Offset(cx - r * 0.34f, cy - r * 0.08f))
                drawCircle(Color(0xFF1A1A1A), r * 0.17f, Offset(cx + r * 0.34f, cy - r * 0.08f))
                drawCircle(Color.White, r * 0.06f, Offset(cx - r * 0.38f, cy - r * 0.14f))
                drawCircle(Color.White, r * 0.06f, Offset(cx + r * 0.30f, cy - r * 0.14f))
            }
            drawCircle(Color(0xFFFFD740), r * 0.09f, Offset(cx, cy + r * 0.14f))

            if (skin == PetSkin.GOLDEN) {
                val crown = Path().apply {
                    moveTo(cx - r * 0.45f, cy - r * 0.88f)
                    lineTo(cx - r * 0.52f, cy - r * 1.42f)
                    lineTo(cx - r * 0.18f, cy - r * 1.12f)
                    lineTo(cx, cy - r * 1.52f)
                    lineTo(cx + r * 0.18f, cy - r * 1.12f)
                    lineTo(cx + r * 0.52f, cy - r * 1.42f)
                    lineTo(cx + r * 0.45f, cy - r * 0.88f)
                    close()
                }
                drawPath(crown, Color(0xFFFFD740))
                drawPath(crown, Color(0xFFFF8F00), style = Stroke(width = 1.6f))
            }

            if (skin == PetSkin.ASTRONAUT) {
                val helmetR = r * 1.28f
                drawCircle(
                    color = Color(0xFF80DEEA).copy(alpha = 0.22f),
                    radius = helmetR,
                    center = Offset(cx, cy - r * 0.08f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.82f),
                    radius = helmetR,
                    center = Offset(cx, cy - r * 0.08f),
                    style = Stroke(width = 2.6f)
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.75f),
                    startAngle = 205f,
                    sweepAngle = 55f,
                    useCenter = false,
                    topLeft = Offset(cx - helmetR * 0.75f, cy - r * 0.08f - helmetR * 0.75f),
                    size = Size(helmetR * 1.5f, helmetR * 1.5f),
                    style = Stroke(width = 3f, cap = StrokeCap.Round)
                )
            }
        }

        if (isSleeping && !showHeart) {
            Text(
                text = "zZ",
                color = Color(0xFFB3E5FC).copy(alpha = (1f - zzzFloat).coerceIn(0f, 1f)),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-2).dp, y = (-4 - zzzFloat * 14f).dp)
            )
        }

        AnimatedVisibility(
            visible = showHeart,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-6).dp)
        ) {
            PetHeart(skin = skin, modifier = Modifier.size(20.dp))
        }
    }
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun TrayWalkingPet(
    skin: PetSkin,
    modifier: Modifier = Modifier,
    onPetClick: () -> Unit = {}
) {
    val petSize = 52.dp
    val posFraction = remember { Animatable(0.15f) }
    var petState by remember { mutableStateOf(PetState.SITTING) }
    var facingLeft by remember { mutableStateOf(false) }
    var happyTick by remember { mutableIntStateOf(0) }
    var wakeSignal by remember { mutableIntStateOf(0) }

    LaunchedEffect(wakeSignal) {
        if (wakeSignal > 0) {
            petState = PetState.SITTING
            delay(2000L)
        }
        while (true) {
            when (Random.nextInt(10)) {
                in 0..3 -> {
                    val target = Random.nextFloat().coerceIn(0.05f, 0.95f)
                    val dist = kotlin.math.abs(target - posFraction.value)
                    if (dist > 0.08f) {
                        facingLeft = target < posFraction.value
                        petState = PetState.WALKING
                        val duration = (dist * 8000f).toInt().coerceIn(2000, 8000)
                        posFraction.animateTo(target, tween(duration, easing = LinearEasing))
                    }
                    petState = PetState.SITTING
                    delay(Random.nextLong(1500L, 3200L))
                }
                in 4..6 -> {
                    petState = PetState.SITTING
                    delay(Random.nextLong(2200L, 4500L))
                }
                else -> {
                    petState = PetState.SLEEPING
                    delay(Random.nextLong(20_000L, 45_000L))
                    petState = PetState.SITTING
                    delay(1200L)
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(petSize)
    ) {
        val travelWidth = (maxWidth - petSize - 16.dp).coerceAtLeast(0.dp)
        val xOffset = 8.dp + travelWidth * posFraction.value

        Box(modifier = Modifier.offset(x = xOffset)) {
            AlienPet(
                skin = skin,
                happyTick = happyTick,
                sizeDp = petSize,
                isSleeping = petState == PetState.SLEEPING,
                isWalking = petState == PetState.WALKING,
                facingLeft = facingLeft,
                onClick = {
                    happyTick++
                    onPetClick()
                    if (petState == PetState.SLEEPING) {
                        petState = PetState.SITTING
                        wakeSignal++
                    }
                }
            )
        }
    }
}