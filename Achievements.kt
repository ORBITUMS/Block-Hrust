package com.example.mobilegame

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class Achievement(
    val id: String,
    val title: String,
    val hint: String,
    val description: String,
    val joke: String,
    val reward: Int
) {
    FIRST_CLEAR(
        "first_clear",
        "Первый хруст",
        "Собери свою первую линию",
        "Очищена первая линия на поле.",
        "Хрустит лучше, чем сухарики в три часа ночи.",
        150
    ),
    COMBO_5(
        "combo_5",
        "Комбо-машина",
        "Собери серию комбо x5",
        "Пять очисток подряд без промаха!",
        "Пальцы горят, телефон греется, но оно того стоило.",
        500
    ),
    ALL_CLEAR(
        "all_clear",
        "Идеальная пустота",
        "Очисти всё поле целиком",
        "На доске не осталось ни одного блока (ALL CLEAR).",
        "Мама бы гордилась такой уборкой.",
        600
    ),
    UFO_TAP(
        "ufo_tap",
        "Семейные ценности",
        "Поглядывай в окно лавки...",
        "Поймано пролетающее НЛО в окне лавки!",
        "Продавец до сих пор в шоке. Там же была его семья...",
        400
    ),
    PORTAL_GUN(
        "portal_gun",
        "Межпространственный",
        "Потрогай странную пушку на левой полке",
        "Открыт зелёный портал прямо на стене лавки.",
        "Морти, нам пора — блоки сами себя не сложат!",
        300
    ),
    MINECRAFT_DIAMOND(
        "mc_diamond",
        "Алмазная лихорадка",
        "Постучи по кирке на правой полке",
        "Выбит алмаз из кирки в космической лавке.",
        "Осталось найти ещё два — и можно крафтить новую.",
        350
    ),
    PET_20(
        "pet_20",
        "Кототерапия",
        "Удели внимание котику 20 раз",
        "Котик поглажен 20 раз.",
        "Поздравляем, теперь ты официально его обслуживающий персонал.",
        300
    ),
    ICE_BREAKER(
        "ice_breaker",
        "Ледокол",
        "Разбей замороженный блок в Сюжете",
        "Лёд на блоке расколот двойной очисткой.",
        "Холодно, красиво, хрустит вдвойне.",
        350
    ),
    STAR_CATCHER(
        "star_catcher",
        "Ловец звёзд",
        "Успей убрать звёздный блок в Сюжете",
        "Блок со звёздочкой очищен до конца таймера.",
        "Инвестиция в лавку полностью окупилась!",
        350
    ),
    ALIEN_MEET(
        "alien_meet",
        "Контакт третьего рода",
        "Встреть гостя в Сюжете (Классика)",
        "Ты нажал на инопланетянина во время партии.",
        "Он обещал не похищать твой телефон. Но это не точно.",
        400
    ),
    BANK_10K(
        "bank_10k",
        "Космический олигарх",
        "Накопи 10 000 звёздочек",
        "На счету лавки собрано 10 000 звёздочек.",
        "Теперь продавец точно не скажет про нищих.",
        500
    ),
    SCORE_2000(
        "score_2000",
        "Ветеран хруста",
        "Набери 2 000 очков за одну партию",
        "Преодолена отметка в 2 000 очков за партию.",
        "Можно смело добавлять в резюме.",
        500
    )
}

private val McPixelShadow = Shadow(
    color = Color.Black,
    offset = Offset(3f, 3f),
    blurRadius = 0f
)

