package com.example.mobilegame

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class PendingSaveState(
    val board: Array<Array<Color?>>,
    val score: Int,
    val tray: List<Piece?>,
    val isGameOver: Boolean,
    val hasUsedRevive: Boolean,
    val comboStreak: Int,
    val hasMadeMove: Boolean,
    val specialCells: Map<Pair<Int, Int>, SpecialCell>
)

private data class IceShard(
    val angle: Float,
    val speed: Float,
    val sizePx: Float,
    val rotSpeed: Float,
    val isWhite: Boolean
)

private data class IceShardBurst(
    val id: Long = System.nanoTime(),
    val x: Float,
    val y: Float,
    val shards: List<IceShard> = List(7) { idx ->
        val baseAngle = (idx * (2.0 * PI / 7.0)).toFloat()
        IceShard(
            angle = baseAngle + Random.nextFloat() * 0.55f - 0.27f,
            speed = 42f + Random.nextFloat() * 58f,
            sizePx = 6f + Random.nextFloat() * 6f,
            rotSpeed = Random.nextFloat() * 280f - 140f,
            isWhite = idx % 2 == 0
        )
    }
)

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun BlockBlastGame(
    storage: GameStorage,
    sfx: SoundEffectsManager,
    isRandomColor: Boolean,
    isDarkTheme: Boolean,
    isRandomBg: Boolean,
    isTrayAnimEnabled: Boolean,
    isFallingBgEnabled: Boolean,
    noSound: Boolean,
    noSfx: Boolean,
    blockSkin: BlockSkin,
    selectedPetSkin: PetSkin,
    isTrayPetEnabled: Boolean,
    startMode: StartMode,
    isStoryMode: Boolean,
    isEndlessMode: Boolean,
    fallingBgSpeedMult: Float,
    storyBgSignal: Long,
    onToggleSound: () -> Unit,
    onScoreUpdated: (Int) -> Unit,
    onBonusBankPoints: (Int) -> Unit,
    onPetClick: () -> Unit,
    onUnlockAchievement: (Achievement) -> Unit,
    onGameReset: () -> Unit,
    onBackToMenu: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1A1A1A)
    val playClick = LocalPlayClick.current
    val playAlienTalk = LocalPlayAlienTalk.current

    val currentIsRandomColor by rememberUpdatedState(isRandomColor)
    val currentIsEndlessMode by rememberUpdatedState(isEndlessMode)
    val currentIsStoryMode by rememberUpdatedState(isStoryMode)
    val currentStartMode by rememberUpdatedState(startMode)
    val currentNoSfx by rememberUpdatedState(noSfx)

    val savedState = remember { storage.loadGameState() }
    val boardSize = 8

    val initialBoard = remember {
        savedState?.board ?: if (startMode == StartMode.ARCADE) {
            generateArcadeBoard()
        } else {
            Array(boardSize) { arrayOfNulls<Color>(boardSize) }
        }
    }
    val initialTray = remember {
        savedState?.tray ?: if (isEndlessMode || startMode == StartMode.ARCADE) {
            generateSolvableTray(initialBoard)
        } else {
            generateTray(GAME_COLORS, 64)
        }
    }

    var board by remember { mutableStateOf(initialBoard) }
    var score by remember { mutableIntStateOf(savedState?.score ?: 0) }
    var trayPieces by remember { mutableStateOf(initialTray) }
    var comboStreak by remember { mutableIntStateOf(savedState?.comboStreak ?: 0) }
    var hasMadeMove by remember { mutableStateOf(savedState?.hasMadeMove ?: false) }
    var bankedScoreThisRun by remember { mutableIntStateOf(savedState?.bankedScore ?: 0) }
    var lastEarnedPoints by remember { mutableIntStateOf(0) }

    var isGameOver by remember { mutableStateOf(false) }
    var hasUsedRevive by remember { mutableStateOf(savedState?.hasUsedRevive ?: false) }
    var modeHighScore by remember {
        mutableIntStateOf(storage.getBestScoreForMode(isEndlessMode, savedState?.hasUsedRevive ?: false))
    }

    var lives by remember { mutableIntStateOf(storage.lives) }

    val initialSpecials: Map<Pair<Int, Int>, SpecialCell> = savedState?.specialCells ?: emptyMap()
    var specialCells by remember { mutableStateOf(initialSpecials) }
    var iceBursts by remember { mutableStateOf(emptyList<IceShardBurst>()) }

    // Инопланетянин
    var showAlien by remember { mutableStateOf(false) }
    var alienTriggered by remember { mutableStateOf(false) }
    var showAlienDialog by remember { mutableStateOf(false) }
    var alienDialogTitle by remember { mutableStateOf("") }
    var alienDialogMessage by remember { mutableStateOf("") }

    // Временный пиксельный скин
    var pixelCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    var draggedPiece by remember { mutableStateOf<Piece?>(null) }
    val dragPosition = remember { mutableStateOf(Offset.Zero) }
    var grabOffset by remember { mutableStateOf(Offset.Zero) }
    var gridOrigin by remember { mutableStateOf(Offset.Zero) }
    var animatingCells by remember { mutableStateOf<Set<Pair<Int, Int>>>(emptySet()) }
    var floatingScores by remember { mutableStateOf(emptyList<FloatingScore>()) }
    var droppingPiece by remember { mutableStateOf<Piece?>(null) }
    val droppingTopLeft = remember { mutableStateOf(Offset.Zero) }

    var pendingSave by remember { mutableStateOf<PendingSaveState?>(null) }
    var placementJob by remember { mutableStateOf<Job?>(null) }

    var sessionStartTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var lastActionTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val bgColors = remember(isDarkTheme) {
        if (isDarkTheme) {
            listOf(Color(0xFF121212), Color(0xFF1A1C29), Color(0xFF1C1A1C), Color(0xFF0E1A18), Color(0xFF211818))
        } else {
            listOf(Color(0xFFE8F0F8), Color(0xFFE0E5EC), Color(0xFFECE0E0), Color(0xFFE0ECE5), Color(0xFFF5E6E6))
        }
    }
    var currentBgIndex by remember { mutableIntStateOf(0) }
    var lastBgMilestone by remember { mutableIntStateOf((savedState?.score ?: 0) / 100) }
    val currentBg = bgColors[currentBgIndex % bgColors.size]

    var previewRow by remember { mutableIntStateOf(-1) }
    var previewCol by remember { mutableIntStateOf(-1) }
    var isPreviewValid by remember { mutableStateOf(false) }
    var previewClearingCells by remember { mutableStateOf<Set<Pair<Int, Int>>>(emptySet()) }

    val auroraShift = rememberAuroraShift(
        enabled = blockSkin == BlockSkin.AURORA || blockSkin == BlockSkin.DIAMOND
    )

    val animatedSpeedMult by animateFloatAsState(
        targetValue = fallingBgSpeedMult,
        animationSpec = tween(2000, easing = FastOutSlowInEasing),
        label = "bg_speed_anim"
    )

    fun persistCurrentBest() {
        if (score > 0) {
            modeHighScore = storage.updateBestScore(score, currentIsEndlessMode, hasUsedRevive)
        }
    }

    fun bankEarnedPoints(currentScore: Int = score) {
        val earned = (currentScore - bankedScoreThisRun).coerceAtLeast(0)
        if (earned > 0) {
            onBonusBankPoints(earned)
            bankedScoreThisRun = currentScore
            lastEarnedPoints = earned
        } else {
            lastEarnedPoints = 0
        }
    }

    fun saveConsistentState() {
        val pending = pendingSave
        if (pending != null) {
            if (pending.score > 0) {
                modeHighScore = storage.updateBestScore(pending.score, currentIsEndlessMode, pending.hasUsedRevive)
            }
            if (pending.isGameOver) {
                bankEarnedPoints(pending.score)
            }
            storage.saveGameState(
                pending.board,
                pending.score,
                pending.tray,
                pending.isGameOver,
                pending.hasUsedRevive,
                pending.comboStreak,
                pending.hasMadeMove,
                bankedScoreThisRun,
                pending.specialCells
            )
        } else {
            persistCurrentBest()
            storage.saveGameState(
                board,
                score,
                trayPieces,
                isGameOver,
                hasUsedRevive,
                comboStreak,
                hasMadeMove,
                bankedScoreThisRun,
                specialCells
            )
        }
    }

    LaunchedEffect(score) {
        onScoreUpdated(score)
        val milestone = score / 100
        if (isRandomBg && milestone > lastBgMilestone) {
            lastBgMilestone = milestone
            currentBgIndex = (currentBgIndex + Random.nextInt(1, bgColors.size)) % bgColors.size
        }
    }

    LaunchedEffect(score) {
        if (score >= 1000 && !alienTriggered && !isGameOver &&
            isStoryMode && startMode == StartMode.CLASSIC &&
            !storage.hasAlienVisited
        ) {
            alienTriggered = true
            showAlien = true
            playAlienTalk()
            delay(4000)
            if (showAlien && !showAlienDialog) {
                showAlien = false
            }
        }
    }

    LaunchedEffect(storyBgSignal) {
        if (storyBgSignal > 0L) {
            currentBgIndex = (currentBgIndex + Random.nextInt(1, bgColors.size)) % bgColors.size
        }
    }

    fun updatePlayTime() {
        val now = System.currentTimeMillis()
        val activeEndTime = minOf(now, lastActionTime + 60000L)
        val activeDuration = activeEndTime - sessionStartTime
        if (activeDuration > 0) {
            storage.totalPlayTime += activeDuration
        }
        sessionStartTime = now
        lastActionTime = now
    }

    fun exitToMenu() {
        saveConsistentState()
        updatePlayTime()
        onBackToMenu()
    }

    BackHandler {
        if (showAlienDialog) {
            showAlienDialog = false
        } else {
            exitToMenu()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                saveConsistentState()
                updatePlayTime()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            saveConsistentState()
            updatePlayTime()
        }
    }

    fun resetGame() {
        placementJob?.cancel()
        placementJob = null
        pendingSave = null
        droppingPiece = null
        animatingCells = emptySet()
        specialCells = emptyMap()
        iceBursts = emptyList()
        bankEarnedPoints()
        bankedScoreThisRun = 0
        lastEarnedPoints = 0

        persistCurrentBest()
        if (currentStartMode == StartMode.ARCADE) {
            val newBoard = generateArcadeBoard()
            board = newBoard
            trayPieces = generateSolvableTray(newBoard)
        } else {
            val newBoard = Array(boardSize) { arrayOfNulls<Color>(boardSize) }
            board = newBoard
            trayPieces = if (currentIsEndlessMode) generateSolvableTray(newBoard) else generateTray(GAME_COLORS, 64)
        }
        score = 0
        comboStreak = 0
        hasMadeMove = false
        lastBgMilestone = 0
        isGameOver = false
        hasUsedRevive = false
        modeHighScore = storage.getBestScoreForMode(currentIsEndlessMode, hasUsedRevive = false)
        alienTriggered = false
        showAlien = false
        showAlienDialog = false
        pixelCell = null
        previewClearingCells = emptySet()
        storage.clearSavedGame()
        onGameReset()
    }

    fun revive() {
        if (lives > 0) {
            placementJob?.cancel()
            placementJob = null
            pendingSave = null
            droppingPiece = null
            animatingCells = emptySet()

            lives--
            storage.lives = lives
            storage.totalRevivesSpent += 1

            val newBoard = board.map { it.clone() }.toTypedArray()
            for (r in 0 until 8) {
                for (c in 0 until 8) {
                    if (Random.nextBoolean()) newBoard[r][c] = null
                }
            }
            val nextSpecials = specialCells.filterKeys { (r, c) -> newBoard[r][c] != null }
            specialCells = nextSpecials
            board = newBoard
            trayPieces = generateSolvableTray(newBoard)
            isGameOver = false
            hasUsedRevive = true
            comboStreak = 0
            pixelCell = null
            modeHighScore = storage.updateBestScore(score, currentIsEndlessMode, hasUsedRevive = true)
            storage.saveGameState(
                board,
                score,
                trayPieces,
                isGameOver = false,
                hasUsedRevive = true,
                comboStreak = 0,
                hasMadeMove = true,
                bankedScore = bankedScoreThisRun,
                specialCells = nextSpecials
            )
        }
    }

    fun handleAlienClick() {
        showAlien = false
        playAlienTalk()
        onUnlockAchievement(Achievement.ALIEN_MEET)
        if (storage.auroraSkinUnlocked) {
            alienDialogTitle = "Даров"
            alienDialogMessage = "кд? как жизнь?"
            storage.hasAlienVisited = true
        } else if (currentIsEndlessMode) {
            alienDialogTitle = "Хм, не тут..."
            alienDialogMessage = "Приди ко мне в небесконечном режиме за призом! И ты сможешь сиять."
        } else if (hasUsedRevive) {
            alienDialogTitle = "Опа"
            alienDialogMessage = "Дойди до меня без возрождений — и забирай свой приз"
        } else {
            storage.auroraSkinUnlocked = true
            storage.hasAlienVisited = true
            alienDialogTitle = "Йоу, ого"
            alienDialogMessage = "Ты уже здесь на $score? Дарю тебе своё сияние. Носи с гордостью!"
        }
        showAlienDialog = true
    }

    fun maybeSpawnPixelCell() {
        if (isGameOver) return
        if (storage.pixelSkinUnlocked) return
        if (!currentIsStoryMode || currentStartMode != StartMode.ARCADE || currentIsEndlessMode) return
        if (pixelCell != null) return
        if (Random.nextFloat() >= 0.02f) return

        val r = Random.nextInt(8)
        val c = Random.nextInt(8)
        if (board[r][c] == null || specialCells.containsKey(r to c)) return

        pixelCell = r to c
    }

    fun maybeSpawnStorySpecialCell(
        currentBoard: Array<Array<Color?>>,
        currentSpecials: Map<Pair<Int, Int>, SpecialCell>
    ): Map<Pair<Int, Int>, SpecialCell> {
        if (!currentIsStoryMode || isGameOver) return currentSpecials
        if (currentSpecials.size >= 2) return currentSpecials
        if (Random.nextFloat() >= 0.18f) return currentSpecials

        val occupied = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until 8) {
            for (c in 0 until 8) {
                val coord = r to c
                if (currentBoard[r][c] != null && coord != pixelCell && !currentSpecials.containsKey(coord)) {
                    occupied.add(coord)
                }
            }
        }
        if (occupied.isEmpty()) return currentSpecials

        val target = occupied.random()
        val cell = if (Random.nextBoolean()) {
            SpecialCell(SpecialCellType.FROZEN)
        } else {
            SpecialCell(SpecialCellType.STAR, movesLeft = 5)
        }
        return currentSpecials + (target to cell)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(currentBg)) {
        val boardAvailable = minOf(maxWidth - 32.dp, maxHeight - 340.dp).coerceIn(240.dp, 420.dp)
        val cellSizeDp = ((boardAvailable - 16.dp - spacingDp * 7) / 8f).coerceIn(26.dp, 48.dp)

        val density = LocalDensity.current
        val cellPx = with(density) { cellSizeDp.toPx() }
        val stepPx = with(density) { (cellSizeDp + spacingDp).toPx() }
        val spacingPx = with(density) { spacingDp.toPx() }
        val liftOffsetPx = with(density) { 150.dp.toPx() }

        fun executePlacement(p: Piece, targetRow: Int, targetCol: Int, currentDragPos: Offset, currentGrab: Offset) {
            lastActionTime = System.currentTimeMillis()
            hasMadeMove = true

            val actualBoard = board.map { it.clone() }.toTypedArray()
            placePiece(actualBoard, p, targetRow, targetCol)
            val (rawClearedBoard, linesCleared, clearedCoords) = clearLinesWithCoords(actualBoard)

            val clearedBoard = rawClearedBoard.map { it.clone() }.toTypedArray()
            val updatedSpecials = specialCells.toMutableMap()
            val brokenIceCoords = mutableListOf<Pair<Int, Int>>()
            val collectedStarRewards = mutableListOf<Pair<Pair<Int, Int>, Int>>()
            val visualClearCoords = clearedCoords.toMutableSet()

            if (linesCleared > 0) {
                for (coord in clearedCoords) {
                    val spec = updatedSpecials[coord]
                    when (spec?.type) {
                        SpecialCellType.FROZEN -> {
                            updatedSpecials.remove(coord)
                            clearedBoard[coord.first][coord.second] = actualBoard[coord.first][coord.second]
                            visualClearCoords.remove(coord)
                            brokenIceCoords.add(coord)
                        }
                        SpecialCellType.STAR -> {
                            updatedSpecials.remove(coord)
                            val bonus = Random.nextInt(50, 101)
                            collectedStarRewards.add(coord to bonus)
                        }
                        null -> {}
                    }
                }
            }

            val iterator = updatedSpecials.entries.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                val (r, c) = entry.key
                if (clearedBoard[r][c] == null) {
                    iterator.remove()
                } else if (entry.value.type == SpecialCellType.STAR) {
                    val nextMoves = entry.value.movesLeft - 1
                    if (nextMoves <= 0) {
                        iterator.remove()
                    } else {
                        entry.setValue(entry.value.copy(movesLeft = nextMoves))
                    }
                }
            }

            val freeCells = clearedBoard.flatten().count { it == null }

            val mutableTray = trayPieces.toMutableList()
            val pIndex = mutableTray.indexOfFirst { it?.id == p.id }
            if (pIndex != -1) mutableTray[pIndex] = null

            val nextTray = if (mutableTray.all { it == null }) {
                if (currentIsEndlessMode) generateSolvableTray(clearedBoard) else generateTray(GAME_COLORS, freeCells)
            } else {
                mutableTray
            }

            val nextCombo = if (linesCleared > 0) comboStreak + 1 else 0
            val isAllClear = linesCleared > 0 && score >= 100 && isBoardEmpty(clearedBoard)
            val addedScore = if (linesCleared > 0) calculateLineClearPoints(linesCleared, nextCombo, isAllClear) else 0
            val nextScore = score + addedScore
            val finalBoard = if (linesCleared > 0) changeBoardColors(clearedBoard, currentIsRandomColor) else actualBoard
            val nextGameOver = !canAnyPieceBePlaced(finalBoard, nextTray)
            val nextSpecialsMap = updatedSpecials.toMap()

            pendingSave = PendingSaveState(
                board = finalBoard,
                score = nextScore,
                tray = nextTray,
                isGameOver = nextGameOver,
                hasUsedRevive = hasUsedRevive,
                comboStreak = nextCombo,
                hasMadeMove = true,
                specialCells = nextSpecialsMap
            )

            trayPieces = nextTray

            val targetTopLeft = Offset(gridOrigin.x + targetCol * stepPx, gridOrigin.y + targetRow * stepPx)
            val startTopLeft = Offset(currentDragPos.x - currentGrab.x, currentDragPos.y - currentGrab.y)

            droppingPiece = p
            droppingTopLeft.value = startTopLeft

            placementJob = scope.launch {
                val animOffset = Animatable(startTopLeft, Offset.VectorConverter)
                animOffset.animateTo(targetTopLeft, tween(130, easing = FastOutSlowInEasing)) {
                    droppingTopLeft.value = value
                }
                droppingPiece = null
                sfx.playPlace(currentNoSfx)

                val currentPixel = pixelCell
                if (currentPixel != null) {
                    if (clearedCoords.contains(currentPixel)) {
                        storage.pixelSkinUnlocked = true
                        val px = gridOrigin.x + currentPixel.second * stepPx
                        val py = gridOrigin.y + currentPixel.first * stepPx
                        floatingScores = floatingScores + FloatingScore(text = "Пиксель!", x = px, y = py, color = Color(0xFF00E5FF))
                    }
                    pixelCell = null
                }

                comboStreak = nextCombo

                if (linesCleared > 0) {
                    sfx.playLineClear(nextCombo, currentNoSfx)
                    score = nextScore
                    modeHighScore = storage.updateBestScore(score, currentIsEndlessMode, hasUsedRevive)

                    onUnlockAchievement(Achievement.FIRST_CLEAR)
                    if (nextCombo >= 5) onUnlockAchievement(Achievement.COMBO_5)
                    if (isAllClear) onUnlockAchievement(Achievement.ALL_CLEAR)
                    if (nextScore >= 2000) onUnlockAchievement(Achievement.SCORE_2000)

                    // Ледяные осколки вместо текста «Лёд разбит!»
                    if (brokenIceCoords.isNotEmpty()) {
                        sfx.playIceCrack(currentNoSfx)
                        onUnlockAchievement(Achievement.ICE_BREAKER)
                        val newBursts = brokenIceCoords.map { coord ->
                            IceShardBurst(
                                x = gridOrigin.x + coord.second * stepPx + cellPx / 2f,
                                y = gridOrigin.y + coord.first * stepPx + cellPx / 2f
                            )
                        }
                        iceBursts = iceBursts + newBursts
                    }

                    if (collectedStarRewards.isNotEmpty()) {
                        sfx.playStarCollect(currentNoSfx)
                        onUnlockAchievement(Achievement.STAR_CATCHER)
                        collectedStarRewards.forEach { (coord, bonus) ->
                            onBonusBankPoints(bonus)
                            floatingScores = floatingScores + FloatingScore(
                                text = "★ +$bonus",
                                x = gridOrigin.x + coord.second * stepPx,
                                y = gridOrigin.y + coord.first * stepPx,
                                color = Color(0xFFFFD740)
                            )
                        }
                    }

                    board = actualBoard
                    animatingCells = visualClearCoords
                    specialCells = nextSpecialsMap

                    if (clearedCoords.isNotEmpty()) {
                        val avgR = clearedCoords.map { it.first }.average()
                        val avgC = clearedCoords.map { it.second }.average()
                        val px = (gridOrigin.x + (avgC * stepPx)).toFloat()
                        val py = (gridOrigin.y + (avgR * stepPx)).toFloat()
                        val label = if (isAllClear) "ALL CLEAR +$addedScore" else "+$addedScore"
                        floatingScores = floatingScores + FloatingScore(
                            text = label,
                            x = px,
                            y = py,
                            color = if (isAllClear) Color(0xFF69F0AE) else Color(0xFFFFD740)
                        )
                    }

                    delay(350)
                    board = finalBoard
                    animatingCells = emptySet()
                    val finalSpecials = maybeSpawnStorySpecialCell(finalBoard, nextSpecialsMap)
                    specialCells = finalSpecials
                    delay(650)
                    isGameOver = nextGameOver
                    if (nextGameOver) bankEarnedPoints(score)
                    pendingSave = null
                    persistCurrentBest()
                    storage.saveGameState(
                        board, score, trayPieces, isGameOver, hasUsedRevive,
                        comboStreak, hasMadeMove, bankedScoreThisRun, finalSpecials
                    )
                    maybeSpawnPixelCell()
                } else {
                    board = finalBoard
                    val finalSpecials = maybeSpawnStorySpecialCell(finalBoard, nextSpecialsMap)
                    specialCells = finalSpecials
                    isGameOver = nextGameOver
                    if (nextGameOver) bankEarnedPoints(score)
                    pendingSave = null
                    persistCurrentBest()
                    storage.saveGameState(
                        board, score, trayPieces, isGameOver, hasUsedRevive,
                        comboStreak, hasMadeMove, bankedScoreThisRun, finalSpecials
                    )
                    maybeSpawnPixelCell()
                }
            }
        }

        if (isFallingBgEnabled) {
            FallingBackground(
                modifier = Modifier.fillMaxSize(),
                isDarkTheme = isDarkTheme,
                speedMult = animatedSpeedMult
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { playClick(); exitToMenu() },
                        modifier = Modifier.background(
                            if (isDarkTheme) Color(0xFF2C2C2C) else Color(0xFFD1D5DB),
                            shape = CircleShape
                        ).size(48.dp)
                    ) {
                        Icon(Icons.Default.Home, contentDescription = "Меню", tint = textColor)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = { playClick(); onToggleSound() },
                            modifier = Modifier.background(
                                if (isDarkTheme) Color(0xFF2C2C2C) else Color(0xFFD1D5DB),
                                shape = CircleShape
                            ).size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (noSound && noSfx) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                contentDescription = "Звук",
                                tint = textColor
                            )
                        }
                        IconButton(
                            onClick = { playClick(); resetGame() },
                            modifier = Modifier.background(
                                if (isDarkTheme) Color(0xFF2C2C2C) else Color(0xFFD1D5DB),
                                shape = CircleShape
                            ).size(48.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Ресет", tint = textColor)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                CombinedScoreBubble(
                    score = score,
                    highScore = modeHighScore,
                    isDarkTheme = isDarkTheme
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier.height(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ComboBadge(combo = comboStreak, isDarkTheme = isDarkTheme)
                }
            }

            GameBoard(
                board = board,
                cellSizeDp = cellSizeDp,
                previewRow = previewRow,
                previewCol = previewCol,
                isPreviewValid = isPreviewValid,
                previewClearingCells = previewClearingCells,
                draggedPiece = draggedPiece,
                animatingCells = animatingCells,
                pixelCell = pixelCell,
                specialCells = specialCells,
                onGridPositioned = { offset -> gridOrigin = offset },
                skin = blockSkin,
                isDarkTheme = isDarkTheme,
                auroraShift = auroraShift
            )

            val itemsToShow = if (isTrayAnimEnabled) trayPieces.filterNotNull() else trayPieces

            Box(modifier = Modifier.fillMaxWidth()) {
                if (isTrayPetEnabled) {
                    TrayWalkingPet(
                        skin = selectedPetSkin,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = (-42).dp)
                            .zIndex(4f),
                        onPetClick = onPetClick
                    )
                }

                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .background(
                            if (isDarkTheme) Color(0xFF1E1E1E) else Color(0xFFE4E7EB),
                            RoundedCornerShape(16.dp)
                        ),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    userScrollEnabled = false
                ) {
                    items(
                        count = itemsToShow.size,
                        key = { index -> itemsToShow[index]?.id ?: "empty_$index" }
                    ) { index ->
                        val piece = itemsToShow[index]
                        if (piece == null) {
                            Spacer(modifier = Modifier.width(105.dp).fillMaxHeight())
                        } else {
                            var boxPos by remember { mutableStateOf(Offset.Zero) }
                            val isBeingDragged = draggedPiece?.id == piece.id

                            val itemScale by animateFloatAsState(
                                targetValue = if (isBeingDragged) 0.75f else 1f,
                                animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
                                label = "tray_item_scale"
                            )
                            val itemAlpha by animateFloatAsState(
                                targetValue = if (isBeingDragged) 0.25f else 1f,
                                animationSpec = tween(250),
                                label = "tray_item_alpha"
                            )
                            val animModifier = if (isTrayAnimEnabled) {
                                Modifier.animateItem(
                                    fadeInSpec = tween(300),
                                    placementSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow),
                                    fadeOutSpec = tween(200)
                                )
                            } else Modifier

                            Box(
                                modifier = animModifier
                                    .width(105.dp)
                                    .fillMaxHeight()
                                    .onGloballyPositioned { boxPos = it.positionInRoot() }
                                    .pointerInput(piece.id, cellSizeDp) {
                                        detectDragGestures(
                                            onDragStart = { localOffset ->
                                                if (droppingPiece != null || animatingCells.isNotEmpty() || isGameOver) return@detectDragGestures
                                                sfx.playPickup(currentNoSfx)
                                                val absTouch = boxPos + localOffset
                                                val pw = piece.cols * stepPx - spacingPx
                                                val ph = piece.rows * stepPx - spacingPx
                                                val grab = Offset(pw / 2f, ph / 2f)
                                                draggedPiece = piece
                                                dragPosition.value = absTouch - Offset(0f, liftOffsetPx)
                                                grabOffset = grab
                                            },
                                            onDrag = { change, dragAmount ->
                                                if (draggedPiece == null) return@detectDragGestures
                                                change.consume()
                                                val newPos = dragPosition.value + dragAmount
                                                dragPosition.value = newPos
                                                draggedPiece?.let { currentPiece ->
                                                    val topLeftX = newPos.x - grabOffset.x
                                                    val topLeftY = newPos.y - grabOffset.y
                                                    val col = ((topLeftX - gridOrigin.x) / stepPx).roundToInt()
                                                    val row = ((topLeftY - gridOrigin.y) / stepPx).roundToInt()

                                                    if (row != previewRow || col != previewCol) {
                                                        previewRow = row
                                                        previewCol = col
                                                        val valid = row != -1 && col != -1 && canPlacePiece(board, currentPiece, row, col)
                                                        isPreviewValid = valid
                                                        previewClearingCells = if (valid) {
                                                            getPreviewClearingCells(board, currentPiece, row, col)
                                                        } else {
                                                            emptySet()
                                                        }
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                val p = draggedPiece
                                                val targetRow = previewRow
                                                val targetCol = previewCol
                                                val valid = isPreviewValid
                                                val currentDragPos = dragPosition.value
                                                val currentGrab = grabOffset

                                                draggedPiece = null
                                                previewRow = -1
                                                previewCol = -1
                                                previewClearingCells = emptySet()

                                                if (valid && p != null) {
                                                    executePlacement(p, targetRow, targetCol, currentDragPos, currentGrab)
                                                }
                                            },
                                            onDragCancel = {
                                                draggedPiece = null
                                                previewRow = -1
                                                previewCol = -1
                                                previewClearingCells = emptySet()
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = itemScale
                                        scaleY = itemScale
                                        alpha = itemAlpha
                                    }
                                ) {
                                    AnimatedPieceWrapper(piece, blockSkin, isDarkTheme, auroraShift)
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showAlien,
            enter = slideInVertically(
                initialOffsetY = { it * 2 },
                animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow)
            ) + fadeIn(tween(300)) + scaleIn(initialScale = 0.3f, animationSpec = spring(dampingRatio = 0.5f)),
            exit = slideOutVertically(targetOffsetY = { it * 2 }, animationSpec = tween(400)) + fadeOut(tween(300)) + scaleOut(targetScale = 0.3f, animationSpec = tween(400)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 156.dp)
                .zIndex(15f)
        ) {
            AlienVisitor(onClick = { handleAlienClick() })
        }

        draggedPiece?.let { piece ->
            DraggedPieceOverlay(
                piece = piece,
                cellSizeDp = cellSizeDp,
                offsetProvider = { dragPosition.value - grabOffset },
                skin = blockSkin,
                isDarkTheme = isDarkTheme,
                auroraShift = auroraShift
            )
        }
        droppingPiece?.let { piece ->
            DraggedPieceOverlay(
                piece = piece,
                cellSizeDp = cellSizeDp,
                offsetProvider = { droppingTopLeft.value },
                skin = blockSkin,
                isDarkTheme = isDarkTheme,
                auroraShift = auroraShift
            )
        }

        // Разлетающиеся ледяные осколки
        iceBursts.forEach { burst ->
            key(burst.id) {
                val progress = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    progress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                    iceBursts = iceBursts.filter { it.id != burst.id }
                }

                Canvas(modifier = Modifier.fillMaxSize().zIndex(19f)) {
                    val p = progress.value
                    val alpha = (1f - p).coerceIn(0f, 1f)
                    val gravity = 46f * p * p
                    burst.shards.forEach { shard ->
                        val dist = shard.speed * p
                        val sx = burst.x + cos(shard.angle) * dist
                        val sy = burst.y + sin(shard.angle) * dist + gravity
                        val sSize = shard.sizePx * (1f - p * 0.45f)
                        val col = if (shard.isWhite) {
                            Color.White.copy(alpha = alpha * 0.9f)
                        } else {
                            Color(0xFF80DEEA).copy(alpha = alpha * 0.85f)
                        }
                        rotate(degrees = shard.rotSpeed * p, pivot = Offset(sx, sy)) {
                            drawRoundRect(
                                color = col,
                                topLeft = Offset(sx - sSize / 2f, sy - sSize / 2f),
                                size = Size(sSize, sSize * 0.72f),
                                cornerRadius = CornerRadius(2f)
                            )
                        }
                    }
                }
            }
        }

        floatingScores.forEach { fs ->
            key(fs.id) {
                var offsetY by remember { mutableFloatStateOf(0f) }
                var alpha by remember { mutableFloatStateOf(1f) }
                var scale by remember { mutableFloatStateOf(1f) }
                var rotation by remember { mutableFloatStateOf(0f) }

                LaunchedEffect(Unit) {
                    val animY = Animatable(0f)
                    val animAlpha = Animatable(1f)
                    val animScale = Animatable(1f)
                    val animRot = Animatable(0f)

                    launch { animY.animateTo(-150f, tween(1000, easing = LinearEasing)) { offsetY = value } }
                    launch { animAlpha.animateTo(0f, tween(800)) { alpha = value } }
                    launch { animScale.animateTo(0f, tween(800)) { scale = value } }
                    launch { animRot.animateTo(180f, tween(800)) { rotation = value } }

                    delay(1000)
                    floatingScores = floatingScores.filter { it.id != fs.id }
                }

                Text(
                    text = fs.text,
                    color = fs.color.copy(alpha = alpha),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .offset { IntOffset(fs.x.roundToInt(), (fs.y + offsetY).roundToInt()) }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            rotationZ = rotation
                        }
                        .zIndex(20f)
                )
            }
        }

        if (isGameOver) {
            GameOverDialog(
                score = score,
                earnedPoints = lastEarnedPoints,
                highScore = modeHighScore,
                lives = lives,
                startMode = startMode,
                isEndlessMode = isEndlessMode,
                isDarkTheme = isDarkTheme,
                hasUsedRevive = hasUsedRevive,
                onRestart = { resetGame() },
                onReviveClick = { revive() },
                onBackToMenu = { exitToMenu() }
            )
        }

        if (showAlienDialog) {
            AlienDialog(
                title = alienDialogTitle,
                message = alienDialogMessage,
                isDarkTheme = isDarkTheme,
                onDismiss = { showAlienDialog = false }
            )
        }
    }
}

@Composable
fun GameBoard(
    board: Array<Array<Color?>>,
    cellSizeDp: Dp,
    previewRow: Int,
    previewCol: Int,
    isPreviewValid: Boolean,
    previewClearingCells: Set<Pair<Int, Int>>,
    draggedPiece: Piece?,
    animatingCells: Set<Pair<Int, Int>>,
    pixelCell: Pair<Int, Int>?,
    specialCells: Map<Pair<Int, Int>, SpecialCell>,
    onGridPositioned: (Offset) -> Unit,
    skin: BlockSkin,
    isDarkTheme: Boolean,
    auroraShift: () -> Float
) {
    Box(
        modifier = Modifier
            .background(Color(0xFF000000), shape = RoundedCornerShape(12.dp))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
            .padding(8.dp)
    ) {
        Column(
            modifier = Modifier.onGloballyPositioned { onGridPositioned(it.positionInRoot()) },
            verticalArrangement = Arrangement.spacedBy(spacingDp)
        ) {
            for (r in 0 until 8) {
                Row(horizontalArrangement = Arrangement.spacedBy(spacingDp)) {
                    for (c in 0 until 8) {
                        val cellColor = board[r][c]
                        val isPreview = draggedPiece != null && isCellInPreview(r, c, previewRow, previewCol, draggedPiece)
                        val isClearing = animatingCells.contains(Pair(r, c))
                        val isPixel = pixelCell == (r to c)
                        val isWillClear = previewClearingCells.contains(r to c)
                        val specialCell = specialCells[r to c]
                        val isSpecialWillClear = isWillClear && specialCell != null
                        val highlightColor = if (isWillClear && !isSpecialWillClear) draggedPiece?.color else null

                        Box(modifier = Modifier.size(cellSizeDp)) {
                            EmptyCell(size = cellSizeDp)
                            if (cellColor != null) {
                                BoardCell(
                                    color = highlightColor ?: cellColor,
                                    cellSizeDp = cellSizeDp,
                                    isClearing = isClearing,
                                    isHighlighted = isWillClear,
                                    skin = skin,
                                    isDarkTheme = isDarkTheme,
                                    isPixel = isPixel,
                                    specialCell = specialCell,
                                    auroraShift = auroraShift
                                )
                            } else if (isPreview && isPreviewValid) {
                                Box(Modifier.size(cellSizeDp).graphicsLayer { alpha = if (isWillClear) 0.85f else 0.5f }) {
                                    SkinBlock(
                                        color = draggedPiece!!.color,
                                        skin = skin,
                                        isDarkTheme = isDarkTheme,
                                        modifier = Modifier.fillMaxSize(),
                                        auroraShift = auroraShift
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

@Composable
fun EmptyCell(size: Dp) {
    Box(
        Modifier
            .size(size)
            .background(Color(0xFF121212), RoundedCornerShape(6.dp))
            .border(1.dp, Color(0xFF222222), RoundedCornerShape(6.dp))
    )
}

@Composable
fun BoardCell(
    color: Color,
    cellSizeDp: Dp,
    isClearing: Boolean,
    isHighlighted: Boolean = false,
    skin: BlockSkin,
    isDarkTheme: Boolean,
    isPixel: Boolean = false,
    specialCell: SpecialCell? = null,
    auroraShift: () -> Float = { 0f }
) {
    val animatedColor by animateColorAsState(
        targetValue = color,
        animationSpec = tween(if (isHighlighted) 120 else 400),
        label = "color"
    )
    val scale by animateFloatAsState(
        targetValue = if (isClearing) 0f else 1f,
        animationSpec = tween(350, easing = FastOutSlowInEasing),
        label = "scale"
    )
    val rotation by animateFloatAsState(
        targetValue = if (isClearing) 90f else 0f,
        animationSpec = tween(350),
        label = "rotation"
    )
    val pixelAlpha by animateFloatAsState(
        targetValue = if (isPixel) 1f else 0f,
        animationSpec = tween(400),
        label = "pixel_alpha"
    )

    Box(
        modifier = Modifier
            .size(cellSizeDp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = rotation
            }
    ) {
        SkinBlock(
            color = animatedColor,
            skin = skin,
            isDarkTheme = isDarkTheme,
            modifier = Modifier.fillMaxSize(),
            auroraShift = auroraShift
        )

        if (specialCell?.type == SpecialCellType.FROZEN && !isClearing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFB2EBF2).copy(alpha = 0.48f), RoundedCornerShape(6.dp))
                    .border(2.dp, Color(0xFFE0F7FA), RoundedCornerShape(6.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawLine(
                        Color.White.copy(alpha = 0.85f),
                        Offset(w * 0.2f, h * 0.2f),
                        Offset(w * 0.55f, h * 0.45f),
                        strokeWidth = 2.2f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        Color.White.copy(alpha = 0.7f),
                        Offset(w * 0.55f, h * 0.45f),
                        Offset(w * 0.8f, h * 0.78f),
                        strokeWidth = 1.8f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        Color.White.copy(alpha = 0.65f),
                        Offset(w * 0.55f, h * 0.45f),
                        Offset(w * 0.35f, h * 0.78f),
                        strokeWidth = 1.6f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        if (specialCell?.type == SpecialCellType.STAR && !isClearing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.8.dp, Color(0xFFFFD740), RoundedCornerShape(6.dp))
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Звёздочка",
                    tint = Color(0xFFFFD740),
                    modifier = Modifier
                        .size(cellSizeDp * 0.52f)
                        .align(Alignment.Center)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(1.dp)
                        .background(Color.Black.copy(alpha = 0.72f), CircleShape)
                        .padding(horizontal = 3.dp)
                ) {
                    Text(
                        text = "${specialCell.movesLeft}",
                        color = Color(0xFFFFD740),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        lineHeight = 10.sp
                    )
                }
            }
        }

        // Превью очистки: голубой контур для льда, жёлтый для звезды, белый для обычных клеток
        if (isHighlighted && !isClearing) {
            val (fillCol, borderCol, borderW) = when (specialCell?.type) {
                SpecialCellType.FROZEN -> Triple(Color(0xFF00E5FF).copy(alpha = 0.28f), Color(0xFF00E5FF), 2.5.dp)
                SpecialCellType.STAR -> Triple(Color(0xFFFFD740).copy(alpha = 0.28f), Color(0xFFFFD740), 2.5.dp)
                null -> Triple(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.8f), 1.5.dp)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(fillCol, RoundedCornerShape(6.dp))
                    .border(borderW, borderCol, RoundedCornerShape(6.dp))
            )
        }

        if (pixelAlpha > 0.01f && skin != BlockSkin.PIXEL) {
            Box(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = pixelAlpha }) {
                SkinBlock(
                    color = animatedColor,
                    skin = BlockSkin.PIXEL,
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier.fillMaxSize(),
                    auroraShift = auroraShift
                )
                PixelShimmer()
            }
        }
    }
}

@Composable
private fun PixelShimmer() {
    val infinite = rememberInfiniteTransition(label = "pixel_shine")
    val shift by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Restart),
        label = "pixel_shine_shift"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithContent {
                drawContent()
                val w = size.width
                val sweepWidth = w * 0.8f
                val startX = shift * (w + sweepWidth) - sweepWidth
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.9f), Color.Transparent),
                        start = Offset(startX, 0f),
                        end = Offset(startX + sweepWidth, size.height)
                    )
                )
            }
    )
}

@Composable
fun AnimatedPieceWrapper(piece: Piece, skin: BlockSkin, isDarkTheme: Boolean, auroraShift: () -> Float) {
    val scale = remember { Animatable(0.3f) }
    val rotation = remember { Animatable(-45f) }

    LaunchedEffect(piece.id) {
        launch { scale.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)) }
        launch { rotation.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) }
    }

    Box(modifier = Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value; rotationZ = rotation.value }) {
        DraggablePieceVisual(piece, skin, isDarkTheme, auroraShift)
    }
}

