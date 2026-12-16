package com.example.mobilegame

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.graphics.StrokeCap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SettingsDialog(
    isTrayPetEnabled: Boolean,
    isRandomColor: Boolean,
    isDarkTheme: Boolean,
    noSound: Boolean,
    noSfx: Boolean,
    isRandomBg: Boolean,
    isTrayAnimEnabled: Boolean,
    isFallingBgEnabled: Boolean,
    blockSkin: BlockSkin,
    achievementStyle: AchievementStyle,
    auroraSkinUnlocked: Boolean,
    pixelSkinUnlocked: Boolean,
    diamondSkinUnlocked: Boolean,
    fallingBgSpeed: Float,
    currentTrackNumber: Int,
    appVersion: String,
    onRandomColorChange: (Boolean) -> Unit,
    onTrayPetChange: (Boolean) -> Unit,
    onThemeChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onSfxChange: (Boolean) -> Unit,
    onRandomBgChange: (Boolean) -> Unit,
    onTrayAnimChange: (Boolean) -> Unit,
    onFallingBgChange: (Boolean) -> Unit,
    onFallingBgSpeedChange: (Float) -> Unit,
    onBlockSkinChange: (BlockSkin) -> Unit,
    onAchievementStyleChange: (AchievementStyle) -> Unit,
    onNextMusicClick: () -> Unit,
    onCheckUpdateClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val playClick = LocalPlayClick.current
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1A1A1A)
    var selectedTab by remember { mutableIntStateOf(0) }

    val unlockedSkins = remember(auroraSkinUnlocked, pixelSkinUnlocked, diamondSkinUnlocked) {
        BlockSkin.values().filter {
            when (it) {
                BlockSkin.AURORA -> auroraSkinUnlocked
                BlockSkin.PIXEL -> pixelSkinUnlocked
                BlockSkin.DIAMOND -> diamondSkinUnlocked
                else -> true
            }
        }.toSet()
    }

    PremiumDialog(isDarkTheme, onDismiss) {
        Text(
            "Настройки",
            color = textColor,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        AppleSegmentedControl(
            options = listOf("Цвет", "Механики", "Кастом"),
            selectedIndex = selectedTab,
            isDarkTheme = isDarkTheme,
            onSelected = { selectedTab = it }
        )

        Spacer(modifier = Modifier.height(18.dp))

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                val direction = if (targetState > initialState) 1 else -1
                (
                        slideInHorizontally(animationSpec = tween(300)) { it * direction } + fadeIn(tween(300))
                        ) togetherWith (
                        slideOutHorizontally(animationSpec = tween(300)) { -it * direction } + fadeOut(tween(300))
                        )
            },
            label = "settings_tabs",
            modifier = Modifier.fillMaxWidth()
        ) { tab ->
            Column(modifier = Modifier.fillMaxWidth()) {
                when (tab) {
                    0 -> {
                        AppleSectionLabel("Внешний вид", isDarkTheme)
                        AppleSwitchRow("Случайные цвета блоков", isRandomColor, isDarkTheme, onRandomColorChange)
                        AppleSwitchRow("Тёмная тема", isDarkTheme, isDarkTheme, onThemeChange)
                        AppleSwitchRow("Смена цвета фона", isRandomBg, isDarkTheme, onRandomBgChange)
                    }
                    1 -> {
                        AppleSectionLabel("Поведение", isDarkTheme)
                        AppleSwitchRow("Анимация лотка", isTrayAnimEnabled, isDarkTheme, onTrayAnimChange)
                        AppleSwitchRow("Котик на лотке", isTrayPetEnabled, isDarkTheme, onTrayPetChange)
                        AppleSwitchRow("Падающие фигуры на фоне", isFallingBgEnabled, isDarkTheme, onFallingBgChange)

                        if (isFallingBgEnabled) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Скорость падения", color = textColor, fontSize = 14.sp)
                                Text(
                                    "${"%.1f".format(fallingBgSpeed)}x",
                                    color = Color(0xFF007AFF),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Slider(
                                value = fallingBgSpeed,
                                onValueChange = onFallingBgSpeedChange,
                                valueRange = 0.1f..3f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(0xFF007AFF),
                                    activeTrackColor = Color(0xFF007AFF),
                                    inactiveTrackColor = textColor.copy(alpha = 0.15f)
                                )
                            )
                        }
                    }
                    2 -> {
                        SkinPicker(
                            currentSkin = blockSkin,
                            unlockedSkins = unlockedSkins,
                            isDarkTheme = isDarkTheme,
                            onSkinChange = onBlockSkinChange
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        AppleSectionLabel("Стиль достижений", isDarkTheme)
                        AppleSegmentedControl(
                            options = AchievementStyle.values().map { it.displayName },
                            selectedIndex = achievementStyle.ordinal,
                            isDarkTheme = isDarkTheme,
                            onSelected = { idx -> onAchievementStyleChange(AchievementStyle.values()[idx]) }
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(textColor.copy(alpha = 0.12f)))
                        Spacer(modifier = Modifier.height(14.dp))

                        AppleSectionLabel("Музыка", isDarkTheme)
                        Button(
                            onClick = { playClick(); onNextMusicClick() },
                            enabled = !noSound,
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDarkTheme) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.06f),
                                disabledContainerColor = Color.Gray.copy(alpha = 0.25f)
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            val label = if (currentTrackNumber == 0) "Включить музыку"
                            else "Следующий трек ($currentTrackNumber / 5)"
                            Text(label, color = textColor, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(textColor.copy(alpha = 0.12f)))
        Spacer(modifier = Modifier.height(14.dp))

        AppleSwitchRow(
            "Музыка",
            checked = !noSound,
            isDarkTheme = isDarkTheme,
            onCheckedChange = { onSoundChange(!it) }
        )
        AppleSwitchRow(
            "Звуки блоков",
            checked = !noSfx,
            isDarkTheme = isDarkTheme,
            onCheckedChange = { onSfxChange(!it) }
        )

        Spacer(modifier = Modifier.height(14.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(textColor.copy(alpha = 0.12f)))
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Версия v$appVersion",
                color = textColor.copy(alpha = 0.65f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            TextButton(onClick = { playClick(); onCheckUpdateClick() }) {
                Text(
                    text = "Проверить обновления",
                    color = Color(0xFF0A84FF),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = { playClick(); onDismiss() },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007AFF)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Закрыть", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
    }
}

@Composable
fun StatsDialog(
    isDarkTheme: Boolean,
    bestScoreRevive: Int,
    bestScoreNoRevive: Int,
    bestScoreEndless: Int,
    totalRevives: Int,
    totalPlayTime: Long,
    unlockedAchievementsCount: Int,
    totalAchievementsCount: Int,
    onAchievementsClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val playClick = LocalPlayClick.current
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1A1A1A)
    val subTextColor = if (isDarkTheme) Color.LightGray else Color.DarkGray

    val totalSeconds = totalPlayTime / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    val timeString = when {
        hours > 0 -> "${hours}ч ${minutes}м ${seconds}с"
        minutes > 0 -> "${minutes}м ${seconds}с"
        else -> "${seconds}с"
    }

    PremiumDialog(isDarkTheme, onDismiss) {
        Text("Статистика", color = textColor, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))

        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Лучший счёт (с возрождением):", color = subTextColor, fontSize = 15.sp)
            Text("$bestScoreRevive", color = Color(0xFF69F0AE), fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Лучший счёт (без возрождения):", color = subTextColor, fontSize = 15.sp)
            Text("$bestScoreNoRevive", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Лучший счёт (бесконечный):", color = subTextColor, fontSize = 15.sp)
            Text("$bestScoreEndless", color = Color(0xFFE040FB), fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Потрачено возрождений:", color = subTextColor, fontSize = 15.sp)
            Text("$totalRevives", color = Color(0xFFFF5252), fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Время в игре:", color = subTextColor, fontSize = 15.sp)
            Text(timeString, color = Color(0xFFFFD740), fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = { playClick(); onAchievementsClick() },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD740)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                "Достижения ($unlockedAchievementsCount / $totalAchievementsCount)",
                color = Color.Black,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = { playClick(); onDismiss() },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Закрыть", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
fun AuthorsDialog(isDarkTheme: Boolean, onDismiss: () -> Unit) {
    val playClick = LocalPlayClick.current
    val subTextColor = if (isDarkTheme) Color.LightGray else Color.DarkGray

    val infiniteTransition = rememberInfiniteTransition(label = "authors_shine")
    val shineOffset by infiniteTransition.animateFloat(
        initialValue = -200f,
        targetValue = 600f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, delayMillis = 600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "authors_shine_offset"
    )

    val baseColor = if (isDarkTheme) Color(0xFF00E5FF) else Color(0xFF007AFF)
    val glintColor = if (isDarkTheme) Color.White else Color(0xFFE0F7FA)

    val shineBrush = Brush.linearGradient(
        colors = listOf(baseColor, glintColor, baseColor),
        start = Offset(shineOffset, shineOffset * 0.4f),
        end = Offset(shineOffset + 140f, shineOffset * 0.4f + 80f)
    )

    PremiumDialog(isDarkTheme, onDismiss) {
        Text(
            text = "Авторы",
            style = TextStyle(
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                brush = shineBrush,
                shadow = Shadow(
                    color = baseColor.copy(alpha = if (isDarkTheme) 0.65f else 0.3f),
                    offset = Offset.Zero,
                    blurRadius = 18f
                )
            ),
            modifier = Modifier.padding(bottom = 16.dp)
        )
        Text("Главные бета тестеры:", color = Color(0xFFFFD740), fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("Дарья, Алиса, Полина, Пашк, Соня\n", color = subTextColor, fontSize = 16.sp)
        Text("Разрабы:", color = Color(0xFFFF5252), fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("брат моего брата, Лев, Карась, чихуахуа, Алиса, XD450", color = subTextColor, fontSize = 16.sp)
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = { playClick(); onDismiss() },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Круто", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
fun GameOverDialog(
    score: Int,
    earnedPoints: Int,
    highScore: Int,
    lives: Int,
    startMode: StartMode,
    isEndlessMode: Boolean,
    isDarkTheme: Boolean,
    hasUsedRevive: Boolean,
    onRestart: () -> Unit,
    onReviveClick: () -> Unit,
    onBackToMenu: () -> Unit
) {
    val playClick = LocalPlayClick.current
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1A1A1A)
    val modeLabel = buildString {
        append("Режим: ${startMode.displayName}")
        if (isEndlessMode) append(" • Бесконечный")
    }

    val infiniteTransition = rememberInfiniteTransition(label = "gameover_anim")

    val titleShineOffset by infiniteTransition.animateFloat(
        initialValue = -220f,
        targetValue = 700f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, delayMillis = 600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gameover_title_shine"
    )

    val titleBaseColor = Color(0xFFFF5252)
    val titleGlintColor = if (isDarkTheme) Color.White else Color(0xFFFFEBEE)
    val titleShineBrush = Brush.linearGradient(
        colors = listOf(titleBaseColor, titleGlintColor, titleBaseColor),
        start = Offset(titleShineOffset, titleShineOffset * 0.4f),
        end = Offset(titleShineOffset + 160f, titleShineOffset * 0.4f + 80f)
    )

    val breatheScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gameover_btn_breathe"
    )

    val shineX by infiniteTransition.animateFloat(
        initialValue = -180f,
        targetValue = 540f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
        label = "earned_shine_x"
    )
    val earnedBrush = Brush.linearGradient(
        colors = listOf(Color(0xFFFFD740), Color.White, Color(0xFF69F0AE), Color(0xFFFFD740)),
        start = Offset(shineX, 0f),
        end = Offset(shineX + 180f, 60f)
    )

    PremiumDialog(isDarkTheme, onDismiss = onBackToMenu) {
        Text(
            text = "ИГРА ОКОНЧЕНА",
            style = TextStyle(
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                brush = titleShineBrush,
                shadow = Shadow(
                    color = titleBaseColor.copy(alpha = if (isDarkTheme) 0.7f else 0.35f),
                    offset = Offset.Zero,
                    blurRadius = 20f
                )
            ),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Text(
            modeLabel,
            color = textColor.copy(alpha = 0.65f),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 6.dp).fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        if (hasUsedRevive) {
            Text(
                "Был возрождён",
                color = Color(0xFFFFD740),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp).fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text("Твой счёт", color = textColor.copy(alpha = 0.7f), fontSize = 16.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Text("$score", color = textColor, fontSize = 36.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Text(
            text = if (score > 0 && score >= highScore) "Новый рекорд!" else "Рекорд: $highScore",
            color = Color(0xFFFFD740),
            fontSize = 18.sp,
            modifier = Modifier.padding(top = 6.dp).fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold
        )
        if (earnedPoints > 0) {
            Text(
                text = "★ +$earnedPoints очков в лавку!",
                style = TextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    brush = earnedBrush,
                    shadow = Shadow(
                        color = Color(0xFFFFD740).copy(alpha = 0.65f),
                        offset = Offset.Zero,
                        blurRadius = 14f
                    )
                ),
                modifier = Modifier.padding(top = 10.dp).fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = { playClick(); onReviveClick() },
            enabled = lives > 0,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .graphicsLayer {
                    val s = if (lives > 0) breatheScale else 1f
                    scaleX = s
                    scaleY = s
                },
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF69F0AE),
                disabledContainerColor = Color.Gray.copy(alpha = 0.35f)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "ЕЩЁ ОДНА ЖИЗНЬ",
                    color = if (lives > 0) Color.Black else textColor.copy(alpha = 0.5f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.14f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Жизни",
                        tint = Color(0xFFD32F2F),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        "$lives",
                        color = if (lives > 0) Color.Black else textColor.copy(alpha = 0.6f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = { playClick(); onRestart() },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .graphicsLayer {
                    scaleX = breatheScale
                    scaleY = breatheScale
                },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("НАЧАТЬ ЗАНОВО", color = Color.Black, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(12.dp))
        TextButton(
            onClick = { playClick(); onBackToMenu() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("В МЕНЮ", color = textColor.copy(alpha = 0.75f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun PromoCodeDialog(
    lives: Int,
    isDarkTheme: Boolean,
    promoCodeText: String,
    isPromoCodeUsed: (String) -> Boolean,
    onPromoCodeChange: (String) -> Unit,
    onActivatePromo: () -> Unit,
    onDismiss: () -> Unit
) {
    val playClick = LocalPlayClick.current
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1A1A1A)

    val trimmed = promoCodeText.trim().lowercase()
    val isInfinite = trimmed == INFINITE_PROMO_CODE
    val isReset = trimmed == RESET_PROMO_CODE
    val isAdmin = trimmed == ADMIN_PROMO_CODE
    val isCodeValid = PROMO_CODES.containsKey(trimmed)
    val alreadyUsed = isCodeValid && !isInfinite && !isReset && !isAdmin && isPromoCodeUsed(trimmed)
    val canActivate = isCodeValid && !alreadyUsed

    PremiumDialog(isDarkTheme, onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Промокоды", color = textColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .background(Color(0xFFFF453A).copy(alpha = 0.15f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Favorite, contentDescription = "Жизни", tint = Color(0xFFFF453A), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("$lives", color = Color(0xFFFF453A), fontSize = 16.sp, fontWeight = FontWeight.Black)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = promoCodeText,
            onValueChange = onPromoCodeChange,
            label = { Text("Введите промокод", color = textColor.copy(alpha = 0.5f)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = textColor,
                unfocusedTextColor = textColor,
                focusedBorderColor = when {
                    isReset -> Color(0xFFFF453A)
                    isAdmin -> Color(0xFFFF9F0A)
                    else -> Color(0xFF0A84FF)
                },
                unfocusedBorderColor = textColor.copy(alpha = 0.25f)
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = { playClick(); onActivatePromo() },
            enabled = canActivate,
            modifier = Modifier.fillMaxWidth().height(46.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = when {
                    isReset -> Color(0xFFFF453A)
                    isAdmin -> Color(0xFFFF9F0A)
                    else -> Color(0xFF34C759)
                },
                disabledContainerColor = if (isDarkTheme) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.08f)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            val label = when {
                alreadyUsed -> "Уже использован"
                isReset -> "Сбросить все данные"
                isAdmin -> "Открыть админку"
                isCodeValid && isInfinite -> "Активировать (∞)"
                else -> "Активировать"
            }
            Text(
                label,
                color = if (canActivate) Color.White else textColor.copy(alpha = 0.5f),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = { playClick(); onDismiss() },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007AFF)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Закрыть", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
    }
}

@Composable
fun AdminPanelDialog(
    isDarkTheme: Boolean,
    bankPoints: Int,
    lives: Int,
    bestScoreRevive: Int,
    bestScoreNoRevive: Int,
    bestScoreEndless: Int,
    totalRevives: Int,
    totalPlayTimeMs: Long,
    onSave: (
        newBankPoints: Int,
        newLives: Int,
        newBestRevive: Int,
        newBestNoRevive: Int,
        newBestEndless: Int,
        newTotalRevives: Int,
        newTotalPlayTimeMs: Long
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val playClick = LocalPlayClick.current
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1A1A1A)

    var bankText by remember { mutableStateOf(bankPoints.toString()) }
    var livesText by remember { mutableStateOf(lives.toString()) }
    var reviveScoreText by remember { mutableStateOf(bestScoreRevive.toString()) }
    var noReviveScoreText by remember { mutableStateOf(bestScoreNoRevive.toString()) }
    var endlessScoreText by remember { mutableStateOf(bestScoreEndless.toString()) }
    var totalRevivesText by remember { mutableStateOf(totalRevives.toString()) }
    var playMinutesText by remember { mutableStateOf((totalPlayTimeMs / 60_000L).toString()) }

    @Composable
    fun AdminNumberField(label: String, value: String, onValueChange: (String) -> Unit) {
        OutlinedTextField(
            value = value,
            onValueChange = { onValueChange(it.filter(Char::isDigit)) },
            label = { Text(label, color = textColor.copy(alpha = 0.55f), fontSize = 13.sp) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = textColor,
                unfocusedTextColor = textColor,
                focusedBorderColor = Color(0xFFFF9F0A),
                unfocusedBorderColor = textColor.copy(alpha = 0.25f)
            )
        )
    }

    PremiumDialog(isDarkTheme = isDarkTheme, onDismiss = onDismiss) {
        Text(
            text = "Панель администратора",
            color = Color(0xFFFF9F0A),
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        AppleSectionLabel("Ресурсы игрока", isDarkTheme)
        AdminNumberField("Звёздочки (деньги в лавке)", bankText) { bankText = it }
        AdminNumberField("Жизни (возрождения)", livesText) { livesText = it }

        Spacer(modifier = Modifier.height(10.dp))
        AppleSectionLabel("Статистика", isDarkTheme)
        AdminNumberField("Лучший счёт (с возрождением)", reviveScoreText) { reviveScoreText = it }
        AdminNumberField("Лучший счёт (без возрождения)", noReviveScoreText) { noReviveScoreText = it }
        AdminNumberField("Лучший счёт (бесконечный)", endlessScoreText) { endlessScoreText = it }
        AdminNumberField("Потрачено возрождений", totalRevivesText) { totalRevivesText = it }
        AdminNumberField("Время в игре (в минутах)", playMinutesText) { playMinutesText = it }

        Spacer(modifier = Modifier.height(18.dp))
        Button(
            onClick = {
                playClick()
                onSave(
                    bankText.toIntOrNull() ?: bankPoints,
                    livesText.toIntOrNull() ?: lives,
                    reviveScoreText.toIntOrNull() ?: bestScoreRevive,
                    noReviveScoreText.toIntOrNull() ?: bestScoreNoRevive,
                    endlessScoreText.toIntOrNull() ?: bestScoreEndless,
                    totalRevivesText.toIntOrNull() ?: totalRevives,
                    (playMinutesText.toLongOrNull() ?: (totalPlayTimeMs / 60_000L)) * 60_000L
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF34C759)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Сохранить изменения", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(modifier = Modifier.height(8.dp))
        TextButton(
            onClick = { playClick(); onDismiss() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Отмена", color = textColor.copy(alpha = 0.7f), fontSize = 15.sp)
        }
    }
}

@Composable
fun AlienDialog(
    title: String,
    message: String,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit
) {
    val subTextColor = if (isDarkTheme) Color.LightGray else Color.DarkGray
    val playClick = LocalPlayClick.current
    val playAlienTalk = LocalPlayAlienTalk.current
    var displayedMessage by remember(message) { mutableStateOf("") }

    LaunchedEffect(message) {
        displayedMessage = ""
        for (i in 1..message.length) {
            displayedMessage = message.substring(0, i)
            if (i % 2 == 1 && !message[i - 1].isWhitespace()) {
                playAlienTalk()
            }
            delay(30)
        }
    }

    PremiumDialog(isDarkTheme, onDismiss) {
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier.fillMaxWidth().height(130.dp),
            contentAlignment = Alignment.Center
        ) {
            AlienVisitor(onClick = {})
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            title,
            color = Color(0xFF69F0AE),
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            displayedMessage,
            color = subTextColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))
        Button(
            onClick = { playClick(); onDismiss() },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF69F0AE)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Понял, инопланетянин!", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

sealed interface UpdateDialogState {
    data object Checking : UpdateDialogState
    data class UpToDate(val currentVersion: String) : UpdateDialogState
    data class Available(val info: AppUpdateInfo) : UpdateDialogState
}

@Composable
private fun MacActivityIndicator(
    color: Color,
    modifier: Modifier = Modifier.size(34.dp)
) {
    val infinite = rememberInfiniteTransition(label = "mac_spinner")
    val tick by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(tween(960, easing = LinearEasing)),
        label = "mac_spinner_tick"
    )

    Canvas(modifier = modifier) {
        val active = tick.toInt() % 12
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension / 2f
        val innerR = r * 0.46f
        val outerR = r * 0.92f
        val strokeW = (r * 0.17f).coerceAtLeast(2.2f)

        for (i in 0 until 12) {
            val angleRad = (i * 30.0 - 90.0) * PI / 180.0
            val dist = (active - i + 12) % 12
            val alpha = (1f - dist / 12f).coerceIn(0.14f, 1f)
            val cosA = cos(angleRad).toFloat()
            val sinA = sin(angleRad).toFloat()

            drawLine(
                color = color.copy(alpha = alpha),
                start = Offset(cx + cosA * innerR, cy + sinA * innerR),
                end = Offset(cx + cosA * outerR, cy + sinA * outerR),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun MacUpdateDialog(
    state: UpdateDialogState,
    isDarkTheme: Boolean,
    isDownloading: Boolean,
    downloadProgress: Float,
    errorText: String?,
    onUpdateClick: (AppUpdateInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val playClick = LocalPlayClick.current
    val cardBg = if (isDarkTheme) Color(0xFF252527) else Color(0xFFF7F7F9)
    val titleBarBg = if (isDarkTheme) Color(0xFF2E2E32) else Color(0xFFECECEF)
    val borderCol = if (isDarkTheme) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val dividerCol = if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.1f)
    val titleColor = if (isDarkTheme) Color.White else Color(0xFF1C1C1E)
    val msgColor = if (isDarkTheme) Color.White.copy(alpha = 0.72f) else Color(0xFF3A3A3C)
    val notesBg = if (isDarkTheme) Color.Black.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.045f)

    // Плавное появление окна в стиле macOS
    val enterScale = remember { Animatable(0.90f) }
    val enterAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enterScale.animateTo(1f, spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow))
    }
    LaunchedEffect(Unit) {
        enterAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
    }

    val smoothProgress by animateFloatAsState(
        targetValue = downloadProgress,
        animationSpec = tween(180, easing = LinearEasing),
        label = "mac_update_progress"
    )

    Dialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f * enterAlpha.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { if (!isDownloading) onDismiss() }
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(min = 290.dp, max = 330.dp)
                    .graphicsLayer {
                        scaleX = enterScale.value
                        scaleY = enterScale.value
                        alpha = enterAlpha.value
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .border(0.8.dp, borderCol, RoundedCornerShape(16.dp))
                    .animateContentSize(
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Верхняя панель macOS со «светофором»
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(titleBarBg)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterStart),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF5F56))
                                .clickable(enabled = !isDownloading) { playClick(); onDismiss() }
                        )
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFBD2E))
                        )
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF27C93F))
                        )
                    }
                    Text(
                        text = "Обновление ПО",
                        color = msgColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(dividerCol))

                // Плавная смена содержимого между состояниями
                AnimatedContent(
                    targetState = state,
                    transitionSpec = {
                        (fadeIn(tween(260)) + scaleIn(initialScale = 0.94f, animationSpec = tween(260))) togetherWith
                                fadeOut(tween(180))
                    },
                    label = "mac_update_state"
                ) { current ->
                    when (current) {
                        is UpdateDialogState.Checking -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    MacActivityIndicator(color = titleColor)
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "Проверка обновлений…",
                                        color = titleColor,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Подключение к GitHub Releases",
                                        color = msgColor.copy(alpha = 0.7f),
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(dividerCol))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .clickable { playClick(); onDismiss() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Отмена",
                                        color = msgColor,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        is UpdateDialogState.UpToDate -> {
                            val checkScale = remember { Animatable(0.4f) }
                            LaunchedEffect(Unit) {
                                checkScale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .graphicsLayer {
                                                scaleX = checkScale.value
                                                scaleY = checkScale.value
                                            }
                                            .clip(CircleShape)
                                            .background(Color(0xFF34C759).copy(alpha = 0.16f))
                                            .border(1.2.dp, Color(0xFF34C759).copy(alpha = 0.45f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF34C759),
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = "У вас последняя версия",
                                        color = titleColor,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(Color(0xFF34C759).copy(alpha = 0.14f))
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "BLOXHRYST v${current.currentVersion}",
                                            color = Color(0xFF34C759),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(dividerCol))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .clickable { playClick(); onDismiss() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Готово",
                                        color = Color(0xFF0A84FF),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        is UpdateDialogState.Available -> {
                            val updateInfo = current.info
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Обновление найдено",
                                        color = titleColor,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(Color(0xFF0A84FF).copy(alpha = 0.16f))
                                            .border(0.8.dp, Color(0xFF0A84FF).copy(alpha = 0.35f), RoundedCornerShape(50))
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "v${updateInfo.currentVersion}  →  v${updateInfo.latestVersion}",
                                            color = Color(0xFF0A84FF),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 130.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(notesBg)
                                            .border(0.6.dp, borderCol, RoundedCornerShape(10.dp))
                                            .padding(10.dp)
                                            .verticalScroll(rememberScrollState())
                                    ) {
                                        Text(
                                            text = updateInfo.changelog,
                                            color = msgColor,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp
                                        )
                                    }

                                    if (isDownloading) {
                                        Spacer(modifier = Modifier.height(14.dp))
                                        LinearProgressIndicator(
                                            progress = { smoothProgress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(50)),
                                            color = Color(0xFF0A84FF),
                                            trackColor = dividerCol
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Скачивание… ${(smoothProgress * 100).toInt()}%",
                                            color = msgColor,
                                            fontSize = 12.sp
                                        )
                                    }

                                    if (errorText != null) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = errorText,
                                            color = Color(0xFFFF453A),
                                            fontSize = 12.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }

                                Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(dividerCol))

                                Row(modifier = Modifier.fillMaxWidth().height(46.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clickable(enabled = !isDownloading) { playClick(); onDismiss() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Позже",
                                            color = if (isDownloading) msgColor.copy(alpha = 0.4f) else msgColor,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    Box(modifier = Modifier.width(0.8.dp).fillMaxHeight().background(dividerCol))

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clickable(enabled = !isDownloading) { playClick(); onUpdateClick(updateInfo) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isDownloading) "Загрузка…" else "Обновить",
                                            color = if (isDownloading) Color(0xFF0A84FF).copy(alpha = 0.5f) else Color(0xFF0A84FF),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}