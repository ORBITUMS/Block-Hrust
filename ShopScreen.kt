package com.example.mobilegame

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private val ALIEN_SHOP_PHRASES = listOf(
    "Привет! Добро пожаловать в мою космическую лавку!",
    "Кликай по лавке, и узнаешь тайны :З",
    "А какой у тебя рекорд?",
    "Я прячусь от вас, чтобы вы не забрали моё сияние, хотя я мог бы его тебе подарить...",
    "А у меня есть мини котик :P",
    "Копи звёздочки и приходи ко мне",
    "Как дела? :)",
    "Говорят в аркадном режиме пиксели глитчат...",
    "Как тебе мой котик?",
    "Устроим Бомбезную вечеринку?",
    "А раньше я был кошкодевочкой.",
    "А ты мусульманин?",
    "Кто такие бета-тестеры? Я ревную >_<",
    "Кто этот ваш Хд450?",
    "Я не люблю сспо, вы тоже?",
    "Когда я вырасту я захвачу мгкцт и возьму в плен Шавейку",
    "Ты знал, что можно включить котика в самой игре?",
    "А я би",
    "Мне так нравится мой котик В>",
    "На моей планете все мечтают быть программистом...."
)

@Composable
fun ShopScreen(
    isDarkTheme: Boolean,
    bankPoints: Int,
    lives: Int,
    diamondSkinUnlocked: Boolean,
    selectedPetSkin: PetSkin,
    unlockedPetSkins: Set<PetSkin>,
    hasOpenedShopTable: Boolean,
    startMode: StartMode,
    isStoryMode: Boolean,
    isEndlessMode: Boolean,
    hasUnfinishedGame: Boolean,
    savedScore: Int,
    onTableOpened: () -> Unit,
    onBuyDiamondSkin: () -> Boolean,
    onBuyLives: (count: Int, cost: Int) -> Boolean,
    onSelectOrBuyPetSkin: (PetSkin) -> String,
    onStartModeChange: (StartMode) -> Unit,
    onStoryModeChange: (Boolean) -> Unit,
    onEndlessModeChange: (Boolean) -> Unit,
    onUfoCaught: () -> Unit,
    onPortalGunClick: () -> Unit,
    onPickaxeDiamondPop: () -> Unit,
    onPetClick: () -> Unit,
    onBack: () -> Unit
) {
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1C1C1E)
    var showShelves by remember { mutableStateOf(false) }
    var pendingModeAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val playClick = LocalPlayClick.current
    val playAlienTalk = LocalPlayAlienTalk.current

    val petSpot = remember { Random.nextInt(4) }
    var petHappyTick by remember { mutableIntStateOf(0) }
    var hasCommentedOnPet by remember { mutableStateOf(false) }
    var hasCommentedOnPortal by remember { mutableStateOf(false) }
    var hasCommentedOnPickaxe by remember { mutableStateOf(false) }

    var phraseIndex by remember { mutableIntStateOf(if (!hasOpenedShopTable) -1 else 0) }
    var currentPhrase by remember {
        mutableStateOf(
            if (!hasOpenedShopTable) "Нажми на мой стол, путник" else ALIEN_SHOP_PHRASES[0]
        )
    }
    var phraseTrigger by remember { mutableIntStateOf(0) }
    var displayedText by remember { mutableStateOf("") }
    var isTalking by remember { mutableStateOf(false) }

    LaunchedEffect(phraseTrigger) {
        val targetPhrase = currentPhrase
        isTalking = true
        displayedText = ""
        for (i in 1..targetPhrase.length) {
            displayedText = targetPhrase.substring(0, i)
            if (i % 2 == 1 && !targetPhrase[i - 1].isWhitespace()) {
                playAlienTalk()
            }
            delay(34)
        }
        isTalking = false
    }

    fun sayPhrase(text: String) {
        currentPhrase = text
        phraseTrigger++
    }

    fun sayNextCirclePhrase() {
        phraseIndex = (phraseIndex + 1) % ALIEN_SHOP_PHRASES.size
        sayPhrase(ALIEN_SHOP_PHRASES[phraseIndex])
    }

    fun handlePetClick() {
        petHappyTick++
        onPetClick()
        if (!hasCommentedOnPet) {
            hasCommentedOnPet = true
            sayPhrase("Мур-пиу! Коту очень нравится, когда его гладят!")
        }
    }

    fun requestModeChange(action: () -> Unit) {
        if (hasUnfinishedGame) {
            pendingModeAction = action
        } else {
            action()
        }
    }

    BackHandler {
        if (showShelves) {
            showShelves = false
        } else {
            onBack()
        }
    }

    val wallGradient = if (isDarkTheme) {
        Brush.verticalGradient(listOf(Color(0xFF10121D), Color(0xFF191D2D), Color(0xFF131218)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFE7EEF7), Color(0xFFDCE6F2), Color(0xFFCFDCEB)))
    }

    Box(modifier = Modifier.fillMaxSize().background(wallGradient)) {
        ShopBackgroundClutter(
            isDarkTheme = isDarkTheme,
            modifier = Modifier.fillMaxSize(),
            onUfoCaught = {
                onUfoCaught()
                sayPhrase("Там была моя семья....")
            },
            onPortalGunClick = {
                onPortalGunClick()
                if (!hasCommentedOnPortal) {
                    hasCommentedOnPortal = true
                    sayPhrase("Осторожнее с портальной пушкой! Оттуда иногда вылезают огурчики...")
                }
            },
            onPickaxeDiamondPop = {
                onPickaxeDiamondPop()
                if (!hasCommentedOnPickaxe) {
                    hasCommentedOnPickaxe = true
                    sayPhrase("Алмазы!")
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { playClick(); onBack() },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (isDarkTheme) Color.White.copy(alpha = 0.1f) else Color.White.copy(alpha = 0.78f))
                        .border(
                            0.8.dp,
                            if (isDarkTheme) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                            CircleShape
                        )
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Назад", tint = textColor)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShopStatPill(
                        icon = Icons.Default.Star,
                        iconTint = Color(0xFFFFD740),
                        text = "$bankPoints",
                        isDarkTheme = isDarkTheme
                    )
                    ShopStatPill(
                        icon = Icons.Default.Favorite,
                        iconTint = Color(0xFFFF453A),
                        text = "$lives",
                        isDarkTheme = isDarkTheme
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .heightIn(min = 54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isDarkTheme) Color(0xFF1F222C).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.94f))
                    .border(
                        1.dp,
                        if (isDarkTheme) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                        RoundedCornerShape(18.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayedText,
                    color = textColor,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = 14.dp)
                ) {
                    ShopAlienKeeper(
                        isTalking = isTalking,
                        onClick = { sayNextCirclePhrase() }
                    )
                }

                if (petSpot == 2 || petSpot == 3) {
                    Box(
                        modifier = Modifier
                            .align(if (petSpot == 2) Alignment.TopStart else Alignment.TopEnd)
                            .padding(
                                top = 66.dp,
                                start = if (petSpot == 2) 10.dp else 0.dp,
                                end = if (petSpot == 3) 10.dp else 0.dp
                            )
                    ) {
                        AlienPet(skin = selectedPetSkin, happyTick = petHappyTick, onClick = { handlePetClick() })
                    }
                }

                Box(modifier = Modifier.padding(top = 128.dp)) {
                    ShopCounterTable(
                        isDarkTheme = isDarkTheme,
                        startMode = startMode,
                        isStoryMode = isStoryMode,
                        isEndlessMode = isEndlessMode,
                        onTableClick = {
                            playClick()
                            if (!hasOpenedShopTable) onTableOpened()
                            showShelves = true
                        },
                        onStartModeChange = { newMode ->
                            if (newMode != startMode) {
                                requestModeChange { onStartModeChange(newMode) }
                            }
                        },
                        onStoryModeChange = { enabled ->
                            if (enabled != isStoryMode) {
                                requestModeChange { onStoryModeChange(enabled) }
                            }
                        },
                        onEndlessModeChange = { enabled ->
                            if (enabled != isEndlessMode) {
                                requestModeChange { onEndlessModeChange(enabled) }
                            }
                        }
                    )
                }

                if (petSpot == 0 || petSpot == 1) {
                    Box(
                        modifier = Modifier
                            .align(if (petSpot == 0) Alignment.TopStart else Alignment.TopEnd)
                            .padding(
                                top = 86.dp,
                                start = if (petSpot == 0) 20.dp else 0.dp,
                                end = if (petSpot == 1) 20.dp else 0.dp
                            )
                    ) {
                        AlienPet(skin = selectedPetSkin, happyTick = petHappyTick, onClick = { handlePetClick() })
                    }
                }
            }
        }

        if (showShelves) {
            ShopShelvesDialog(
                isDarkTheme = isDarkTheme,
                bankPoints = bankPoints,
                lives = lives,
                diamondSkinUnlocked = diamondSkinUnlocked,
                selectedPetSkin = selectedPetSkin,
                unlockedPetSkins = unlockedPetSkins,
                onBuyDiamond = {
                    if (onBuyDiamondSkin()) {
                        sayPhrase("Ого! Алмазный скин твой! Сияй ярче всех!")
                    } else {
                        sayPhrase("Нищим не продаём.")
                    }
                },
                onBuyLives = { count, cost ->
                    if (onBuyLives(count, cost)) {
                        sayPhrase("Держи +$count я их вырезал из сердец твоих завистников...")
                    } else {
                        sayPhrase("Нужно $cost очков. Сыграй пару партий и возвращайся!")
                    }
                },
                onSelectOrBuyPetSkin = { skin ->
                    when (onSelectOrBuyPetSkin(skin)) {
                        "bought" -> sayPhrase("Котик в восторге от обновки «${skin.displayName}»!")
                        "selected" -> sayPhrase("Котик надел скин «${skin.displayName}»!")
                        else -> sayPhrase("На скин «${skin.displayName}» нужно ${skin.price} звёздочек!")
                    }
                },
                onDismiss = { showShelves = false }
            )
        }

        pendingModeAction?.let { action ->
            MacConfirmDialog(
                title = "Игра не завершена",
                message = "Смена режима сбросит текущую партию (счёт: $savedScore). Вы уверены?",
                confirmText = "Сменить",
                cancelText = "Отмена",
                isDarkTheme = isDarkTheme,
                isDestructive = true,
                onConfirm = {
                    pendingModeAction = null
                    action()
                },
                onDismiss = { pendingModeAction = null }
            )
        }
    }
}