@Composable
fun DraggablePieceVisual(piece: Piece, skin: BlockSkin, isDarkTheme: Boolean, auroraShift: () -> Float) {
    val previewCellSize = 24.dp
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (r in 0 until piece.rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (c in 0 until piece.cols) {
                    if (piece.shape[r][c] == 1) {
                        Box(Modifier.size(previewCellSize)) {
                            SkinBlock(
                                color = piece.color,
                                skin = skin,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.fillMaxSize(),
                                cornerRadius = 4.dp,
                                borderWidth = 1.dp,
                                auroraShift = auroraShift
                            )
                        }
                    } else {
                        Spacer(Modifier.size(previewCellSize))
                    }
                }
            }
        }
    }
}

@Composable
fun DraggedPieceOverlay(
    piece: Piece,
    cellSizeDp: Dp,
    offsetProvider: () -> Offset,
    skin: BlockSkin,
    isDarkTheme: Boolean,
    auroraShift: () -> Float
) {
    Column(
        modifier = Modifier
            .offset {
                val offset = offsetProvider()
                IntOffset(offset.x.roundToInt(), offset.y.roundToInt())
            }
            .zIndex(10f),
        verticalArrangement = Arrangement.spacedBy(spacingDp)
    ) {
        for (r in 0 until piece.rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacingDp)) {
                for (c in 0 until piece.cols) {
                    if (piece.shape[r][c] == 1) {
                        Box(Modifier.size(cellSizeDp)) {
                            SkinBlock(
                                color = piece.color,
                                skin = skin,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.fillMaxSize(),
                                auroraShift = auroraShift
                            )
                        }
                    } else {
                        Spacer(Modifier.size(cellSizeDp))
                    }
                }
            }
        }
    }
}