@Composable
fun AchievementToastBanner(
    achievement: Achievement?,
    style: AchievementStyle,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    // Запоминаем последнее достижение, чтобы анимация скрытия не обрывалась мгновенно
    var displayed by remember { mutableStateOf(achievement) }
    if (achievement != null) {
        displayed = achievement
    }

    AnimatedVisibility(
        visible = achievement != null,
        enter = slideInVertically(
            initialOffsetY = { -it * 2 },
            animationSpec = tween(360, easing = FastOutSlowInEasing)
        ) + fadeIn(tween(260)),
        exit = slideOutVertically(
            targetOffsetY = { -it * 2 },
            animationSpec = tween(340, easing = FastOutSlowInEasing)
        ) + fadeOut(tween(280)),
        modifier = modifier
    ) {
        val item = displayed ?: return@AnimatedVisibility

        when (style) {
            AchievementStyle.MINECRAFT -> {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .fillMaxWidth()
                        .widthIn(max = 360.dp)
                        .background(Color(0xFF212121), RoundedCornerShape(3.dp))
                        .border(2.5.dp, Color(0xFF555555), RoundedCornerShape(3.dp))
                        .padding(2.dp)
                        .border(1.5.dp, Color(0xFF0E0E0E), RoundedCornerShape(2.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(Color(0xFF3A3A3A), RoundedCornerShape(2.dp))
                            .border(1.5.dp, Color(0xFF707070), RoundedCornerShape(2.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = Color(0xFFFFD740),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Достижение получено!",
                            style = TextStyle(
                                color = Color(0xFFFFFF55),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.5.sp,
                                shadow = McPixelShadow
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = item.title,
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.4.sp,
                                shadow = McPixelShadow
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "+${item.reward}★",
                        style = TextStyle(
                            color = Color(0xFF55FF55),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            shadow = McPixelShadow
                        )
                    )
                }
            }

            AchievementStyle.MACOS -> {
                val cardBg = if (isDarkTheme) Color(0xFF252528).copy(alpha = 0.96f) else Color(0xFFF7F7F9).copy(alpha = 0.97f)
                val borderCol = if (isDarkTheme) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.1f)
                val titleCol = if (isDarkTheme) Color.White else Color(0xFF1C1C1E)
                val subCol = if (isDarkTheme) Color.White.copy(alpha = 0.65f) else Color(0xFF55555A)

                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .fillMaxWidth()
                        .widthIn(max = 360.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(cardBg)
                        .border(0.8.dp, borderCol, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0A84FF).copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = Color(0xFFFFD740),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Достижение открыто",
                            color = subCol,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                        Text(
                            text = item.title,
                            color = titleCol,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF34C759).copy(alpha = 0.18f))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "+${item.reward} ★",
                            color = Color(0xFF34C759),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementsDialog(
    isDarkTheme: Boolean,
    achievementStyle: AchievementStyle,
    unlockedIds: Set<String>,
    onOpenPromoClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val playClick = LocalPlayClick.current
    val isMc = achievementStyle == AchievementStyle.MINECRAFT
    val fontFamily = if (isMc) FontFamily.Monospace else FontFamily.Default
    val textShadow = if (isMc) McPixelShadow else null
    val cardShape = if (isMc) RoundedCornerShape(4.dp) else RoundedCornerShape(14.dp)
    val buttonShape = if (isMc) RoundedCornerShape(4.dp) else RoundedCornerShape(12.dp)

    val textColor = if (isDarkTheme || isMc) Color.White else Color(0xFF1C1C1E)
    val subColor = if (isDarkTheme || isMc) Color.White.copy(alpha = 0.68f) else Color(0xFF55555A)
    val all = Achievement.values()

    PremiumDialog(isDarkTheme = isDarkTheme, onDismiss = onDismiss) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Достижения",
                style = TextStyle(
                    color = if (isMc) Color(0xFFFFFF55) else textColor,
                    fontSize = if (isMc) 21.sp else 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    shadow = textShadow
                )
            )
            Box(
                modifier = Modifier
                    .clip(if (isMc) RoundedCornerShape(4.dp) else RoundedCornerShape(50))
                    .background(if (isMc) Color(0xFF212121) else Color(0xFFFFD740).copy(alpha = 0.18f))
                    .then(
                        if (isMc) Modifier.border(1.5.dp, Color(0xFF555555), RoundedCornerShape(4.dp)) else Modifier
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${unlockedIds.size} / ${all.size}",
                    style = TextStyle(
                        color = if (isMc) Color(0xFF55FF55) else Color(0xFFFFD740),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily,
                        shadow = textShadow
                    )
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            all.forEach { ach ->
                val unlocked = ach.id in unlockedIds
                if (unlocked) {
                    val unlockedBg = when {
                        isMc -> Color(0xFF2A2A2A)
                        isDarkTheme -> Color.White.copy(alpha = 0.08f)
                        else -> Color.Black.copy(alpha = 0.05f)
                    }
                    val unlockedBorder = if (isMc) Color(0xFF55FF55).copy(alpha = 0.65f) else Color(0xFF34C759).copy(alpha = 0.45f)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(unlockedBg)
                            .border(if (isMc) 2.dp else 1.dp, unlockedBorder, cardShape)
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD740),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = ach.title,
                                    style = TextStyle(
                                        color = if (isMc) Color(0xFFFFFF55) else textColor,
                                        fontSize = if (isMc) 14.sp else 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = fontFamily,
                                        shadow = textShadow
                                    )
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (isMc) Color(0xFF55FF55) else Color(0xFF34C759),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "+${ach.reward}★",
                                    style = TextStyle(
                                        color = if (isMc) Color(0xFF55FF55) else Color(0xFF34C759),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = fontFamily,
                                        shadow = textShadow
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = ach.description,
                            style = TextStyle(
                                color = subColor,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontFamily = fontFamily
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "«${ach.joke}»",
                            style = TextStyle(
                                color = if (isMc) Color(0xFF55FFFF) else Color(0xFF0A84FF),
                                fontSize = 12.sp,
                                fontStyle = FontStyle.Italic,
                                lineHeight = 16.sp,
                                fontFamily = fontFamily
                            )
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(Color(0xFF0D0D10))
                            .border(
                                if (isMc) 2.dp else 1.dp,
                                if (isMc) Color(0xFF444444) else Color.White.copy(alpha = 0.1f),
                                cardShape
                            )
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(if (isMc) RoundedCornerShape(2.dp) else RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.07f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Скрыто",
                                tint = Color.White.copy(alpha = 0.45f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Скрытое достижение",
                                style = TextStyle(
                                    color = Color.White.copy(alpha = 0.55f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = fontFamily
                                )
                            )
                            Text(
                                text = "Подсказка: ${ach.hint}",
                                style = TextStyle(
                                    color = Color.White.copy(alpha = 0.38f),
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    fontFamily = fontFamily
                                )
                            )
                        }
                        Text(
                            text = "+${ach.reward}★",
                            style = TextStyle(
                                color = Color(0xFFFFD740).copy(alpha = 0.6f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = fontFamily
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(textColor.copy(alpha = 0.12f)))
        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = { playClick(); onOpenPromoClick() },
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isMc) Color(0xFF3A3A3A) else Color(0xFFFF453A).copy(alpha = 0.16f)
            ),
            shape = buttonShape
        ) {
            Text(
                text = "Промокоды",
                style = TextStyle(
                    color = if (isMc) Color(0xFFFFD740) else Color(0xFFFF453A),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    fontFamily = fontFamily,
                    shadow = textShadow
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = { playClick(); onDismiss() },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007AFF)),
            shape = buttonShape
        ) {
            Text(
                text = "Закрыть",
                style = TextStyle(
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    fontFamily = fontFamily,
                    shadow = textShadow
                )
            )
        }
    }
}