@Composable
private fun ShopBackgroundClutter(
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    onUfoCaught: () -> Unit = {},
    onPortalGunClick: () -> Unit = {},
    onPickaxeDiamondPop: () -> Unit = {}
) {
    val infinite = rememberInfiniteTransition(label = "shop_clutter")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "clutter_phase"
    )
    val twinkle by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "twinkle"
    )

    var ufoProgress by remember { mutableFloatStateOf(-1f) }
    var ufoCaughtFlag by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(22_000L, 48_000L))
            ufoCaughtFlag = false
            val anim = Animatable(-0.2f)
            anim.animateTo(1.2f, tween(4200, easing = LinearEasing)) {
                ufoProgress = if (!ufoCaughtFlag) value else -1f
            }
            ufoProgress = -1f
        }
    }

    var portalTrigger by remember { mutableIntStateOf(0) }
    val portalScale = remember { Animatable(0f) }
    LaunchedEffect(portalTrigger) {
        if (portalTrigger > 0) {
            portalScale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
            delay(3200)
            portalScale.animateTo(0f, tween(350, easing = FastOutSlowInEasing))
        }
    }

    var diamondTrigger by remember { mutableIntStateOf(0) }
    val diamondProgress = remember { Animatable(0f) }
    LaunchedEffect(diamondTrigger) {
        if (diamondTrigger > 0) {
            diamondProgress.snapTo(0.01f)
            diamondProgress.animateTo(1f, tween(1300, easing = FastOutSlowInEasing))
            diamondProgress.snapTo(0f)
        }
    }

    Canvas(
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures { tap ->
                val w = size.width.toFloat()
                val h = size.height.toFloat()
                val winW = w * 0.56f
                val winH = h * 0.19f
                val winLeft = (w - winW) / 2f
                val winTop = h * 0.14f
                val shelfY = h * 0.43f

                if (!ufoCaughtFlag && ufoProgress in -0.1f..1.1f) {
                    val ux = winLeft + winW * ufoProgress
                    val uy = winTop + winH * 0.34f + sin(ufoProgress * 9f) * 8f
                    if (hypot(tap.x - ux, tap.y - uy) <= 68f) {
                        ufoCaughtFlag = true
                        ufoProgress = -1f
                        onUfoCaught()
                        return@detectTapGestures
                    }
                }

                val leftShelfX = w * 0.03f
                val leftShelfW = w * 0.34f
                val gx = leftShelfX + leftShelfW - 36f
                val gy = shelfY - 18f
                if (hypot(tap.x - gx, tap.y - gy) <= 52f) {
                    portalTrigger++
                    onPortalGunClick()
                    return@detectTapGestures
                }

                val rightShelfW = w * 0.34f
                val rightShelfX = w - rightShelfW - w * 0.03f
                val pickCx = rightShelfX + rightShelfW * 0.54f
                val pickCy = shelfY - 24f
                if (hypot(tap.x - pickCx, tap.y - pickCy) <= 52f) {
                    diamondTrigger++
                    onPickaxeDiamondPop()
                }
            }
        }
    ) {
        val w = size.width
        val h = size.height
        val frameColor = if (isDarkTheme) Color(0xFF2D3142) else Color(0xFFB5C4D8)
        val sillColor = if (isDarkTheme) Color(0xFF393F54) else Color(0xFFC8D4E6)

        val winW = w * 0.56f
        val winH = h * 0.19f
        val winLeft = (w - winW) / 2f
        val winTop = h * 0.14f
        val winRight = winLeft + winW
        val winBottom = winTop + winH

        clipRect(winLeft, winTop, winRight, winBottom) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF060814), Color(0xFF0F1630), Color(0xFF17122B)),
                    startY = winTop,
                    endY = winBottom
                ),
                topLeft = Offset(winLeft, winTop),
                size = Size(winW, winH)
            )

            for (i in 0..10) {
                val sx = winLeft + ((i * 53 + 17) % 100) / 100f * winW
                val sy = winTop + ((i * 37 + 11) % 85) / 100f * winH
                val alpha = if (i % 2 == 0) twinkle else 1.25f - twinkle
                drawCircle(Color.White.copy(alpha = alpha.coerceIn(0.2f, 1f)), if (i % 3 == 0) 3.2f else 2f, Offset(sx, sy))
            }

            val px = winLeft + winW * 0.74f
            val py = winTop + winH * 0.42f
            drawCircle(Color(0xFF00E5FF).copy(alpha = 0.8f), winH * 0.16f, Offset(px, py))
            drawOval(
                color = Color(0xFFFFD740).copy(alpha = 0.7f),
                topLeft = Offset(px - winH * 0.28f, py - winH * 0.06f),
                size = Size(winH * 0.56f, winH * 0.13f),
                style = Stroke(width = 3f)
            )

            if (!ufoCaughtFlag && ufoProgress in -0.25f..1.25f) {
                val ux = winLeft + winW * ufoProgress
                val uy = winTop + winH * 0.34f + sin(ufoProgress * 9f) * 8f

                val beam = Path().apply {
                    moveTo(ux - 8f, uy + 5f)
                    lineTo(ux + 8f, uy + 5f)
                    lineTo(ux + 20f, uy + 38f)
                    lineTo(ux - 20f, uy + 38f)
                    close()
                }
                drawPath(beam, Color(0xFF69F0AE).copy(alpha = 0.22f))
                drawOval(Color(0xFF80DEEA), Offset(ux - 10f, uy - 11f), Size(20f, 12f))
                drawOval(Color(0xFFB0BEC5), Offset(ux - 20f, uy - 5f), Size(40f, 11f))
                drawCircle(Color(0xFF69F0AE), 2.5f, Offset(ux - 11f, uy + 1f))
                drawCircle(Color(0xFFFFD740), 2.5f, Offset(ux, uy + 2f))
                drawCircle(Color(0xFFFF5252), 2.5f, Offset(ux + 11f, uy + 1f))
            }
        }

        drawRoundRect(
            color = frameColor,
            topLeft = Offset(winLeft, winTop),
            size = Size(winW, winH),
            cornerRadius = CornerRadius(10f),
            style = Stroke(width = 9f)
        )
        drawLine(frameColor, Offset(winLeft + winW / 2f, winTop), Offset(winLeft + winW / 2f, winBottom), strokeWidth = 5f)
        drawLine(frameColor, Offset(winLeft, winTop + winH * 0.58f), Offset(winRight, winTop + winH * 0.58f), strokeWidth = 5f)
        drawRoundRect(
            color = sillColor,
            topLeft = Offset(winLeft - 12f, winBottom - 2f),
            size = Size(winW + 24f, 12f),
            cornerRadius = CornerRadius(6f)
        )

        val bulbs = 7
        for (i in 0 until bulbs) {
            val t = (i + 0.5f) / bulbs
            val bx = w * t
            val by = h * 0.105f + sin(t * PI).toFloat() * 22f
            val bulbColor = GAME_COLORS[i % GAME_COLORS.size]
            val glow = (0.45f + 0.45f * sin(phase + i)).coerceIn(0.2f, 0.95f)
            drawCircle(bulbColor.copy(alpha = glow * 0.35f), 16f, Offset(bx, by))
            drawCircle(bulbColor.copy(alpha = glow), 5.5f, Offset(bx, by))
        }

        val shelfY = h * 0.43f

        // Левая полка
        val leftShelfX = w * 0.03f
        val leftShelfW = w * 0.34f
        drawRoundRect(
            color = frameColor,
            topLeft = Offset(leftShelfX, shelfY),
            size = Size(leftShelfW, 10f),
            cornerRadius = CornerRadius(5f)
        )

        val lampX = leftShelfX + 18f
        drawRoundRect(
            color = Color(0xFF00E5FF).copy(alpha = 0.25f),
            topLeft = Offset(lampX - 10f, shelfY - 48f),
            size = Size(20f, 44f),
            cornerRadius = CornerRadius(10f)
        )
        drawCircle(Color(0xFFE040FB).copy(alpha = 0.85f), 5.5f, Offset(lampX, shelfY - 26f + sin(phase) * 11f))
        drawCircle(Color(0xFF00E5FF).copy(alpha = 0.85f), 4f, Offset(lampX + 2f, shelfY - 19f - sin(phase) * 8f))

        val p1x = leftShelfX + 46f
        drawCircle(Color(0xFFE040FB).copy(alpha = 0.72f), 11f, Offset(p1x, shelfY - 12f))
        drawRect(Color.White.copy(alpha = 0.45f), Offset(p1x - 4f, shelfY - 28f), Size(8f, 8f))
        drawRect(Color(0xFF8D6E63), Offset(p1x - 3f, shelfY - 32f), Size(6f, 4f))
        drawCircle(Color.White.copy(alpha = 0.8f), 2f, Offset(p1x - 3f, shelfY - 14f + sin(phase * 2f) * 3f))

        val p2x = leftShelfX + 70f
        val flask = Path().apply {
            moveTo(p2x - 10f, shelfY - 2f)
            lineTo(p2x + 10f, shelfY - 2f)
            lineTo(p2x + 4f, shelfY - 20f)
            lineTo(p2x - 4f, shelfY - 20f)
            close()
        }
        drawPath(flask, Color(0xFF69F0AE).copy(alpha = 0.8f))
        drawRect(Color(0xFF8D6E63), Offset(p2x - 3.5f, shelfY - 24f), Size(7f, 4f))

        // Портальная пушка (развёрнута дулом вправо, прямо к порталу)
        val gx = leftShelfX + leftShelfW - 36f
        val gy = shelfY - 18f
        drawRoundRect(Color(0xFF455A64), Offset(gx - 10f, gy + 4f), Size(10f, 14f), CornerRadius(3f))
        drawRoundRect(Color(0xFFECEFF1), Offset(gx - 12f, gy - 6f), Size(34f, 14f), CornerRadius(4f))
        drawRoundRect(Color(0xFF39FF14).copy(alpha = 0.35f), Offset(gx - 3f, gy - 22f), Size(11f, 17f), CornerRadius(5f))
        drawRoundRect(Color(0xFF69F0AE), Offset(gx - 1f, gy - 17f), Size(7f, 11f), CornerRadius(3f))
        drawCircle(Color(0xFF69F0AE), 2.5f, Offset(gx + 23f, gy - 3f))
        drawCircle(Color(0xFF69F0AE), 2.5f, Offset(gx + 23f, gy + 1f))
        drawCircle(Color(0xFF69F0AE), 2.5f, Offset(gx + 23f, gy + 5f))
        drawCircle(Color(0xFF39FF14).copy(alpha = 0.38f * twinkle), 9f, Offset(gx + 24f, gy + 1f))

        // Зелёный портал Рика и Морти
        val pScale = portalScale.value
        if (pScale > 0.01f) {
            val portalCx = w * 0.50f
            val portalCy = gy
            val rx = 34f * pScale
            val ry = 44f * pScale

            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF39FF14).copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(portalCx, portalCy),
                    radius = ry * 1.45f
                ),
                topLeft = Offset(portalCx - rx * 1.4f, portalCy - ry * 1.4f),
                size = Size(rx * 2.8f, ry * 2.8f)
            )
            drawOval(
                color = Color(0xFF00C853),
                topLeft = Offset(portalCx - rx, portalCy - ry),
                size = Size(rx * 2f, ry * 2f)
            )
            drawOval(
                color = Color(0xFF76FF03),
                topLeft = Offset(portalCx - rx * 0.78f, portalCy - ry * 0.78f),
                size = Size(rx * 1.56f, ry * 1.56f)
            )
            for (i in 0..7) {
                val angle = phase * 2f + i * (PI.toFloat() / 4f)
                val dist = if (i % 2 == 0) 0.52f else 0.28f
                val bx = portalCx + cos(angle) * rx * dist
                val by = portalCy + sin(angle) * ry * dist
                val bubbleColor = if (i % 2 == 0) Color(0xFF1B5E20) else Color(0xFFF4FF81)
                drawCircle(bubbleColor.copy(alpha = 0.85f), (4.5f + (i % 3) * 1.8f) * pScale, Offset(bx, by))
            }
            drawOval(
                color = Color(0xFFE8F5E9).copy(alpha = 0.85f),
                topLeft = Offset(portalCx - rx * 0.28f, portalCy - ry * 0.28f),
                size = Size(rx * 0.56f, ry * 0.56f)
            )
        }

        // Правая полка
        val rightShelfW = w * 0.34f
        val rightShelfX = w - rightShelfW - w * 0.03f
        drawRoundRect(
            color = frameColor,
            topLeft = Offset(rightShelfX, shelfY),
            size = Size(rightShelfW, 10f),
            cornerRadius = CornerRadius(5f)
        )

        drawRoundRect(Color(0xFFFF5252).copy(alpha = 0.82f), Offset(rightShelfX + 4f, shelfY - 15f), Size(15f, 15f), CornerRadius(3f))
        drawRoundRect(Color(0xFF69F0AE).copy(alpha = 0.82f), Offset(rightShelfX + 21f, shelfY - 15f), Size(15f, 15f), CornerRadius(3f))
        drawRoundRect(Color(0xFFFFD740).copy(alpha = 0.82f), Offset(rightShelfX + 12f, shelfY - 31f), Size(15f, 15f), CornerRadius(3f))

        // Пиксельная алмазная кирка
        val px = 5.5f
        val ox = rightShelfX + rightShelfW * 0.38f
        val oy = shelfY - px * 7.2f
        val handleColor = Color(0xFF795548)
        val diamondColor = Color(0xFF26C6DA).copy(alpha = 0.84f + 0.16f * twinkle)
        val diamondBright = Color(0xFFB2EBF2)

        val handleCells = listOf(1 to 6, 2 to 5, 3 to 4, 4 to 3, 5 to 2)
        handleCells.forEach { (gxCell, gyCell) ->
            drawRect(handleColor, Offset(ox + gxCell * px, oy + gyCell * px), Size(px, px))
        }
        val headCells = listOf(2 to 1, 3 to 1, 4 to 1, 5 to 1, 6 to 2, 6 to 3, 6 to 4, 6 to 5)
        headCells.forEach { (gxCell, gyCell) ->
            drawRect(diamondColor, Offset(ox + gxCell * px, oy + gyCell * px), Size(px, px))
        }
        drawRect(diamondBright, Offset(ox + 5 * px, oy + 1 * px), Size(px, px))
        drawRect(diamondBright, Offset(ox + 6 * px, oy + 2 * px), Size(px, px))

        // Вылетающий алмазик
        val dp = diamondProgress.value
        if (dp > 0.01f) {
            val dAlpha = (1f - ((dp - 0.55f) / 0.45f).coerceIn(0f, 1f))
            val dJumpY = sin(dp * PI).toFloat() * 54f
            val dPx = 4.2f
            val dOx = ox + 8f
            val dOy = oy - 26f - dJumpY
            val pattern = listOf(
                "0011100",
                "0122210",
                "1232221",
                "1222241",
                "0122410",
                "0014100",
                "0001000"
            )
            for (r in pattern.indices) {
                for (c in pattern[r].indices) {
                    val col = when (pattern[r][c]) {
                        '1' -> Color(0xFF006064).copy(alpha = dAlpha)
                        '2' -> Color(0xFF26C6DA).copy(alpha = dAlpha)
                        '3' -> Color(0xFFE0F7FA).copy(alpha = dAlpha)
                        '4' -> Color(0xFF00ACC1).copy(alpha = dAlpha)
                        else -> null
                    }
                    if (col != null) {
                        drawRect(col, Offset(dOx + c * dPx, dOy + r * dPx), Size(dPx + 0.5f, dPx + 0.5f))
                    }
                }
            }
        }

        val cx = rightShelfX + rightShelfW - 24f
        drawRoundRect(Color(0xFFFF7043), Offset(cx, shelfY - 16f), Size(20f, 16f), CornerRadius(4f))
        drawOval(Color(0xFF69F0AE), Offset(cx + 3f, shelfY - 40f), Size(14f, 25f))
    }
}