@Composable
fun CombinedScoreBubble(score: Int, highScore: Int, isDarkTheme: Boolean) {
    val bgColor = if (isDarkTheme) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.75f)
    val borderColor = if (isDarkTheme) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.08f)

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Счёт", color = if (isDarkTheme) Color.LightGray else Color.DarkGray, fontSize = 12.sp)
                AnimatedScore(targetScore = score, textColor = if (isDarkTheme) Color.White else Color(0xFF1A1A1A))
            }
            Box(modifier = Modifier.width(1.dp).height(30.dp).background(Color.Gray.copy(alpha = 0.3f)))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Рекорд", color = if (isDarkTheme) Color.LightGray else Color.DarkGray, fontSize = 12.sp)
                Text("$highScore", color = Color(0xFFFFD740), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AnimatedScore(targetScore: Int, textColor: Color) {
    var displayScore by remember { mutableIntStateOf(targetScore) }
    LaunchedEffect(targetScore) {
        if (displayScore < targetScore) {
            val diff = targetScore - displayScore
            val step = (diff / 15f).coerceAtLeast(1f)
            while (displayScore < targetScore) {
                displayScore = (displayScore + step.toInt()).coerceAtMost(targetScore)
                delay(25)
            }
        } else displayScore = targetScore
    }
    Text("$displayScore", color = textColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
}