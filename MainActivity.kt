package com.example.mobilegame

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            MaterialTheme {
                MainAppRouter()
            }
        }
    }
}

@Composable
fun MainAppRouter() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val storage = remember { GameStorage(context) }
    val musicManager = remember { MusicManager(context) }

    var currentScreen by remember { mutableStateOf(Screen.MENU) }

    var isRandomColor by remember { mutableStateOf(storage.isRandomColor) }
    var isDarkTheme by remember { mutableStateOf(storage.isDarkTheme) }
    var noSound by remember { mutableStateOf(storage.noSound) }
    var isRandomBg by remember { mutableStateOf(storage.isRandomBg) }
    var isTrayAnimEnabled by remember { mutableStateOf(storage.isTrayAnimEnabled) }
    var isFallingBgEnabled by remember { mutableStateOf(storage.isFallingBgEnabled) }
    var fallingBgSpeed by remember { mutableFloatStateOf(storage.fallingBgSpeed) }
    var blockSkin by remember { mutableStateOf(storage.blockSkin) }
    var startMode by remember { mutableStateOf(storage.startMode) }
    var isStoryMode by remember { mutableStateOf(storage.isStoryMode) }
    var isEndlessMode by remember { mutableStateOf(storage.isEndlessMode) }

    var storySkin by remember { mutableStateOf<BlockSkin?>(null) }
    var storyRandomColors by remember { mutableStateOf<Boolean?>(null) }
    var storySpeedMult by remember { mutableFloatStateOf(1f) }
    var storyBgSignal by remember { mutableLongStateOf(0L) }
    var lastStoryMilestone by remember { mutableIntStateOf(0) }
    var storySkinStep by remember { mutableIntStateOf(0) }

    val effectiveSkin = if (isStoryMode) storySkin ?: blockSkin else blockSkin
    val effectiveRandomColor = if (isStoryMode) storyRandomColors ?: isRandomColor else isRandomColor
    val effectiveFallingSpeedMult = if (isStoryMode) fallingBgSpeed * storySpeedMult else fallingBgSpeed

    var showSettings by remember { mutableStateOf(false) }
    var showAuthors by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }

    val hasUnfinishedGame = remember(currentScreen, showSettings, startMode, isStoryMode, isEndlessMode) {
        storage.hasUnfinishedGame
    }
    val savedScore = remember(currentScreen, showSettings, startMode, isStoryMode, isEndlessMode) {
        storage.savedScore
    }
    val bestScoreRevive = remember(currentScreen, showStats) { storage.bestScoreRevive }
    val bestScoreNoRevive = remember(currentScreen, showStats) { storage.bestScoreNoRevive }
    val bestScoreEndless = remember(currentScreen, showStats) { storage.bestScoreEndless }
    val totalRevives = remember(showStats) { storage.totalRevivesSpent }
    val totalPlayTime = remember(showStats) { storage.totalPlayTime }

    fun resetStoryOverride(initialMilestone: Int = 0) {
        storySkin = null
        storyRandomColors = null
        storySpeedMult = 1f
        storyBgSignal = 0L
        lastStoryMilestone = initialMilestone
        storySkinStep = 0
    }

    fun applySoundSetting(newNoSound: Boolean) {
        val wasMuted = noSound
        noSound = newNoSound
        storage.noSound = newNoSound
        if (newNoSound) {
            musicManager.pause()
        } else {
            musicManager.resume(noSound = false, startIfEmpty = wasMuted)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                musicManager.pause()
            } else if (event == Lifecycle.Event.ON_RESUME) {
                musicManager.resume(noSound)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            musicManager.stop()
        }
    }

    val bgColor = if (isDarkTheme) Color(0xFF121212) else Color(0xFFE8F0F8)

    Surface(modifier = Modifier.fillMaxSize(), color = bgColor) {
        Crossfade(targetState = currentScreen, animationSpec = tween(500), label = "screen_transition") { screen ->
            when (screen) {
                Screen.MENU -> {
                    MenuScreen(
                        isDarkTheme = isDarkTheme,
                        bestScoreEndless = bestScoreEndless,
                        bestScoreNoRevive = bestScoreNoRevive,
                        bestScoreRevive = bestScoreRevive,
                        isFallingBgEnabled = isFallingBgEnabled,
                        fallingBgSpeed = fallingBgSpeed,
                        startMode = startMode,
                        isStoryMode = isStoryMode,
                        isEndlessMode = isEndlessMode,
                        hasUnfinishedGame = hasUnfinishedGame,
                        savedScore = savedScore,
                        onPlayClick = {
                            if (storage.hasUnfinishedGame) {
                                val resumedScore = storage.savedScore
                                lastStoryMilestone = resumedScore / 100
                                musicManager.resetMilestones(resumedScore)
                            } else {
                                resetStoryOverride()
                                musicManager.resetMilestones(0)
                            }
                            currentScreen = Screen.GAME
                        },
                        onSettingsClick = { showSettings = true },
                        onAuthorsClick = { showAuthors = true },
                        onHighScoreClick = { showStats = true }
                    )
                }
                Screen.GAME -> {
                    BlockBlastGame(
                        storage = storage,
                        isRandomColor = effectiveRandomColor,
                        isDarkTheme = isDarkTheme,
                        isRandomBg = isRandomBg,
                        isTrayAnimEnabled = isTrayAnimEnabled,
                        isFallingBgEnabled = isFallingBgEnabled,
                        noSound = noSound,
                        blockSkin = effectiveSkin,
                        startMode = startMode,
                        isStoryMode = isStoryMode,
                        isEndlessMode = isEndlessMode,
                        fallingBgSpeedMult = effectiveFallingSpeedMult,
                        storyBgSignal = storyBgSignal,
                        onToggleSound = { applySoundSetting(!noSound) },
                        onScoreUpdated = { newScore ->
                            musicManager.checkAndPlayForScore(newScore, noSound)
                            if (isStoryMode && newScore >= 100) {
                                val currentMilestone = newScore / 100
                                if (currentMilestone > lastStoryMilestone) {
                                    lastStoryMilestone = currentMilestone
                                    storySkinStep++
                                    val skins = BlockSkin.values().filter {
                                        when (it) {
                                            BlockSkin.AURORA -> storage.auroraSkinUnlocked
                                            BlockSkin.PIXEL -> storage.pixelSkinUnlocked
                                            else -> true
                                        }
                                    }
                                    storySkin = skins[storySkinStep % skins.size]
                                    storyRandomColors = !(storyRandomColors ?: isRandomColor)
                                    storySpeedMult = 0.5f + Random.nextFloat() * 1.5f
                                    storyBgSignal++
                                }
                            }
                        },
                        onGameReset = {
                            musicManager.resetMilestones(0)
                            resetStoryOverride()
                        },
                        onBackToMenu = { currentScreen = Screen.MENU }
                    )
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            isRandomColor = isRandomColor,
            isDarkTheme = isDarkTheme,
            noSound = noSound,
            isRandomBg = isRandomBg,
            isTrayAnimEnabled = isTrayAnimEnabled,
            isFallingBgEnabled = isFallingBgEnabled,
            blockSkin = blockSkin,
            auroraSkinUnlocked = storage.auroraSkinUnlocked,
            pixelSkinUnlocked = storage.pixelSkinUnlocked,
            startMode = startMode,
            isStoryMode = isStoryMode,
            isEndlessMode = isEndlessMode,
            hasUnfinishedGame = storage.hasUnfinishedGame,
            savedScore = storage.savedScore,
            fallingBgSpeed = fallingBgSpeed,
            currentTrackNumber = musicManager.currentTrackNumber,
            onRandomColorChange = { v -> isRandomColor = v; storage.isRandomColor = v },
            onThemeChange = { v -> isDarkTheme = v; storage.isDarkTheme = v },
            onSoundChange = { v -> applySoundSetting(v) },
            onRandomBgChange = { v -> isRandomBg = v; storage.isRandomBg = v },
            onTrayAnimChange = { v -> isTrayAnimEnabled = v; storage.isTrayAnimEnabled = v },
            onFallingBgChange = { v -> isFallingBgEnabled = v; storage.isFallingBgEnabled = v },
            onFallingBgSpeedChange = { v -> fallingBgSpeed = v; storage.fallingBgSpeed = v },
            onBlockSkinChange = { v -> blockSkin = v; storage.blockSkin = v },
            onStartModeChange = { v ->
                startMode = v
                storage.startMode = v
                musicManager.resetMilestones(0)
                resetStoryOverride()
            },
            onStoryModeChange = { v ->
                isStoryMode = v
                storage.isStoryMode = v
                musicManager.resetMilestones(0)
                resetStoryOverride()
            },
            onEndlessModeChange = { v ->
                isEndlessMode = v
                storage.isEndlessMode = v
                musicManager.resetMilestones(0)
                resetStoryOverride()
            },
            onNextMusicClick = { musicManager.playNextTrack(noSound) },
            onDismiss = { showSettings = false }
        )
    }

    if (showAuthors) {
        AuthorsDialog(isDarkTheme = isDarkTheme, onDismiss = { showAuthors = false })
    }

    if (showStats) {
        StatsDialog(
            isDarkTheme = isDarkTheme,
            bestScoreRevive = bestScoreRevive,
            bestScoreNoRevive = bestScoreNoRevive,
            bestScoreEndless = bestScoreEndless,
            totalRevives = totalRevives,
            totalPlayTime = totalPlayTime,
            onDismiss = { showStats = false }
        )
    }
}