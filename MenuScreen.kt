package com.example.mobilegame

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun MenuScreen(
    isDarkTheme: Boolean,
    bestScoreEndless: Int,
    bestScoreNoRevive: Int,
    bestScoreRevive: Int,
    isFallingBgEnabled: Boolean,
    fallingBgSpeed: Float,
    startMode: StartMode,
    isStoryMode: Boolean,
    isEndlessMode: Boolean,
    hasUnfinishedGame: Boolean,
    savedScore: Int,
    onPlayClick: () -> Unit,
    onShopClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAuthorsClick: () -> Unit,
    onHighScoreClick: () -> Unit
) {
    val playClick = LocalPlayClick.current
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1A1A1A)
    val bgGradient = if (isDarkTheme) {
        Brush.verticalGradient(colors = listOf(Color(0xFF1E1E2C), Color(0xFF0F0F15)))
    } else {
        Brush.verticalGradient(colors = listOf(Color(0xFFE8F0F8), Color(0xFFB0C4DE)))
    }

    val modeLabel = buildString {
        append(startMode.displayName)
        if (isStoryMode) append(" • Сюжет")
        if (isEndlessMode) append(" • Бесконечный")
    }

    Box(modifier = Modifier.fillMaxSize().background(bgGradient)) {
        if (isFallingBgEnabled) {
            FallingBackground(
                modifier = Modifier.fillMaxSize(),
                isDarkTheme = isDarkTheme,
                speedMult = fallingBgSpeed
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = if (isDarkTheme) 0.65f else 0.35f)
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = (maxOf(size.width, size.height) * 0.72f).coerceAtLeast(1f)
                        )
                    )
                }
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = { playClick(); onShopClick() },
                modifier = Modifier.background(
                    if (isDarkTheme) Color.Black.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.5f),
                    CircleShape
                )
            ) {
                Icon(Icons.Default.ShoppingCart, contentDescription = "Лавка", tint = textColor)
            }

            IconButton(
                onClick = { playClick(); onSettingsClick() },
                modifier = Modifier.background(
                    if (isDarkTheme) Color.Black.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.5f),
                    CircleShape
                )
            ) {
                Icon(Icons.Default.Settings, contentDescription = "Настройки", tint = textColor)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy((-32).dp)
            ) {
                Box(modifier = Modifier.offset(y = (-12).dp)) {
                    ExtrudedShinyText(text = "BLOCK", color = Color(0xFF00E5FF))
                }
                ExtrudedShinyText(text = "HRUST", color = Color(0xFFFF5252))
            }

            Spacer(modifier = Modifier.height(44.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.65f))
                    .border(
                        1.dp,
                        if (isDarkTheme) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                        RoundedCornerShape(50)
                    )
                    .clickable { playClick(); onShopClick() }
                    .padding(horizontal = 16.dp, vertical = 7.dp)
            ) {
                Text(
                    text = modeLabel,
                    color = textColor.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.3.sp
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            ShinyButton(
                text = if (hasUnfinishedGame) "ПРОДОЛЖИТЬ" else "ИГРАТЬ",
                containerColor = Color(0xFF69F0AE),
                onClick = onPlayClick
            )

            if (hasUnfinishedGame) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Сохранённый счёт: $savedScore",
                    color = textColor.copy(alpha = 0.65f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            HighScoreBubble(
                bestScoreEndless = bestScoreEndless,
                bestScoreNoRevive = bestScoreNoRevive,
                bestScoreRevive = bestScoreRevive,
                isDarkTheme = isDarkTheme,
                onClick = { playClick(); onHighScoreClick() }
            )
        }

        TextButton(
            onClick = { playClick(); onAuthorsClick() },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            Text(
                "Авторы",
                color = if (isDarkTheme) Color.White.copy(alpha = 0.4f) else Color.Black.copy(alpha = 0.4f),
                fontSize = 16.sp
            )
        }
    }
}

private data class RecordEntry(
    val title: String,
    val score: Int,
    val accent: Color
)

@Composable
fun HighScoreBubble(
    bestScoreEndless: Int,
    bestScoreNoRevive: Int,
    bestScoreRevive: Int,
    isDarkTheme: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isDarkTheme) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.72f)
    val borderColor = if (isDarkTheme) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.08f)

    val entries = remember(bestScoreEndless, bestScoreNoRevive, bestScoreRevive) {
        listOf(
            RecordEntry("БЕСКОНЕЧНЫЙ РЕЖИМ", bestScoreEndless, Color(0xFFE040FB)),
            RecordEntry("БЕЗ ВОЗРОЖДЕНИЙ", bestScoreNoRevive, Color(0xFF00E5FF)),
            RecordEntry("С ВОЗРОЖДЕНИЕМ", bestScoreRevive, Color(0xFF69F0AE))
        )
    }

    var currentIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(5000)
            currentIndex = (currentIndex + 1) % entries.size
        }
    }

    Box(
        modifier = Modifier
            .widthIn(min = 230.dp)
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = "Кубок",
                tint = Color(0xFFFFD740),
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier.clipToBounds(),
                contentAlignment = Alignment.CenterStart
            ) {
                AnimatedContent(
                    targetState = currentIndex,
                    transitionSpec = {
                        (
                                slideInVertically(
                                    animationSpec = tween(650, easing = FastOutSlowInEasing),
                                    initialOffsetY = { -it }
                                ) + fadeIn(tween(500, easing = FastOutSlowInEasing))
                                ) togetherWith (
                                slideOutVertically(
                                    animationSpec = tween(650, easing = FastOutSlowInEasing),
                                    targetOffsetY = { it }
                                ) + fadeOut(tween(450, easing = FastOutSlowInEasing))
                                )
                    },
                    label = "high_score_ticker"
                ) { idx ->
                    val entry = entries[idx]
                    Column(
                        modifier = Modifier.padding(vertical = 2.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = entry.title,
                            color = if (isDarkTheme) Color.LightGray else Color.DarkGray,
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            maxLines = 1
                        )
                        Text(
                            text = "${entry.score}",
                            color = if (isDarkTheme) Color.White else Color.Black,
                            fontSize = 21.sp,
                            lineHeight = 25.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}