@Composable
private fun ShopStatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    text: String,
    isDarkTheme: Boolean
) {
    val bg = if (isDarkTheme) Color(0xFF1F222C).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.85f)
    val border = if (isDarkTheme) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1C1C1E)

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(0.8.dp, border, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
        Text(text, color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ShopCounterTable(
    isDarkTheme: Boolean,
    startMode: StartMode,
    isStoryMode: Boolean,
    isEndlessMode: Boolean,
    onTableClick: () -> Unit,
    onStartModeChange: (StartMode) -> Unit,
    onStoryModeChange: (Boolean) -> Unit,
    onEndlessModeChange: (Boolean) -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "table_counter_anim")
    val itemFloat by infinite.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "table_item_float"
    )

    val deskTop = if (isDarkTheme) Color(0xFF2D3140) else Color(0xFFECEFF6)
    val deskEdge = if (isDarkTheme) Color(0xFF232633) else Color(0xFFDDE3EE)
    val bodySurface = if (isDarkTheme) Color(0xFF1B1E28).copy(alpha = 0.96f) else Color.White.copy(alpha = 0.94f)
    val borderCol = if (isDarkTheme) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(bodySurface)
            .border(1.dp, borderCol, RoundedCornerShape(22.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .background(Brush.verticalGradient(listOf(deskTop, deskEdge)))
                .clickable(onClick = onTableClick),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                drawLine(
                    color = Color.White.copy(alpha = if (isDarkTheme) 0.16f else 0.7f),
                    start = Offset(12f, 2f),
                    end = Offset(w - 12f, 2f),
                    strokeWidth = 3f
                )

                drawRoundRect(
                    color = if (isDarkTheme) Color.Black.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.06f),
                    topLeft = Offset(w * 0.22f, h * 0.22f),
                    size = Size(w * 0.56f, h * 0.56f),
                    cornerRadius = CornerRadius(14f)
                )

                val dx = w * 0.36f
                val dy = h * 0.50f + itemFloat
                val diamond = Path().apply {
                    moveTo(dx, dy - 16f)
                    lineTo(dx + 14f, dy)
                    lineTo(dx, dy + 16f)
                    lineTo(dx - 14f, dy)
                    close()
                }
                drawCircle(Color(0xFF00E5FF).copy(alpha = 0.22f), 22f, Offset(dx, dy))
                drawPath(diamond, Color(0xFF00E5FF))
                drawPath(diamond, Color.White.copy(alpha = 0.75f), style = Stroke(width = 2f))

                val hx = w * 0.50f
                val hy = h * 0.52f - itemFloat * 0.7f
                drawRoundRect(
                    color = Color(0xFFFF453A).copy(alpha = 0.24f),
                    topLeft = Offset(hx - 16f, hy - 14f),
                    size = Size(32f, 28f),
                    cornerRadius = CornerRadius(8f)
                )
                drawCircle(Color(0xFFFF453A), 7f, Offset(hx - 4.5f, hy - 2f))
                drawCircle(Color(0xFFFF453A), 7f, Offset(hx + 4.5f, hy - 2f))
                val heartTip = Path().apply {
                    moveTo(hx - 11f, hy)
                    lineTo(hx + 11f, hy)
                    lineTo(hx, hy + 11f)
                    close()
                }
                drawPath(heartTip, Color(0xFFFF453A))

                val bx = w * 0.64f
                val by = h * 0.50f + itemFloat * 0.8f
                drawRoundRect(
                    color = Color(0xFFFFD740).copy(alpha = 0.35f),
                    topLeft = Offset(bx - 10f, by - 12f),
                    size = Size(20f, 24f),
                    cornerRadius = CornerRadius(7f)
                )
                drawRoundRect(
                    color = Color(0xFF8D6E63),
                    topLeft = Offset(bx - 6f, by - 17f),
                    size = Size(12f, 6f),
                    cornerRadius = CornerRadius(2f)
                )
                drawCircle(Color(0xFFFFD740), 4.5f, Offset(bx, by))
            }
        }

        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(borderCol))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            AppleSectionLabel("Режим игры", isDarkTheme)
            AppleSegmentedControl(
                options = StartMode.values().map { it.displayName },
                selectedIndex = startMode.ordinal,
                isDarkTheme = isDarkTheme,
                onSelected = { idx -> onStartModeChange(StartMode.values()[idx]) }
            )
            Spacer(modifier = Modifier.height(4.dp))
            AppleSwitchRow("Режим Сюжета", isStoryMode, isDarkTheme, onStoryModeChange)
            AppleSwitchRow("Бесконечный режим", isEndlessMode, isDarkTheme, onEndlessModeChange)
        }
    }
}

