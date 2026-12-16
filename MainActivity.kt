package com.example.mobilegame

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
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
    val activity = context as? ComponentActivity
    val lifecycleOwner = LocalLifecycleOwner.current
    val storage = remember { GameStorage(context) }
    val musicManager = remember { MusicManager(context) }
    val sfx = remember { SoundEffectsManager(context) }

    var selectedPetSkin by remember { mutableStateOf(storage.selectedPetSkin) }
    var unlockedPetSkins by remember { mutableStateOf(storage.getUnlockedPetSkins()) }

    var currentScreen by remember { mutableStateOf(Screen.MENU) }

    var isRandomColor by remember { mutableStateOf(storage.isRandomColor) }
    var isDarkTheme by remember { mutableStateOf(storage.isDarkTheme) }
    var noSound by remember { mutableStateOf(storage.noSound) }
    var noSfx by remember { mutableStateOf(storage.noSfx) }
    val currentNoSfx by rememberUpdatedState(noSfx)
    var isRandomBg by remember { mutableStateOf(storage.isRandomBg) }
    var isTrayAnimEnabled by remember { mutableStateOf(storage.isTrayAnimEnabled) }
    var isTrayPetEnabled by remember { mutableStateOf(storage.isTrayPetEnabled) }
    var isFallingBgEnabled by remember { mutableStateOf(storage.isFallingBgEnabled) }
    var fallingBgSpeed by remember { mutableFloatStateOf(storage.fallingBgSpeed) }
    var blockSkin by remember { mutableStateOf(storage.blockSkin) }
    var achievementStyle by remember { mutableStateOf(storage.achievementStyle) }
    var startMode by remember { mutableStateOf(storage.startMode) }
    var isStoryMode by remember { mutableStateOf(storage.isStoryMode) }
    var isEndlessMode by remember { mutableStateOf(storage.isEndlessMode) }

    var bankPoints by remember { mutableIntStateOf(storage.bankPoints) }
    var lives by remember { mutableIntStateOf(storage.lives) }
    var diamondSkinUnlocked by remember { mutableStateOf(storage.diamondSkinUnlocked) }
    var hasOpenedShopTable by remember { mutableStateOf(storage.hasOpenedShopTable) }

    // Достижения и очередь уведомлений
    var unlockedAchievements by remember { mutableStateOf(storage.getUnlockedAchievements()) }
    val achievementChannel = remember { Channel<Achievement>(Channel.UNLIMITED) }
    var visibleAchievement by remember { mutableStateOf<Achievement?>(null) }

    LaunchedEffect(Unit) {
        for (next in achievementChannel) {
            visibleAchievement = next
            delay(3000)
            visibleAchievement = null
            delay(400)
        }
    }

    fun addBankPoints(amount: Int) {
        if (amount <= 0) return
        bankPoints += amount
        storage.bankPoints = bankPoints
        if (bankPoints >= 10_000 && Achievement.BANK_10K.id !in unlockedAchievements) {
            if (storage.unlockAchievement(Achievement.BANK_10K.id)) {
                unlockedAchievements = storage.getUnlockedAchievements()
                bankPoints += Achievement.BANK_10K.reward
                storage.bankPoints = bankPoints
                sfx.playAchievement(noSfx)
                achievementChannel.trySend(Achievement.BANK_10K)
            }
        }
    }

    fun unlockAchievement(achievement: Achievement) {
        if (storage.unlockAchievement(achievement.id)) {
            unlockedAchievements = storage.getUnlockedAchievements()
            sfx.playAchievement(noSfx)
            achievementChannel.trySend(achievement)
            addBankPoints(achievement.reward)
        }
    }

    fun registerPetClick() {
        sfx.playPetHeart(noSfx)
        val nextCount = storage.petPetsCount + 1
        storage.petPetsCount = nextCount
        if (nextCount >= 20) {
            unlockAchievement(Achievement.PET_20)
        }
    }

    // Автообновление и ручная проверка через GitHub Releases
    val updateScope = rememberCoroutineScope()
    val currentVersionName = remember { UpdateManager.getCurrentVersionName(context) }
    var updateDialogState by remember { mutableStateOf<UpdateDialogState?>(null) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var updateProgress by remember { mutableFloatStateOf(0f) }
    var updateError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val found = UpdateManager.checkForUpdate(context)
        if (found != null) {
            updateDialogState = UpdateDialogState.Available(found)
        }
    }

    var storySkin by remember { mutableStateOf<BlockSkin?>(null) }
    var storyRandomColors by remember { mutableStateOf<Boolean?>(null) }
    var storySpeedMult by remember { mutableFloatStateOf(1f) }
    var storyBgSignal by remember { mutableLongStateOf(0L) }
    var lastStoryMilestone by remember { mutableIntStateOf(0) }

    val effectiveSkin = if (isStoryMode) storySkin ?: blockSkin else blockSkin
    val effectiveRandomColor = if (isStoryMode) storyRandomColors ?: isRandomColor else isRandomColor
    val effectiveFallingSpeedMult = if (isStoryMode) fallingBgSpeed * storySpeedMult else fallingBgSpeed

    var showSettings by remember { mutableStateOf(false) }
    var showAuthors by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }
    var showAchievements by remember { mutableStateOf(false) }
    var showPromoDialog by remember { mutableStateOf(false) }
    var showAdminPanel by remember { mutableStateOf(false) }
    var promoCodeText by remember { mutableStateOf("") }

    LaunchedEffect(isDarkTheme) {
        activity?.let { act ->
            val style = if (isDarkTheme) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            }
            act.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                act.window.isNavigationBarContrastEnforced = false
            }
        }
    }

    LaunchedEffect(currentScreen) {
        bankPoints = storage.bankPoints
        lives = storage.lives
        diamondSkinUnlocked = storage.diamondSkinUnlocked
    }

    val hasUnfinishedGame = remember(currentScreen, showSettings, startMode, isStoryMode, isEndlessMode) {
        storage.hasUnfinishedGame
    }
    val savedScore = remember(currentScreen, showSettings, startMode, isStoryMode, isEndlessMode) {
        storage.savedScore
    }
    val bestScoreRevive = remember(currentScreen, showStats, showAdminPanel) { storage.bestScoreRevive }
    val bestScoreNoRevive = remember(currentScreen, showStats, showAdminPanel) { storage.bestScoreNoRevive }
    val bestScoreEndless = remember(currentScreen, showStats, showAdminPanel) { storage.bestScoreEndless }
    val totalRevives = remember(showStats, showAdminPanel) { storage.totalRevivesSpent }
    val totalPlayTime = remember(showStats, showAdminPanel) { storage.totalPlayTime }

    fun resetStoryOverride(initialMilestone: Int = 0) {
        storySkin = null
        storyRandomColors = null
        storySpeedMult = 1f
        storyBgSignal = 0L
        lastStoryMilestone = initialMilestone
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

    fun activatePromo(rawCode: String) {
        val code = rawCode.trim().lowercase()
        val isInfinite = code == INFINITE_PROMO_CODE
        val isReset = code == RESET_PROMO_CODE
        val isAdmin = code == ADMIN_PROMO_CODE
        val alreadyUsed = !isInfinite && !isReset && !isAdmin && storage.isPromoCodeUsed(code)
        val reward = PROMO_CODES[code] ?: return
        if (alreadyUsed) return

        promoCodeText = ""
        if (reward.openAdmin) {
            showPromoDialog = false
            showAdminPanel = true
            return
        }
        if (reward.resetAll) {
            storage.resetAllData()
            isRandomColor = storage.isRandomColor
            isDarkTheme = storage.isDarkTheme
            noSound = storage.noSound
            noSfx = storage.noSfx
            isRandomBg = storage.isRandomBg
            isTrayAnimEnabled = storage.isTrayAnimEnabled
            isTrayPetEnabled = storage.isTrayPetEnabled
            isFallingBgEnabled = storage.isFallingBgEnabled
            fallingBgSpeed = storage.fallingBgSpeed
            blockSkin = storage.blockSkin
            achievementStyle = storage.achievementStyle
            startMode = storage.startMode
            isStoryMode = storage.isStoryMode
            isEndlessMode = storage.isEndlessMode
            bankPoints = storage.bankPoints
            lives = storage.lives
            diamondSkinUnlocked = storage.diamondSkinUnlocked
            hasOpenedShopTable = storage.hasOpenedShopTable
            selectedPetSkin = storage.selectedPetSkin
            unlockedPetSkins = storage.getUnlockedPetSkins()
            unlockedAchievements = storage.getUnlockedAchievements()
            musicManager.stop()
            musicManager.resetMilestones(0)
            resetStoryOverride(0)
            showPromoDialog = false
        } else {
            if (reward.lives > 0) {
                lives += reward.lives
                storage.lives = lives
            }
            if (reward.points > 0) {
                addBankPoints(reward.points)
            }
            if (reward.resetPromos) {
                storage.resetPromoCodesKeeping(code)
            } else if (!isInfinite) {
                storage.markPromoCodeUsed(code)
            }
            sfx.playStarCollect(noSfx)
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
            sfx.release()
        }
    }

    val bgColor = if (isDarkTheme) Color(0xFF121212) else Color(0xFFE8F0F8)

    CompositionLocalProvider(
        LocalPlayClick provides { sfx.playUiClick(currentNoSfx) },
        LocalPlaySwitch provides { checked -> sfx.playUiSwitch(checked, currentNoSfx) },
        LocalPlayAlienTalk provides { sfx.playAlienTalk(currentNoSfx) }
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = bgColor) {
            Box(modifier = Modifier.fillMaxSize()) {
                Crossfade(targetState = currentScreen, animationSpec = tween(420), label = "screen_transition") { screen ->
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
                                onShopClick = { currentScreen = Screen.SHOP },
                                onSettingsClick = { showSettings = true },
                                onAuthorsClick = { showAuthors = true },
                                onHighScoreClick = { showStats = true }
                            )
                        }
                        Screen.SHOP -> {
                            ShopScreen(
                                isDarkTheme = isDarkTheme,
                                bankPoints = bankPoints,
                                lives = lives,
                                diamondSkinUnlocked = diamondSkinUnlocked,
                                selectedPetSkin = selectedPetSkin,
                                unlockedPetSkins = unlockedPetSkins,
                                hasOpenedShopTable = hasOpenedShopTable,
                                startMode = startMode,
                                isStoryMode = isStoryMode,
                                isEndlessMode = isEndlessMode,
                                hasUnfinishedGame = storage.hasUnfinishedGame,
                                savedScore = storage.savedScore,
                                onTableOpened = {
                                    hasOpenedShopTable = true
                                    storage.hasOpenedShopTable = true
                                },
                                onBuyDiamondSkin = {
                                    if (!diamondSkinUnlocked && bankPoints >= 100_000) {
                                        bankPoints -= 100_000
                                        storage.bankPoints = bankPoints
                                        diamondSkinUnlocked = true
                                        storage.diamondSkinUnlocked = true
                                        blockSkin = BlockSkin.DIAMOND
                                        storage.blockSkin = BlockSkin.DIAMOND
                                        true
                                    } else false
                                },
                                onBuyLives = { count, cost ->
                                    if (bankPoints >= cost) {
                                        bankPoints -= cost
                                        storage.bankPoints = bankPoints
                                        lives += count
                                        storage.lives = lives
                                        true
                                    } else false
                                },
                                onSelectOrBuyPetSkin = { skin ->
                                    when {
                                        skin in unlockedPetSkins -> {
                                            selectedPetSkin = skin
                                            storage.selectedPetSkin = skin
                                            "selected"
                                        }
                                        bankPoints >= skin.price -> {
                                            bankPoints -= skin.price
                                            storage.bankPoints = bankPoints
                                            storage.unlockPetSkin(skin)
                                            unlockedPetSkins = storage.getUnlockedPetSkins()
                                            selectedPetSkin = skin
                                            storage.selectedPetSkin = skin
                                            "bought"
                                        }
                                        else -> "no_money"
                                    }
                                },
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
                                onUfoCaught = {
                                    sfx.playUfoCatch(noSfx)
                                    addBankPoints(250)
                                    unlockAchievement(Achievement.UFO_TAP)
                                },
                                onPortalGunClick = {
                                    sfx.playPortalGun(noSfx)
                                    unlockAchievement(Achievement.PORTAL_GUN)
                                },
                                onPickaxeDiamondPop = {
                                    sfx.playPickaxeDiamond(noSfx)
                                    addBankPoints(100)
                                    unlockAchievement(Achievement.MINECRAFT_DIAMOND)
                                },
                                onPetClick = { registerPetClick() },
                                onBack = { currentScreen = Screen.MENU }
                            )
                        }
                        Screen.GAME -> {
                            BlockBlastGame(
                                storage = storage,
                                sfx = sfx,
                                isRandomColor = effectiveRandomColor,
                                isDarkTheme = isDarkTheme,
                                isRandomBg = isRandomBg,
                                isTrayAnimEnabled = isTrayAnimEnabled,
                                isFallingBgEnabled = isFallingBgEnabled,
                                noSound = noSound,
                                noSfx = noSfx,
                                blockSkin = effectiveSkin,
                                selectedPetSkin = selectedPetSkin,
                                isTrayPetEnabled = isTrayPetEnabled,
                                startMode = startMode,
                                isStoryMode = isStoryMode,
                                isEndlessMode = isEndlessMode,
                                fallingBgSpeedMult = effectiveFallingSpeedMult,
                                storyBgSignal = storyBgSignal,
                                onToggleSound = {
                                    val muteAll = !(noSound && noSfx)
                                    applySoundSetting(muteAll)
                                    noSfx = muteAll
                                    storage.noSfx = muteAll
                                },
                                onScoreUpdated = { newScore ->
                                    musicManager.checkAndPlayForScore(newScore, noSound)
                                    if (isStoryMode && newScore >= 100) {
                                        val currentMilestone = newScore / 100
                                        if (currentMilestone > lastStoryMilestone) {
                                            lastStoryMilestone = currentMilestone
                                            val skins = BlockSkin.values().filter {
                                                when (it) {
                                                    BlockSkin.AURORA -> storage.auroraSkinUnlocked
                                                    BlockSkin.PIXEL -> storage.pixelSkinUnlocked
                                                    BlockSkin.DIAMOND -> storage.diamondSkinUnlocked
                                                    else -> true
                                                }
                                            }
                                            val currentIdx = skins.indexOf(effectiveSkin).coerceAtLeast(0)
                                            storySkin = skins[(currentIdx + 1) % skins.size]
                                            storyRandomColors = !(storyRandomColors ?: isRandomColor)
                                            storySpeedMult = 0.5f + Random.nextFloat() * 1.5f
                                            storyBgSignal++
                                        }
                                    }
                                },
                                onBonusBankPoints = { bonus -> addBankPoints(bonus) },
                                onPetClick = { registerPetClick() },
                                onUnlockAchievement = { ach -> unlockAchievement(ach) },
                                onGameReset = {
                                    musicManager.resetMilestones(0)
                                    resetStoryOverride()
                                },
                                onBackToMenu = { currentScreen = Screen.MENU }
                            )
                        }
                    }
                }

                AchievementToastBanner(
                    achievement = visibleAchievement,
                    style = achievementStyle,
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .zIndex(100f)
                )
            }
        }

        if (showSettings) {
            SettingsDialog(
                isRandomColor = isRandomColor,
                isDarkTheme = isDarkTheme,
                noSound = noSound,
                noSfx = noSfx,
                isRandomBg = isRandomBg,
                isTrayAnimEnabled = isTrayAnimEnabled,
                isTrayPetEnabled = isTrayPetEnabled,
                isFallingBgEnabled = isFallingBgEnabled,
                blockSkin = blockSkin,
                achievementStyle = achievementStyle,
                auroraSkinUnlocked = storage.auroraSkinUnlocked,
                pixelSkinUnlocked = storage.pixelSkinUnlocked,
                diamondSkinUnlocked = diamondSkinUnlocked,
                fallingBgSpeed = fallingBgSpeed,
                currentTrackNumber = musicManager.currentTrackNumber,
                appVersion = currentVersionName,
                onRandomColorChange = { v -> isRandomColor = v; storage.isRandomColor = v },
                onThemeChange = { v -> isDarkTheme = v; storage.isDarkTheme = v },
                onSoundChange = { v -> applySoundSetting(v) },
                onSfxChange = { v -> noSfx = v; storage.noSfx = v },
                onRandomBgChange = { v -> isRandomBg = v; storage.isRandomBg = v },
                onTrayAnimChange = { v -> isTrayAnimEnabled = v; storage.isTrayAnimEnabled = v },
                onTrayPetChange = { v -> isTrayPetEnabled = v; storage.isTrayPetEnabled = v },
                onFallingBgChange = { v -> isFallingBgEnabled = v; storage.isFallingBgEnabled = v },
                onFallingBgSpeedChange = { v -> fallingBgSpeed = v; storage.fallingBgSpeed = v },
                onBlockSkinChange = { v -> blockSkin = v; storage.blockSkin = v },
                onAchievementStyleChange = { v -> achievementStyle = v; storage.achievementStyle = v },
                onNextMusicClick = { musicManager.playNextTrack(noSound) },
                onCheckUpdateClick = {
                    showSettings = false
                    updateError = null
                    isDownloadingUpdate = false
                    updateProgress = 0f
                    updateDialogState = UpdateDialogState.Checking
                    updateScope.launch {
                        val startedAt = System.currentTimeMillis()
                        val found = UpdateManager.checkForUpdate(context)
                        val elapsed = System.currentTimeMillis() - startedAt
                        if (elapsed < 950L) delay(950L - elapsed)
                        if (updateDialogState is UpdateDialogState.Checking) {
                            updateDialogState = if (found != null) {
                                UpdateDialogState.Available(found)
                            } else {
                                UpdateDialogState.UpToDate(currentVersionName)
                            }
                        }
                    }
                },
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
                unlockedAchievementsCount = unlockedAchievements.size,
                totalAchievementsCount = Achievement.values().size,
                onAchievementsClick = {
                    showStats = false
                    showAchievements = true
                },
                onDismiss = { showStats = false }
            )
        }

        if (showAchievements) {
            AchievementsDialog(
                isDarkTheme = isDarkTheme,
                achievementStyle = achievementStyle,
                unlockedIds = unlockedAchievements,
                onOpenPromoClick = {
                    showAchievements = false
                    showPromoDialog = true
                },
                onDismiss = { showAchievements = false }
            )
        }

        if (showPromoDialog) {
            PromoCodeDialog(
                lives = lives,
                isDarkTheme = isDarkTheme,
                promoCodeText = promoCodeText,
                isPromoCodeUsed = { code -> storage.isPromoCodeUsed(code) },
                onPromoCodeChange = { promoCodeText = it },
                onActivatePromo = { activatePromo(promoCodeText) },
                onDismiss = { showPromoDialog = false }
            )
        }

        if (showAdminPanel) {
            AdminPanelDialog(
                isDarkTheme = isDarkTheme,
                bankPoints = bankPoints,
                lives = lives,
                bestScoreRevive = bestScoreRevive,
                bestScoreNoRevive = bestScoreNoRevive,
                bestScoreEndless = bestScoreEndless,
                totalRevives = totalRevives,
                totalPlayTimeMs = totalPlayTime,
                onSave = { newBank, newLives, newRevive, newNoRevive, newEndless, newTotalRevives, newPlayTimeMs ->
                    bankPoints = newBank
                    storage.bankPoints = newBank
                    lives = newLives
                    storage.lives = newLives
                    storage.bestScoreRevive = newRevive
                    storage.bestScoreNoRevive = newNoRevive
                    storage.bestScoreEndless = newEndless
                    storage.highScore = maxOf(newRevive, newNoRevive, newEndless)
                    storage.totalRevivesSpent = newTotalRevives
                    storage.totalPlayTime = newPlayTimeMs
                    sfx.playStarCollect(noSfx)
                    showAdminPanel = false
                },
                onDismiss = { showAdminPanel = false }
            )
        }

        updateDialogState?.let { state ->
            MacUpdateDialog(
                state = state,
                isDarkTheme = isDarkTheme,
                isDownloading = isDownloadingUpdate,
                downloadProgress = updateProgress,
                errorText = updateError,
                onUpdateClick = { info ->
                    val apkUrl = info.apkUrl
                    if (apkUrl != null) {
                        isDownloadingUpdate = true
                        updateProgress = 0f
                        updateError = null
                        updateScope.launch {
                            val result = UpdateManager.downloadAndInstallApk(
                                context = context,
                                apkUrl = apkUrl,
                                onProgress = { updateProgress = it }
                            )
                            isDownloadingUpdate = false
                            result.onFailure {
                                updateError = "Не удалось скачать файл. Попробуй позже."
                            }
                        }
                    } else if (info.releasePageUrl.isNotEmpty()) {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.releasePageUrl))
                        context.startActivity(intent)
                    }
                },
                onDismiss = {
                    if (!isDownloadingUpdate) {
                        updateDialogState = null
                        updateError = null
                    }
                }
            )
        }
    }
}