@Composable
private fun ShopShelvesDialog(
    isDarkTheme: Boolean,
    bankPoints: Int,
    lives: Int,
    diamondSkinUnlocked: Boolean,
    selectedPetSkin: PetSkin,
    unlockedPetSkins: Set<PetSkin>,
    onBuyDiamond: () -> Unit,
    onBuyLives: (count: Int, cost: Int) -> Unit,
    onSelectOrBuyPetSkin: (PetSkin) -> Unit,
    onDismiss: () -> Unit
) {
    val playClick = LocalPlayClick.current
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1C1C1E)
    val subText = if (isDarkTheme) Color.White.copy(alpha = 0.6f) else Color(0xFF55555A)
    val shelfBg = if (isDarkTheme) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f)
    val shelfBorder = if (isDarkTheme) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.07f)
    val auroraShift = rememberAuroraShift(enabled = true)

    var selectedTab by remember { mutableIntStateOf(0) }

    PremiumDialog(isDarkTheme = isDarkTheme, onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Лавка", color = textColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ShopStatPill(
                    icon = Icons.Default.Star,
                    iconTint = Color(0xFFFFD740),
                    text = "$bankPoints",
                    isDarkTheme = isDarkTheme
                )
                ShopStatPill(
                    icon = Icons.Default.Favorite,
                    iconTint = Color(0xFFFF453A),
                    text = "$lives",
                    isDarkTheme = isDarkTheme
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        AppleSectionLabel("Эксклюзивный скин", isDarkTheme)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(shelfBg)
                .border(1.dp, shelfBorder, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(modifier = Modifier.size(44.dp)) {
                    SkinBlock(
                        color = Color(0xFF00E5FF),
                        skin = BlockSkin.DIAMOND,
                        isDarkTheme = isDarkTheme,
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = 8.dp,
                        auroraShift = auroraShift
                    )
                }
                Column {
                    Text("Алмаз", color = textColor, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("Сияющий кристалл", color = subText, fontSize = 12.sp)
                }
            }

            if (diamondSkinUnlocked) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF34C759).copy(alpha = 0.18f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF34C759), modifier = Modifier.size(16.dp))
                    Text("Куплено", color = Color(0xFF34C759), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                val canAfford = bankPoints >= 100_000
                Button(
                    onClick = { playClick(); onBuyDiamond() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canAfford) Color(0xFF0A84FF) else Color.Gray.copy(alpha = 0.35f)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("100 000", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        AppleSegmentedControl(
            options = listOf("Сердца", "Коты"),
            selectedIndex = selectedTab,
            isDarkTheme = isDarkTheme,
            onSelected = { selectedTab = it }
        )

        Spacer(modifier = Modifier.height(14.dp))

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
            label = "shop_tabs",
            modifier = Modifier.fillMaxWidth()
        ) { tab ->
            Column(modifier = Modifier.fillMaxWidth()) {
                when (tab) {
                    0 -> {
                        AppleSectionLabel("Возрождения", isDarkTheme)
                        ShelfLifeRow(
                            title = "1 Возрождение",
                            subtitle = "Запасное сердце",
                            cost = 1000,
                            bankPoints = bankPoints,
                            isDarkTheme = isDarkTheme,
                            shelfBg = shelfBg,
                            shelfBorder = shelfBorder,
                            onClick = { onBuyLives(1, 1000) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ShelfLifeRow(
                            title = "5 Возрождений",
                            subtitle = "Набор для рекордов",
                            cost = 5000,
                            bankPoints = bankPoints,
                            isDarkTheme = isDarkTheme,
                            shelfBg = shelfBg,
                            shelfBorder = shelfBorder,
                            onClick = { onBuyLives(5, 5000) }
                        )
                    }
                    1 -> {
                        AppleSectionLabel("Скины для котика", isDarkTheme)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PetSkin.values().forEach { skin ->
                                val unlocked = skin in unlockedPetSkins
                                val selected = skin == selectedPetSkin
                                val canAfford = bankPoints >= skin.price

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(shelfBg)
                                        .border(
                                            1.dp,
                                            if (selected) Color(0xFF0A84FF).copy(alpha = 0.65f) else shelfBorder,
                                            RoundedCornerShape(16.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                                            AlienPet(skin = skin, happyTick = 0, onClick = {}, sizeDp = 44.dp)
                                        }
                                        Column {
                                            Text(skin.displayName, color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            Text(skin.subtitle, color = subText, fontSize = 11.sp)
                                        }
                                    }

                                    when {
                                        selected -> {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(0xFF0A84FF).copy(alpha = 0.18f))
                                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF0A84FF), modifier = Modifier.size(15.dp))
                                                Text("Надет", color = Color(0xFF0A84FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        unlocked -> {
                                            Button(
                                                onClick = { playClick(); onSelectOrBuyPetSkin(skin) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (isDarkTheme) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text("Надеть", color = textColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                        else -> {
                                            Button(
                                                onClick = { playClick(); onSelectOrBuyPetSkin(skin) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (canAfford) Color(0xFFFF9F0A) else Color.Gray.copy(alpha = 0.35f)
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text("${skin.price}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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

        Spacer(modifier = Modifier.height(22.dp))

        Button(
            onClick = { playClick(); onDismiss() },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007AFF)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Закрыть витрину", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
    }
}

@Composable
private fun ShelfLifeRow(
    title: String,
    subtitle: String,
    cost: Int,
    bankPoints: Int,
    isDarkTheme: Boolean,
    shelfBg: Color,
    shelfBorder: Color,
    onClick: () -> Unit
) {
    val playClick = LocalPlayClick.current
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1C1C1E)
    val subText = if (isDarkTheme) Color.White.copy(alpha = 0.6f) else Color(0xFF55555A)
    val canAfford = bankPoints >= cost

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(shelfBg)
            .border(1.dp, shelfBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFF453A).copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Favorite, contentDescription = null, tint = Color(0xFFFF453A), modifier = Modifier.size(22.dp))
            }
            Column {
                Text(title, color = textColor, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = subText, fontSize = 12.sp)
            }
        }

        Button(
            onClick = { playClick(); onClick() },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (canAfford) Color(0xFF34C759) else Color.Gray.copy(alpha = 0.35f)
            ),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text("$cost", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ShopAlienKeeper(
    isTalking: Boolean,
    onClick: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "shop_alien")
    val bob by infinite.animateFloat(
        initialValue = -5f, targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob"
    )
    val antennaWiggle by infinite.animateFloat(
        initialValue = -1f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, easing = LinearEasing), RepeatMode.Reverse),
        label = "ant"
    )
    val blink by infinite.animateFloat(
        initialValue = 1f, targetValue = 0.08f,
        animationSpec = infiniteRepeatable(tween(180, delayMillis = 2400), RepeatMode.Reverse),
        label = "blink"
    )
    val mouthOpen by infinite.animateFloat(
        initialValue = 0.15f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(140, easing = LinearEasing), RepeatMode.Reverse),
        label = "mouth"
    )
    val glowAlpha by infinite.animateFloat(
        initialValue = 0.25f, targetValue = 0.7f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "glow"
    )

    Box(
        modifier = Modifier
            .size(164.dp)
            .graphicsLayer { translationY = bob }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.62f
            val r = size.minDimension * 0.28f

            val glowR = (size.minDimension * 0.52f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF69F0AE).copy(alpha = glowAlpha * 0.45f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = glowR
                ),
                radius = glowR,
                center = Offset(cx, cy)
            )

            val antLen = r * 0.85f
            val lStart = Offset(cx - r * 0.48f, cy - r * 0.88f)
            val lEnd = Offset(cx - r * 0.72f + antennaWiggle * 9f, cy - r * 0.88f - antLen)
            val rStart = Offset(cx + r * 0.48f, cy - r * 0.88f)
            val rEnd = Offset(cx + r * 0.72f - antennaWiggle * 9f, cy - r * 0.88f - antLen)

            drawLine(Color(0xFF69F0AE), lStart, lEnd, strokeWidth = 5.5f, cap = StrokeCap.Round)
            drawCircle(Color(0xFFFFD740), 7.5f, lEnd)
            drawLine(Color(0xFF69F0AE), rStart, rEnd, strokeWidth = 5.5f, cap = StrokeCap.Round)
            drawCircle(Color(0xFFFFD740), 7.5f, rEnd)

            drawOval(
                color = Color(0xFF69F0AE),
                topLeft = Offset(cx - r, cy - r * 0.92f),
                size = Size(r * 2f, r * 1.9f)
            )
            drawRoundRect(
                color = Color(0xFF0A84FF),
                topLeft = Offset(cx - r * 0.75f, cy + r * 0.45f),
                size = Size(r * 1.5f, r * 0.55f),
                cornerRadius = CornerRadius(12f)
            )
            drawOval(
                color = Color(0xFFB9F6CA).copy(alpha = 0.55f),
                topLeft = Offset(cx - r * 0.65f, cy - r * 0.6f),
                size = Size(r * 0.7f, r * 0.48f)
            )

            val eyeY = cy - r * 0.18f
            val eyeW = r * 0.48f
            val eyeH = r * 0.52f * blink
            drawOval(Color(0xFF1A1A1A), Offset(cx - r * 0.58f, eyeY - eyeH / 2), Size(eyeW, eyeH))
            drawOval(Color(0xFF1A1A1A), Offset(cx + r * 0.1f, eyeY - eyeH / 2), Size(eyeW, eyeH))
            if (blink > 0.5f) {
                drawCircle(Color.White, r * 0.09f, Offset(cx - r * 0.4f, eyeY - r * 0.14f))
                drawCircle(Color.White, r * 0.09f, Offset(cx + r * 0.28f, eyeY - r * 0.14f))
            }

            drawCircle(Color(0xFFFF4081).copy(alpha = 0.45f), r * 0.14f, Offset(cx - r * 0.66f, cy + r * 0.16f))
            drawCircle(Color(0xFFFF4081).copy(alpha = 0.45f), r * 0.14f, Offset(cx + r * 0.66f, cy + r * 0.16f))

            if (isTalking) {
                val mh = r * (0.14f + 0.24f * mouthOpen)
                val mw = r * 0.42f
                drawOval(
                    color = Color(0xFF1A1A1A),
                    topLeft = Offset(cx - mw / 2f, cy + r * 0.12f),
                    size = Size(mw, mh)
                )
                drawOval(
                    color = Color(0xFFFF5252).copy(alpha = 0.75f),
                    topLeft = Offset(cx - mw * 0.3f, cy + r * 0.12f + mh * 0.45f),
                    size = Size(mw * 0.6f, mh * 0.42f)
                )
            } else {
                drawArc(
                    color = Color(0xFF1A1A1A),
                    startAngle = 20f, sweepAngle = 140f, useCenter = false,
                    topLeft = Offset(cx - r * 0.32f, cy + r * 0.08f),
                    size = Size(r * 0.64f, r * 0.34f),
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )
            }
        }
    }
}